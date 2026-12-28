package ru.white.utils.animation;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class EaseOutQuad extends AnimationEasing {
   public EaseOutQuad(int var1, double var2) {
      super(var1, var2);
   }

   public EaseOutQuad(int var1, double var2, EasingDirection var4) {
      super(var1, var2, var4);
   }

   @Override
   protected double getEquation(double var1) {
      double var3 = var1 / (double)this.duration;
      return var3 < 0.5 ? 2.0 * Math.pow(var3, 2.0) : 1.0 - Math.pow(-2.0 * var3 + 2.0, 2.0) / 2.0;
   }
}
