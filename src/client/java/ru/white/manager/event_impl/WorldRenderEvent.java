package ru.white.manager.event_impl;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.util.math.MatrixStack;

@Environment(EnvType.CLIENT)
public class WorldRenderEvent extends BaseEvent {
   private final MatrixStack matrixStack;
   private final float tickDelta;

   public WorldRenderEvent(MatrixStack var1, float var2) {
      this.matrixStack = var1;
      this.tickDelta = var2;
   }

   public MatrixStack getMatrixStack() {
      return this.matrixStack;
   }

   public float getTickDelta() {
      return this.tickDelta;
   }
}
