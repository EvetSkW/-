package ru.white.module.api.settings;

import ru.white.module.api.Module;
import ru.white.utils.animation.AnimationEasing;
import ru.white.utils.animation.EaseOutQuad;

import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class BoolSetting extends Setting<Boolean> {
   private Boolean cachedValue;
   public AnimationEasing animation = new EaseOutQuad(300, 1.0);
   public AnimationEasing animation2 = new EaseOutQuad(300, 1.0);
   public AnimationEasing animation3 = new EaseOutQuad(300, 1.0);

   public BoolSetting(String var1, Boolean var2) {
      super(var1, var2);
      this.cachedValue = var2;
   }

   public BoolSetting(Module var1, String var2, Boolean var3) {
      super(var1, var2, var3);
      this.cachedValue = var3;
   }

   public static BoolSetting of(String var0, Boolean var1) {
      return new BoolSetting(var0, var1);
   }

   public BoolSetting setVisible(Supplier<Boolean> var1) {
      return (BoolSetting)super.setVisible(var1);
   }

   public BoolSetting set(Boolean var1) {
      BoolSetting var2 = (BoolSetting)super.set(var1);
      this.cachedValue = (Boolean)super.getValue() && this.getVisible().get();
      return var2;
   }

   public BoolSetting onAction(Runnable var1) {
      return (BoolSetting)super.onAction(() -> {
         var1.run();
         this.cachedValue = (Boolean)super.getValue() && this.getVisible().get();
      });
   }

   public BoolSetting onSetVisible(Runnable var1) {
      return (BoolSetting)super.onSetVisible(var1);
   }

   public Boolean getValue() {
      if (this.cachedValue == null) {
         this.cachedValue = (Boolean)super.getValue();
      }

      return this.cachedValue && this.getVisible().get();
   }
}
