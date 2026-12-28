package ru.white.module.impl.player;

import ru.white.manager.event_impl.PacketEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.ModuleRegistry;
import ru.white.utils.player.ServerInfoTracker;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.protocol.game.ServerboundChatCommandPacket;
import net.minecraft.network.protocol.game.ServerboundChatCommandSignedPacket;
import net.minecraft.network.protocol.game.ServerboundChatPacket;

@ModuleInfoAnnotation(
   name = "Pvp Safe",
   category = ModuleCategory.PLAYER,
   desc = "Во время ПВП блокирует выход с сервера и команды выхода (/hub /limbo /an /anarchy)"
)
@Environment(EnvType.CLIENT)
public class PvpSafeModule extends Module {
   public static PvpSafeModule get() {
      return ModuleRegistry.get(PvpSafeModule.class);
   }

   public static boolean isActive() {
      PvpSafeModule var0 = get();
      return var0 != null && var0.isEnabled() && ServerInfoTracker.isPvp();
   }

   @PriorityAnnotation
   public void onPacket(PacketEvent var1) {
      if (this.isEnabled() && var1.isSend() && ServerInfoTracker.isPvp()) {
         String var2 = null;
         if (var1.getPacket() instanceof ServerboundChatPacket var3) {
            var2 = var3.message();
         } else if (var1.getPacket() instanceof ServerboundChatCommandSignedPacket var4) {
            var2 = var4.command();
         } else if (var1.getPacket() instanceof ServerboundChatCommandPacket var5) {
            var2 = var5.command();
         }

         if (var2 != null && isBlocked(var2)) {
            var1.cancel();
         }
      }
   }

   public static boolean isBlocked(String var0) {
      if (var0 != null && !var0.isEmpty()) {
         String var1 = var0.toLowerCase().trim();
         if (var1.startsWith("/")) {
            var1 = var1.substring(1).trim();
         }

         String var2 = var1.split("\\s+", 2)[0];
         return !var2.equals("hub") && !var2.equals("limbo") && !var2.equals("anarchy") && !var2.startsWith("an")
            ? var1.matches(".*\\b(hub|limbo|anarchy)\\b.*")
            : true;
      } else {
         return false;
      }
   }
}
