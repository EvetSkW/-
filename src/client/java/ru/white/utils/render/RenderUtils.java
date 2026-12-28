package ru.white.utils.render;

import ru.white.MoluchClient;
import ru.white.theme.ThemeColors;
import ru.white.utils.math.ColorUtils;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.resources.Identifier;

@Environment(EnvType.CLIENT)
public final class RenderUtils {
   private static final float GLASS_DISTORTION = 125.0F;
   private static final float GLASS_WAVE_SIZE = 75.0F;

   private RenderUtils() {
   }

   private static Render2D r2d() {
      return MoluchClient.get().render2D();
   }

   public static void flush() {
      r2d().flushAll();
   }

   public static void blur(float var0, float var1, float var2, float var3, float var4, int var5) {
      blur(var0, var1, var2, var3, var4, 0.0F, 0.0F, 0.0F, 0.0F, var5);
   }

   public static void blur(float var0, float var1, float var2, float var3, float var4, float var5, int var6) {
      blur(var0, var1, var2, var3, var4, var5, var5, var5, var5, var6);
   }

   public static void blur(float var0, float var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, int var9) {
      float[] var10 = new float[]{var5, var6, var7, var8};
      GpuBlurPipeline var11 = r2d().getBlurPipeline();
      if (ThemeColors.getDistortion()) {
         var11.drawGlassBlur(var0, var1, var2, var3, var4, var10, var9, 125.0F, 75.0F, 0.0F, 0.0F);
      } else {
         var11.drawBlur(var0, var1, var2, var3, var4, var10, var9);
      }
   }

   public static void blurPlain(float var0, float var1, float var2, float var3, float var4, float var5, int var6) {
      float[] var7 = new float[]{var5, var5, var5, var5};
      r2d().getBlurPipeline().drawBlur(var0, var1, var2, var3, var4, var7, var6);
   }

   public static void glass(float var0, float var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, int var9) {
      glass(var0, var1, var2, var3, var4, var5, var6, var7, var8, var9, 125.0F, 75.0F, 0.0F, 0.0F);
   }

   public static void glass(
      float var0,
      float var1,
      float var2,
      float var3,
      float var4,
      float var5,
      float var6,
      float var7,
      float var8,
      int var9,
      float var10,
      float var11,
      float var12,
      float var13
   ) {
      float[] var14 = new float[]{var5, var6, var7, var8};
      r2d().getBlurPipeline().drawGlassBlur(var0, var1, var2, var3, var4, var14, var9, var10, var11, var12, var13);
   }

   public static void rect(float var0, float var1, float var2, float var3, int var4) {
      rect(var0, var1, var2, var3, var4, 0.0F);
   }

   public static void rect(float var0, float var1, float var2, float var3, int var4, float var5) {
      rect(var0, var1, var2, var3, var4, var5, var5, var5, var5);
   }

   public static void rect(float var0, float var1, float var2, float var3, int var4, float var5, float var6, float var7, float var8) {
      int[] var9 = ColorUtils.solid(var4);
      float[] var10 = new float[]{var5, var6, var7, var8};
      r2d().getRectPipeline().drawRect(var0, var1, var2, var3, var9, var10);
   }

   public static void gradientRect(float var0, float var1, float var2, float var3, int[] var4, float var5) {
      gradientRect(var0, var1, var2, var3, var4, var5, var5, var5, var5);
   }

   public static void gradientRect(float var0, float var1, float var2, float var3, int[] var4, float var5, float var6, float var7, float var8) {
      float[] var9 = new float[]{var5, var6, var7, var8};
      r2d().getRectPipeline().drawRect(var0, var1, var2, var3, var4, var9);
   }

   public static void glow(float var0, float var1, float var2, float var3, int var4, float var5, float var6, float var7) {
      glow(var0, var1, var2, var3, var4, var5, var5, var5, var5, var6, var7, 1.0F);
   }

   public static void glow(float var0, float var1, float var2, float var3, int var4, float var5, float var6, float var7, float var8) {
      glow(var0, var1, var2, var3, var4, var5, var5, var5, var5, var6, var7, var8);
   }

   public static void glow(
      float var0, float var1, float var2, float var3, int var4, float var5, float var6, float var7, float var8, float var9, float var10, float var11
   ) {
      float[] var12 = new float[]{var5, var6, var7, var8};
      r2d().getRectPipeline().drawGlow(var0, var1, var2, var3, var4, var12, var9, var10, var11);
   }

   public static void outline(float var0, float var1, float var2, float var3, float var4, int var5) {
      outline(var0, var1, var2, var3, var4, var5, 0.0F, 0.0F, 0.0F, 0.0F);
   }

   public static void outline(float var0, float var1, float var2, float var3, float var4, int var5, float var6) {
      outline(var0, var1, var2, var3, var4, var5, var6, var6, var6, var6);
   }

   public static void outline(float var0, float var1, float var2, float var3, float var4, int var5, float var6, float var7, float var8, float var9) {
      int[] var10 = ColorUtils.solid8(var5);
      float[] var11 = new float[]{var4, var4, var4, var4, var4, var4, var4, var4};
      float[] var12 = new float[]{var6, var7, var8, var9};
      r2d().getOutlinePipeline().drawOutline(var0, var1, var2, var3, var10, var11, var12, 1.0F);
   }

   public static void glassOutline(float var0, float var1, float var2, float var3, float var4, float var5, float var6, float var7) {
      glassOutline(var0, var1, var2, var3, var4, var5, var5, var5, var5, var6, var7);
   }

   public static void glassOutline(
      float var0, float var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, float var9, float var10
   ) {
      float var11 = Math.max(0.0F, var9);
      float var12 = Math.max(0.0F, var10);
      int[] var13 = new int[]{
         glassColor(var11 * 0.42F),
         glassColor(var11 * (0.55F + var12 * 0.3F)),
         glassColor(var11 * (0.28F + var12 * 0.1F)),
         glassColor(var11 * 0.24F),
         glassColor(var11 * (0.34F + var12 * 0.16F)),
         glassColor(var11 * (0.48F + var12 * 0.24F)),
         glassColor(var11 * 0.3F),
         glassColor(var11 * (0.62F + var12 * 0.38F))
      };
      float[] var14 = new float[]{
         var4, var4 + var12 * 0.18F, var4 * 0.86F, var4 * 0.78F, var4 * 0.9F, var4 + var12 * 0.16F, var4 * 0.84F, var4 + var12 * 0.24F
      };
      float[] var15 = new float[]{var5, var6, var7, var8};
      r2d().getOutlinePipeline().drawOutline(var0, var1, var2, var3, var13, var14, var15, 1.35F);
   }

   private static int glassColor(float var0) {
      return ColorUtils.getColor(255, Math.min(var0, 1.0F));
   }

   public static void texture(Identifier var0, float var1, float var2, float var3, float var4, int var5) {
      texture(var0, var1, var2, var3, var4, 0.0F, 0.0F, 1.0F, 1.0F, var5, 1.0F, 0.0F);
   }

   public static void texture(Identifier var0, float var1, float var2, float var3, float var4, float var5, float var6, int var7) {
      texture(var0, var1, var2, var3, var4, 0.0F, 0.0F, 1.0F, 1.0F, var7, var5, var6);
   }

   public static void texture(
      Identifier var0, float var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, int var9, float var10, float var11
   ) {
      int[] var12 = new int[]{var9, var9, var9, var9};
      float[] var13 = new float[]{var11, var11, var11, var11};
      r2d().getTexturePipeline().drawTexture(var0, var1, var2, var3, var4, var5, var6, var7, var8, var12, var13, var10);
   }

   public static void blurPlain(float var0, float var1, float var2, float var3, float var4, int var5) {
      blurPlain(var0, var1, var2, var3, var4, 6.0F, var5);
   }
}

