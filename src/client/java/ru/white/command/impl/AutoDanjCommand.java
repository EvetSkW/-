package ru.white.command.impl;

import ru.white.command.AbstractCommand;
import ru.white.module.api.ModuleRegistry;
import ru.white.module.impl.utils.AutoDanj;
import ru.white.utils.ChatMessageUtils;

import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class AutoDanjCommand extends AbstractCommand {
   public AutoDanjCommand() {
      super("danj", ".danj <home|danj|list|clear> [анархия]", "Анки для AutoDanj: 1 — анка дома, 2 — анка с данжем");
   }

   @Override
   public void execute(String[] var1) {
      List var2 = ModuleRegistry.get(AutoDanj.class).getAnarchyList();
      if (var1.length == 0) {
         this.showUsage();
      } else {
         String var3 = var1[0].toLowerCase();
         switch (var3) {
            case "home":
               this.setSlot(var2, var1, 0, "дома");
               break;
            case "danj":
            case "dungeon":
               this.setSlot(var2, var1, 1, "с данжем");
               break;
            case "list":
               String var5 = var2.isEmpty() ? "-" : String.valueOf(var2.getFirst());
               String var6 = var2.size() > 1 ? String.valueOf(var2.get(1)) : "-";
               ChatMessageUtils.addChatMessage("§fАнки §8[§bAutoDanj§8]§7: дом §a" + var5 + "§7, данж §a" + var6);
               break;
            case "clear":
               var2.clear();
               ChatMessageUtils.addChatMessage("§aанки очищены");
               break;
            default:
               this.showUsage();
         }
      }
   }

   private void setSlot(List<Integer> var1, String[] var2, int var3, String var4) {
      if (var2.length < 2) {
         ChatMessageUtils.addChatMessage("Использование: .danj " + (var3 == 0 ? "home" : "danj") + " <анархия>");
      } else {
         Integer var5 = this.parseAnarchy(var2[1]);
         if (var5 != null && var5 >= 1 && var5 <= 999) {
            while (var1.size() <= var3) {
               var1.add(-1);
            }

            int var6 = (Integer)var1.get(var3);
            Integer var7 = var5;

            for (int var8 = 0; var8 < var1.size(); var8++) {
               if (var8 != var3 && var7.equals(var1.get(var8))) {
                  var1.set(var8, -1);
               }
            }

            var1.set(var3, var5);
            ChatMessageUtils.addChatMessage("§aанка " + var4 + ": §f" + (var6 > 0 ? var6 + " §7→ §f" : "") + var5);
         } else {
            ChatMessageUtils.addChatMessage("§cАнархия должна быть числом от 1 до 999");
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
      ChatMessageUtils.addChatMessage("Использование: .danj <home|danj|list|clear> [анархия]");
      ChatMessageUtils.addChatMessage("§71 анка — анка дома §8(.danj home <анк>)§7, 2 анка — анка с данжем §8(.danj danj <анк>)");
   }

   @Override
   public List<String> getSuggestions(String var1) {
      String[] var2 = var1.split(" ", -1);
      String var3 = var2[0].toLowerCase();
      return var2.length <= 1 ? List.of("home", "danj", "list", "clear").stream().filter(var1x -> var1x.startsWith(var3)).toList() : List.of();
   }
}
