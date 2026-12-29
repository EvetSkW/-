package ru.white.command.impl;

import ru.white.MoluchClient;
import ru.white.command.AbstractCommand;
import ru.white.module.api.Module;
import ru.white.utils.ChatMessageUtils;
import ru.white.utils.KeyCodeConverter;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class BindCommand extends AbstractCommand {
   private static final List<String> KEY_SUGGESTIONS = new ArrayList<>();

   public BindCommand() {
      super("bind", ".bind add <модуль> <клавиша|none>", "Управление биндами модулей");
   }

   @Override
   public void execute(String[] var1) {
      if (var1.length == 0) {
         this.showHelp();
      } else if (var1[0].equalsIgnoreCase("help")) {
         this.showHelp();
      } else if (var1[0].equalsIgnoreCase("clear")) {
         MoluchClient.get()
            .moduleManager()
            .values()
            .stream()
            .filter(var0 -> !var0.getName().equalsIgnoreCase("clickgui"))
            .forEach(var0 -> var0.setKey(-1));
         ChatMessageUtils.addChatMessage("§aВсе бинды модулей очищены");
      } else if (var1[0].equalsIgnoreCase("list")) {
         List<?> var6 = MoluchClient.get().moduleManager().values().stream().filter(var0 -> var0.getKey() > 0).collect(Collectors.toList());
         if (var6.isEmpty()) {
            ChatMessageUtils.addChatMessage("§7Ни один модуль не забинжен");
         } else {
            String var7 = var6.stream().map(var0 -> "§a" + ((Module)var0).getName() + "§7[" + keyName(((Module)var0).getKey()) + "§7]").collect(Collectors.joining("§7, "));
            ChatMessageUtils.addChatMessage("§7Бинды §8[" + var6.size() + "§8]§r: " + var7);
         }
      } else if (!var1[0].equalsIgnoreCase("add")) {
         ChatMessageUtils.addChatMessage("§cНеизвестный формат. Используй: §f.bind add <модуль> <клавиша>");
      } else {
         byte var2 = 1;
         if (var1.length < 3) {
            ChatMessageUtils.addChatMessage("Использование: .bind add <модуль> <клавиша>");
         } else {
            Module var3 = MoluchClient.get().moduleManager().getModule(var1[var2]);
            if (var3 == null) {
               ChatMessageUtils.addChatMessage("§cМодуль §f" + var1[var2] + "§c не найден");
            } else {
               String var4 = var1[var2 + 1].toLowerCase();
               if (!var4.equals("none") && !var4.equals("reset") && !var4.equals("-")) {
                  int var5 = parseKey(var4);
                  if (var5 <= 0) {
                     ChatMessageUtils.addChatMessage("§cНеизвестная клавиша: §f" + var1[var2 + 1]);
                  } else {
                     var3.setKey(var5);
                     ChatMessageUtils.addChatMessage("§a" + var3.getName() + "§r забинжен на §a" + keyName(var5));
                  }
               } else {
                  var3.setKey(-1);
                  ChatMessageUtils.addChatMessage("§7Бинд §f" + var3.getName() + "§7 сброшен");
               }
            }
         }
      }
   }

   private static int parseKey(String var0) {
      try {
         Key var1 = InputConstants.getKey("key.keyboard." + var0);
         return KeyCodeConverter.fromSdl(var1.getValue());
      } catch (Exception var2) {
         return -1;
      }
   }

   private static String keyName(int var0) {
      try {
         return Type.KEYBOARD.getOrCreate(KeyCodeConverter.toSdl(var0)).getDisplayName().getString();
      } catch (Exception var2) {
         return "?";
      }
   }

   @Override
   public List<String> getSuggestions(String var1) {
      String[] var2 = var1.split(" ", -1);
      if (var2.length <= 1) {
         String var7 = var2[0].toLowerCase();
         ArrayList var9 = new ArrayList();
         if ("list".startsWith(var7)) {
            var9.add("list");
         }

         if ("clear".startsWith(var7)) {
            var9.add("clear");
         }

         if ("add".startsWith(var7)) {
            var9.add("add");
         }

         if ("help".startsWith(var7)) {
            var9.add("help");
         }

         return var9;
      } else if (var2[0].equalsIgnoreCase("add")) {
         if (var2.length <= 2) {
            String var6 = var2.length == 2 ? var2[1].toLowerCase() : "";
            return MoluchClient.get()
               .moduleManager()
               .values()
               .stream()
               .map(Module::getName)
               .filter(var1x -> var1x.toLowerCase().startsWith(var6))
               .map(var0 -> "add " + var0)
               .collect(Collectors.toList());
         } else {
            String var5 = var2[1];
            String var8 = var2[2].toLowerCase();
            return KEY_SUGGESTIONS.stream().filter(var1x -> var1x.startsWith(var8)).map(var1x -> "add " + var5 + " " + var1x).collect(Collectors.toList());
         }
      } else {
         String var3 = var2[0];
         String var4 = var2[1].toLowerCase();
         return KEY_SUGGESTIONS.stream().filter(var1x -> var1x.startsWith(var4)).map(var1x -> var3 + " " + var1x).collect(Collectors.toList());
      }
   }

   private void showHelp() {
      ChatMessageUtils.addChatMessage("§7.bind add §f<модуль> <клавиша|none> §8| §7.bind list §8| §7.bind clear");
      ChatMessageUtils.addChatMessage("§7Пример: §f.bind add ShaderEsp r §8или §f.bind add ShaderEsp none");
   }

   static {
      KEY_SUGGESTIONS.add("none");

      for (char var0 = 'a'; var0 <= 'z'; var0++) {
         KEY_SUGGESTIONS.add(String.valueOf(var0));
      }

      for (char var1 = '0'; var1 <= '9'; var1++) {
         KEY_SUGGESTIONS.add(String.valueOf(var1));
      }

      KEY_SUGGESTIONS.add("space");
      KEY_SUGGESTIONS.add("left.shift");
      KEY_SUGGESTIONS.add("right.shift");
      KEY_SUGGESTIONS.add("left.control");
      KEY_SUGGESTIONS.add("left.alt");

      for (int var2 = 1; var2 <= 12; var2++) {
         KEY_SUGGESTIONS.add("f" + var2);
      }
   }
}

