package ru.white.mixin;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.FrameGraphBuilder;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.SkyRendering;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.state.SkyRenderState;
import net.minecraft.client.util.ObjectAllocator;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.MoonPhase;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.white.module.impl.render.ShaderSkyModule;
import ru.white.manager.event_impl.WorldRenderEvent;
import ru.white.utils.render.CustomSkyShader;
import ru.white.module.impl.render.NoRenderModule;
import ru.white.module.impl.render.ShaderESP;

@Environment(EnvType.CLIENT)
@Mixin({WorldRenderer.class})
public class WorldRendererMixin {
   @Shadow
   private Framebuffer entityOutlineFramebuffer;

   @Inject(
      method = {"drawEntityOutlinesFramebuffer"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void espCancelOutlineDraw(CallbackInfo var1) {
      ShaderESP var2 = ShaderESP.getInstance();
      if (var2 != null && var2.isEnabled()) {
         var1.cancel();
      }
   }

   @Inject(
      method = {"method_62215"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/render/SkyRendering;renderTopSky(I)V",
         shift = Shift.AFTER
      )},
      require = 0
   )
   private static void renderShaderSkyLayer(GpuBufferSlice var0, SkyRenderState var1, SkyRendering var2, CallbackInfo var3) {
      ShaderSkyModule var4 = ShaderSkyModule.getInstance();
      if (var4 != null && var4.isEnabled() && !var4.mode.is("Blur")) {
         CustomSkyShader.getInstance().renderCelestialShader();
      }
   }

   @Redirect(
      method = {"method_62215"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/render/SkyRendering;renderGlowingSky(Lnet/minecraft/client/util/math/MatrixStack;FI)V"
      ),
      require = 0
   )
   private static void skipVanillaGlow(SkyRendering var0, MatrixStack var1, float var2, int var3) {
      if (!ShaderSkyModule.shouldHideVanillaSky()) {
         var0.renderGlowingSky(var1, var2, var3);
      }
   }

   @Redirect(
      method = {"method_62215"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/render/SkyRendering;renderCelestialBodies(Lnet/minecraft/client/util/math/MatrixStack;FFFLnet/minecraft/world/MoonPhase;FF)V"
      ),
      require = 0
   )
   private static void skipVanillaCelestial(SkyRendering var0, MatrixStack var1, float var2, float var3, float var4, MoonPhase var5, float var6, float var7) {
      if (!ShaderSkyModule.shouldHideVanillaSky()) {
         var0.renderCelestialBodies(var1, var2, var3, var4, var5, var6, var7);
      }
   }

   @Inject(
      method = {"renderClouds"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void hideVanillaClouds(FrameGraphBuilder var1, CloudRenderMode var2, Vec3d var3, long var4, float var6, int var7, float var8, CallbackInfo var9) {
      if (ShaderSkyModule.shouldHideVanillaSky()) {
         var9.cancel();
      }
   }

   @Inject(
      method = {"render"},
      at = {@At("RETURN")}
   )
   private void publishWorldRenderEvent(
      ObjectAllocator var1,
      RenderTickCounter var2,
      boolean var3,
      Camera var4,
      Matrix4f var5,
      Matrix4f var6,
      Matrix4f var7,
      GpuBufferSlice var8,
      Vector4f var9,
      boolean var10,
      CallbackInfo var11
   ) {
      MatrixStack var12 = new MatrixStack();
      Matrix4f var13 = new Matrix4f(var5);
      var12.multiplyPositionMatrix(new Matrix4f(var13));
      new WorldRenderEvent(var12, var2.getTickProgress(true)).hook();
      ShaderESP.getInstance().customFboReference = this.entityOutlineFramebuffer;
      if (ShaderESP.getInstance().isEnabled()) {
         ShaderESP.getInstance().onRender3D();
      }

      ShaderSkyModule var14 = ShaderSkyModule.getInstance();
      if (var14 != null && var14.isEnabled()) {
         CustomSkyShader.getInstance().renderSky();
      }
   }

   @Inject(
      method = {"hasBlindnessOrDarkness"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void onHasBlindnessOrDarkness(Camera var1, CallbackInfoReturnable<Boolean> var2) {
      NoRenderModule var3 = NoRenderModule.getInstance();
      if (var3 != null && var3.isEnabled()) {
         if (var1.getFocusedEntity() instanceof LivingEntity var5) {
            boolean var6 = var5.hasStatusEffect(StatusEffects.BLINDNESS);
            boolean var7 = var5.hasStatusEffect(StatusEffects.DARKNESS);
            if (var3.ignoreZalupa.getValue() && var6 && !var7) {
               var2.setReturnValue(false);
            }

            if (var3.ignoreZalupa.getValue() && var7 && !var6) {
               var2.setReturnValue(false);
            }

            if (var3.ignoreZalupa.getValue()) {
               var2.setReturnValue(false);
            }
         }
      }
   }
}
