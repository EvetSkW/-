package ru.white.manager.event_impl;

import ru.white.MoluchClient;
import ru.white.manager.events.CancellableEvent;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.protocol.Packet;

@Environment(EnvType.CLIENT)
public class PacketEvent extends CancellableEvent {
   private Packet<?> packet;
   private PacketEvent.MoluchClient type;

   public boolean isSend() {
      return this.type.equals(PacketEvent.MoluchClient.SEND);
   }

      public Packet<?> getPacket() {
      return this.packet;
   }

      public PacketEvent.MoluchClient getType() {
      return this.type;
   }

      public void setPacket(Packet<?> var1) {
      this.packet = var1;
   }

      public void setType(PacketEvent.MoluchClient var1) {
      this.type = var1;
   }

      public PacketEvent(Packet<?> var1, PacketEvent.MoluchClient var2) {
      this.packet = var1;
      this.type = var2;
   }

   @Environment(EnvType.CLIENT)
   public static enum MoluchClient {
      SEND,
      RECEIVE;
   }
}

