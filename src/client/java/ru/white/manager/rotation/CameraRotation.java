package ru.white.manager.rotation;

import ru.white.manager.event_impl.BaseEvent;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class CameraRotation extends BaseEvent {
   public float yaw;
   public float pitch;
   public float partialTicks;

   public CameraRotation(float var1, float var2, float var3) {
      this.yaw = var1;
      this.pitch = var2;
      this.partialTicks = var3;
   }

   public float getYaw() {
      return this.yaw;
   }

   public void setYaw(float var1) {
      this.yaw = var1;
   }

   public float getPitch() {
      return this.pitch;
   }

   public void setPitch(float var1) {
      this.pitch = var1;
   }

   public float getPartialTicks() {
      return this.partialTicks;
   }

   public void setPartialTicks(float var1) {
      this.partialTicks = var1;
   }
}
