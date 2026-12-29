package ru.white.module.impl.player;

import ru.white.MoluchClient;
import ru.white.manager.event_impl.PacketEvent;
import ru.white.manager.event_impl.TickEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.MultiBoolSetting;
import ru.white.module.api.settings.impl.ModeSetting;

import java.util.Arrays;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.ClickEvent.RunCommand;
import net.minecraft.network.chat.ClickEvent.SuggestCommand;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;

@ModuleInfoAnnotation(
   name = "Auto Accept",
   category = ModuleCategory.PLAYER,
   desc = "Автоматически принимает запросы на телепортацию и в клан"
)
@Environment(EnvType.CLIENT)
public class AutoAccept extends Module {
   public final MultiBoolSetting type = new MultiBoolSetting(
      this, "Принимать", new BoolSetting("Запрос на ТП", true), new BoolSetting("Запрос в клан", true)
   );
   public final ModeSetting mode = new ModeSetting(this, "Принимать ТП от", "Друзей", "Всех")
      .setVisible(() -> this.type.get("Запрос на ТП").getValue());
   public final BoolSetting onlyFriends = new BoolSetting("Принимать запрос в клан только от друзей", true)
      .setVisible(() -> this.type.get("Запрос в клан").getValue());
   private boolean canAccept;
   private boolean waitingForClan = false;
   private long clanInviteTime = 0L;
   private final String[] teleportMessages = new String[]{
      "has requested teleport", "просит телепортироваться", "хочет телепортироваться к вам", "просит к вам телепортироваться"
   };
   private final String[] clanMessage = new String[]{"приглашает вас в клан", "приглашает Вас в клан", "invited you to clan"};

   @PriorityAnnotation
   public void onPacket(PacketEvent var1) {
      if (mc.player != null && mc.level != null && var1.getPacket() instanceof ClientboundSystemChatPacket var2) {
         Component var8 = var2.content();
         String var4 = var8.getString();
         if (this.waitingForClan) {
            if (System.currentTimeMillis() - this.clanInviteTime > 5000L) {
               this.waitingForClan = false;
            } else {
               String var5 = this.findClickCommand(var8, "Вступить");
               if (var5 != null) {
                  this.runCommand(var5);
                  this.waitingForClan = false;
                  return;
               }
            }
         }

         if (this.type.getValue("Запрос на ТП") && this.isTeleportMessage(var4)) {
            if (this.mode.is("Всех")) {
               this.canAccept = true;
            } else {
               String var9 = var4.toLowerCase();

               for (String var7 : MoluchClient.get().friendManager().getFriends()) {
                  if (var9.contains(var7.toLowerCase())) {
                     this.canAccept = true;
                     break;
                  }
               }
            }
         }

         if (this.type.getValue("Запрос в клан") && this.isClanMessage(var4)) {
            String var10 = this.extractName(var4, "приглашает");
            if (var10 != null && !this.checkFriend(var10)) {
               return;
            }

            String var11 = this.findClickCommand(var8, "Вступить");
            if (var11 != null) {
               this.runCommand(var11);
            } else {
               this.waitingForClan = true;
               this.clanInviteTime = System.currentTimeMillis();
            }
         }
      }
   }

   @PriorityAnnotation
   public void onTick(TickEvent var1) {
      if (this.canAccept && mc.player != null) {
         mc.player.connection.sendCommand("tpaccept");
         this.canAccept = false;
      }
   }

   private String findClickCommand(Component var1, String var2) {
      if (var1 == null) {
         return null;
      } else {
         if (var1.getStyle() != null && var1.getStyle().getClickEvent() != null) {
            ClickEvent var3 = var1.getStyle().getClickEvent();
            if (var1.getString().contains(var2)) {
               if (var3 instanceof RunCommand var8) {
                  return var8.command();
               }

               if (var3 instanceof SuggestCommand var9) {
                  return var9.command();
               }
            }
         }

         List<Component> var7 = var1.getSiblings();
         if (var7 != null) {
            for (Component var5 : var7) {
               String var6 = this.findClickCommand(var5, var2);
               if (var6 != null) {
                  return var6;
               }
            }
         }

         return null;
      }
   }

   private void runCommand(String var1) {
      if (mc.player != null && mc.player.connection != null) {
         if (var1.startsWith("/")) {
            mc.player.connection.sendCommand(var1.substring(1));
         } else {
            mc.player.connection.sendCommand(var1);
         }
      }
   }

   private boolean checkFriend(String var1) {
      return !this.onlyFriends.getValue() ? true : MoluchClient.get().friendManager().isFriend(var1);
   }

   private String extractName(String var1, String var2) {
      String var3 = var1.replaceAll("§.", "");
      int var4 = var3.indexOf(var2);
      if (var4 <= 0) {
         return null;
      } else {
         String var5 = var3.substring(0, var4).trim();
         int var6 = var5.lastIndexOf(32);
         return var6 >= 0 ? var5.substring(var6 + 1).trim() : var5.trim();
      }
   }

   private boolean isTeleportMessage(String var1) {
      String var2 = var1.toLowerCase();
      return Arrays.stream(this.teleportMessages).anyMatch(var1x -> var2.contains(var1x.toLowerCase()));
   }

   private boolean isClanMessage(String var1) {
      String var2 = var1.toLowerCase();
      return Arrays.stream(this.clanMessage).anyMatch(var1x -> var2.contains(var1x.toLowerCase()));
   }
}

