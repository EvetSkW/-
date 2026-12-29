package ru.white.utils.render;

import ru.white.MoluchClient;
import ru.white.alt.AccountData;
import ru.white.alt.AltManager;
import ru.white.manager.ChestSortManager;
import ru.white.utils.MinecraftAccessor;
import ru.white.utils.UrlImageLoader;
import ru.white.utils.math.ColorUtils;

import java.awt.Color;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;

@Environment(EnvType.CLIENT)
public final class DrawUtils implements MinecraftAccessor {
      private DrawUtils() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }

   @Environment(EnvType.CLIENT)
public static final class Texture {
      public static Identifier urlIdentifier(String var0) {
         return UrlImageLoader.getIdentifier(var0);
      }

      public static boolean isUrlLoaded(String var0) {
         return UrlImageLoader.get(var0).isLoaded();
      }

      public static void url(String var0, float var1, float var2, float var3, float var4, int var5) {
         url(var0, var1, var2, var3, var4, 1.0F, 0.0F, var5);
      }

      public static void url(String var0, float var1, float var2, float var3, float var4, float var5, int var6) {
         url(var0, var1, var2, var3, var4, var5, 0.0F, var6);
      }

      public static void url(String var0, float var1, float var2, float var3, float var4, float var5, float var6, int var7) {
         Identifier var8 = UrlImageLoader.getIdentifier(var0);
         if (var8 != null) {
            texture(var8, var1, var2, var3, var4, var5, var6, var7);
         }
      }

      public static void texture(Identifier var0, float var1, float var2, float var3, float var4, int var5) {
         RenderUtils.texture(var0, var1, var2, var3, var4, 0.0F, 0.0F, 1.0F, 1.0F, var5, 1.0F, 0.0F);
      }

      public static void texture(Identifier var0, float var1, float var2, float var3, float var4, float var5, int var6) {
         RenderUtils.texture(var0, var1, var2, var3, var4, 0.0F, 0.0F, 1.0F, 1.0F, var6, var5, 0.0F);
      }

      public static void texture(Identifier var0, float var1, float var2, float var3, float var4, float var5, float var6, int var7) {
         RenderUtils.texture(var0, var1, var2, var3, var4, 0.0F, 0.0F, 1.0F, 1.0F, var7, var5, var6);
      }

      public static void texture(Identifier var0, float var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, int var9) {
         RenderUtils.texture(var0, var1, var2, var3, var4, var5, var6, var7, var8, var9, 1.0F, 0.0F);
      }

      public static void texture(
         Identifier var0, float var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, int var9, float var10
      ) {
         RenderUtils.texture(var0, var1, var2, var3, var4, var5, var6, var7, var8, var9, 1.0F, var10);
      }

      public static void texture(
         Identifier var0, float var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, int var9, float var10, float var11
      ) {
         RenderUtils.texture(var0, var1, var2, var3, var4, var5, var6, var7, var8, var9, var10, var11);
      }

      public static void drawTexture(
         GuiGraphicsExtractor var0,
         Identifier var1,
         float var2,
         float var3,
         float var4,
         float var5,
         float var6,
         float var7,
         float var8,
         float var9,
         float var10,
         float var11,
         int var12
      ) {
         drawTexture(var0, var1, var2, var3, var4, var5, var6, var7, var8, var9, var10, var11, var12, 0.0F);
      }

      public static void drawTexture(
         GuiGraphicsExtractor var0,
         Identifier var1,
         float var2,
         float var3,
         float var4,
         float var5,
         float var6,
         float var7,
         float var8,
         float var9,
         float var10,
         float var11,
         int var12,
         float var13
      ) {
         float var14 = var6 / var10;
         float var15 = var7 / var11;
         float var16 = (var6 + var8) / var10;
         float var17 = (var7 + var9) / var11;
         RenderUtils.texture(var1, var2, var3, var4, var5, var14, var15, var16, var17, var12, 1.0F, var13);
      }

            private Texture() {
         throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
      }
   }

   @Environment(EnvType.CLIENT)
public static final class Shape {
      public static void outline(float var0, float var1, float var2, float var3, float var4, int var5) {
         RenderUtils.outline(var0, var1, var2, var3, var4, var5);
      }

      public static void outline(float var0, float var1, float var2, float var3, float var4, int var5, float var6) {
         RenderUtils.outline(var0, var1, var2, var3, var4, var5, var6);
      }

      public static void outline(float var0, float var1, float var2, float var3, float var4, int var5, float var6, float var7, float var8, float var9) {
         RenderUtils.outline(var0, var1, var2, var3, var4, var5, var6, var7, var8, var9);
      }

      public static void glassOutline(float var0, float var1, float var2, float var3, float var4, float var5, float var6, float var7) {
         RenderUtils.glassOutline(var0, var1, var2, var3, var4, var5, var6, var7);
      }

      public static void glassOutline(
         float var0, float var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, float var9, float var10
      ) {
         RenderUtils.glassOutline(var0, var1, var2, var3, var4, var5, var6, var7, var8, var9, var10);
      }

      public static void rect(float var0, float var1, float var2, float var3, int var4) {
         RenderUtils.rect(var0, var1, var2, var3, var4);
      }

      public static void rect(float var0, float var1, float var2, float var3, int var4, float var5) {
         RenderUtils.rect(var0, var1, var2, var3, var4, var5);
      }

      public static void rect(float var0, float var1, float var2, float var3, int var4, float var5, float var6, float var7, float var8) {
         RenderUtils.rect(var0, var1, var2, var3, var4, var5, var6, var7, var8);
      }

      public static void glow(float var0, float var1, float var2, float var3, int var4, float var5, float var6, float var7) {
      }

      public static void glow(float var0, float var1, float var2, float var3, int var4, float var5, float var6, float var7, float var8) {
      }

      public static void glow(
         float var0, float var1, float var2, float var3, int var4, float var5, float var6, float var7, float var8, float var9, float var10, float var11
      ) {
      }

      public static void clientRect(float var0, float var1, float var2, float var3, float var4, float var5) {
         int var6 = ColorUtils.getColor(255, var4);
         gradientRect(
            var0,
            var1,
            var2,
            var3,
            new int[]{
               new Color(24, 25, 31, ColorUtils.alpha(var6)).getRGB(),
               new Color(30, 32, 37, ColorUtils.alpha(var6)).getRGB(),
               new Color(14, 15, 21, ColorUtils.alpha(var6)).getRGB(),
               new Color(13, 14, 20, ColorUtils.alpha(var6)).getRGB()
            },
            var5
         );
      }

      public static void gradientRect(float var0, float var1, float var2, float var3, int[] var4, float var5) {
         RenderUtils.gradientRect(var0, var1, var2, var3, var4, var5);
      }

      public static void gradientRect(float var0, float var1, float var2, float var3, int[] var4, float var5, float var6, float var7, float var8) {
         RenderUtils.gradientRect(var0, var1, var2, var3, var4, var5, var6, var7, var8);
      }

      public static void roundedCircleProgress(GuiGraphicsExtractor var0, float var1, float var2, float var3, float var4, float var5, int var6, int var7, int var8) {
         var5 = Math.max(0.0F, Math.min(1.0F, var5));
         if (!(var3 <= 0.0F) && !(var4 <= 0.0F)) {
            Render2D var9 = ru.white.MoluchClient.get().render2D();
            var9.flushAll();
            var9.getCircleProgressPipeline().draw(var1, var2, var3, var4, 1.0F, var6);
            if (var5 > 0.0F) {
               var9.getCircleProgressPipeline().draw(var1, var2, var3, var4, var5, ColorUtils.overCol(var7, var8, 0.65F));
            }

            var9.getCircleProgressPipeline().flush();
         }
      }

            private Shape() {
         throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
      }
   }

   @Environment(EnvType.CLIENT)
public static final class Matrix {
      public static final Matrix4f lastProjMat = new Matrix4f();
      public static final Matrix4f lastModMat = new Matrix4f();
      public static final Matrix4f lastWorldSpaceMatrix = new Matrix4f();

            private Matrix() {
         throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
      }
   }

   @Environment(EnvType.CLIENT)
public static final class Blur {
      public static void blur(float var0, float var1, float var2, float var3, float var4, int var5) {
         RenderUtils.blur(var0, var1, var2, var3, var4, var5);
      }

      public static void blur(float var0, float var1, float var2, float var3, float var4, float var5, int var6) {
         RenderUtils.blur(var0, var1, var2, var3, var4, var5, var6);
      }

      public static void blur(float var0, float var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, int var9) {
         RenderUtils.blur(var0, var1, var2, var3, var4, var5, var6, var7, var8, var9);
      }

      public static void glass(
         float var0, float var1, float var2, float var3, float var4, float var5, int var6, float var7, float var8, float var9, float var10
      ) {
         RenderUtils.glass(var0, var1, var2, var3, var4, var5, var5, var5, var5, var6, var7, var8, var9, var10);
      }

      public static void glass(float var0, float var1, float var2, float var3, float var4, float var5, float var6, float var7) {
         RenderUtils.glass(var0, var1, var2, var3, var4, var5, var5, var5, var5, 0, var6, var7, 0.0F, 0.0F);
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
         RenderUtils.glass(var0, var1, var2, var3, var4, var5, var6, var7, var8, var9, var10, var11, var12, var13);
      }

            private Blur() {
         throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
      }
   }

   @Environment(EnvType.CLIENT)
public final class ChestSortManager {
            private ChestSortManager() {
         throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
      }
   }
}

