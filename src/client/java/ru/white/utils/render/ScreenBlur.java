package ru.white.utils.render;

import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Environment(EnvType.CLIENT)
public class ScreenBlur {
   private static final Logger LOGGER = LoggerFactory.getLogger("client/ScreenBlur");
   private static final KawaseBlurPipeline pipeline = new KawaseBlurPipeline();
   private static GpuTextureView blurredView = null;
   private static int cachedWidth = 0;
   private static int cachedHeight = 0;
   private static boolean usedThisFrame = false;
   private static boolean usedLastFrame = true;
   private static boolean capturedBeforeWater;

   public static void markUsed() {
      usedThisFrame = true;
   }

   public static void frame() {
      if (capturedBeforeWater) {
         capturedBeforeWater = false;
         usedLastFrame = true;
         usedThisFrame = false;
      } else {
         boolean var0 = usedThisFrame || usedLastFrame;
         usedLastFrame = usedThisFrame;
         usedThisFrame = false;
         if (!var0) {
            blurredView = null;
         } else {
            doCapture(3, 2.0F);
         }
      }
   }

   public static void capture() {
      usedLastFrame = true;
      doCapture(3, 2.0F);
   }

   public static void capture(int var0) {
      usedLastFrame = true;
      doCapture(var0, (float)var0);
   }

   public static void captureBeforeWater(int var0) {
      capturedBeforeWater = true;
      usedLastFrame = true;
      doCapture(var0, (float)var0);
   }

   private static void doCapture(int var0, float var1) {
      MinecraftClient var2 = MinecraftClient.getInstance();
      if (var2 != null) {
         Framebuffer var3 = var2.getFramebuffer();
         if (var3 != null) {
            RenderBatchManager.flushPending();

            try {
               GpuTexture var4 = var3.getColorAttachment();
               GpuTextureView var5 = var3.getColorAttachmentView();
               if (var4 == null || var5 == null) {
                  blurredView = null;
                  return;
               }

               int var6 = var3.textureWidth;
               int var7 = var3.textureHeight;
               if (var6 <= 0 || var7 <= 0) {
                  blurredView = null;
                  return;
               }

               blurredView = pipeline.blur(var4, var5, var6, var7, var0, var1);
               if (blurredView != null) {
                  cachedWidth = var6;
                  cachedHeight = var7;
               }
            } catch (Exception var8) {
               LOGGER.warn("Blur capture failed", var8);
               blurredView = null;
            }
         }
      }
   }

   public static boolean isReady() {
      return blurredView != null;
   }

   public static GpuTextureView getBlurredView() {
      return blurredView;
   }

   public static int getCachedWidth() {
      return cachedWidth;
   }

   public static int getCachedHeight() {
      return cachedHeight;
   }

   public static void invalidate() {
      blurredView = null;
      capturedBeforeWater = false;
   }

   public static void close() {
      blurredView = null;
      pipeline.close();
   }
}
