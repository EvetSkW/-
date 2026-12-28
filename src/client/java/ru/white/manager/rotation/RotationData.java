package ru.white.manager.rotation;

import ru.white.manager.events.CancellableEvent;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class RotationData extends CancellableEvent {
   private float yaw;
   private float pitch;
   private float bodyaw;

      public float getYaw() {
      return this.yaw;
   }

      public float getPitch() {
      return this.pitch;
   }

      public float getBodyaw() {
      return this.bodyaw;
   }

      public void setYaw(float var1) {
      this.yaw = var1;
   }

      public void setPitch(float var1) {
      this.pitch = var1;
   }

      public void setBodyaw(float var1) {
      this.bodyaw = var1;
   }

      public RotationData(float var1, float var2, float var3) {
      this.yaw = var1;
      this.pitch = var2;
      this.bodyaw = var3;
   }
}
