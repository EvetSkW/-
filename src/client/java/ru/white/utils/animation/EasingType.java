package ru.white.utils.animation;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public enum EasingType {
   LINEAR(EasingFunctions.LINEAR),
   QUAD_OUT(EasingFunctions.QUAD_OUT),
   CUBIC_OUT(EasingFunctions.CUBIC_OUT),
   QUART_OUT(EasingFunctions.QUART_OUT),
   QUINT_OUT(EasingFunctions.QUINT_OUT),
   SINE_OUT(EasingFunctions.SINE_OUT),
   CIRC_OUT(EasingFunctions.CIRC_OUT),
   ELASTIC_OUT(EasingFunctions.ELASTIC_OUT),
   EXPO_OUT(EasingFunctions.EXPO_OUT),
   BACK_OUT(EasingFunctions.BACK_OUT),
   BOUNCE_OUT(EasingFunctions.BOUNCE_OUT);

   private final EasingFunction easing;

   @Override
   public String toString() {
      String var1 = this.name().toLowerCase();
      String[] var2 = var1.split("_");
      StringBuilder var3 = new StringBuilder();

      for (String var7 : var2) {
         var3.append(Character.toUpperCase(var7.charAt(0))).append(var7.substring(1)).append(" ");
      }

      return var3.toString().trim();
   }

      public EasingFunction getEasing() {
      return this.easing;
   }

      private EasingType(EasingFunction var3) {
      this.easing = var3;
   }
}
