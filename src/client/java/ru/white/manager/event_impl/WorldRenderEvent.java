package ru.white.manager.event_impl;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class WorldRenderEvent extends BaseEvent {
   private final PoseStack matrixStack;
   private final float tickDelta;

   public WorldRenderEvent(PoseStack var1, float var2) {
      this.matrixStack = var1;
      this.tickDelta = var2;
   }

   public PoseStack getMatrixStack() {
      return this.matrixStack;
   }

   public float getTickDelta() {
      return this.tickDelta;
   }
}
