package ru.white.mixin;

import ru.white.MoluchClient;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.InGameOverlayRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.white.module.impl.render.NoRenderModule;
import ru.white.utils.render.ScreenBlur;
import ru.white.utils.render.HudPanelDrawer;
import ru.white.module.impl.render.GlassHandsModule;

@Environment(EnvType.CLIENT)
@Mixin({InGameOverlayRenderer.class})
public class InGameOverlayRendererMixin {
   @Inject(
      method = {"renderUnderwaterOverlay"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private static void beginUnderwaterOverlay(MinecraftClient var0, MatrixStack var1, VertexConsumerProvider var2, CallbackInfo var3) {
      GlassHandsModule var4 = GlassHandsModule.getInstance();
      if (var4 != null && var4.isEnabled()) {
         var3.cancel();
      } else {
         HudPanelDrawer.MoluchClient.beginWaterOverlay();
         if (var0 != null && var0.player != null && var0.player.isSubmergedInWater()) {
            ScreenBlur.captureBeforeWater(3);
         }
      }
   }

   @Inject(
      method = {"renderUnderwaterOverlay"},
      at = {@At("RETURN")}
   )
   private static void endUnderwaterOverlay(MinecraftClient var0, MatrixStack var1, VertexConsumerProvider var2, CallbackInfo var3) {
      HudPanelDrawer.MoluchClient.endWaterOverlay();
   }

   @Inject(
      method = {"renderFireOverlay"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private static void renderFireOverlayHook(MatrixStack var0, VertexConsumerProvider var1, Sprite var2, CallbackInfo var3) {
      NoRenderModule var4 = NoRenderModule.getInstance();
      if (var4.isEnabled() && var4.ignoreFire.getValue()) {
         var3.cancel();
      }
   }

   @Inject(
      method = {"renderInWallOverlay"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private static void renderInWallOverlayHook(Sprite var0, MatrixStack var1, VertexConsumerProvider var2, CallbackInfo var3) {
      NoRenderModule var4 = NoRenderModule.getInstance();
      if (var4.isEnabled() && var4.ignoreZalupa.getValue()) {
         var3.cancel();
      }
   }
}

