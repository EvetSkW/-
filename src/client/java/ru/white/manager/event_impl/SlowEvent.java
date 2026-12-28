package ru.white.manager.event_impl;

import ru.white.manager.events.CancellableEvent;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class SlowEvent extends CancellableEvent {
   byte type;

      public byte getType() {
      return this.type;
   }

      public void setType(byte var1) {
      this.type = var1;
   }

      public SlowEvent(byte var1) {
      this.type = var1;
   }
}
