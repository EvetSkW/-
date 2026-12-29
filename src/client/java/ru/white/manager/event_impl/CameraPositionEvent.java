package ru.white.manager.event_impl;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.world.phys.Vec3;

@Environment(EnvType.CLIENT)
public class CameraPositionEvent extends BaseEvent {
   private Vec3 pos;

      public Vec3 getPos() {
      return this.pos;
   }

      public void setPos(Vec3 var1) {
      this.pos = var1;
   }

      public CameraPositionEvent(Vec3 var1) {
      this.pos = var1;
   }
}
