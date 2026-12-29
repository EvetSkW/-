package ru.white.mixin;

import ru.white.MoluchClient;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.white.manager.event_impl.PacketEvent;
import ru.white.manager.event_impl.ScreenCloseEvent;
import ru.white.utils.MinecraftAccessor;

@Environment(EnvType.CLIENT)
@Mixin({Connection.class})
public class ClientConnectionMixin {
   @Unique
   private static boolean stackOverflowFix;

   @Inject(
      method = {"genericsFtw"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private static <T extends PacketListener> void triggerReceivePacketEvent(Packet<T> var0, PacketListener var1, CallbackInfo var2) {
      PacketEvent var3 = new PacketEvent(var0, PacketEvent.MoluchClient.RECEIVE);
      var3.hook();
      if (var3.isCancelled()) {
         var2.cancel();
      }
   }

   @Inject(
      method = {"send"},
      at = {@At("HEAD")},
      cancellable = true
   )
   public void triggerSendPacketEvent(Packet<?> var1, CallbackInfo var2) {
      if (!stackOverflowFix) {
         PacketEvent var3 = new PacketEvent(var1, PacketEvent.MoluchClient.SEND);
         var3.hook();
         if (var3.isCancelled()) {
            var2.cancel();
         }

         Packet var4 = var3.getPacket();
         if (var4 != var1) {
            var2.cancel();
            stackOverflowFix = true;
            MinecraftAccessor.mc.getConnection().send(var4);
            stackOverflowFix = false;
         }

         if (var1 instanceof ServerboundContainerClosePacket var5) {
            Minecraft var6 = Minecraft.getInstance();
            ScreenCloseEvent var7 = new ScreenCloseEvent(var6.gui.screen(), var5.getContainerId());
            var7.hook();
            if (var7.isCancelled()) {
               var2.cancel();
            }
         }
      }
   }
}

