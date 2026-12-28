package ru.white.module.api.preview;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.phys.Vec3;

@Environment(EnvType.CLIENT)
public final class PreviewContext {
   private RemotePlayer dummy;
   private Vec3 anchor = Vec3.ZERO;
   private float distance;
   private float height;
   private int phase;
   private long startedAt = System.currentTimeMillis();

   public RemotePlayer dummy() {
      return this.dummy;
   }

   public Vec3 anchor() {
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

   public void setDummy(RemotePlayer var1) {
      this.dummy = var1;
   }

   public void setAnchor(Vec3 var1) {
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
      this.anchor = Vec3.ZERO;
      this.phase = 0;
      this.startedAt = System.currentTimeMillis();
   }
}
