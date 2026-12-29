package ru.white.utils.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.renderpearl.api.GpuFormat;
import java.util.Optional;
import java.util.OptionalInt;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Environment(EnvType.CLIENT)
public class GlassHandsRenderer {
   private static final Logger LOGGER = LoggerFactory.getLogger("client/GlassHandsRenderer");
   private static GlassHandsRenderer instance;
   private final Minecraft client;
   private KawaseBlurPipeline kawaseBlur;
   private GlassCompositeRenderer glassComposite;
   private MaskDiffRenderer maskDiff;
   private KawaseOutlineRenderer glassOutline;
   private BurnGlowRenderer burningHands;
   private GpuTexture sceneBeforeTexture;
   private GpuTextureView sceneBeforeTextureView;
   private GpuTexture sceneAfterTexture;
   private GpuTextureView sceneAfterTextureView;
   private GpuTexture depthBeforeTexture;
   private GpuTextureView depthBeforeTextureView;
   private GpuTexture depthAfterTexture;
   private GpuTextureView depthAfterTextureView;
   private GpuTexture maskTexture;
   private GpuTextureView maskTextureView;
   private GpuTexture burnGlowTexture;
   private GpuTextureView burnGlowTextureView;
   private final GpuTexture[] burnTrailTextures = new GpuTexture[2];
   private final GpuTextureView[] burnTrailTextureViews = new GpuTextureView[2];
   private int burnTrailIndex = 0;
   private int lastWidth = 0;
   private int lastHeight = 0;
   private boolean capturing = false;
   private boolean maskReady = false;
   private boolean effectDrawnThisFrame = false;
   private boolean keepHandsResult = false;
   private boolean enabled = false;
   private boolean initialized = false;
   private boolean blurEnabled = true;
   private float blurRadius = 6.0F;
   private int blurIterations = 4;
   private float saturation = 1.0F;
   private boolean reflect = true;
   private int tintColor = 0;
   private float tintIntensity = 0.1F;
   private float edgeGlowIntensity = 0.3F;
   private float edgeSoftness = 0.0F;
   private float iceIntensity = 0.0F;
   private float frostScale = 18.0F;
   private float crackIntensity = 0.5F;
   private float smokeAmount = 0.0F;
   private float smokeScale = 6.0F;
   private float smokeSpeed = 0.25F;
   private float smokeReach = 40.0F;
   private boolean fireEnabled = false;
   private float fireRadius = 15.0F;
   private float fireStrength = 1.18F;
   private float fireSpeed = 1.1F;
   private float fireHeight = 28.0F;
   private float fireDecay = 0.94F;
   private float fireTrailStrength = 1.16F;
   private int fireColor = 16744486;
   private float fireColorMix = 0.0F;
   private boolean fireFillMode = false;
   private boolean outlineEnabled = true;
   private float outlineGlowStrength = 20.0F;
   private int outlineColor = -1;
   private int outlineColorFill = -1;
   private int outlineWidth = 1;
   private int outlineGlowMode = 2;
   private boolean outlineUseItemColor = false;

   public GlassHandsRenderer() {
      this.client = Minecraft.getInstance();
      instance = this;
   }

   public static GlassHandsRenderer getInstance() {
      if (instance == null) {
         instance = new GlassHandsRenderer();
      }

      return instance;
   }

   public static void resetInstance() {
      if (instance != null) {
         instance.close();
         instance.initialized = false;
      }
   }

   private void ensureInitialized() {
      if (!this.initialized) {
         if (this.kawaseBlur != null) {
            this.kawaseBlur.close();
         }

         if (this.glassComposite != null) {
            this.glassComposite.close();
         }

         if (this.maskDiff != null) {
            this.maskDiff.close();
         }

         if (this.glassOutline != null) {
            this.glassOutline.close();
         }

         if (this.burningHands != null) {
            this.burningHands.close();
         }

         this.kawaseBlur = new KawaseBlurPipeline();
         this.glassComposite = new GlassCompositeRenderer();
         this.maskDiff = new MaskDiffRenderer();
         this.glassOutline = new KawaseOutlineRenderer();
         this.burningHands = new BurnGlowRenderer();
         this.lastWidth = 0;
         this.lastHeight = 0;
         this.initialized = true;
      }
   }

   public void setEnabled(boolean var1) {
      this.enabled = var1;
      if (var1) {
         this.ensureInitialized();
      }
   }

   public boolean isEnabled() {
      return this.enabled;
   }

   public void setBlurEnabled(boolean var1) {
      this.blurEnabled = var1;
   }

   public void setBlurRadius(float var1) {
      this.blurRadius = var1;
   }

   public void setBlurIterations(int var1) {
      this.blurIterations = Math.max(1, Math.min(8, var1));
   }

   public void setSaturation(float var1) {
      this.saturation = var1;
   }

   public void setReflect(boolean var1) {
      this.reflect = var1;
   }

   public void setTintColor(int var1) {
      this.tintColor = var1;
   }

   public void setTintIntensity(float var1) {
      this.tintIntensity = var1;
   }

   public void setEdgeGlowIntensity(float var1) {
      this.edgeGlowIntensity = var1;
   }

   public void setEdgeSoftness(float var1) {
      this.edgeSoftness = Math.max(0.0F, var1);
   }

   public void setIceIntensity(float var1) {
      this.iceIntensity = var1;
   }

   public void setFrostScale(float var1) {
      this.frostScale = var1;
   }

   public void setCrackIntensity(float var1) {
      this.crackIntensity = var1;
   }

   public void setSmokeAmount(float var1) {
      this.smokeAmount = var1;
   }

   public void setSmokeScale(float var1) {
      this.smokeScale = var1;
   }

   public void setSmokeSpeed(float var1) {
      this.smokeSpeed = var1;
   }

   public void setSmokeReach(float var1) {
      this.smokeReach = var1;
   }

   public void setFireEnabled(boolean var1) {
      this.fireEnabled = var1;
   }

   public void setFireRadius(float var1) {
      this.fireRadius = var1;
   }

   public void setFireStrength(float var1) {
      this.fireStrength = var1;
   }

   public void setFireSpeed(float var1) {
      this.fireSpeed = var1;
   }

   public void setFireHeight(float var1) {
      this.fireHeight = var1;
   }

   public void setFireTrailStrength(float var1) {
      this.fireTrailStrength = var1;
   }

   public void setFireColor(int var1) {
      this.fireColor = var1;
   }

   public void setFireColorMix(float var1) {
      this.fireColorMix = var1;
   }

   public void setFireFillMode(boolean var1) {
      this.fireFillMode = var1;
   }

   public void setOutlineEnabled(boolean var1) {
      this.outlineEnabled = var1;
   }

   public void setOutlineGlowStrength(float var1) {
      this.outlineGlowStrength = var1;
   }

   public void setOutlineColor(int var1) {
      this.outlineColor = var1;
      this.outlineColorFill = var1;
   }

   public void setOutlineFillColor(int var1) {
      this.outlineColorFill = var1;
   }

   public void setKeepHandsResult(boolean var1) {
      this.keepHandsResult = var1;
   }

   public void setOutlineWidth(int var1) {
      this.outlineWidth = var1;
   }

   public void setOutlineGlowMode(int var1) {
      this.outlineGlowMode = var1;
   }

   public void setOutlineUseItemColor(boolean var1) {
      this.outlineUseItemColor = var1;
   }

   public void setShimmerEnabled(boolean var1) {
      if (this.glassOutline != null) {
         this.glassOutline.setShimmerEnabled(var1);
      }
   }

   public void setShimmerWidth(float var1) {
      if (this.glassOutline != null) {
         this.glassOutline.setShimmerWidth(var1);
      }
   }

   public void setShimmerPeriodSec(float var1) {
      if (this.glassOutline != null) {
         this.glassOutline.setShimmerPeriodSec(var1);
      }
   }

   private void ensureTextures(int var1, int var2) {
      if (var1 != this.lastWidth || var2 != this.lastHeight || this.sceneBeforeTexture == null) {
         int var3 = this.lastWidth;
         int var4 = this.lastHeight;
         LOGGER.info("[GlassHands] ensureTextures {}x{} (prev {}x{})", new Object[]{var1, var2, var3, var4});
         this.cleanupTextures();
         this.sceneBeforeTexture = RenderSystem.getDevice().createTexture(() -> "minecraft:glass_scene_before", 13, GpuFormat.RGBA8_UNORM, var1, var2, 1, 1);
         this.sceneBeforeTextureView = RenderSystem.getDevice().createTextureView(this.sceneBeforeTexture);
         this.sceneAfterTexture = RenderSystem.getDevice().createTexture(() -> "minecraft:glass_scene_after", 13, GpuFormat.RGBA8_UNORM, var1, var2, 1, 1);
         this.sceneAfterTextureView = RenderSystem.getDevice().createTextureView(this.sceneAfterTexture);
         this.depthBeforeTexture = RenderSystem.getDevice().createTexture(() -> "minecraft:glass_depth_before", 13, GpuFormat.D32_FLOAT, var1, var2, 1, 1);
         this.depthBeforeTextureView = RenderSystem.getDevice().createTextureView(this.depthBeforeTexture);
         this.depthAfterTexture = RenderSystem.getDevice().createTexture(() -> "minecraft:glass_depth_after", 13, GpuFormat.D32_FLOAT, var1, var2, 1, 1);
         this.depthAfterTextureView = RenderSystem.getDevice().createTextureView(this.depthAfterTexture);
         this.maskTexture = RenderSystem.getDevice().createTexture(() -> "minecraft:glass_mask", 13, GpuFormat.RGBA8_UNORM, var1, var2, 1, 1);
         this.maskTextureView = RenderSystem.getDevice().createTextureView(this.maskTexture);
         this.burnGlowTexture = RenderSystem.getDevice().createTexture(() -> "minecraft:burn_glow", 13, GpuFormat.RGBA8_UNORM, var1, var2, 1, 1);
         this.burnGlowTextureView = RenderSystem.getDevice().createTextureView(this.burnGlowTexture);

         for (int var5 = 0; var5 < 2; var5++) {
            int var6 = var5;
            this.burnTrailTextures[var5] = RenderSystem.getDevice()
               .createTexture(() -> "minecraft:burn_trail_" + var6, 13, GpuFormat.RGBA8_UNORM, var1, var2, 1, 1);
            this.burnTrailTextureViews[var5] = RenderSystem.getDevice().createTextureView(this.burnTrailTextures[var5]);
            CommandEncoder var7 = RenderSystem.getDevice().createCommandEncoder();
            RenderPass var8 = var7.createRenderPass(() -> "minecraft:burn_trail_clear", this.burnTrailTextureViews[var5], Optional.of(new org.joml.Vector4f(0.0F, 0.0F, 0.0F, 0.0F)));
            if (var8 != null) {
               var8.close();
            }
         }

         this.burnTrailIndex = 0;
         this.lastWidth = var1;
         this.lastHeight = var2;
         LOGGER.info("[GlassHands] textures (re)created at {}x{}", var1, var2);
      }
   }

   private void cleanupTextures() {
      if (this.sceneBeforeTextureView != null) {
         this.sceneBeforeTextureView.close();
         this.sceneBeforeTextureView = null;
      }

      if (this.sceneBeforeTexture != null) {
         this.sceneBeforeTexture.close();
         this.sceneBeforeTexture = null;
      }

      if (this.sceneAfterTextureView != null) {
         this.sceneAfterTextureView.close();
         this.sceneAfterTextureView = null;
      }

      if (this.sceneAfterTexture != null) {
         this.sceneAfterTexture.close();
         this.sceneAfterTexture = null;
      }

      if (this.depthBeforeTextureView != null) {
         this.depthBeforeTextureView.close();
         this.depthBeforeTextureView = null;
      }

      if (this.depthBeforeTexture != null) {
         this.depthBeforeTexture.close();
         this.depthBeforeTexture = null;
      }

      if (this.depthAfterTextureView != null) {
         this.depthAfterTextureView.close();
         this.depthAfterTextureView = null;
      }

      if (this.depthAfterTexture != null) {
         this.depthAfterTexture.close();
         this.depthAfterTexture = null;
      }

      if (this.maskTextureView != null) {
         this.maskTextureView.close();
         this.maskTextureView = null;
      }

      if (this.maskTexture != null) {
         this.maskTexture.close();
         this.maskTexture = null;
      }

      if (this.burnGlowTextureView != null) {
         this.burnGlowTextureView.close();
         this.burnGlowTextureView = null;
      }

      if (this.burnGlowTexture != null) {
         this.burnGlowTexture.close();
         this.burnGlowTexture = null;
      }

      for (int var1 = 0; var1 < 2; var1++) {
         if (this.burnTrailTextureViews[var1] != null) {
            this.burnTrailTextureViews[var1].close();
            this.burnTrailTextureViews[var1] = null;
         }

         if (this.burnTrailTextures[var1] != null) {
            this.burnTrailTextures[var1].close();
            this.burnTrailTextures[var1] = null;
         }
      }
   }

   public void captureSceneBeforeHands() {
      if (!this.enabled) {
         LOGGER.warn("[GlassHands] captureSceneBeforeHands skipped: renderer disabled | enabled={}", this.enabled);
      } else {
         this.ensureInitialized();
         RenderTarget var1 = this.client.gameRenderer.mainRenderTarget();
         if (var1 != null && var1.getColorTexture() != null) {
            int var2 = var1.width;
            int var3 = var1.height;
            this.ensureTextures(var2, var3);
            CommandEncoder var4 = RenderSystem.getDevice().createCommandEncoder();
            var4.copyTextureToTexture(var1.getColorTexture(), this.sceneBeforeTexture, 0, 0, 0, 0, 0, var2, var3);
            if (var1.getDepthTexture() != null) {
               var4.copyTextureToTexture(var1.getDepthTexture(), this.depthBeforeTexture, 0, 0, 0, 0, 0, var2, var3);
            }

            this.capturing = true;
         } else {
            LOGGER.warn("[GlassHands] captureSceneBeforeHands skipped: fb={} color={}", var1 != null, var1 != null && var1.getColorTexture() != null);
         }
      }
   }

   public void captureSceneAfterHands() {
      if (this.enabled && this.capturing) {
         RenderTarget var1 = this.client.gameRenderer.mainRenderTarget();
         if (var1 != null && var1.getColorTexture() != null) {
            CommandEncoder var2 = RenderSystem.getDevice().createCommandEncoder();
            var2.copyTextureToTexture(var1.getColorTexture(), this.sceneAfterTexture, 0, 0, 0, 0, 0, this.lastWidth, this.lastHeight);
            if (var1.getDepthTexture() != null) {
               var2.copyTextureToTexture(var1.getDepthTexture(), this.depthAfterTexture, 0, 0, 0, 0, 0, this.lastWidth, this.lastHeight);
            }
         } else {
            LOGGER.warn("[GlassHands] captureSceneAfterHands skipped: fb={} color={}", var1 != null, var1 != null && var1.getColorTexture() != null);
         }
      } else {
         LOGGER.warn("[GlassHands] captureSceneAfterHands skipped: enabled={} capturing={}", this.enabled, this.capturing);
      }
   }

   public void renderGlassEffect() {
      if (this.enabled && this.capturing) {
         RenderTarget var1 = this.client.gameRenderer.mainRenderTarget();
         if (var1 != null && var1.getColorTexture() != null) {
            this.maskDiff
               .createMask(
                  this.maskTextureView,
                  this.sceneBeforeTextureView,
                  this.sceneAfterTextureView,
                  this.depthBeforeTextureView,
                  this.depthAfterTextureView,
                  this.lastWidth,
                  this.lastHeight
               );
            this.maskReady = true;
            this.applyEffectLayers(var1);
            if (this.sceneAfterTexture != null) {
               RenderSystem.getDevice()
                  .createCommandEncoder()
                  .copyTextureToTexture(var1.getColorTexture(), this.sceneAfterTexture, 0, 0, 0, 0, 0, this.lastWidth, this.lastHeight);
            }

            this.capturing = false;
            this.effectDrawnThisFrame = true;
         } else {
            this.capturing = false;
         }
      }
   }

   public void reapplyGlassEffect() {
      if (this.enabled && this.effectDrawnThisFrame) {
         this.effectDrawnThisFrame = false;
         RenderTarget var1 = this.client.gameRenderer.mainRenderTarget();
         if (var1 != null
            && var1.getColorTexture() != null
            && this.sceneBeforeTextureView != null
            && this.sceneAfterTextureView != null
            && this.maskTextureView != null) {
            this.maskDiff
               .createMask(
                  this.maskTextureView,
                  this.sceneBeforeTextureView,
                  this.sceneAfterTextureView,
                  this.depthBeforeTextureView,
                  this.depthAfterTextureView,
                  this.lastWidth,
                  this.lastHeight
               );
            this.applyEffectLayers(var1);
         }
      }
   }

   private void applyEffectLayers(RenderTarget var1) {
      boolean var2 = this.iceIntensity > 0.001F;
      boolean var3 = this.smokeAmount > 0.001F;
      if (!this.blurEnabled && !var2 && !var3) {
         LOGGER.warn(
            "[GlassHands] COMPOSITE SKIPPED: no active effect | blurEnabled={} iceActive={} smokeActive={}", new Object[]{this.blurEnabled, var2, var3}
         );
      } else {
         GpuTextureView var4;
         if (this.blurEnabled) {
            var4 = this.kawaseBlur
               .blur(this.sceneBeforeTexture, this.sceneBeforeTextureView, this.lastWidth, this.lastHeight, this.blurIterations, this.blurRadius);
         } else {
            var4 = this.sceneBeforeTextureView;
         }

         if (var4 == null) {
            LOGGER.warn(
               "[GlassHands] COMPOSITE SKIPPED: kawase blur returned null | blurEnabled={} blurIterations={} blurRadius={} iceActive={} iceIntensity={} smokeActive={} smokeAmount={} | size={}x{}",
               new Object[]{
                  this.blurEnabled, this.blurIterations, this.blurRadius, var2, this.iceIntensity, var3, this.smokeAmount, this.lastWidth, this.lastHeight
               }
            );
            return;
         }

         float var5 = this.blurEnabled ? this.saturation : 1.0F;
         int var6 = this.blurEnabled ? this.tintColor : 0;
         float var7 = this.blurEnabled ? this.tintIntensity : 0.0F;
         this.glassComposite
            .composite(
               var1.getColorTextureView(),
               this.sceneBeforeTextureView,
               var4,
               this.maskTextureView,
               this.lastWidth,
               this.lastHeight,
               var5,
               this.reflect,
               var6,
               var7,
               0.0F,
               this.edgeSoftness,
               this.iceIntensity,
               this.frostScale,
               this.crackIntensity,
               this.smokeAmount,
               this.smokeScale,
               this.smokeSpeed,
               this.smokeReach
            );
      }

      if (this.outlineEnabled) {
         this.glassOutline
            .renderOutline(
               this.maskTextureView,
               var1.getColorTextureView(),
               this.lastWidth,
               this.lastHeight,
               this.outlineGlowStrength,
               this.outlineWidth,
               this.outlineGlowMode,
               this.outlineColor,
               this.outlineColorFill,
               this.sceneAfterTextureView,
               this.outlineUseItemColor
            );
      }

      if (this.fireEnabled) {
         this.burningHands
            .updateUniforms(
               this.lastWidth,
               this.lastHeight,
               this.fireFillMode,
               this.fireRadius,
               this.fireStrength,
               this.fireSpeed,
               this.fireColorMix,
               this.fireDecay,
               this.fireHeight,
               this.fireSpeed,
               this.fireTrailStrength,
               this.fireColor,
               this.fireStrength
            );
         this.burningHands.renderGlow(this.burnGlowTextureView, this.sceneAfterTextureView, this.maskTextureView);
         int var8 = this.burnTrailIndex;
         int var9 = 1 - this.burnTrailIndex;
         this.burningHands
            .renderTrail(
               this.burnTrailTextureViews[var9], this.burnTrailTextureViews[var8], this.burnGlowTextureView, this.sceneAfterTextureView, this.maskTextureView
            );
         this.burnTrailIndex = var9;
         this.burningHands.composite(var1.getColorTextureView(), this.maskTextureView, this.burnGlowTextureView, this.burnTrailTextureViews[var9]);
      }
   }

   public void restoreHandsAfterOverlay() {
      if (this.enabled
         && this.maskReady
         && this.sceneBeforeTexture != null
         && this.sceneAfterTextureView != null
         && this.maskTextureView != null
         && this.glassComposite != null) {
         RenderTarget var1 = this.client.gameRenderer.mainRenderTarget();
         if (var1 != null && var1.getColorTexture() != null && var1.getColorTextureView() != null) {
            RenderBatchManager.flushPending();
            CommandEncoder var2 = RenderSystem.getDevice().createCommandEncoder();
            var2.copyTextureToTexture(var1.getColorTexture(), this.sceneBeforeTexture, 0, 0, 0, 0, 0, this.lastWidth, this.lastHeight);
            this.glassComposite
               .composite(
                  var1.getColorTextureView(),
                  this.sceneBeforeTextureView,
                  this.sceneAfterTextureView,
                  this.maskTextureView,
                  this.lastWidth,
                  this.lastHeight,
                  1.0F,
                  false,
                  0,
                  0.0F,
                  0.0F,
                  this.edgeSoftness,
                  0.0F,
                  this.frostScale,
                  0.0F,
                  0.0F,
                  this.smokeScale,
                  this.smokeSpeed,
                  this.smokeReach
               );
            if (this.outlineEnabled && this.glassOutline != null) {
               this.glassOutline
                  .renderOutline(
                     this.maskTextureView,
                     var1.getColorTextureView(),
                     this.lastWidth,
                     this.lastHeight,
                     this.outlineGlowStrength,
                     this.outlineWidth,
                     this.outlineGlowMode,
                     this.outlineColor,
                     this.outlineColorFill,
                     this.sceneAfterTextureView,
                     this.outlineUseItemColor
                  );
            }

            this.maskReady = false;
         } else {
            this.maskReady = false;
         }
      }
   }

   public boolean isCapturing() {
      return this.capturing;
   }

   public void invalidate() {
      this.cleanupTextures();
      if (this.kawaseBlur != null) {
         this.kawaseBlur.close();
      }

      if (this.glassComposite != null) {
         this.glassComposite.close();
      }

      if (this.maskDiff != null) {
         this.maskDiff.close();
      }

      if (this.glassOutline != null) {
         this.glassOutline.close();
      }

      if (this.burningHands != null) {
         this.burningHands.close();
      }

      this.kawaseBlur = null;
      this.glassComposite = null;
      this.maskDiff = null;
      this.glassOutline = null;
      this.burningHands = null;
      this.lastWidth = 0;
      this.lastHeight = 0;
      this.initialized = false;
      this.capturing = false;
   }

   public void close() {
      this.cleanupTextures();
      if (this.kawaseBlur != null) {
         this.kawaseBlur.close();
         this.kawaseBlur = null;
      }

      if (this.glassComposite != null) {
         this.glassComposite.close();
         this.glassComposite = null;
      }

      if (this.maskDiff != null) {
         this.maskDiff.close();
         this.maskDiff = null;
      }

      if (this.glassOutline != null) {
         this.glassOutline.close();
         this.glassOutline = null;
      }

      if (this.burningHands != null) {
         this.burningHands.close();
         this.burningHands = null;
      }

      this.lastWidth = 0;
      this.lastHeight = 0;
      this.initialized = false;
   }
}
