package ru.white.utils;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Camera;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

@Environment(EnvType.CLIENT)
public class FloatingText {
   private static final float BASE_SCALE = 0.05F;
   private static final int FULL_LIGHT = 15728880;
   private final String text;
   private final Vec3 basePosition;
   private final long spawnTimeMs;
   private final long durationMs;
   private final float floatHeight;
   private final float tiltSign;
   private boolean forceExpire = false;

   public FloatingText(String var1, Vec3 var2, long var3, long var5, float var7) {
      this.text = var1;
      this.basePosition = var2;
      this.spawnTimeMs = var3;
      this.durationMs = var5;
      this.floatHeight = var7;
      this.tiltSign = Math.random() > 0.5 ? 1.0F : -1.0F;
   }

   public Vec3 getBasePosition() {
      return this.basePosition;
   }

   public void dismiss() {
      this.forceExpire = true;
   }

   public boolean isDead(long var1) {
      return this.forceExpire || var1 - this.spawnTimeMs >= this.durationMs;
   }

   public String getText() {
      return this.text;
   }

   public void render(PoseStack var1, Camera var2, SubmitNodeStorage var3, Font var4, boolean var5, boolean var6, String var7, int var8, long var9) {
      long var11 = var9 - this.spawnTimeMs;
      if (var11 >= 0L && var11 <= this.durationMs && !this.forceExpire) {
         float var13 = Mth.clamp((float)var11 / (float)this.durationMs, 0.0F, 1.0F);
         float var14 = 1.0F;
         double var15 = 0.0;
         float var17 = 1.0F;
         float var18 = 0.0F;
         String var19 = this.text;
         switch (var7) {
            case "Typewriter":
               if (var13 < 0.3F) {
                  float var43 = var13 / 0.3F;
                  int var23 = Math.min(this.text.length(), (int)Math.ceil((double)((float)this.text.length() * var43)));
                  var19 = this.text.substring(0, Math.max(1, var23));
                  var14 = Math.min(1.0F, var13 / 0.08F);
                  var15 = (double)var13 * (double)this.floatHeight * 0.2;
               } else if (var13 < 0.75F) {
                  var19 = this.text;
                  var14 = 1.0F;
                  var15 = (double)var13 * (double)this.floatHeight * 0.2;
               } else {
                  float var44 = (var13 - 0.75F) / 0.25F;
                  int var45 = Math.max(0, this.text.length() - (int)Math.floor((double)((float)this.text.length() * var44)));
                  var19 = this.text.substring(0, var45);
                  var14 = 1.0F - var44 * 0.7F;
                  var15 = (double)var13 * (double)this.floatHeight * 0.2;
               }
               break;
            case "PopScale":
               if (var13 < 0.18F) {
                  float var41 = var13 / 0.18F;
                  var14 = easeOutCubic(var41);
                  var17 = 0.35F + 0.65F * easeOutBack(var41);
                  var15 = -0.04 * (double)(1.0F - easeOutCubic(var41));
               } else if (var13 < 0.8F) {
                  var14 = 1.0F;
                  var17 = 1.0F;
                  var15 = 0.0;
               } else {
                  float var42 = (var13 - 0.8F) / 0.2F;
                  var14 = 1.0F - easeInCubic(var42);
                  var17 = 1.0F - 0.05F * var42;
                  var15 = 0.03 * (double)easeInCubic(var42);
               }
               break;
            case "KineticSlide":
               if (var13 < 0.2F) {
                  float var39 = var13 / 0.2F;
                  var14 = easeOutCubic(var39);
                  var15 = -0.15 * (double)(1.0F - easeOutCubic(var39));
                  var17 = 0.92F + 0.08F * var39;
                  var18 = (1.0F - var39) * 4.0F * this.tiltSign;
               } else if (var13 < 0.8F) {
                  var14 = 1.0F;
                  var15 = 0.0;
                  var17 = 1.0F;
                  var18 = 0.0F;
               } else {
                  float var40 = (var13 - 0.8F) / 0.2F;
                  var14 = 1.0F - easeInCubic(var40);
                  var15 = 0.05 * (double)easeInCubic(var40);
                  var17 = 1.0F - 0.04F * var40;
               }
               break;
            case "Fade":
               if (var13 < 0.15F) {
                  var14 = var13 / 0.15F;
               } else if (var13 < 0.8F) {
                  var14 = 1.0F;
               } else {
                  var14 = 1.0F - (var13 - 0.8F) / 0.2F;
               }
               break;
            default:
               if (var13 < 0.15F) {
                  float var22 = var13 / 0.15F;
                  var14 = easeOutCubic(var22);
                  var15 = -0.06 * (double)(1.0F - easeOutCubic(var22));
                  var17 = 0.93F + 0.07F * easeOutBack(var22);
               } else if (var13 < 0.8F) {
                  var14 = 1.0F;
                  var15 = 0.0;
                  var17 = 1.0F;
               } else {
                  float var38 = (var13 - 0.8F) / 0.2F;
                  var14 = 1.0F - easeInCubic(var38);
                  var15 = 0.04 * (double)easeInCubic(var38);
                  var17 = 1.0F - 0.03F * var38;
               }
         }

         var14 = Mth.clamp(var14, 0.0F, 1.0F);
         if (!(var14 <= 0.001F) && var19 != null && !var19.isBlank()) {
            Vec3 var20 = var2.position();
            double var37 = this.basePosition.x - var20.x;
            double var46 = this.basePosition.y + var15 - var20.y;
            double var25 = this.basePosition.z - var20.z;
            var1.pushPose();
            var1.translate(var37, var46, var25);
            var1.rotate(var2.rotation());
            if (var18 != 0.0F) {
               var1.rotate(new Quaternionf().rotationZ((float)Math.toRadians((double)var18)));
            }

            float var27 = 0.05F * var17;
            var1.scale(-var27, -var27, var27);
            String var28 = var5 ? "§l" + var19 : var19;
            float var29 = (float)var4.width(var28);
            float var30 = -var29 / 2.0F;
            float var31 = (float)(-9) / 2.0F;
            int var32 = (int)(var14 * 255.0F);
            int var33 = var32 << 24 | var8 & 16777215;
            Matrix4f var34 = var1.last().pose();
            var3.submitText(var1, var30, var31, FormattedCharSequence.forward(var28, Style.EMPTY), var6, DisplayMode.NORMAL, var33, 0, 15728880, 0);
            var1.popPose();
         }
      }
   }

   private static float easeOutCubic(float var0) {
      return 1.0F - (float)Math.pow((double)(1.0F - var0), 3.0);
   }

   private static float easeInCubic(float var0) {
      return (float)Math.pow((double)var0, 3.0);
   }

   private static float easeOutBack(float var0) {
      float var1 = 1.70158F;
      float var2 = var1 + 1.0F;
      return 1.0F + var2 * (float)Math.pow((double)(var0 - 1.0F), 3.0) + var1 * (float)Math.pow((double)(var0 - 1.0F), 2.0);
   }
}
