package ru.white.command.impl;

import ru.white.MoluchClient;
import ru.white.command.AbstractCommand;
import ru.white.manager.event_impl.KeyPressEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.utils.ChatMessageUtils;
import ru.white.utils.KeyCodeConverter;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Type;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.stream.Collectors;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;

@Environment(EnvType.CLIENT)
public final class MacroCommand extends AbstractCommand {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private final Map<Integer, String> macros = new LinkedHashMap<>();
   private final Path file = MoluchClient.get().configManager().getConfigDir().resolve("macros.json");

   public MacroCommand() {
      super("macros", ".macros add <клавиша> <текст>", "Макросы на клавиши");
      this.load();
      MoluchClient.eventHandler().subscribe(this);
   }

   @Override
   public void execute(String[] var1) {
      if (var1.length != 0 && !var1[0].equalsIgnoreCase("help")) {
         String var2 = var1[0].toLowerCase(Locale.ROOT);
         switch (var2) {
            case "list":
               this.list();
               break;
            case "clear":
               this.macros.clear();
               this.save();
               ChatMessageUtils.addChatMessage("§7Все макросы удалены");
               break;
            case "remove":
            case "delete":
            case "del":
               this.remove(var1);
               break;
            case "add":
            case "set":
               this.add(var1);
               break;
            default:
               ChatMessageUtils.addChatMessage("§cНеизвестное действие. Используй: §f.macros help");
         }
      } else {
         this.showHelp();
      }
   }

   @PriorityAnnotation
   public void onKey(KeyPressEvent var1) {
      String var2 = this.macros.get(var1.getKey());
      if (var2 != null && !var2.isBlank()) {
         if (var2.charAt(0) == '.') {
            MoluchClient.get().commandManager().handleMessage(var2);
         } else {
            Minecraft var3 = Minecraft.getInstance();
            if (var3.player == null) {
               return;
            }

            var3.player.connection.sendChat(var2);
         }
      }
   }

   @Override
   public List<String> getSuggestions(String var1) {
      String[] var2 = var1.split(" ", -1);
      if (var2.length <= 1) {
         String var3 = var2[0].toLowerCase(Locale.ROOT);
         return List.of("add", "remove", "list", "clear", "help").stream().filter(var1x -> ((String)var1x).startsWith(var3)).toList();
      } else if ((var2[0].equalsIgnoreCase("add") || var2[0].equalsIgnoreCase("set")) && var2.length == 2) {
         return keySuggestions(var2[1]);
      } else {
         return (var2[0].equalsIgnoreCase("remove") || var2[0].equalsIgnoreCase("delete") || var2[0].equalsIgnoreCase("del")) && var2.length == 2
            ? this.macros.keySet().stream().map(MacroCommand::keyName).filter(var1x -> ((String)var1x).startsWith(var2[1].toLowerCase(Locale.ROOT))).toList()
            : List.of();
      }
   }

   private void add(String[] var1) {
      if (var1.length < 3) {
         ChatMessageUtils.addChatMessage("§7Использование: §f.macros add <клавиша> <текст>");
      } else {
         int var2 = parseKey(var1[1]);
         if (var2 <= 0) {
            ChatMessageUtils.addChatMessage("§cНеизвестная клавиша: §f" + var1[1]);
         } else {
            String var3 = join(var1, 2).trim();
            if (var3.isEmpty()) {
               ChatMessageUtils.addChatMessage("§cТекст макроса не может быть пустым");
            } else {
               this.macros.put(var2, var3);
               this.save();
               ChatMessageUtils.addChatMessage("§aМакрос сохранён: §f" + keyName(var2) + " §7-> §f" + var3);
            }
         }
      }
   }

   private void remove(String[] var1) {
      if (var1.length < 2) {
         ChatMessageUtils.addChatMessage("§7Использование: §f.macros remove <клавиша>");
      } else {
         int var2 = parseKey(var1[1]);
         if (this.macros.remove(var2) == null) {
            ChatMessageUtils.addChatMessage("§7Макрос на клавишу §f" + var1[1] + "§7 не найден");
         } else {
            this.save();
            ChatMessageUtils.addChatMessage("§7Макрос удалён с клавиши §f" + keyName(var2));
         }
      }
   }

   private void list() {
      if (this.macros.isEmpty()) {
         ChatMessageUtils.addChatMessage("§7Макросов нет");
      } else {
         String var1 = this.macros
            .entrySet()
            .stream()
            .map(var0 -> "§a" + keyName(var0.getKey()) + "§7 -> §f" + var0.getValue())
            .collect(Collectors.joining("§7, "));
         ChatMessageUtils.addChatMessage("§7Макросы §8[" + this.macros.size() + "§8]§r: " + var1);
      }
   }

   private void showHelp() {
      ChatMessageUtils.addChatMessage("§7.macros add §f<клавиша> <текст> §8| §7.macros remove §f<клавиша>");
      ChatMessageUtils.addChatMessage("§7.macros list §8| §7.macros clear");
      ChatMessageUtils.addChatMessage("§7Для клиентской команды начинай текст с §f.§7, например: §f.macros add f .bind list");
   }

   private void load() {
      if (Files.exists(this.file)) {
         try (BufferedReader var1 = Files.newBufferedReader(this.file, StandardCharsets.UTF_8)) {
            JsonObject var2 = JsonParser.parseReader(var1).getAsJsonObject();

            for (Entry var4 : var2.entrySet()) {
               try {
                  this.macros.put(Integer.parseInt((String)var4.getKey()), ((JsonElement)var4.getValue()).getAsString());
               } catch (RuntimeException var7) {
               }
            }
         } catch (Exception var9) {
         }
      }
   }

   private void save() {
      try {
         Files.createDirectories(this.file.getParent());
         JsonObject var1 = new JsonObject();
         this.macros.forEach((var1x, var2x) -> var1.addProperty(String.valueOf(var1x), var2x));

         try (BufferedWriter var2 = Files.newBufferedWriter(this.file, StandardCharsets.UTF_8)) {
            GSON.toJson(var1, var2);
         }
      } catch (IOException var7) {
      }
   }

   private static String join(String[] var0, int var1) {
      StringBuilder var2 = new StringBuilder();

      for (int var3 = var1; var3 < var0.length; var3++) {
         if (var2.length() > 0) {
            var2.append(' ');
         }

         var2.append(var0[var3]);
      }

      return var2.toString();
   }

   private static int parseKey(String var0) {
      try {
         return KeyCodeConverter.fromSdl(InputConstants.getKey("key.keyboard." + var0.toLowerCase(Locale.ROOT)).getValue());
      } catch (Exception var2) {
         return -1;
      }
   }

   private static String keyName(int var0) {
      try {
         return Type.KEYBOARD.getOrCreate(KeyCodeConverter.toSdl(var0)).getName().replace("key.keyboard.", "");
      } catch (Exception var2) {
         return "?";
      }
   }

   private static List<String> keySuggestions(String var0) {
      ArrayList var1 = new ArrayList();

      for (char var2 = 'a'; var2 <= 'z'; var2++) {
         var1.add(String.valueOf(var2));
      }

      for (char var3 = '0'; var3 <= '9'; var3++) {
         var1.add(String.valueOf(var3));
      }

      var1.add("space");

      for (int var4 = 1; var4 <= 12; var4++) {
         var1.add("f" + var4);
      }

      return var1.stream().filter(var1x -> ((String)var1x).startsWith(var0.toLowerCase(Locale.ROOT))).toList();
   }
}

