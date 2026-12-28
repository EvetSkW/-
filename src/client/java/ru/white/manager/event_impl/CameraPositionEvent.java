package ru.white.manager.event_impl;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
public class CameraPositionEvent extends BaseEvent {
   private Vec3d pos;

      public Vec3d getPos() {
      return this.pos;
   }

      public void setPos(Vec3d var1) {
      this.pos = var1;
   }

      public CameraPositionEvent(Vec3d var1) {
      this.pos = var1;
   }
}
