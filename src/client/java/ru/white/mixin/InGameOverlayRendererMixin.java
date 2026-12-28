package ru.white.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.white.module.impl.render.GlassHandsModule;
import ru.white.module.impl.render.NoRenderModule;
import ru.white.utils.render.HudPanelDrawer;
import ru.white.utils.render.ScreenBlur;

@Environment(EnvType.CLIENT)
@Mixin({ScreenEffectRenderer.class})
public class InGameOverlayRendererMixin {
   @Inject(
      method = {"submitWater"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private static void beginUnderwaterOverlay(PlayerRenderState.WaterOverlay overlay, PoseStack pose, SubmitNodeCollector collector, CallbackInfo ci) {
      GlassHandsModule module = GlassHandsModule.getInstance();
      if (module != null && module.isEnabled()) {
         ci.cancel();
      } else {
         HudPanelDrawer.MoluchClient.beginWaterOverlay();
         Minecraft minecraft = Minecraft.getInstance();
         if (minecraft != null && minecraft.player != null && minecraft.player.isUnderWater()) {
            ScreenBlur.captureBeforeWater(3);
         }
      }
   }

   @Inject(
      method = {"submitWater"},
      at = {@At("RETURN")}
   )
   private static void endUnderwaterOverlay(PlayerRenderState.WaterOverlay overlay, PoseStack pose, SubmitNodeCollector collector, CallbackInfo ci) {
      HudPanelDrawer.MoluchClient.endWaterOverlay();
   }

   @Inject(
      method = {"submitFire"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private static void renderFireOverlayHook(PoseStack pose, SubmitNodeCollector collector, TextureAtlasSprite sprite, CallbackInfo ci) {
      NoRenderModule module = NoRenderModule.getInstance();
      if (module.isEnabled() && module.ignoreFire.getValue()) {
         ci.cancel();
      }
   }

   @Inject(
      method = {"submitBlockSprite"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private static void renderInWallOverlayHook(
      Identifier identifier,
      float u0,
      float v0,
      float u1,
      float v1,
      PoseStack pose,
      SubmitNodeCollector collector,
      int light,
      CallbackInfo ci
   ) {
      NoRenderModule module = NoRenderModule.getInstance();
      if (module.isEnabled() && module.ignoreZalupa.getValue()) {
         ci.cancel();
      }
   }
}
