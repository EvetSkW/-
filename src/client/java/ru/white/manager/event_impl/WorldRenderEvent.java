package ru.white.manager.event_impl;

import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Matrix4f;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class WorldRenderEvent extends BaseEvent {
   private final PoseStack matrixStack;
   private final float tickDelta;
   private final Matrix4f projectionMatrix;

   public WorldRenderEvent(PoseStack var1, float var2, Matrix4f var3) {
      this.matrixStack = var1;
      this.tickDelta = var2;
      this.projectionMatrix = new Matrix4f(var3);
   }

   public PoseStack getMatrixStack() {
      return this.matrixStack;
   }

   public float getTickDelta() {
      return this.tickDelta;
   }

   public Matrix4f getProjectionMatrix() {
      return this.projectionMatrix;
   }
}
