package ru.white.utils.animation;

import ru.white.utils.math.ColorUtils;
import ru.white.utils.render.font.FontHelper;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class AnimatedText {
   private final float slide;
   private String value = "";
   private String prev = "";
   private final Animator animation = new Animator();

   public AnimatedText() {
      this(4.0F);
   }

   public AnimatedText(float var1) {
      this.slide = var1;
   }

   public void set(String var1) {
      if (var1 != null && !var1.equals(this.value)) {
         this.prev = this.value;
         this.value = var1;
         this.animation.set(0.0);
         this.animation.run(1.0, 0.18, EasingFunctions.QUAD_OUT);
      }
   }

   public String get() {
      return this.value;
   }

   public float width(FontHelper var1, float var2) {
      return var1.getWidth(this.value, var2);
   }

   public void draw(FontHelper var1, float var2, float var3, float var4, int var5) {
      this.animation.update();
      float var6 = this.animation.get();
      float var7 = var2;

      for (int var8 = 0; var8 < this.value.length(); var8++) {
         String var9 = this.value.substring(var8, var8 + 1);
         int var10 = this.prev.length() - (this.value.length() - var8);
         String var11 = var10 >= 0 && var10 < this.prev.length() ? this.prev.substring(var10, var10 + 1) : null;
         if (!(var6 >= 1.0F) && !var9.equals(var11)) {
            var1.draw(var9, var7, var3 + this.slide * (1.0F - var6), var4, ColorUtils.multAlpha(var5, var6));
            if (var11 != null) {
               var1.draw(var11, var7, var3 - this.slide * var6, var4, ColorUtils.multAlpha(var5, 1.0F - var6));
            }
         } else {
            var1.draw(var9, var7, var3, var4, var5);
         }

         var7 += var1.getWidth(var9, var4);
      }
   }
}
