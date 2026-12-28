package ru.white.command.impl;

import ru.white.command.AbstractCommand;
import ru.white.module.api.ModuleRegistry;
import ru.white.module.impl.utils.PartyManager;
import ru.white.utils.ChatMessageUtils;

import java.util.Arrays;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class PartyCommand extends AbstractCommand {
   private static final List<String> SUBCOMMANDS = List.of("create", "join", "leave", "chat", "disband", "info", "list");

   public PartyCommand() {
      super("party", ".party <create|join|leave|chat|disband|info|list>", "Команда — группа друзей с чатом и метками");
   }

   @Override
   public void execute(String[] var1) {
      PartyManager var2 = ModuleRegistry.get(PartyManager.class);
      if (var1.length == 0) {
         this.showHelp();
      } else {
         String var3 = var1[0].toLowerCase();
         switch (var3) {
            case "create":
               var2.createParty();
               break;
            case "join":
               if (var1.length < 2) {
                  ChatMessageUtils.addChatMessage("§7Использование: §f.party join <код>");
                  return;
               }

               var2.joinParty(var1[1]);
               break;
            case "leave":
               var2.leaveParty();
               break;
            case "disband":
               var2.disbandParty();
               break;
            case "chat":
               if (var1.length < 2) {
                  ChatMessageUtils.addChatMessage("§7Использование: §f.party chat <сообщение>");
                  return;
               }

               var2.sendChat(String.join(" ", Arrays.copyOfRange(var1, 1, var1.length)));
               break;
            case "list":
               var2.listMembers();
               break;
            case "info":
               var2.showInfo();
               break;
            default:
               this.showHelp();
         }
      }
   }

   @Override
   public List<String> getSuggestions(String var1) {
      String var2 = var1.toLowerCase();
      return SUBCOMMANDS.stream().filter(var1x -> var1x.startsWith(var2)).toList();
   }

   private void showHelp() {
      ChatMessageUtils.addChatMessage("§7.party create §8— §7создать команду (даст 6-значный код)");
      ChatMessageUtils.addChatMessage("§7.party join §f<код> §8— §7войти в команду по коду");
      ChatMessageUtils.addChatMessage("§7.party chat §f<сообщение> §8— §7написать в чат команды");
      ChatMessageUtils.addChatMessage("§7.party leave §8— §7выйти из команды");
      ChatMessageUtils.addChatMessage("§7.party disband §8— §7распустить команду (только владелец)");
      ChatMessageUtils.addChatMessage("§7.party info §8— §7кто где: сервер и координаты участников");
      ChatMessageUtils.addChatMessage("§7.party list §8— §7участники команды §8(максимум 10)");
   }
}
