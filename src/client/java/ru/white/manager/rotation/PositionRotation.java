package ru.white.manager.rotation;

import ru.white.manager.events.CancellableEvent;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class PositionRotation extends CancellableEvent {
   private double x;
   private double y;
   private double z;
   private double yaw;
   private double pitch;
   private boolean ground;

      public double x() {
      return this.x;
   }

      public double y() {
      return this.y;
   }

      public double z() {
      return this.z;
   }

      public double yaw() {
      return this.yaw;
   }

      public double pitch() {
      return this.pitch;
   }

      public boolean ground() {
      return this.ground;
   }

      public PositionRotation x(double var1) {
      this.x = var1;
      return this;
   }

      public PositionRotation y(double var1) {
      this.y = var1;
      return this;
   }

      public PositionRotation z(double var1) {
      this.z = var1;
      return this;
   }

      public PositionRotation yaw(double var1) {
      this.yaw = var1;
      return this;
   }

      public PositionRotation pitch(double var1) {
      this.pitch = var1;
      return this;
   }

      public PositionRotation ground(boolean var1) {
      this.ground = var1;
      return this;
   }

      public PositionRotation(double var1, double var3, double var5, double var7, double var9, boolean var11) {
      this.x = var1;
      this.y = var3;
      this.z = var5;
      this.yaw = var7;
      this.pitch = var9;
      this.ground = var11;
   }
}
