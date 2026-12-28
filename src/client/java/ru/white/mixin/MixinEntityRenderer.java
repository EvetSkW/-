package ru.white.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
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
      method = {"render"},
      at = {@At("HEAD")}
   )
   private void onRenderHead(LivingEntityRenderState var1, MatrixStack var2, OrderedRenderCommandQueue var3, CameraRenderState var4, CallbackInfo var5) {
       if (((Object)this) instanceof PlayerEntityRenderer && var1 instanceof PlayerEntityRenderState var7) {
          MinecraftClient var8 = MinecraftClient.getInstance();
          if (var8.player != null && var7.id == var8.player.getId()) {
             var2.push();
             float var9 = CosmeticsModule.getModelScale();
            var2.scale(var9, var9, var9);
            if (CosmeticsModule.isViewerRendering()) {
               PlayerEntityModel var10 = (PlayerEntityModel)this.model;
               var10.head.visible = CosmeticsModule.isViewerPartHead();
               var10.body.visible = CosmeticsModule.isViewerPartBody();
               var10.leftLeg.visible = CosmeticsModule.isViewerPartLegs();
               var10.rightLeg.visible = CosmeticsModule.isViewerPartLegs();
            }
         }
      }
   }

   @ModifyExpressionValue(
      method = {"render"},
      at = {@At(
         value = "FIELD",
         target = "Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;outlineColor:I"
      )}
   )
   private int white$hideVanillaBodyFromEspMask(
      int var1, LivingEntityRenderState var2, MatrixStack var3, OrderedRenderCommandQueue var4, CameraRenderState var5
   ) {
      if (var1 == 0) {
         return var1;
       } else if (((Object)this) instanceof PlayerEntityRenderer && var2 instanceof PlayerEntityRenderState var7) {
         MinecraftClient var8 = MinecraftClient.getInstance();
         if (var8.world == null) {
            return var1;
         } else {
            Entity var9 = var8.world.getEntityById(var7.id);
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
      method = {"render"},
      at = {@At("RETURN")}
   )
   private void onRenderReturn(LivingEntityRenderState var1, MatrixStack var2, OrderedRenderCommandQueue var3, CameraRenderState var4, CallbackInfo var5) {
       if (((Object)this) instanceof PlayerEntityRenderer && var1 instanceof PlayerEntityRenderState var7) {
          MinecraftClient var8 = MinecraftClient.getInstance();
          if (var8.player != null && var7.id == var8.player.getId()) {
             if (CosmeticsModule.isViewerRendering()) {
               PlayerEntityModel var9 = (PlayerEntityModel)this.model;
               var9.head.visible = true;
               var9.body.visible = true;
               var9.leftLeg.visible = true;
               var9.rightLeg.visible = true;
            }

            var2.pop();
         }
      }
   }
}
