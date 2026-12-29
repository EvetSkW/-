package ru.white.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.SwingAnimationType;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.white.manager.event_impl.HandRenderEvent;
import ru.white.screen.HandEditorScreen;
import ru.white.module.impl.render.HandsModule;
import ru.white.module.impl.render.NoRenderModule;
import ru.white.module.impl.render.MoggEffectModule;
import ru.white.module.impl.render.SwingAnimationModule;
import ru.white.manager.event_impl.HandRenderContext;
import ru.white.module.impl.render.GlassHandsModule;
import ru.white.manager.event_impl.RenderEvent;

@Environment(EnvType.CLIENT)
@Mixin({FirstPersonHandsAndItemsRenderer.class})
public abstract class HeldItemRendererMixin {
   @WrapWithCondition(
      method = {"renderOneHandedMap"},
      at = {@At(
         value = "INVOKE",
         target = "Lcom/mojang/blaze3d/vertex/PoseStack;rotateDegrees(Lcom/mojang/math/Axis;F)V",
         ordinal = 1
      )}
   )
   private boolean cancelMapRotationX(PoseStack pose, Axis axis, float angle) {
      return false;
   }

   @WrapWithCondition(
      method = {"renderOneHandedMap"},
      at = {@At(
         value = "INVOKE",
         target = "Lcom/mojang/blaze3d/vertex/PoseStack;rotateDegrees(Lcom/mojang/math/Axis;F)V",
         ordinal = 2
      )}
   )
   private boolean cancelMapRotationY(PoseStack pose, Axis axis, float angle) {
      return false;
   }

   @ModifyArg(
      method = {"submitHandsWithItems"},
      at = @At(
         value = "INVOKE",
         target = "Lcom/mojang/blaze3d/vertex/PoseStack;rotateDegrees(Lcom/mojang/math/Axis;F)V",
         ordinal = 0
      ),
      index = 1
   )
   private float replacePitchRotation(float angle, @Local(argsOnly = true) FirstPersonHandsAndItemsRenderState state) {
      NoRenderModule module = NoRenderModule.getInstance();
      if (module == null || !module.removeCamreZalupa.getValue()) {
         float cameraPitch = Minecraft.getInstance().gameRenderer.mainCamera().xRot();
         return (cameraPitch - state.xBob) * 0.1F;
      }
      return angle;
   }

   @ModifyArg(
      method = {"submitHandsWithItems"},
      at = @At(
         value = "INVOKE",
         target = "Lcom/mojang/blaze3d/vertex/PoseStack;rotateDegrees(Lcom/mojang/math/Axis;F)V",
         ordinal = 1
      ),
      index = 1
   )
   private float replaceYawRotation(float angle, @Local(argsOnly = true) FirstPersonHandsAndItemsRenderState state) {
      NoRenderModule module = NoRenderModule.getInstance();
      if (module == null || !module.removeCamreZalupa.getValue()) {
         float cameraYaw = Minecraft.getInstance().gameRenderer.mainCamera().yRot();
         return (cameraYaw - state.yBob) * 0.1F;
      }
      return angle;
   }

   @ModifyExpressionValue(
      method = {"submitHandsWithItems"},
      at = {@At(
         value = "FIELD",
         target = "Lnet/minecraft/client/renderer/state/level/FirstPersonHandsAndItemsRenderState$HandRenderSelection;renderMainHand:Z"
      )}
   )
   private boolean white$showEditorMainHand(boolean original) {
      return HandEditorScreen.getInstance().isActive() || original;
   }

   @ModifyExpressionValue(
      method = {"submitHandsWithItems"},
      at = {@At(
         value = "FIELD",
         target = "Lnet/minecraft/client/renderer/state/level/FirstPersonHandsAndItemsRenderState$HandRenderSelection;renderOffHand:Z"
      )}
   )
   private boolean white$showEditorOffHand(boolean original) {
      return HandEditorScreen.getInstance().isActive() || original;
   }

   @ModifyArg(
      method = {"submitHandsWithItems"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/FirstPersonHandsAndItemsRenderer;submitArmWithItem(Lnet/minecraft/client/renderer/state/level/PlayerRenderState;Lnet/minecraft/client/renderer/state/level/FirstPersonHandsAndItemsRenderState;FFLnet/minecraft/world/InteractionHand;FLnet/minecraft/world/item/ItemStack;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V",
         ordinal = 0
      ),
      index = 6
   )
   private ItemStack white$useEditorMainHandItem(ItemStack stack) {
      MoggEffectModule module = MoggEffectModule.getInstance();
      if (module != null && module.isMogged()) {
         return new ItemStack(Items.MACE);
      } else if (!HandEditorScreen.getInstance().isActive()) {
         return stack;
      } else {
         LocalPlayer player = Minecraft.getInstance().player;
         return player == null ? stack : HandEditorScreen.getInstance().previewStackFor(player.getMainArm());
      }
   }

   @ModifyArg(
      method = {"submitHandsWithItems"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/FirstPersonHandsAndItemsRenderer;submitArmWithItem(Lnet/minecraft/client/renderer/state/level/PlayerRenderState;Lnet/minecraft/client/renderer/state/level/FirstPersonHandsAndItemsRenderState;FFLnet/minecraft/world/InteractionHand;FLnet/minecraft/world/item/ItemStack;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V",
         ordinal = 1
      ),
      index = 6
   )
   private ItemStack white$useEditorOffHandItem(ItemStack stack) {
      if (!HandEditorScreen.getInstance().isActive()) {
         return stack;
      } else {
         LocalPlayer player = Minecraft.getInstance().player;
         return player == null ? stack : HandEditorScreen.getInstance().previewStackFor(player.getMainArm().getOpposite());
      }
   }

   @Inject(
      method = {"submitHandsWithItems"},
      at = {@At("HEAD")}
   )
   private void onRenderItemPre(
      float partialTick,
      PoseStack pose,
      SubmitNodeCollector collector,
      PlayerRenderState playerState,
      FirstPersonHandsAndItemsRenderState handState,
      CallbackInfo ci
   ) {
      HandEditorScreen editor = HandEditorScreen.getInstance();
      if (editor.isActive()) {
         editor.captureBeforeHands();
      } else {
         GlassHandsModule module = GlassHandsModule.getInstance();
         if (module != null && module.isEnabled()) {
            new RenderEvent(RenderEvent.MoluchClient.PRE, pose, partialTick).hook();
         }
      }
   }

   @Inject(
      method = {"submitArmWithItem"},
      at = {@At(
         value = "INVOKE",
         target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V",
         shift = Shift.AFTER,
         ordinal = 0
      )}
   )
   private void onRenderFirstPersonItem(
      PlayerRenderState playerState,
      FirstPersonHandsAndItemsRenderState handState,
      float partialTick,
      float pitch,
      InteractionHand hand,
      float swingProgress,
      ItemStack stack,
      float equipProgress,
      PoseStack pose,
      SubmitNodeCollector collector,
      int packedLight,
      CallbackInfo ci
   ) {
      HumanoidArm arm = hand == InteractionHand.MAIN_HAND
         ? playerState.avatarRenderState.mainArm
         : playerState.avatarRenderState.mainArm.getOpposite();
      HandRenderEvent event = new HandRenderEvent(pose, hand, arm);
      event.hook();
      HandsModule hands = HandsModule.get();
      if (hands != null) {
         hands.applyHandTranslation(pose, arm);
         hands.applyHandScale(pose, arm);
         if (stack.isEmpty()) {
            hands.applyEmptyHandAlignment(pose, arm);
         }
         if (hands.shouldApplyTransforms()) {
            HandEditorScreen.getInstance().updateHandBounds(arm, pose);
         }
      }
   }

   @ModifyExpressionValue(
      method = {"submitArmWithItem"},
      at = {@At(
         value = "FIELD",
         target = "Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;currentSwing:Lnet/minecraft/world/entity/LivingEntity$SwingDescription;"
      )}
   )
   private LivingEntity.SwingDescription white$useIdleSwingAnimation(
      LivingEntity.SwingDescription original,
      @Local(argsOnly = true) PlayerRenderState playerState,
      @Local(argsOnly = true) InteractionHand hand,
      @Local(argsOnly = true) ItemStack stack
   ) {
      return original != null ? original : this.night$effectiveSwing(playerState, hand, stack);
   }

   @Unique
   private LivingEntity.SwingDescription night$effectiveSwing(
      PlayerRenderState playerState, InteractionHand hand, ItemStack stack
   ) {
      if (playerState == null || playerState.avatarRenderState == null) {
         return null;
      } else {
         LivingEntity.SwingDescription swing = playerState.avatarRenderState.currentSwing;
         if (swing != null) {
            return swing;
         } else {
            SwingAnimationModule module = SwingAnimationModule.get();
            if (module == null || !module.isEnabled() || !module.auraCheck() || module.swingMode.is("Отключено")) {
               return null;
            } else {
               SwingAnimation animation = stack.getAttackAnimation();
               return animation.type() == SwingAnimationType.WHACK
                  ? new LivingEntity.SwingDescription(hand, animation, animation.duration())
                  : null;
            }
         }
      }
   }

   @WrapWithCondition(
      method = {"submitArmWithItem"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/FirstPersonHandsAndItemsRenderer;applyItemArmTransform(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/entity/HumanoidArm;F)V",
         ordinal = 4
      )}
   )
   private boolean cancelEquipOffsetForCustomAnim(
      FirstPersonHandsAndItemsRenderer renderer,
      PoseStack pose,
      HumanoidArm arm,
      float progress,
      @Local(argsOnly = true) PlayerRenderState playerState,
      @Local(argsOnly = true) InteractionHand hand,
      @Local(argsOnly = true) ItemStack stack
   ) {
      if (arm != Minecraft.getInstance().player.getMainArm()) {
         return true;
      } else {
         SwingAnimationModule module = SwingAnimationModule.get();
         if (module == null || !module.isEnabled() || !module.auraCheck() || module.swingMode.is("Отключено")) {
            return true;
         } else if (playerState == null || playerState.avatarRenderState == null) {
            return true;
         } else {
            LivingEntity.SwingDescription swing = this.night$effectiveSwing(playerState, hand, stack);
            return swing == null || swing.hand() != hand || swing.animation().type() != SwingAnimationType.WHACK;
         }
      }
   }

   @WrapOperation(
      method = {"submitArmWithItem"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/FirstPersonHandsAndItemsRenderer;swingArm(FLcom/mojang/blaze3d/vertex/PoseStack;ILnet/minecraft/world/entity/HumanoidArm;)V",
         ordinal = 0
      )}
   )
   private void handAnimationHook(
      FirstPersonHandsAndItemsRenderer renderer,
      float progress,
      PoseStack pose,
      int packedLight,
      HumanoidArm arm,
      Operation<Void> operation,
      @Local(argsOnly = true) InteractionHand hand,
      @Local(ordinal = 3, argsOnly = true) float itemProgress,
      @Local(argsOnly = true) ItemStack stack
   ) {
      this.handleHandAnimation(renderer, progress, pose, packedLight, arm, operation, hand, itemProgress, stack);
   }

   @WrapOperation(
      method = {"submitArmWithItem"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/FirstPersonHandsAndItemsRenderer;swingArm(FLcom/mojang/blaze3d/vertex/PoseStack;ILnet/minecraft/world/entity/HumanoidArm;)V",
         ordinal = 1
      )}
   )
   private void handAnimationHookOffHand(
      FirstPersonHandsAndItemsRenderer renderer,
      float progress,
      PoseStack pose,
      int packedLight,
      HumanoidArm arm,
      Operation<Void> operation,
      @Local(argsOnly = true) InteractionHand hand,
      @Local(ordinal = 3, argsOnly = true) float itemProgress,
      @Local(argsOnly = true) ItemStack stack
   ) {
      this.handleHandAnimation(renderer, progress, pose, packedLight, arm, operation, hand, itemProgress, stack);
   }

   @WrapOperation(
      method = {"submitArmWithItem"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/FirstPersonHandsAndItemsRenderer;swingArm(FLcom/mojang/blaze3d/vertex/PoseStack;ILnet/minecraft/world/entity/HumanoidArm;)V",
         ordinal = 2
      )}
   )
   private void handAnimationHookSpear(
      FirstPersonHandsAndItemsRenderer renderer,
      float progress,
      PoseStack pose,
      int packedLight,
      HumanoidArm arm,
      Operation<Void> operation,
      @Local(argsOnly = true) InteractionHand hand,
      @Local(ordinal = 3, argsOnly = true) float itemProgress,
      @Local(argsOnly = true) ItemStack stack
   ) {
      this.handleHandAnimation(renderer, progress, pose, packedLight, arm, operation, hand, itemProgress, stack);
   }

   private void handleHandAnimation(
      FirstPersonHandsAndItemsRenderer renderer,
      float progress,
      PoseStack pose,
      int packedLight,
      HumanoidArm arm,
      Operation<Void> operation,
      InteractionHand hand,
      float itemProgress,
      ItemStack stack
   ) {
      if (stack.getItem() instanceof CrossbowItem) {
         operation.call(new Object[]{renderer, progress, pose, packedLight, arm});
      } else {
         HandRenderContext context = new HandRenderContext(pose, hand, progress, itemProgress, arm);
         context.hook();
         if (!context.isCancelled()) {
            operation.call(new Object[]{renderer, progress, pose, packedLight, arm});
         }
      }
   }
}
