package ru.white.mixin;

import ru.white.MoluchClient;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.CrossbowItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.RotationAxis;
import org.joml.Quaternionfc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Slice;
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
@Mixin({HeldItemRenderer.class})
public abstract class HeldItemRendererMixin {
   @WrapWithCondition(
      method = {"renderMapInOneHand"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/util/math/MatrixStack;multiply(Lorg/joml/Quaternionfc;)V",
         ordinal = 1
      )}
   )
   private boolean cancelMapRotationX(MatrixStack var1, Quaternionfc var2) {
      return false;
   }

   @WrapWithCondition(
      method = {"renderMapInOneHand"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/util/math/MatrixStack;multiply(Lorg/joml/Quaternionfc;)V",
         ordinal = 2
      )}
   )
   private boolean cancelMapRotationY(MatrixStack var1, Quaternionfc var2) {
      return false;
   }

   @WrapOperation(
      method = {"renderItem(FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;Lnet/minecraft/client/network/ClientPlayerEntity;I)V"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/util/math/MatrixStack;multiply(Lorg/joml/Quaternionfc;)V",
         ordinal = 0
      )},
      slice = {@Slice(
         from = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/render/item/HeldItemRenderer;getHandRenderType(Lnet/minecraft/client/network/ClientPlayerEntity;)Lnet/minecraft/client/render/item/HeldItemRenderer$HandRenderType;"
         ),
         to = @At(
            value = "FIELD",
            target = "Lnet/minecraft/client/render/item/HeldItemRenderer$HandRenderType;renderMainHand:Z"
         )
      )}
   )
   private void replacePitchRotation(MatrixStack var1, Quaternionfc var2, Operation<Void> var3, @Local(ordinal = 3) float var4) {
      NoRenderModule var5 = NoRenderModule.getInstance();
      if (var5 == null || !var5.removeCamreZalupa.getValue()) {
         float var6 = MinecraftClient.getInstance().gameRenderer.getCamera().getPitch();
         var1.multiply(RotationAxis.POSITIVE_X.rotationDegrees((var6 - var4) * 0.1F));
      }
   }

   @WrapOperation(
      method = {"renderItem(FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;Lnet/minecraft/client/network/ClientPlayerEntity;I)V"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/util/math/MatrixStack;multiply(Lorg/joml/Quaternionfc;)V",
         ordinal = 1
      )},
      slice = {@Slice(
         from = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/render/item/HeldItemRenderer;getHandRenderType(Lnet/minecraft/client/network/ClientPlayerEntity;)Lnet/minecraft/client/render/item/HeldItemRenderer$HandRenderType;"
         ),
         to = @At(
            value = "FIELD",
            target = "Lnet/minecraft/client/render/item/HeldItemRenderer$HandRenderType;renderMainHand:Z"
         )
      )}
   )
   private void replaceYawRotation(MatrixStack var1, Quaternionfc var2, Operation<Void> var3, @Local(ordinal = 4) float var4) {
      NoRenderModule var5 = NoRenderModule.getInstance();
      if (var5 == null || !var5.removeCamreZalupa.getValue()) {
         float var6 = MinecraftClient.getInstance().gameRenderer.getCamera().getYaw();
         var1.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((var6 - var4) * 0.1F));
      }
   }

   @ModifyExpressionValue(
      method = {"renderItem(FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;Lnet/minecraft/client/network/ClientPlayerEntity;I)V"},
      at = {@At(
         value = "FIELD",
         target = "Lnet/minecraft/client/render/item/HeldItemRenderer$HandRenderType;renderMainHand:Z"
      )}
   )
   private boolean white$showEditorMainHand(boolean var1) {
      return HandEditorScreen.getInstance().isActive() || var1;
   }

   @ModifyExpressionValue(
      method = {"renderItem(FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;Lnet/minecraft/client/network/ClientPlayerEntity;I)V"},
      at = {@At(
         value = "FIELD",
         target = "Lnet/minecraft/client/render/item/HeldItemRenderer$HandRenderType;renderOffHand:Z"
      )}
   )
   private boolean white$showEditorOffHand(boolean var1) {
      return HandEditorScreen.getInstance().isActive() || var1;
   }

   @ModifyArg(
      method = {"renderItem(FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;Lnet/minecraft/client/network/ClientPlayerEntity;I)V"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/render/item/HeldItemRenderer;renderFirstPersonItem(Lnet/minecraft/client/network/AbstractClientPlayerEntity;FFLnet/minecraft/util/Hand;FLnet/minecraft/item/ItemStack;FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;I)V",
         ordinal = 0
      ),
      index = 5
   )
   private ItemStack white$useEditorMainHandItem(ItemStack var1) {
      MoggEffectModule var2 = MoggEffectModule.getInstance();
      if (var2 != null && var2.isMogged()) {
         return new ItemStack(Items.MACE);
      } else if (!HandEditorScreen.getInstance().isActive()) {
         return var1;
      } else {
         ClientPlayerEntity var3 = MinecraftClient.getInstance().player;
         return var3 == null ? var1 : HandEditorScreen.getInstance().previewStackFor(var3.getMainArm());
      }
   }

   @ModifyArg(
      method = {"renderItem(FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;Lnet/minecraft/client/network/ClientPlayerEntity;I)V"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/render/item/HeldItemRenderer;renderFirstPersonItem(Lnet/minecraft/client/network/AbstractClientPlayerEntity;FFLnet/minecraft/util/Hand;FLnet/minecraft/item/ItemStack;FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;I)V",
         ordinal = 1
      ),
      index = 5
   )
   private ItemStack white$useEditorOffHandItem(ItemStack var1) {
      if (!HandEditorScreen.getInstance().isActive()) {
         return var1;
      } else {
         ClientPlayerEntity var2 = MinecraftClient.getInstance().player;
         return var2 == null ? var1 : HandEditorScreen.getInstance().previewStackFor(var2.getMainArm().getOpposite());
      }
   }

   @Inject(
      method = {"renderItem(FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;Lnet/minecraft/client/network/ClientPlayerEntity;I)V"},
      at = {@At("HEAD")}
   )
   private void onRenderItemPre(float var1, MatrixStack var2, OrderedRenderCommandQueue var3, ClientPlayerEntity var4, int var5, CallbackInfo var6) {
      HandEditorScreen var7 = HandEditorScreen.getInstance();
      if (var7.isActive()) {
         var7.captureBeforeHands();
      } else {
         GlassHandsModule var8 = GlassHandsModule.getInstance();
         if (var8 != null && var8.isEnabled()) {
            new RenderEvent(RenderEvent.MoluchClient.PRE, var2, var1).hook();
         }
      }
   }

   @Inject(
      method = {"renderFirstPersonItem"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/util/math/MatrixStack;push()V",
         shift = Shift.AFTER,
         ordinal = 0
      )}
   )
   private void onRenderFirstPersonItem(
      AbstractClientPlayerEntity var1,
      float var2,
      float var3,
      Hand var4,
      float var5,
      ItemStack var6,
      float var7,
      MatrixStack var8,
      OrderedRenderCommandQueue var9,
      int var10,
      CallbackInfo var11
   ) {
      Arm var12 = var4 == Hand.MAIN_HAND ? var1.getMainArm() : var1.getMainArm().getOpposite();
      HandRenderEvent var13 = new HandRenderEvent(var8, var4, var12);
      var13.hook();
      HandsModule var14 = HandsModule.get();
      if (var14 != null) {
         var14.applyHandTranslation(var8, var12);
         var14.applyHandScale(var8, var12);
         if (var6.isEmpty()) {
            var14.applyEmptyHandAlignment(var8, var12);
         }
      }
   }

   @WrapWithCondition(
      method = {"renderFirstPersonItem"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/render/item/HeldItemRenderer;applyEquipOffset(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/util/Arm;F)V",
         ordinal = 4
      )}
   )
   private boolean cancelEquipOffsetForCustomAnim(HeldItemRenderer var1, MatrixStack var2, Arm var3, float var4) {
      if (var3 != MinecraftClient.getInstance().player.getMainArm()) {
         return true;
      } else {
         SwingAnimationModule var5 = SwingAnimationModule.get();
         return var5 != null && var5.isEnabled() && var5.auraCheck() ? var5.swingMode.is("Отключено") : true;
      }
   }

   @WrapOperation(
      method = {"renderFirstPersonItem"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/render/item/HeldItemRenderer;swingArm(FLnet/minecraft/client/util/math/MatrixStack;ILnet/minecraft/util/Arm;)V"
      )}
   )
   private void handAnimationHook(
      HeldItemRenderer var1,
      float var2,
      MatrixStack var3,
      int var4,
      Arm var5,
      Operation<Void> var6,
      @Local(ordinal = 0,argsOnly = true) AbstractClientPlayerEntity var7,
      @Local(ordinal = 0,argsOnly = true) Hand var8,
      @Local(ordinal = 3,argsOnly = true) float var9,
      @Local(ordinal = 0,argsOnly = true) ItemStack var10
   ) {
      if (var10.getItem() instanceof CrossbowItem) {
         var6.call(new Object[]{var1, var2, var3, var4, var5});
      } else {
         HandRenderContext var11 = new HandRenderContext(var3, var8, var2, var9, var5);
         var11.hook();
         if (!var11.isCancelled()) {
            var6.call(new Object[]{var1, var2, var3, var4, var5});
         }
      }
   }

   @Inject(
      method = {"renderFirstPersonItem"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/render/item/HeldItemRenderer;renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemDisplayContext;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;I)V",
         ordinal = 0
      )}
   )
   public void injectBeforeRenderCrossBowItem(
      AbstractClientPlayerEntity var1,
      float var2,
      float var3,
      Hand var4,
      float var5,
      ItemStack var6,
      float var7,
      MatrixStack var8,
      OrderedRenderCommandQueue var9,
      int var10,
      CallbackInfo var11
   ) {
      HandsModule var12 = HandsModule.get();
      if (var12 != null && var12.shouldApplyTransforms()) {
         boolean var13 = var4 == Hand.MAIN_HAND;
         Arm var14 = var13 ? var1.getMainArm() : var1.getMainArm().getOpposite();
         HandEditorScreen.getInstance().updateHandBounds(var14, var8);
      }
   }

   @Inject(
      method = {"renderFirstPersonItem"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/render/item/HeldItemRenderer;renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemDisplayContext;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;I)V",
         ordinal = 1
      )}
   )
   public void injectBeforeRenderItem(
      AbstractClientPlayerEntity var1,
      float var2,
      float var3,
      Hand var4,
      float var5,
      ItemStack var6,
      float var7,
      MatrixStack var8,
      OrderedRenderCommandQueue var9,
      int var10,
      CallbackInfo var11
   ) {
      HandsModule var12 = HandsModule.get();
      if (var12 != null && var12.shouldApplyTransforms()) {
         boolean var13 = var4 == Hand.MAIN_HAND;
         Arm var14 = var13 ? var1.getMainArm() : var1.getMainArm().getOpposite();
         HandEditorScreen.getInstance().updateHandBounds(var14, var8);
      }
   }
}

