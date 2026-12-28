package ru.white.manager.event_impl;

import ru.white.manager.events.CancellableEvent;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class SwingDurationEvent extends CancellableEvent {
   private float animation;

      public float getAnimation() {
      return this.animation;
   }

      public void setAnimation(float var1) {
      this.animation = var1;
   }
}
