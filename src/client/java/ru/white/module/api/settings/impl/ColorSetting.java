package ru.white.module.api.settings.impl;

import ru.white.module.api.Module;
import ru.white.module.api.settings.Setting;
import ru.white.utils.animation.AnimationEasing;
import ru.white.utils.animation.EaseOutQuad;
import ru.white.utils.math.ColorUtils;

import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class ColorSetting extends Setting<Integer> {
   private Integer cachedValue;
   public boolean pickerOpen = false;
   public AnimationEasing pickerAnim = new EaseOutQuad(220, 1.0);

   public ColorSetting(Module var1, String var2) {
      super(var1, var2, ColorUtils.RED);
      this.cachedValue = ColorUtils.RED;
   }

   public ColorSetting(Module var1, String var2, Integer var3) {
      super(var1, var2, var3);
      this.cachedValue = var3;
   }

   public ColorSetting set(Integer var1) {
      ColorSetting var2 = (ColorSetting)super.set(var1);
      this.cachedValue = (Integer)super.getValue();
      return var2;
   }

   public ColorSetting setVisible(Supplier<Boolean> var1) {
      return (ColorSetting)super.setVisible(var1);
   }

   public ColorSetting onAction(Runnable var1) {
      return (ColorSetting)super.onAction(() -> {
         var1.run();
         this.cachedValue = (Integer)super.getValue();
      });
   }

   public ColorSetting onSetVisible(Runnable var1) {
      return (ColorSetting)super.onSetVisible(var1);
   }

   public Integer getValue() {
      if (this.cachedValue == null) {
         this.cachedValue = (Integer)super.getValue();
      }

      return this.cachedValue;
   }
}
