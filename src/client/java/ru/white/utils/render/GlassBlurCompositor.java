package ru.white.utils.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.renderpearl.api.GpuFormat;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;

@Environment(EnvType.CLIENT)
public class GlassBlurCompositor {
   private static GlassBlurCompositor instance;
   private final Minecraft client;
   private KawaseBlurPipeline kawaseBlur;
   private GlassCompositeRenderer glassComposite;
   private MaskDiffRenderer maskDiff;
   private KawaseOutlineRenderer glassOutline;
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
   private int lastWidth = 0;
   private int lastHeight = 0;
   private boolean capturing = false;
   private boolean enabled = false;
   private boolean initialized = false;
   private boolean blurEnabled = true;
   private float blurRadius = 2.5F;
   private int blurIterations = 3;
   private float saturation = 0.0F;
   private boolean reflect = true;
   private int tintColor = 0;
   private float tintIntensity = 0.0F;
   private boolean outlineEnabled = true;
   private float outlineGlowStrength = 4.0F;
   private int outlineColor = -1;
   private int outlineColorFill = -1;
   private int outlineWidth = 1;
   private int outlineGlowMode = 2;

   public GlassBlurCompositor() {
      this.client = Minecraft.getInstance();
      instance = this;
   }

   public static GlassBlurCompositor getInstance() {
      if (instance == null) {
         instance = new GlassBlurCompositor();
      }

      return instance;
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

         this.kawaseBlur = new KawaseBlurPipeline();
         this.glassComposite = new GlassCompositeRenderer();
         this.maskDiff = new MaskDiffRenderer();
         this.glassOutline = new KawaseOutlineRenderer();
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

   public void setOutlineWidth(int var1) {
      this.outlineWidth = var1;
   }

   public void setOutlineGlowMode(int var1) {
      this.outlineGlowMode = var1;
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
         this.cleanupTextures();
         this.sceneBeforeTexture = RenderSystem.getDevice()
            .createTexture(() -> "minecraft:glass_block_scene_before", 13, GpuFormat.RGBA8_UNORM, var1, var2, 1, 1);
         this.sceneBeforeTextureView = RenderSystem.getDevice().createTextureView(this.sceneBeforeTexture);
         this.sceneAfterTexture = RenderSystem.getDevice().createTexture(() -> "minecraft:glass_block_scene_after", 13, GpuFormat.RGBA8_UNORM, var1, var2, 1, 1);
         this.sceneAfterTextureView = RenderSystem.getDevice().createTextureView(this.sceneAfterTexture);
         this.depthBeforeTexture = RenderSystem.getDevice()
            .createTexture(() -> "minecraft:glass_block_depth_before", 13, GpuFormat.D32_FLOAT, var1, var2, 1, 1);
         this.depthBeforeTextureView = RenderSystem.getDevice().createTextureView(this.depthBeforeTexture);
         this.depthAfterTexture = RenderSystem.getDevice()
            .createTexture(() -> "minecraft:glass_block_depth_after", 13, GpuFormat.D32_FLOAT, var1, var2, 1, 1);
         this.depthAfterTextureView = RenderSystem.getDevice().createTextureView(this.depthAfterTexture);
         this.maskTexture = RenderSystem.getDevice().createTexture(() -> "minecraft:glass_block_mask", 13, GpuFormat.RGBA8_UNORM, var1, var2, 1, 1);
         this.maskTextureView = RenderSystem.getDevice().createTextureView(this.maskTexture);
         this.lastWidth = var1;
         this.lastHeight = var2;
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
   }

   public boolean captureSceneBeforeBlock() {
      if (!this.enabled) {
         return false;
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
            return true;
         } else {
            return false;
         }
      }
   }

   public void captureSceneAfterBlock() {
      if (this.enabled && this.capturing) {
         RenderTarget var1 = this.client.gameRenderer.mainRenderTarget();
         if (var1 != null && var1.getColorTexture() != null) {
            CommandEncoder var2 = RenderSystem.getDevice().createCommandEncoder();
            var2.copyTextureToTexture(var1.getColorTexture(), this.sceneAfterTexture, 0, 0, 0, 0, 0, this.lastWidth, this.lastHeight);
            if (var1.getDepthTexture() != null) {
               var2.copyTextureToTexture(var1.getDepthTexture(), this.depthAfterTexture, 0, 0, 0, 0, 0, this.lastWidth, this.lastHeight);
            }
         }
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
            GpuTextureView var2 = this.sceneBeforeTextureView;
            if (this.blurEnabled) {
               var2 = this.kawaseBlur
                  .blur(this.sceneBeforeTexture, this.sceneBeforeTextureView, this.lastWidth, this.lastHeight, this.blurIterations, this.blurRadius);
               if (var2 == null) {
                  this.capturing = false;
                  return;
               }
            }

            this.glassComposite
               .composite(
                  var1.getColorTextureView(),
                  this.sceneBeforeTextureView,
                  var2,
                  this.maskTextureView,
                  this.lastWidth,
                  this.lastHeight,
                  this.saturation,
                  this.reflect,
                  this.tintColor,
                  this.tintIntensity,
                  0.0F,
                  12.0F,
                  0.0F,
                  18.0F,
                  0.0F,
                  0.0F,
                  6.0F,
                  0.25F,
                  40.0F
               );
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
                     this.outlineColorFill,
                     this.outlineColor
                  );
            }

            this.capturing = false;
         } else {
            this.capturing = false;
         }
      }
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

      this.kawaseBlur = null;
      this.glassComposite = null;
      this.maskDiff = null;
      this.glassOutline = null;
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

      this.lastWidth = 0;
      this.lastHeight = 0;
      this.initialized = false;
      this.capturing = false;
   }
}
