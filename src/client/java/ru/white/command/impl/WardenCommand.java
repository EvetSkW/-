package ru.white.command.impl;

import ru.white.command.AbstractCommand;
import ru.white.module.api.ModuleRegistry;
import ru.white.module.impl.utils.AutoWarden;
import ru.white.utils.ChatMessageUtils;

import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class WardenCommand extends AbstractCommand {
   public WardenCommand() {
      super("warden", ".warden <add|remove|list|clear> [анархия]", "Список анархий для Auto Warden");
   }

   @Override
   public void execute(String[] var1) {
      List var2 = ModuleRegistry.get(AutoWarden.class).getAnarchyList();
      if (var1.length == 0) {
         this.showUsage();
      } else {
         String var3 = var1[0].toLowerCase();
         switch (var3) {
            case "add":
               if (var1.length < 2) {
                  ChatMessageUtils.addChatMessage("Использование: .warden add <анархия>");
                  return;
               }

               Integer var6 = this.parseAnarchy(var1[1]);
               if (var6 == null || var6 < 1 || var6 > 999) {
                  ChatMessageUtils.addChatMessage("§cАнархия должна быть числом от 1 до 999");
                  return;
               }

               if (var2.contains(var6)) {
                  ChatMessageUtils.addChatMessage("§cАнархия §f" + var6 + "§c уже в списке");
                  return;
               }

               if (var2.size() >= 10) {
                  ChatMessageUtils.addChatMessage("§cМаксимум 10 анархий в списке");
                  return;
               }

               var2.add(var6);
               ChatMessageUtils.addChatMessage("§aАнархия §f" + var6 + "§a добавлена");
               break;
            case "remove":
               if (var1.length < 2) {
                  ChatMessageUtils.addChatMessage("Использование: .warden remove <анархия>");
                  return;
               }

               Integer var5 = this.parseAnarchy(var1[1]);
               if (var5 == null) {
                  ChatMessageUtils.addChatMessage("§cНеверный номер анархии: §f" + var1[1]);
                  return;
               }

               if (!var2.remove(var5)) {
                  ChatMessageUtils.addChatMessage("§cАнархии §f" + var5 + "§c нет в списке");
                  return;
               }

               ChatMessageUtils.addChatMessage("§aАнархия §f" + var5 + "§a удалена из списка");
               break;
            case "list":
               if (var2.isEmpty()) {
                  ChatMessageUtils.addChatMessage("§7Список анархий пуст");
                  return;
               }

               ChatMessageUtils.addChatMessage("§fАнархии §8(§f" + var2.size() + "§8)§7: §a" + var2);
               break;
            case "clear":
               var2.clear();
               ChatMessageUtils.addChatMessage("§aСписок анархий очищен");
               break;
            default:
               this.showUsage();
         }
      }
   }

   private Integer parseAnarchy(String var1) {
      try {
         return Integer.parseInt(var1);
      } catch (NumberFormatException var3) {
         return null;
      }
   }

   private void showUsage() {
      ChatMessageUtils.addChatMessage("Использование: .warden <add|remove|list|clear>");
   }

   @Override
   public List<String> getSuggestions(String var1) {
      String[] var2 = var1.split(" ", -1);
      String var3 = var2[0].toLowerCase();
      if (var2.length <= 1) {
         return List.of("add", "remove", "list", "clear").stream().filter(var1x -> var1x.startsWith(var3)).toList();
      } else if (var3.equals("remove") && var2.length == 2) {
         String var4 = var2[1];
         return ModuleRegistry.get(AutoWarden.class)
            .getAnarchyList()
            .stream()
            .map(String::valueOf)
            .filter(var1x -> var1x.startsWith(var4))
            .map(var0 -> "remove " + var0)
            .toList();
      } else {
         return List.of();
      }
   }
}
