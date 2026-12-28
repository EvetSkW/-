package ru.white.module.api.settings;

import ru.white.module.api.Module;
import ru.white.utils.animation.AnimationEasing;
import ru.white.utils.animation.EaseOutQuad;

import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class FloatSetting extends Setting<Float> {
   public float min;
   public float max;
   public float increment;
   private Float cachedValue;
   public AnimationEasing animation = new EaseOutQuad(300, 1.0);
   public AnimationEasing animation2 = new EaseOutQuad(300, 1.0);
   public AnimationEasing animation3 = new EaseOutQuad(300, 1.0);

   public FloatSetting(Module var1, String var2, float var3, float var4, float var5, float var6) {
      super(var1, var2, var3);
      this.min = var4;
      this.max = var5;
      this.increment = var6;
      this.cachedValue = var3;
   }

   public FloatSetting set(Float var1) {
      FloatSetting var2 = (FloatSetting)super.set(var1);
      this.cachedValue = (Float)super.getValue();
      return var2;
   }

   public FloatSetting setVisible(Supplier<Boolean> var1) {
      return (FloatSetting)super.setVisible(var1);
   }

   public FloatSetting onAction(Runnable var1) {
      return (FloatSetting)super.onAction(() -> {
         var1.run();
         this.cachedValue = (Float)super.getValue();
      });
   }

   public FloatSetting onSetVisible(Runnable var1) {
      return (FloatSetting)super.onSetVisible(var1);
   }

   public Float getValue() {
      if (this.cachedValue == null) {
         this.cachedValue = (Float)super.getValue();
      }

      return this.cachedValue;
   }
}
