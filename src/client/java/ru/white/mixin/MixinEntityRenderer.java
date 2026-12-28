package ru.white.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.white.module.impl.render.CosmeticsModule;
import ru.white.module.impl.render.ShaderESP;

@Environment(EnvType.CLIENT)
@Mixin({LivingEntityRenderer.class})
public class MixinEntityRenderer {
   @Shadow
   protected EntityModel<?> model;

   @Inject(
      method = {"submit"},
      at = {@At("HEAD")}
   )
   private void onRenderHead(LivingEntityRenderState var1, PoseStack var2, SubmitNodeCollector var3, CameraRenderState var4, CallbackInfo var5) {
       if (((Object)this) instanceof AvatarRenderer && var1 instanceof AvatarRenderState var7) {
          Minecraft var8 = Minecraft.getInstance();
          if (var8.player != null && var7.id == var8.player.getId()) {
             var2.pushPose();
             float var9 = CosmeticsModule.getModelScale();
            var2.scale(var9, var9, var9);
            if (CosmeticsModule.isViewerRendering()) {
               PlayerModel var10 = (PlayerModel)this.model;
               var10.head.visible = CosmeticsModule.isViewerPartHead();
               var10.body.visible = CosmeticsModule.isViewerPartBody();
               var10.leftLeg.visible = CosmeticsModule.isViewerPartLegs();
               var10.rightLeg.visible = CosmeticsModule.isViewerPartLegs();
            }
         }
      }
   }

   @ModifyExpressionValue(
      method = {"submit"},
      at = {@At(
         value = "FIELD",
         target = "Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;outlineColor:I"
      )}
   )
   private int white$hideVanillaBodyFromEspMask(
      int var1, LivingEntityRenderState var2, PoseStack var3, SubmitNodeCollector var4, CameraRenderState var5
   ) {
      if (var1 == 0) {
         return var1;
       } else if (((Object)this) instanceof AvatarRenderer && var2 instanceof AvatarRenderState var7) {
         Minecraft var8 = Minecraft.getInstance();
         if (var8.level == null) {
            return var1;
         } else {
            Entity var9 = var8.level.getEntity(var7.id);
            if (var9 == null) {
               return var1;
            } else {
               return ShaderESP.shouldSuppressVanillaOutline(var9) ? 0 : var1;
            }
         }
      } else {
         return var1;
      }
   }

   @Inject(
      method = {"submit"},
      at = {@At("RETURN")}
   )
   private void onRenderReturn(LivingEntityRenderState var1, PoseStack var2, SubmitNodeCollector var3, CameraRenderState var4, CallbackInfo var5) {
       if (((Object)this) instanceof AvatarRenderer && var1 instanceof AvatarRenderState var7) {
          Minecraft var8 = Minecraft.getInstance();
          if (var8.player != null && var7.id == var8.player.getId()) {
             if (CosmeticsModule.isViewerRendering()) {
               PlayerModel var9 = (PlayerModel)this.model;
               var9.head.visible = true;
               var9.body.visible = true;
               var9.leftLeg.visible = true;
               var9.rightLeg.visible = true;
            }

            var2.popPose();
         }
      }
   }
}
