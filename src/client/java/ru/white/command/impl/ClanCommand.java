package ru.white.command.impl;

import ru.white.MoluchClient;
import ru.white.command.AbstractCommand;
import ru.white.utils.ChatMessageUtils;
import ru.white.utils.player.ServerInfoTracker;

import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;

@Environment(EnvType.CLIENT)
public class ClanCommand extends AbstractCommand {
   private static final String NAME_CHARS = "абвгдежзийклмнопрстуфхцчшщъыьэюяАБВГДЕЖЗИЙКЛМНОПРСТУФХЦЧШЩЪЫЬЭЮЯabcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";

   public ClanCommand() {
      super("ccc", ".ccc", "Создать клан и пригласить друзей онлайн");
   }

   @Override
   public void execute(String[] var1) {
      Minecraft var2 = Minecraft.getInstance();
      if (var2.player == null || var2.getConnection() == null) {
         ChatMessageUtils.addChatMessage("§cКоманда доступна только на сервере");
      } else if (!ServerInfoTracker.isFunTime() && !ServerInfoTracker.isReallyWorld()) {
         ChatMessageUtils.addChatMessage("§c.ccc поддерживается только на FunTime и ReallyWorld");
      } else {
         var2.player.connection.sendChat("/clan create " + this.randomName());
         Set<String> var3 = MoluchClient.get().friendManager().getFriends();
         String var4 = var2.getUser().getName();
         CompletableFuture.delayedExecutor(100L, TimeUnit.MILLISECONDS)
            .execute(
               () -> var2.execute(
                     () -> {
                        if (var2.player != null && var2.getConnection() != null) {
                           for (String var4x : var3) {
                              PlayerInfo var5 = var2.getConnection()
                                 .getOnlinePlayers()
                                 .stream()
                                 .filter(var1xxx -> var1xxx.getProfile().name().equalsIgnoreCase(var4x))
                                 .findFirst()
                                 .orElse(null);
                              if (var5 != null && !var4x.equalsIgnoreCase(var4)) {
                                 var2.player.connection.sendChat("/clan invite " + var5.getProfile().name());
                              }
                           }
                        }
                     }
                  )
            );
         ChatMessageUtils.addChatMessage("§aКлан создан, приглашения друзьям отправляются");
      }
   }

   private String randomName() {
      int var1 = 3 + (int)(Math.random() * 3.0);
      StringBuilder var2 = new StringBuilder(var1);

      for (int var3 = 0; var3 < var1; var3++) {
         var2.append(
            "абвгдежзийклмнопрстуфхцчшщъыьэюяАБВГДЕЖЗИЙКЛМНОПРСТУФХЦЧШЩЪЫЬЭЮЯabcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
               .charAt(
                  (int)(
                     Math.random()
                        * (double)"абвгдежзийклмнопрстуфхцчшщъыьэюяАБВГДЕЖЗИЙКЛМНОПРСТУФХЦЧШЩЪЫЬЭЮЯabcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
                           .length()
                  )
               )
         );
      }

      return var2.toString();
   }
}

