package ru.white.command.impl;

import ru.white.command.AbstractCommand;
import ru.white.module.impl.utils.IrcChatModule;
import ru.white.utils.ChatMessageUtils;

import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class IrcCommand extends AbstractCommand {
   private static final List<String> SUBCOMMANDS = List.of("nickname");

   public IrcCommand() {
      super("irc", ".irc <сообщение> | .irc nickname <ник>", "Чат для общения между пользователями клиента");
   }

   @Override
   public void execute(String[] var1) {
      IrcChatModule var2 = IrcChatModule.getInstance();
      if (!var2.isEnabled()) {
         ChatMessageUtils.addChatMessage("§cМодуль IRC выключен. Включи его в разделе §fMisc§c.");
      } else if (var1.length == 0) {
         String var5 = var2.isConnected() ? "§a● Подключено" : "§e● Подключение...";
         String var4 = var2.hasCustomNick() ? " §8(свой)§7" : " §8(из Minecraft)§7";
         ChatMessageUtils.addChatMessage("§8╔══════ §fIRC §8═══════");
         ChatMessageUtils.addChatMessage("§8║ §7Статус: " + var5);
         ChatMessageUtils.addChatMessage("§8║ §7Ник:§f" + var2.getNickname() + var4);
         ChatMessageUtils.addChatMessage("§8║ §7Канал: §f" + var2.getChannelName());
         ChatMessageUtils.addChatMessage("§8║ §7Отправка: §f.irc <сообщение>");
         ChatMessageUtils.addChatMessage("§8║ §7Свой ник: §f.irc nickname <ник> §8| §7сброс: §f.irc nickname reset");
         ChatMessageUtils.addChatMessage("§8╚══════════════");
      } else if (var1[0].equalsIgnoreCase("nickname")) {
         this.handleNickname(var2, var1);
      } else {
         String var3 = String.join(" ", var1).trim();
         if (var3.isEmpty()) {
            ChatMessageUtils.addChatMessage("§cПустое сообщение.");
         } else {
            var2.sendMessage(var3);
         }
      }
   }

   private void handleNickname(IrcChatModule var1, String[] var2) {
      if (var2.length >= 2 && !var2[1].equalsIgnoreCase("reset")) {
         String var3 = String.join("", var2).substring("nickname".length()).trim();
         if (var3.isEmpty()) {
            ChatMessageUtils.addChatMessage("§7Использование: §f.irc nickname <ник> §7или §f.irc nickname reset");
         } else if (!var3.matches("[A-Za-z0-9_\\-\\[\\]{}^`|\\\\]+")) {
            ChatMessageUtils.addChatMessage("§cНик содержит недопустимые символы. Разрешены: буквы, цифры, _ - [ ] { } ^ ` | \\");
         } else if (var3.length() > 30) {
            ChatMessageUtils.addChatMessage("§cНик слишком длинный (максимум 30 символов).");
         } else {
            var1.setCustomNick(var3);
            ChatMessageUtils.addChatMessage("§7Твой ник в IRC: §f" + var1.getNickname());
         }
      } else {
         var1.resetNick();
         ChatMessageUtils.addChatMessage("§7Ник сброшен, используется ник из Minecraft: §f" + var1.getNickname());
      }
   }

   @Override
   public List<String> getSuggestions(String var1) {
      String[] var2 = var1.split(" ", -1);
      if (var2.length <= 1) {
         String var3 = var2[0].toLowerCase();
         return SUBCOMMANDS.stream().filter(var1x -> var1x.startsWith(var3)).toList();
      } else {
         return List.of();
      }
   }
}
