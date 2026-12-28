package ru.white.mixin;

import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.world.level.MoonPhase;
import org.joml.Vector3fc;
import org.joml.Vector4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.white.module.impl.render.ShaderSkyModule;
import ru.white.utils.render.CustomSkyShader;

@Environment(EnvType.CLIENT)
@Mixin({SkyRenderer.class})
public abstract class SkyRendererMixin {
   @Inject(
      method = {"render"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/SkyRenderer;renderSkyDisc(Lcom/mojang/renderpearl/api/commands/RenderPass;Lorg/joml/Vector3fc;)V",
         shift = Shift.AFTER
      )},
      require = 0
   )
   private void renderShaderSkyLayer(GpuBufferSlice fog, SkyRenderState state, CallbackInfo ci) {
      ShaderSkyModule module = ShaderSkyModule.getInstance();
      if (module != null && module.isEnabled() && !module.mode.is("Blur")) {
         CustomSkyShader.getInstance().renderCelestialShader();
      }
   }

   @Redirect(
      method = {"render"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/SkyRenderer;renderSunriseAndSunset(Lcom/mojang/renderpearl/api/commands/RenderPass;Lcom/mojang/blaze3d/vertex/PoseStack;FLorg/joml/Vector4fc;)V"
      ),
      require = 0
   )
   private void skipVanillaGlow(SkyRenderer renderer, RenderPass pass, PoseStack pose, float angle, Vector4fc color) {
      if (!ShaderSkyModule.shouldHideVanillaSky()) {
         renderer.renderSunriseAndSunset(pass, pose, angle, color);
      }
   }

   @Redirect(
      method = {"render"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/SkyRenderer;renderSunMoonAndStars(Lcom/mojang/renderpearl/api/commands/RenderPass;Lcom/mojang/blaze3d/vertex/PoseStack;FFFLnet/minecraft/world/level/MoonPhase;FF)V"
      ),
      require = 0
   )
   private void skipVanillaCelestial(
      SkyRenderer renderer,
      RenderPass pass,
      PoseStack pose,
      float sunAngle,
      float moonAngle,
      float starAngle,
      MoonPhase moonPhase,
      float rainBrightness,
      float starBrightness
   ) {
      if (!ShaderSkyModule.shouldHideVanillaSky()) {
         renderer.renderSunMoonAndStars(pass, pose, sunAngle, moonAngle, starAngle, moonPhase, rainBrightness, starBrightness);
      }
   }
}
