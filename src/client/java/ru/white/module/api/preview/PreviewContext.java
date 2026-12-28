package ru.white.module.api.preview;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
public final class PreviewContext {
   private OtherClientPlayerEntity dummy;
   private Vec3d anchor = Vec3d.ZERO;
   private float distance;
   private float height;
   private int phase;
   private long startedAt = System.currentTimeMillis();

   public OtherClientPlayerEntity dummy() {
      return this.dummy;
   }

   public Vec3d anchor() {
      return this.anchor;
   }

   public float distance() {
      return this.distance;
   }

   public float height() {
      return this.height;
   }

   public int phase() {
      return this.phase;
   }

   public long elapsedMs() {
      return System.currentTimeMillis() - this.startedAt;
   }

   public void setDummy(OtherClientPlayerEntity var1) {
      this.dummy = var1;
   }

   public void setAnchor(Vec3d var1) {
      this.anchor = var1;
   }

   public void setDistance(float var1) {
      this.distance = var1;
   }

   public void setHeight(float var1) {
      this.height = var1;
   }

   public void nextPhase() {
      this.phase++;
   }

   public void reset() {
      this.dummy = null;
      this.anchor = Vec3d.ZERO;
      this.phase = 0;
      this.startedAt = System.currentTimeMillis();
   }
}
