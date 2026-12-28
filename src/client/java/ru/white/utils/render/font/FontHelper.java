package ru.white.utils.render.font;

import ru.white.MoluchClient;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.math.TextFormatUtils;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class FontHelper {
   private final String name;

   public FontHelper(String var1) {
      this.name = var1;
   }

   public void draw(String var1, float var2, float var3, float var4, int var5) {
      MoluchClient.get().render2D().getFontRenderer().drawText(this.name, var1, var2, var3, var4, var5);
   }

   public void drawCentered(String var1, float var2, float var3, float var4, int var5) {
      MoluchClient.get().render2D().getFontRenderer().drawCenteredText(this.name, var1, var2, var3, var4, var5);
   }

   public void drawCenterGradient(String var1, float var2, float var3, float var4, int var5, int var6) {
      this.drawGradient(var1, var2 - this.getWidth(var1, var4) / 2.0F, var3, var5, var6, var4);
   }

   public void drawGradient(String var1, float var2, float var3, int var4, int var5, float var6) {
      this.drawGradient(var1, var2, var3, var4, var5, var6, 8);
   }

   public void drawGradient(String var1, float var2, float var3, int var4, int var5, float var6, int var7) {
      StringBuilder var8 = new StringBuilder(var1.length() * 12);

      for (int var9 = 0; var9 < var1.length(); var9++) {
         char var10 = var1.charAt(var9);
         var8.append(TextFormatUtils.getColor(ColorUtils.fade(var7, var9 * var7, var4, var5))).append(var10);
      }

      this.draw(var8.toString(), var2, var3, var6, -1);
   }

   public void drawGradientB(String var1, float var2, float var3, int var4, int var5, float var6) {
      if (var1 != null && !var1.isEmpty()) {
         int var7 = var1.length();
         if (var7 == 1) {
            this.draw(TextFormatUtils.getColor(var4) + var1, var2, var3, var6, -1);
         } else {
            int var8 = var4 >> 24 & 0xFF;
            int var9 = var4 >> 16 & 0xFF;
            int var10 = var4 >> 8 & 0xFF;
            int var11 = var4 & 0xFF;
            int var12 = var5 >> 24 & 0xFF;
            int var13 = var5 >> 16 & 0xFF;
            int var14 = var5 >> 8 & 0xFF;
            int var15 = var5 & 0xFF;
            float var16 = 1.0F / (float)(var7 - 1);
            StringBuilder var17 = new StringBuilder(var7 * 12);

            for (int var18 = 0; var18 < var7; var18++) {
               float var19 = (float)var18 * var16;
               var19 = 0.5F - 0.5F * (float)Math.cos(Math.PI * (double)var19);
               int var20 = var8 + Math.round((float)(var12 - var8) * var19);
               int var21 = var9 + Math.round((float)(var13 - var9) * var19);
               int var22 = var10 + Math.round((float)(var14 - var10) * var19);
               int var23 = var11 + Math.round((float)(var15 - var11) * var19);
               int var24 = var20 << 24 | var21 << 16 | var22 << 8 | var23;
               var17.append(TextFormatUtils.getColor(var24)).append(var1.charAt(var18));
            }

            this.draw(var17.toString(), var2, var3, var6, -1);
         }
      }
   }

   public void drawGRS(CharSequence var1, double var2, double var4, int var6, int var7, float var8) {
      if (var1 != null) {
         int var9 = var1.length();
         if (var9 != 0) {
            float var10 = 0.0F;
            boolean var11 = var9 == 1;
            float var12 = var11 ? 0.0F : 1.0F / (float)(var9 - 1);
            int var13 = var6 >>> 24 & 0xFF;
            int var14 = var6 >>> 16 & 0xFF;
            int var15 = var6 >>> 8 & 0xFF;
            int var16 = var6 & 0xFF;
            int var17 = var7 >>> 24 & 0xFF;
            int var18 = var7 >>> 16 & 0xFF;
            int var19 = var7 >>> 8 & 0xFF;
            int var20 = var7 & 0xFF;
            StringBuilder var21 = new StringBuilder(1);
            var21.append('\u0000');

            for (int var22 = 0; var22 < var9; var22++) {
               char var23 = var1.charAt(var22);
               float var24 = var11 ? 0.0F : (float)var22 * var12;
               int var25 = var13 + Math.round((float)(var17 - var13) * var24);
               int var26 = var14 + Math.round((float)(var18 - var14) * var24);
               int var27 = var15 + Math.round((float)(var19 - var15) * var24);
               int var28 = var16 + Math.round((float)(var20 - var16) * var24);
               int var29 = (var25 & 0xFF) << 24 | (var26 & 0xFF) << 16 | (var27 & 0xFF) << 8 | var28 & 0xFF;
               var21.setCharAt(0, var23);
               String var30 = TextFormatUtils.getColor(var29) + var21;
               this.draw(var30, (float)(var2 + (double)var10), (float)var4, var8, -1);
               var10 += this.getWidth(var30, var8);
            }
         }
      }
   }

   public float getWidth(String var1, float var2) {
      return MoluchClient.get().render2D().getFontRenderer().getTextWidth(this.name, var1, var2);
   }

   public void drawFadingText(String var1, float var2, float var3, float var4, int var5, float var6) {
      MoluchClient.get().render2D().getFontRenderer().drawTextFading(this.name, var1, var2, var3, var6, var4, var5);
   }

   public void drawFadingTextReverse(String var1, float var2, float var3, float var4, int var5, float var6) {
      MoluchClient.get().render2D().getFontRenderer().drawTextFadingReverse(this.name, var1, var2, var3, var6, var4, var5);
   }

   public void drawWrappedText(String var1, float var2, float var3, float var4, int var5, float var6) {
      String[] var7 = var1.split(" ");
      StringBuilder var8 = new StringBuilder();
      float var9 = var3;

      for (String var13 : var7) {
         String var14 = var8.length() == 0 ? var13 : var8 + " " + var13;
         float var15 = this.getWidth(var14, var6);
         if (var15 > var4) {
            this.draw(var8.toString(), var2, var9, var6, var5);
            var8 = new StringBuilder(var13);
            var9 += this.getHeight(var6);
         } else {
            var8 = new StringBuilder(var14);
         }
      }

      if (var8.length() > 0) {
         this.draw(var8.toString(), var2, var9, var6, var5);
      }
   }

   public float getWrappedHeight(String var1, float var2, float var3) {
      if (var1 != null && !var1.isEmpty()) {
         String[] var4 = var1.split(" ");
         StringBuilder var5 = new StringBuilder();
         int var6 = 1;

         for (String var10 : var4) {
            String var11 = var5.length() == 0 ? var10 : var5 + " " + var10;
            if (this.getWidth(var11, var3) > var2) {
               var5 = new StringBuilder(var10);
               var6++;
            } else {
               var5 = new StringBuilder(var11);
            }
         }

         return (float)var6 * this.getHeight(var3);
      } else {
         return 0.0F;
      }
   }

   public void drawRightAlignFadeLeft(String var1, float var2, float var3, float var4, int var5, float var6) {
      MoluchClient.get().render2D().getFontRenderer().drawTextRightAlignFadeLeft(this.name, var1, var2, var3, var6, var4, var5);
   }

   public float getHeight(float var1) {
      return MoluchClient.get().render2D().getFontRenderer().getLineHeight(this.name, var1);
   }

   public String getName() {
      return this.name;
   }
}

