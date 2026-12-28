package ru.white.manager.event_impl;

import ru.white.manager.events.CancellableEvent;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class FogColorEvent extends CancellableEvent {
   private float distance;
   private int color;

      public float getDistance() {
      return this.distance;
   }

      public int getColor() {
      return this.color;
   }

      public void setDistance(float var1) {
      this.distance = var1;
   }

      public void setColor(int var1) {
      this.color = var1;
   }
}
