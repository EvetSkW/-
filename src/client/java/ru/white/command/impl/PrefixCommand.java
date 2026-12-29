package ru.white.command.impl;

import ru.white.MoluchClient;
import ru.white.command.AbstractCommand;
import ru.white.utils.ChatMessageUtils;

import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class PrefixCommand extends AbstractCommand {
   public PrefixCommand() {
      super("prefix", ".prefix <символ>", "Изменить префикс команд");
   }

   @Override
   public void execute(String[] var1) {
      if (var1.length != 0 && !var1[0].isEmpty()) {
         char var3 = var1[0].charAt(0);
         MoluchClient.get().commandManager().setPrefix(var3);
         ChatMessageUtils.addChatMessage("§7Префикс изменён на: §a" + var3);
      } else {
         char var2 = MoluchClient.get().commandManager().getPrefix();
         ChatMessageUtils.addChatMessage("§7Текущий префикс: §a" + var2);
         ChatMessageUtils.addChatMessage("§7Использование: " + var2 + "prefix <символ>");
      }
   }

   @Override
   public List<String> getSuggestions(String var1) {
      return List.of();
   }
}

