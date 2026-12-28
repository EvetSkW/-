package ru.white.config;

import ru.white.MoluchClient;
import ru.white.manager.event_impl.CooldownTickEvent;
import ru.white.manager.event_impl.EmptyBaseEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.settings.BlockIdSetting;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.ChoiceSetting;
import ru.white.module.api.settings.FloatSetting;
import ru.white.module.api.settings.GridSetting;
import ru.white.module.api.settings.HudElementSetting;
import ru.white.module.api.settings.KeybindSetting;
import ru.white.module.api.settings.MultiBoolSetting;
import ru.white.module.api.settings.Setting;
import ru.white.module.api.settings.impl.BooleanSetting;
import ru.white.module.api.settings.impl.ColorSetting;
import ru.white.module.api.settings.impl.ModeSetting;
import ru.white.module.api.settings.impl.StringSetting;
import ru.white.module.impl.render.ClickGuiModule;
import ru.white.module.impl.utils.UnHookModule;
import ru.white.screen.UnHookAlertScreen;
import ru.white.utils.ClientPaths;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.MinecraftClient;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class ConfigManager {
   public static final String AUTO_CONFIG = "auto";

   private static final Path CONFIG_DIR = ClientPaths.CONFIG_DIR;
   private static final Path BACKUP_FILE = CONFIG_DIR.resolve("backup.json");

   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final DateTimeFormatter CREATED_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yy HH:mm");

   private final Map<String, Long> createdCache = new HashMap<>();
   private int tickTimer = 0;
   private String currentName = "auto";

   public String getCurrentName() {
      return this.currentName;
   }

   public void setup() {
      ClientPaths.setup();
      MoluchClient.eventHandler().subscribe(this);
   }

   public void init() {
      if (this.tryRestoreUnHook()) {
         return;
      }

      this.load(AUTO_CONFIG);
   }

   // ===================== UnHook / backup =====================

   private boolean tryRestoreUnHook() {
      if (!this.hasBackup()) {
         return false;
      }

      boolean valid = false;

      try (InputStreamReader reader = new InputStreamReader(new FileInputStream(BACKUP_FILE.toFile()), StandardCharsets.UTF_8)) {
         JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();

         if (root.has("code")) {
            String backupCode = root.get("code").getAsString();
            if (backupCode != null && !backupCode.isBlank()) {
               UnHookModule.setCode(backupCode);
               valid = true;
            }
         }

         UnHookModule.deepMode = root.has("deep") && root.get("deep").getAsBoolean();

         UnHookModule.getSavedModules().clear();
         if (root.has("savedModules")) {
            JsonArray arr = root.getAsJsonArray("savedModules");
            for (JsonElement el : arr) {
               Module m = MoluchClient.get().moduleManager().get(el.getAsString());
               if (m != null && !(m instanceof UnHookModule)) {
                  UnHookModule.getSavedModules().add(m);
               }
            }
         }

         UnHookModule.getSavedKeys().clear();
         if (root.has("keys")) {
            JsonObject keys = root.getAsJsonObject("keys");
            for (String name : keys.keySet()) {
               try {
                  UnHookModule.getSavedKeys().put(name, keys.get(name).getAsInt());
               } catch (Exception ignored) {
               }
            }
         }
      } catch (Exception ignored) {
      }

      if (!valid) {
         this.deleteBackup();
         return false;
      }

      UnHookModule.restoringFromBackup = true;
      UnHookModule.shouldShowAlert = true;
      UnHookModule.unhooked = true;

      UnHookModule unhook = MoluchClient.get().moduleManager().get(UnHookModule.class);
      if (unhook != null) {
         unhook.setEnabled(true, false);
      }

      if (MoluchClient.get().commandManager() != null) {
         MoluchClient.get().commandManager().setPrefix('!');
      }

      return true;
   }

   public boolean hasBackup() {
      return Files.exists(BACKUP_FILE);
   }

   public void deleteBackup() {
      try {
         Files.deleteIfExists(BACKUP_FILE);
      } catch (Exception ignored) {
      }
   }

   /** Нулевой конфиг для глубокого режима: всё выключено, бинды очищены, настройки сохранены. */
   public void saveZeroConfig() {
      JsonObject root = new JsonObject();
      JsonObject modules = new JsonObject();

      for (Module module : MoluchClient.get().moduleManager().values()) {
         JsonObject obj = new JsonObject();
         obj.addProperty("enabled", false);
         obj.addProperty("key", -1);

         JsonObject settings = new JsonObject();
         for (Setting<?> setting : module.getSettings()) {
            this.serializeSetting(settings, setting);
         }

         obj.add("settings", settings);
         modules.add(module.getName(), obj);
      }

      root.add("modules", modules);
      root.addProperty("createdAt", System.currentTimeMillis());

      Path file = CONFIG_DIR.resolve(AUTO_CONFIG + ".json");
      try (OutputStreamWriter writer = new OutputStreamWriter(new FileOutputStream(file.toFile()), StandardCharsets.UTF_8)) {
         GSON.toJson(root, writer);
         this.createdCache.put(AUTO_CONFIG, System.currentTimeMillis());
      } catch (Exception ignored) {
      }
   }

   // ===================== events =====================

   @PriorityAnnotation
   public void onWorldLoad(EmptyBaseEvent var1) {
   }

   @PriorityAnnotation
   public void onTick(CooldownTickEvent var1) {
      // страховка: если база модуля не дала отменить включение из onEnable
      if (UnHookModule.pendingCancel) {
         UnHookModule.pendingCancel = false;
         UnHookModule unhook = MoluchClient.get().moduleManager().get(UnHookModule.class);
         if (unhook != null && unhook.isEnabled() && !UnHookModule.unhooked) {
            unhook.setEnabled(false, false);
         }
      }

      if (UnHookModule.unhooked) {
         if (!this.hasBackup()) {
            // backup.json удалили руками — возвращаем клиент
            UnHookModule unhook = MoluchClient.get().moduleManager().get(UnHookModule.class);
            if (unhook != null && unhook.isEnabled()) {
               unhook.setEnabled(false, false);
            } else {
               UnHookModule.unhooked = false;
               UnHookModule.shouldShowAlert = false;
               UnHookModule.setCode("");
               if (MoluchClient.get().commandManager() != null) {
                  MoluchClient.get().commandManager().setPrefix('.');
               }
               this.load(AUTO_CONFIG);
            }
         } else if (UnHookModule.shouldShowAlert) {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc != null && mc.player != null && mc.currentScreen == null) {
               UnHookModule.shouldShowAlert = false;
               mc.setScreen(new UnHookAlertScreen(UnHookModule.getCode()));
            }
         }
      }

      if (++this.tickTimer >= 1200) {
         this.tickTimer = 0;
         if (!UnHookModule.unhooked) {
            this.save(AUTO_CONFIG);
         }
      }
   }

   public void autoSave() {
      if (!UnHookModule.unhooked) {
         this.save(AUTO_CONFIG);
      }
   }

   // ===================== save / load =====================

   public void save(String var1) {
      if ("backup".equalsIgnoreCase(var1)) {
         return;
      }

      this.write(var1);
      this.currentName = var1;
   }

   public void saveWithoutSelect(String var1) {
      if ("backup".equalsIgnoreCase(var1)) {
         return;
      }

      this.write(var1);
   }

   private JsonObject buildConfigJson() {
      JsonObject var1 = new JsonObject();
      JsonObject var2 = new JsonObject();

      for (Module var4 : MoluchClient.get().moduleManager().values()) {
         JsonObject var5 = new JsonObject();
         var5.addProperty("enabled", !(var4 instanceof UnHookModule) && var4.isEnabled());
         var5.addProperty("key", var4.getKey());

         JsonObject var6 = new JsonObject();
         for (Setting var8 : var4.getSettings()) {
            this.serializeSetting(var6, var8);
         }

         var5.add("settings", var6);
         var2.add(var4.getName(), var5);
      }

      var1.add("modules", var2);
      return var1;
   }

   private void write(String var1) {
      JsonObject var2 = this.buildConfigJson();
      long var3 = this.resolveCreatedAt(var1);
      if (var3 > 0L) {
         var2.addProperty("createdAt", var3);
      }

      Path var5 = CONFIG_DIR.resolve(var1 + ".json");
      try (OutputStreamWriter var6 = new OutputStreamWriter(new FileOutputStream(var5.toFile()), StandardCharsets.UTF_8)) {
         GSON.toJson(var2, var6);
      } catch (Exception ignored) {
      }
   }

   public boolean load(String var1) {
      Path var2 = CONFIG_DIR.resolve(var1 + ".json");
      if (!Files.exists(var2)) {
         return false;
      }

      try (InputStreamReader var3 = new InputStreamReader(new FileInputStream(var2.toFile()), StandardCharsets.UTF_8)) {
         JsonObject var4 = JsonParser.parseReader(var3).getAsJsonObject();
         JsonObject var5 = var4.getAsJsonObject("modules");

         for (Module var7 : MoluchClient.get().moduleManager().values()) {
            if (var7 instanceof UnHookModule) {
               var7.setEnabled(false, false);
               continue;
            }

            if (var5.has(var7.getName())) {
               JsonObject var8 = var5.getAsJsonObject(var7.getName());

               if (var8.has("enabled")) {
                  var7.setEnabled(var8.get("enabled").getAsBoolean(), false);
               }

               if (var8.has("key")) {
                  var7.setKey(var8.get("key").getAsInt());
               }

               if (var8.has("settings")) {
                  JsonObject var9 = var8.getAsJsonObject("settings");
                  for (Setting var11 : var7.getSettings()) {
                     this.deserializeSetting(var9, var11);
                  }
               }
            }
         }

         this.currentName = var1;
         return true;
      } catch (Exception ignored) {
         return false;
      }
   }

   // ===================== createdAt =====================

   public long getCreatedAt(String var1) {
      if (var1 != null && !var1.isBlank()) {
         Long var2 = this.createdCache.get(var1);
         if (var2 != null) {
            return var2;
         }

         long var3 = this.readCreatedAt(var1);
         this.createdCache.put(var1, var3);
         return var3;
      }

      return -1L;
   }

   private long resolveCreatedAt(String var1) {
      long var2 = this.getCreatedAt(var1);
      return var2 > 0L ? Math.min(var2, System.currentTimeMillis()) : System.currentTimeMillis();
   }

   private long readCreatedAt(String var1) {
      Path var2 = CONFIG_DIR.resolve(var1 + ".json");
      if (!Files.exists(var2)) {
         return -1L;
      }

      try (InputStreamReader var3 = new InputStreamReader(new FileInputStream(var2.toFile()), StandardCharsets.UTF_8)) {
         JsonElement var4 = JsonParser.parseReader(var3).getAsJsonObject().get("createdAt");
         if (var4 != null && var4.isJsonPrimitive()) {
            return var4.getAsLong();
         }
      } catch (Exception ignored) {
      }

      try {
         return Files.getLastModifiedTime(var2).toMillis();
      } catch (Exception var7) {
         return -1L;
      }
   }

   public static String formatCreatedAt(long var0) {
      return var0 <= 0L ? "" : LocalDateTime.ofInstant(Instant.ofEpochMilli(var0), ZoneId.systemDefault()).format(CREATED_FORMAT);
   }

   // ===================== manage =====================

   public void reset() {
      if (UnHookModule.unhooked) {
         return;
      }

      ClickGuiModule var1 = MoluchClient.get().moduleManager().get(ClickGuiModule.class);
      int var2 = var1 != null ? var1.getKey() : -1;

      for (Module var4 : MoluchClient.get().moduleManager().values()) {
         var4.setEnabled(false, false);
         var4.setKey(-1);

         for (Setting var6 : var4.getSettings()) {
            var6.reset();
            if (var6 instanceof KeybindSetting var7) {
               var7.set(-1);
            }
         }
      }

      if (var1 != null) {
         var1.setKey(var2);
      }

      this.save(AUTO_CONFIG);
   }

   public Path getConfigDir() {
      return CONFIG_DIR;
   }

   public boolean delete(String var1) {
      if (var1 == null || var1.isBlank() || var1.equalsIgnoreCase("backup")) {
         return false;
      }

      try {
         boolean var2 = Files.deleteIfExists(CONFIG_DIR.resolve(var1 + ".json"));
         if (var2) {
            this.createdCache.remove(var1);
            if (var1.equals(this.currentName)) {
               this.currentName = null;
            }
         }

         return var2;
      } catch (Exception var3) {
         return false;
      }
   }

   public List<String> listConfigs() {
      ArrayList<String> var1 = new ArrayList<>();

      try (DirectoryStream<Path> var2 = Files.newDirectoryStream(CONFIG_DIR, "*.json")) {
         for (Path var4 : var2) {
            String var5 = var4.getFileName().toString();
            String name = var5.substring(0, var5.length() - 5);

            if (name.equalsIgnoreCase("backup")) {
               continue;
            }

            var1.add(name);
         }
      } catch (Exception ignored) {
      }

      return var1;
   }

   public boolean rename(String var1, String var2) {
      if (var1 == null || var1.isBlank() || var2 == null || var1.equalsIgnoreCase("backup")) {
         return false;
      }

      String var3 = var2.replaceAll("[\\/:*?\"<>|]", "").trim();
      if (var3.isEmpty() || var3.equalsIgnoreCase("backup")) {
         return false;
      }

      Path var4 = CONFIG_DIR.resolve(var1 + ".json");
      Path var5 = CONFIG_DIR.resolve(var3 + ".json");

      if (Files.exists(var4) && !Files.exists(var5)) {
         try {
            Files.move(var4, var5);

            if (this.createdCache.containsKey(var1)) {
               this.createdCache.put(var3, this.createdCache.remove(var1));
            }

            if (var1.equals(this.currentName)) {
               this.currentName = var3;
            }

            return true;
         } catch (Exception var7) {
            return false;
         }
      }

      return false;
   }

   // ===================== settings =====================

   private void serializeSetting(JsonObject var1, Setting<?> var2) {
      if (var2 instanceof HudElementSetting var11) {
         JsonObject var15 = new JsonObject();
         var15.addProperty("x", var11.position.x);
         var15.addProperty("y", var11.position.y);
         var15.addProperty("width", var11.customSize.x);
         var15.addProperty("height", var11.customSize.y);
         var15.addProperty("scale", var11.elementScale);
         var15.addProperty("hideEmpty", var11.hideWhenEmpty);
         var15.addProperty("locked", var11.locked);
         var1.add(var2.getName(), var15);
      } else if (var2 instanceof MultiBoolSetting var10) {
         JsonObject var14 = new JsonObject();
         for (BoolSetting var21 : var10.getValues()) {
            var14.addProperty(var21.getName().toLowerCase(), var21.getValue());
         }
         var1.add(var2.getName(), var14);
      } else if (var2 instanceof BlockIdSetting var9) {
         JsonArray var13 = new JsonArray();
         for (String var20 : var9.getIds()) {
            var13.add(var20);
         }
         var1.add(var2.getName(), var13);
      } else if (!(var2 instanceof GridSetting var3)) {
         Object var8 = var2.getValue();
         if (var8 instanceof Boolean var12) {
            var1.addProperty(var2.getName(), var12);
         } else if (var8 instanceof Float var16) {
            var1.addProperty(var2.getName(), var16);
         } else if (var8 instanceof String var19) {
            var1.addProperty(var2.getName(), var19);
         } else if (var8 instanceof Integer var7) {
            var1.addProperty(var2.getName(), var7);
         }
      } else {
         JsonArray var4 = new JsonArray();
         for (String var6 : var3.toRows()) {
            var4.add(var6);
         }
         var1.add(var2.getName(), var4);
      }
   }

   private void deserializeSetting(JsonObject var1, Setting<?> var2) {
      if (!var1.has(var2.getName())) {
         return;
      }

      JsonElement var3 = var1.get(var2.getName());

      if (var2 instanceof HudElementSetting var4 && var3.isJsonObject()) {
         JsonObject var23 = var3.getAsJsonObject();
         var4.position.set(var23.get("x").getAsFloat(), var23.get("y").getAsFloat());
         var4.targetPosition.set(var4.position);
         if (var23.has("width")) var4.customSize.x = var23.get("width").getAsFloat();
         if (var23.has("height")) var4.customSize.y = var23.get("height").getAsFloat();
         if (var23.has("scale")) var4.elementScale = var23.get("scale").getAsFloat();
         if (var23.has("hideEmpty")) var4.hideWhenEmpty = var23.get("hideEmpty").getAsBoolean();
         if (var23.has("locked")) var4.locked = var23.get("locked").getAsBoolean();
         return;
      }

      if (var2 instanceof MultiBoolSetting var5 && var3.isJsonObject()) {
         JsonObject var22 = var3.getAsJsonObject();
         for (BoolSetting var27 : var5.getValues()) {
            String var19 = var27.getName().toLowerCase();
            if (var22.has(var19)) {
               var27.set(var22.get(var19).getAsBoolean());
            }
         }
         return;
      }

      if (var2 instanceof BlockIdSetting var6 && var3.isJsonArray()) {
         var6.getIds().clear();
         for (JsonElement var24 : var3.getAsJsonArray()) {
            String var26 = var24.getAsString();
            if (!var6.getIds().contains(var26)) {
               var6.getIds().add(var26);
            }
         }
         return;
      }

      if (var2 instanceof GridSetting var7 && var3.isJsonArray()) {
         ArrayList<String> var20 = new ArrayList<>();
         for (JsonElement var18 : var3.getAsJsonArray()) {
            var20.add(var18.getAsString());
         }
         var7.fromRows(var20);
         return;
      }

      if (var2 instanceof BoolSetting var8) {
         var8.set(var3.getAsBoolean());
      } else if (var2 instanceof BooleanSetting var9) {
         var9.set(var3.getAsBoolean());
      } else if (var2 instanceof FloatSetting var10) {
         var10.set(var3.getAsFloat());
      } else if (var2 instanceof ModeSetting var11) {
         String var16 = var3.getAsString();
         var11.set(var11.values.contains(var16) ? var16 : var11.values.get(0));
      } else if (var2 instanceof ChoiceSetting var12) {
         var12.set(var3.getAsString());
      } else if (var2 instanceof KeybindSetting var13) {
         var13.set(var3.getAsInt());
      } else if (var2 instanceof ColorSetting var14) {
         var14.set(var3.getAsInt());
      } else if (var2 instanceof StringSetting var15) {
         var15.set(var3.getAsString());
      }
   }
}