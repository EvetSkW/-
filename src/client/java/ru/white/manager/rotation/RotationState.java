package ru.white.manager.rotation;

import ru.white.utils.MinecraftAccessor;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.joml.Vector2f;

@Environment(EnvType.CLIENT)
public class RotationState implements MinecraftAccessor {
   public float yaw;
   public float pitch;

   public RotationState(Entity var1) {
      this.yaw = var1.getYRot();
      this.pitch = var1.getXRot();
   }

   public RotationState(float var1, float var2) {
      this.yaw = var1;
      this.pitch = var2;
   }

   public float getDelta(RotationState var1) {
      float var2 = Mth.wrapDegrees(var1.yaw - this.yaw);
      float var3 = var1.pitch - this.pitch;
      return (float)Math.hypot((double)Math.abs(var2), (double)Math.abs(var3));
   }

   public double getDeltaDouble(RotationState var1) {
      double var2 = (double)Mth.wrapDegrees(var1.yaw - this.yaw);
      double var4 = (double)Mth.wrapDegrees(var1.pitch - this.pitch);
      return Math.hypot(var2, var4);
   }

   public static Vector2f camera() {
      return new Vector2f(cameraYaw(), cameraPitch());
   }

   public static float cameraYaw() {
      return Mth.wrapDegrees(mc.gameRenderer.mainCamera().yRot() + (float)(mc.options.getCameraType().isMirrored() ? 180 : 0));
   }

   public static float cameraPitch() {
      return (float)(mc.options.getCameraType().isMirrored() ? -1 : 1) * mc.gameRenderer.mainCamera().xRot();
   }

      public float getYaw() {
      return this.yaw;
   }

      public float getPitch() {
      return this.pitch;
   }

      public void setYaw(float var1) {
      this.yaw = var1;
   }

      public void setPitch(float var1) {
      this.pitch = var1;
   }
}
