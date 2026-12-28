package ru.white.manager.event_impl;

import ru.white.manager.events.CancellableEvent;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;

@Environment(EnvType.CLIENT)
public class HandRenderContext extends CancellableEvent {
   private PoseStack matrices;
   private InteractionHand hand;
   private float swingProgress;
   private float equipProgress;
   private HumanoidArm arm;

      public HandRenderContext(PoseStack var1, InteractionHand var2, float var3, float var4, HumanoidArm var5) {
      this.matrices = var1;
      this.hand = var2;
      this.swingProgress = var3;
      this.equipProgress = var4;
      this.arm = var5;
   }

      public PoseStack getMatrices() {
      return this.matrices;
   }

      public InteractionHand getHand() {
      return this.hand;
   }

      public float getSwingProgress() {
      return this.swingProgress;
   }

      public float getEquipProgress() {
      return this.equipProgress;
   }

      public HumanoidArm getArm() {
      return this.arm;
   }

      public void setMatrices(PoseStack var1) {
      this.matrices = var1;
   }

      public void setHand(InteractionHand var1) {
      this.hand = var1;
   }

      public void setSwingProgress(float var1) {
      this.swingProgress = var1;
   }

      public void setEquipProgress(float var1) {
      this.equipProgress = var1;
   }

      public void setArm(HumanoidArm var1) {
      this.arm = var1;
   }
}
