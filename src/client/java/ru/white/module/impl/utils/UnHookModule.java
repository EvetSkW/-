package ru.white.module.impl.utils;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import ru.white.MoluchClient;
import ru.white.config.ConfigManager;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.screen.UnHookAlertScreen;
import ru.white.screen.UnHookConfirmScreen;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@ModuleInfoAnnotation(
        name = "Un Hook",
        desc = "Убирает сторонние хуки и инжекты",
        category = ModuleCategory.OTHER
)
@Environment(EnvType.CLIENT)
public class UnHookModule extends Module {

   private static final SecureRandom RANDOM = new SecureRandom();

   private static String code = "";

   public static boolean unhooked = false;
   public static boolean deepMode = false;
   public static boolean restoringFromBackup = false;
   public static boolean shouldShowAlert = false;
   public static boolean pendingCancel = false;

   // Возвращаем переменную для PackScreenMixin
   public static File resourcePackFolder;

   private static boolean confirmed = false;
   private static boolean cancelling = false;

   private static final List<Module> savedModules = new ArrayList<>();
   private static final Map<String, Integer> savedKeys = new LinkedHashMap<>();

   public static String getCode() {
      return code;
   }

   public static void setCode(String c) {
      code = c == null ? "" : c;
   }

   public static List<Module> getSavedModules() {
      return savedModules;
   }

   public static Map<String, Integer> getSavedKeys() {
      return savedKeys;
   }

   public static void confirmEnable(boolean deep) {
      if (MoluchClient.get() == null || MoluchClient.get().moduleManager() == null) return;

      UnHookModule module = MoluchClient.get().moduleManager().get(UnHookModule.class);
      if (module == null) return;

      confirmed = true;
      deepMode = deep;

      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc != null) mc.setScreen(null);

      module.setEnabled(true, false);
   }

   @Override
   public void onEnable() {
      super.onEnable();

      if (restoringFromBackup) {
         restoringFromBackup = false;
         unhooked = true;
         shouldShowAlert = true;

         // Инициализируем resourcePackFolder
         String minecraftPath = System.getProperty("user.home") + "/AppData/Roaming/.tlauncher/legacy/Minecraft/game/";
         if (minecraftPath != null && !minecraftPath.isEmpty()) {
            resourcePackFolder = new File(minecraftPath, "resourcepacks");
         }

         for (Module m : MoluchClient.get().moduleManager().values()) {
            if (m == this) continue;
            if (m.isEnabled()) m.setEnabled(false, false);
            if (deepMode) m.setKey(-1);
         }

         applyPrefix('!');
         clearChat();
         return;
      }

      if (!confirmed) {
         cancelling = true;
         pendingCancel = true;
         setEnabled(false, false);
         cancelling = false;

         MinecraftClient mc = MinecraftClient.getInstance();
         if (mc != null) {
            mc.setScreen(new UnHookConfirmScreen(mc.currentScreen));
         }
         return;
      }

      confirmed = false;
      unhooked = true;
      shouldShowAlert = true;

      code = generateCode();

      // Инициализируем resourcePackFolder
      String minecraftPath = System.getProperty("user.home") + "/AppData/Roaming/.tlauncher/legacy/Minecraft/game/";
      if (minecraftPath != null && !minecraftPath.isEmpty()) {
         resourcePackFolder = new File(minecraftPath, "resourcepacks");
      }

      savedModules.clear();
      savedKeys.clear();

      for (Module m : MoluchClient.get().moduleManager().values()) {
         if (m == this) continue;
         savedKeys.put(m.getName(), m.getKey());
         if (m.isEnabled()) savedModules.add(m);
      }

      createBackup();

      for (Module m : MoluchClient.get().moduleManager().values()) {
         if (m == this) continue;
         if (m.isEnabled()) m.setEnabled(false, false);
         if (deepMode) m.setKey(-1);
      }

      if (deepMode && MoluchClient.get().configManager() != null) {
         MoluchClient.get().configManager().saveZeroConfig();
      }

      applyPrefix('!');
      clearChat();

      if (mc != null && mc.player != null) {
         mc.setScreen(new UnHookAlertScreen(code));
         shouldShowAlert = false;
      }
   }

   @Override
   public void onDisable() {
      super.onDisable();

      if (cancelling || !unhooked) return;

      unhooked = false;
      shouldShowAlert = false;
      restoringFromBackup = false;

      applyPrefix('.');

      ConfigManager cfg = MoluchClient.get() != null ? MoluchClient.get().configManager() : null;

      if (savedModules.isEmpty() && cfg != null) {
         cfg.load(ConfigManager.AUTO_CONFIG);
      }

      for (Map.Entry<String, Integer> entry : savedKeys.entrySet()) {
         Module m = MoluchClient.get().moduleManager().get(entry.getKey());
         if (m != null && !(m instanceof UnHookModule)) {
            m.setKey(entry.getValue());
         }
      }

      for (Module m : savedModules) {
         if (!m.isEnabled()) m.setEnabled(true, false);
      }

      savedModules.clear();
      savedKeys.clear();

      deleteBackup();

      code = "";
      deepMode = false;

      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc != null && mc.currentScreen instanceof UnHookAlertScreen) {
         mc.setScreen(null);
      }
   }

   private static String generateCode() {
      StringBuilder sb = new StringBuilder(5);
      for (int i = 0; i < 5; i++) {
         sb.append(RANDOM.nextInt(10));
      }
      return sb.toString();
   }

   private void applyPrefix(char prefix) {
      if (MoluchClient.get() != null && MoluchClient.get().commandManager() != null) {
         MoluchClient.get().commandManager().setPrefix(prefix);
      }
   }

   private void clearChat() {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc != null && mc.inGameHud != null && mc.inGameHud.getChatHud() != null) {
         mc.inGameHud.getChatHud().clear(false);
      }
   }

   public static void createBackup() {
      try {
         if (MoluchClient.get() == null || MoluchClient.get().configManager() == null) return;

         Path configDir = MoluchClient.get().configManager().getConfigDir();
         Files.createDirectories(configDir);
         Path backupFile = configDir.resolve("backup.json");

         JsonObject obj = new JsonObject();
         obj.addProperty("unhooked", true);
         obj.addProperty("deep", deepMode);
         obj.addProperty("code", code);
         obj.addProperty("timestamp", System.currentTimeMillis());

         JsonArray arr = new JsonArray();
         for (Module m : savedModules) {
            arr.add(m.getName());
         }
         obj.add("savedModules", arr);

         JsonObject keys = new JsonObject();
         for (Map.Entry<String, Integer> entry : savedKeys.entrySet()) {
            keys.addProperty(entry.getKey(), entry.getValue());
         }
         obj.add("keys", keys);

         try (Writer writer = new OutputStreamWriter(new FileOutputStream(backupFile.toFile()), StandardCharsets.UTF_8)) {
            new GsonBuilder().setPrettyPrinting().create().toJson(obj, writer);
         }
      } catch (Exception ignored) {
      }
   }

   public static void deleteBackup() {
      try {
         if (MoluchClient.get() == null || MoluchClient.get().configManager() == null) return;
         Path backupFile = MoluchClient.get().configManager().getConfigDir().resolve("backup.json");
         Files.deleteIfExists(backupFile);
      } catch (Exception ignored) {
      }
   }
}