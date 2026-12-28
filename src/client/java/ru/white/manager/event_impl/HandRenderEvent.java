package ru.white.manager.event_impl;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;

@Environment(EnvType.CLIENT)
public class HandRenderEvent extends BaseEvent {
   private final PoseStack matrix;
   private final InteractionHand hand;
   private final HumanoidArm arm;

   public HandRenderEvent(PoseStack var1, InteractionHand var2, HumanoidArm var3) {
      this.matrix = var1;
      this.hand = var2;
      this.arm = var3;
   }

   public PoseStack getMatrix() {
      return this.matrix;
   }

   public InteractionHand getHand() {
      return this.hand;
   }

   public HumanoidArm getArm() {
      return this.arm;
   }

   public boolean isRightHand() {
      return this.arm == HumanoidArm.RIGHT;
   }
}
