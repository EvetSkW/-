package ru.white.manager.event_impl;

import ru.white.manager.events.CancellableEvent;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;

@Environment(EnvType.CLIENT)
public class HandRenderContext extends CancellableEvent {
   private MatrixStack matrices;
   private Hand hand;
   private float swingProgress;
   private float equipProgress;
   private Arm arm;

      public HandRenderContext(MatrixStack var1, Hand var2, float var3, float var4, Arm var5) {
      this.matrices = var1;
      this.hand = var2;
      this.swingProgress = var3;
      this.equipProgress = var4;
      this.arm = var5;
   }

      public MatrixStack getMatrices() {
      return this.matrices;
   }

      public Hand getHand() {
      return this.hand;
   }

      public float getSwingProgress() {
      return this.swingProgress;
   }

      public float getEquipProgress() {
      return this.equipProgress;
   }

      public Arm getArm() {
      return this.arm;
   }

      public void setMatrices(MatrixStack var1) {
      this.matrices = var1;
   }

      public void setHand(Hand var1) {
      this.hand = var1;
   }

      public void setSwingProgress(float var1) {
      this.swingProgress = var1;
   }

      public void setEquipProgress(float var1) {
      this.equipProgress = var1;
   }

      public void setArm(Arm var1) {
      this.arm = var1;
   }
}
