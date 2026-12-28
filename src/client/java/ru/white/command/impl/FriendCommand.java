package ru.white.command.impl;

import ru.white.MoluchClient;
import ru.white.command.AbstractCommand;
import ru.white.utils.ChatMessageUtils;
import ru.white.utils.MinecraftAccessor;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class FriendCommand extends AbstractCommand {
   private static final List<String> SUBCOMMANDS = List.of("add", "remove", "list");

   public FriendCommand() {
      super("friend", ".friend <add|remove|list> [name]", "Список друзей");
   }

   @Override
   public void execute(String[] var1) {
      if (var1.length == 0) {
         this.showHelp();
      } else {
         String var2 = var1[0].toLowerCase();
         switch (var2) {
            case "add":
               if (var1.length < 2) {
                  ChatMessageUtils.addChatMessage("Использование: .friend add <ник>");
                  return;
               }

               String var7 = var1[1];
               boolean var9 = MoluchClient.get().friendManager().add(var7);
               if (var9) {
                  ChatMessageUtils.addChatMessage("§a" + var7 + "§r добавлен в друзья");
               } else {
                  ChatMessageUtils.addChatMessage("§7" + var7 + " уже в друзьях");
               }
               break;
            case "remove":
               if (var1.length < 2) {
                  ChatMessageUtils.addChatMessage("Использование: .friend remove <ник>");
                  return;
               }

               String var6 = var1[1];
               boolean var8 = MoluchClient.get().friendManager().remove(var6);
               if (var8) {
                  ChatMessageUtils.addChatMessage("§c" + var6 + "§r удалён из друзей");
               } else {
                  ChatMessageUtils.addChatMessage("§7" + var6 + " не в друзьях");
               }
               break;
            case "list":
               Set<String> var4 = MoluchClient.get().friendManager().getFriends();
               if (var4.isEmpty()) {
                  ChatMessageUtils.addChatMessage("§7Список друзей пуст");
               } else {
                  String var5 = var4.stream().collect(Collectors.joining("§7, §a"));
                  ChatMessageUtils.addChatMessage("§7Друзья §8[" + var4.size() + "§8]§r: §a" + var5);
               }
               break;
            default:
               this.showHelp();
         }
      }
   }

   @Override
   public List<String> getSuggestions(String var1) {
      String[] var2 = var1.split(" ", -1);
      String var3 = var2[0].toLowerCase();
      if (var2.length == 1) {
         return SUBCOMMANDS.stream().filter(var1x -> var1x.startsWith(var3)).toList();
      } else if (var3.equals("remove")) {
         String var5 = var2[1].toLowerCase();
         return MoluchClient.get()
            .friendManager()
            .getFriends()
            .stream()
            .filter(var1x -> var1x.startsWith(var5))
            .map(var0 -> "remove " + var0)
            .toList();
      } else if (var3.equals("add") && MinecraftAccessor.mc.world != null) {
         String var4 = var2[1].toLowerCase();
         return MinecraftAccessor.mc
            .world
            .getPlayers()
            .stream()
            .filter(var0 -> var0 != MinecraftAccessor.mc.player)
            .map(var0 -> var0.getName().getString())
            .filter(var1x -> var1x.toLowerCase().startsWith(var4))
            .map(var0 -> "add " + var0)
            .distinct()
            .toList();
      } else {
         return List.of();
      }
   }

   private void showHelp() {
      ChatMessageUtils.addChatMessage("§7.friend add/remove §f<ник> §8| §7.friend list");
   }
}

