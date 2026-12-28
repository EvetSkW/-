package ru.white.mixin;

import com.mojang.renderpearl.api.commands.RenderPass;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.renderer.CloudRenderer;
import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.client.renderer.oit.OitRenderPassProvider;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.white.module.impl.render.ShaderSkyModule;

@Environment(EnvType.CLIENT)
@Mixin({CloudRenderer.class})
public abstract class CloudRendererMixin {
   @Inject(method = {"render"}, at = {@At("HEAD")}, cancellable = true, require = 0)
   private void hideVanillaClouds(CloudStatus status, RenderPass pass, CallbackInfo ci) {
      if (ShaderSkyModule.shouldHideVanillaSky()) {
         ci.cancel();
      }
   }

   @Inject(method = {"renderOit"}, at = {@At("HEAD")}, cancellable = true, require = 0)
   private void hideVanillaCloudsOit(CloudStatus status, OitStage stage, GpuTextureView target, OitRenderPassProvider.Parameters parameters, CallbackInfo ci) {
      if (ShaderSkyModule.shouldHideVanillaSky()) {
         ci.cancel();
      }
   }
}
