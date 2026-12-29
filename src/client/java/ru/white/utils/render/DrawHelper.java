package ru.white.utils.render;

import ru.white.alt.AccountData;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;
import org.joml.Matrix3x2fStack;

@Environment(EnvType.CLIENT)
public final class DrawHelper {
   private DrawHelper() {
   }

   public static void rect(GuiGraphicsExtractor var0, float var1, float var2, float var3, float var4, int var5) {
      if (var0 != null && !(var3 <= 0.0F) && !(var4 <= 0.0F)) {
         var0.fill(Math.round(var1), Math.round(var2), Math.round(var1 + var3), Math.round(var2 + var4), var5);
      }
   }

   public static void rect(float var0, float var1, float var2, float var3, int var4) {
      DrawUtils.Shape.rect(var0, var1, var2, var3, var4);
   }

   public static void rect(float var0, float var1, float var2, float var3, int var4, float var5) {
      DrawUtils.Shape.rect(var0, var1, var2, var3, var4, var5);
   }

   public static void line(GuiGraphicsExtractor var0, float var1, float var2, float var3, float var4, float var5, int var6) {
      if (var0 != null && !(var5 <= 0.0F)) {
         float var7 = var3 - var1;
         float var8 = var4 - var2;
         float var9 = Mth.sqrt(var7 * var7 + var8 * var8);
         if (!(var9 <= 0.01F)) {
            Matrix3x2fStack var10 = var0.pose();
            var10.pushMatrix();
            var10.translate((var1 + var3) * 0.5F, (var2 + var4) * 0.5F);
            var10.rotate((float)Math.atan2((double)var8, (double)var7));
            rect(var0, -var9 * 0.5F, -var5 * 0.5F, var9, var5, var6);
            var10.popMatrix();
         }
      }
   }
}
