package ru.white.mixin;

import ru.white.MoluchClient;
import ru.white.alt.AccountData;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.SplashOverlay;
import net.minecraft.resource.ResourceReload;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.ColorHelper;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix3x2fStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.white.utils.render.font.FontRegistry;
import ru.white.utils.render.DrawUtils;
import ru.white.lang.LanguageManager;
import ru.white.utils.render.ScreenBlur;
import ru.white.utils.render.Render2D;
import ru.white.utils.math.ColorUtils;

@Environment(EnvType.CLIENT)
@Mixin({SplashOverlay.class})
public abstract class SplashOverlayMixin {
   @Shadow
   @Final
   private MinecraftClient client;
   @Shadow
   @Final
   private ResourceReload reload;
   @Shadow
   @Final
   private boolean reloading;
   @Shadow
   private float progress;
   @Shadow
   private long reloadCompleteTime;
   @Shadow
   private long reloadStartTime;
   @Unique
   private static final int NIGHTIX_BG = 658964;
   @Unique
   private static final Identifier MENU_BG = Identifier.of("client", "textures/frame/menu.png");
   @Unique
   private long nightixStart = -1L;

   @Unique
   private static int withAlpha(int var0, int var1) {
      return var0 & 16777215 | var1 << 24;
   }

   @Inject(
      method = {"render"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void nightixRender(DrawContext var1, int var2, int var3, float var4, CallbackInfo var5) {
      int var6 = var1.getScaledWindowWidth();
      int var7 = var1.getScaledWindowHeight();
      long var8 = Util.getMeasuringTimeMs();
      if (this.nightixStart == -1L) {
         this.nightixStart = var8;
      }

      if (this.reloading && this.reloadStartTime == -1L) {
         this.reloadStartTime = var8;
      }

      float var10 = this.reloadCompleteTime > -1L ? (float)(var8 - this.reloadCompleteTime) / 1000.0F : -1.0F;
      float var11 = this.reloadStartTime > -1L ? (float)(var8 - this.reloadStartTime) / 500.0F : -1.0F;
      float var12;
      if (var10 >= 1.0F) {
         if (this.client.currentScreen != null) {
            this.client.currentScreen.renderWithTooltip(var1, 0, 0, var4);
         } else {
            this.client.inGameHud.renderDeferredSubtitles();
         }

         var1.createNewRootLayer();
         var12 = 1.0F - MathHelper.clamp(var10 - 1.0F, 0.0F, 1.0F);
      } else if (this.reloading) {
         if (this.client.currentScreen != null && var11 < 1.0F) {
            this.client.currentScreen.renderWithTooltip(var1, var2, var3, var4);
         } else {
            this.client.inGameHud.renderDeferredSubtitles();
         }

         var1.createNewRootLayer();
         var12 = MathHelper.clamp(var11, 0.0F, 1.0F);
      } else {
         RenderSystem.getDevice().createCommandEncoder().clearColorTexture(this.client.getFramebuffer().getColorAttachment(), -16118252);
         var12 = 1.0F;
      }

      float var13 = this.reload.getProgress();
      this.progress = MathHelper.clamp(this.progress * 0.95F + var13 * 0.050000012F, 0.0F, 1.0F);
      boolean var14 = false;

      try {
         var14 = this.drawNightix(var1, var12, var8);
      } catch (Throwable var16) {
         var14 = false;
      }

      if (!var14) {
         this.drawFallback(var1, var6, var7, var12);
      }

      if (var10 >= 2.0F) {
         this.client.setOverlay(null);
      }

      var5.cancel();
   }

   @Unique
   private boolean drawNightix(DrawContext var1, float var2, long var3) {
      double var5 = (double)this.client.getWindow().getScaleFactor();
      if (var5 <= 0.0) {
         return false;
      } else {
         float var7 = 2.0F / (float)var5;
         int var8 = (int)((float)this.client.getWindow().getScaledWidth() / var7);
         int var9 = (int)((float)this.client.getWindow().getScaledHeight() / var7);
         if (var8 > 0 && var9 > 0) {
            float var10 = MathHelper.clamp((float)(var3 - this.nightixStart) / 600.0F, 0.0F, 1.0F);
            float var11 = 1.0F - (1.0F - var10) * (1.0F - var10) * (1.0F - var10);
            float var12 = MathHelper.clamp(var2 * var11, 0.0F, 1.0F);
            if (var12 <= 0.01F) {
               return true;
            } else {
               float var13 = (float)var3 / 1000.0F;
               float var14 = 1.0F + 0.03F * (float)Math.sin((double)(var13 * 2.0F));
               float var15 = 2.0F * (float)Math.sin((double)(var13 * 1.3F));
               float var16 = (1.0F - var11) * 14.0F;
               var1.getMatrices().pushMatrix();
               Render2D.beginOverlay();
               ru.white.utils.render.RenderUtils.rect(0.0F, 0.0F, (float)var8, (float)var9, ColorUtils.getColor(0, var12));
               ru.white.utils.render.RenderUtils.texture(
                  MENU_BG, 0.0F, 0.0F, (float)var8, (float)var9, ColorUtils.getColor(255, var12)
               );
               ru.white.utils.render.RenderUtils.rect(0.0F, 0.0F, (float)var8, (float)var9, ColorUtils.getColor(0, var12 * 0.2F));
               ScreenBlur.capture(2);
               float var17 = (float)var8 / 2.0F;
               float var18 = (float)var9 / 2.0F - 18.0F + var15 + var16;
               FontRegistry.sf_medium
                  .drawCentered("a", var17 + 0.25F, var18 + 0.25F, 40.0F * var14, ColorUtils.getColor(138, 161, 186, var12 * 0.9F));
               FontRegistry.sf_medium
                  .drawCentered("a", var17, var18, 39.0F * var14, ColorUtils.getColor(175, 199, 230, var12));
               FontRegistry.sf_bold
                  .drawCentered("SkuikDLC", var17, var18 + 34.0F, 24.0F, ColorUtils.getColor(255, var12));
               int var19 = (int)(var3 / 400L % 4L);
               String var20 = "загрузка ресурсов" + ".".repeat(var19);
               FontRegistry.sf_regular
                  .drawCentered(var20, var17, var18 + 68.0F, 9.0F, ColorUtils.getColor(154, 164, 184, var12 * 0.85F));
               this.drawBarBranded(var8, var9, var12, var13);
               FontRegistry.sf_bold
                  .drawCentered(
                     LanguageManager.pick("SkuikDLC · 2026 · Все права защищены", "SkuikDLC · 2026 · All rights reserved"),
                     var17,
                     (float)var9 - 22.0F,
                     8.0F,
                     ColorUtils.getColor(255, var12 * 0.12F)
                  );
               Render2D.endOverlay();
               var1.getMatrices().popMatrix();
               return true;
            }
         } else {
            return false;
         }
      }
   }

   @Unique
   private void drawBarBranded(int var1, int var2, float var3, float var4) {
      float var5 = Math.min((float)var1 * 0.36F, 280.0F);
      float var6 = 4.0F;
      float var7 = (float)var1 / 2.0F - var5 / 2.0F;
      float var8 = (float)var2 * 0.74F;
      ru.white.utils.render.RenderUtils.rect(var7, var8, var5, var6, ColorUtils.getColor(35, 42, 58, var3 * 0.85F), var6 / 2.0F);
      float var9 = var5 * this.progress;
      if (var9 > 0.5F) {
         ru.white.utils.render.RenderUtils.rect(var7, var8, var9, var6, ColorUtils.getColor(125, 145, 244, var3), var6 / 2.0F);
         float var10 = var4 * 0.6F % 1.0F;
         float var11 = var7 + var10 * var9;
         ru.white.utils.render.RenderUtils.rect(
            var11 - 6.0F, var8, 12.0F, var6, ColorUtils.getColor(210, 220, 255, var3 * 0.35F), var6 / 2.0F
         );
      }

      String var12 = (int)(this.progress * 100.0F) + "%";
      FontRegistry.sf_bold
         .draw(var12, var7 + var5 + 8.0F, var8 - 2.5F, 8.0F, ColorUtils.getColor(220, 226, 240, var3));
   }

   @Unique
   private void drawFallback(DrawContext var1, int var2, int var3, float var4) {
      int var5 = MathHelper.ceil(MathHelper.clamp(var4, 0.0F, 1.0F) * 255.0F);
      if (var5 > 4) {
         var1.fill(0, 0, var2, var3, withAlpha(658964, var5));
         TextRenderer var6 = this.client.textRenderer;
         Matrix3x2fStack var7 = var1.getMatrices();
         String var8 = "SKUIKDLC";
         float var9 = 4.0F;
         var7.pushMatrix();
         var7.scale(var9, var9);
         float var10 = (float)var2 / 2.0F / var9;
         float var11 = ((float)var3 / 2.0F - 26.0F) / var9;
         float var12 = (float)var6.getWidth(var8) / 2.0F;
         var1.drawText(var6, var8, (int)(var10 - var12), (int)var11, withAlpha(8229364, var5), false);
         var7.popMatrix();
         int var13 = (int)Math.min((float)var2 * 0.5F, 320.0F);
         int var14 = var2 / 2 - var13 / 2;
         int var15 = (int)((float)var3 * 0.78F);
         var1.fill(var14, var15, var14 + var13, var15 + 4, withAlpha(2304570, (int)((float)var5 * 0.85F)));
         int var16 = MathHelper.ceil((float)(var13 - 2) * this.progress);
         var1.fill(var14 + 1, var15 + 1, var14 + 1 + var16, var15 + 3, withAlpha(8229364, var5));
         String var17 = (int)(this.progress * 100.0F) + "%";
         var1.drawText(var6, var17, var14 + var13 + 8, var15 - 2, ColorHelper.getArgb(var5, 220, 226, 240), false);
      }
   }
}
