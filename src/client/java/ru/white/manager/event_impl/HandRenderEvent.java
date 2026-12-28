package ru.white.manager.event_impl;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;

@Environment(EnvType.CLIENT)
public class HandRenderEvent extends BaseEvent {
   private final MatrixStack matrix;
   private final Hand hand;
   private final Arm arm;

   public HandRenderEvent(MatrixStack var1, Hand var2, Arm var3) {
      this.matrix = var1;
      this.hand = var2;
      this.arm = var3;
   }

   public MatrixStack getMatrix() {
      return this.matrix;
   }

   public Hand getHand() {
      return this.hand;
   }

   public Arm getArm() {
      return this.arm;
   }

   public boolean isRightHand() {
      return this.arm == Arm.RIGHT;
   }
}
