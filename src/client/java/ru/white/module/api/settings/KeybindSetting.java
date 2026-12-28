package ru.white.module.api.settings;

import ru.white.module.api.Module;
import ru.white.utils.animation.AnimationEasing;
import ru.white.utils.animation.EaseOutQuad;

import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class KeybindSetting extends Setting<Integer> {
   public final boolean allowMouse;
   public AnimationEasing animation = new EaseOutQuad(300, 1.0);
   private Integer cachedValue;

   public KeybindSetting(Module var1, String var2) {
      super(var1, var2, -1);
      this.allowMouse = true;
      this.cachedValue = -1;
   }

   public KeybindSetting(Module var1, String var2, boolean var3) {
      super(var1, var2, -1);
      this.allowMouse = var3;
      this.cachedValue = -1;
   }

   public KeybindSetting(Module var1, String var2, Integer var3) {
      super(var1, var2, var3);
      this.allowMouse = true;
      this.cachedValue = var3;
   }

   public KeybindSetting(Module var1, String var2, Integer var3, boolean var4) {
      super(var1, var2, var3);
      this.allowMouse = var4;
      this.cachedValue = var3;
   }

   public KeybindSetting setVisible(Supplier<Boolean> var1) {
      return (KeybindSetting)super.setVisible(var1);
   }

   public KeybindSetting set(Integer var1) {
      KeybindSetting var2 = (KeybindSetting)super.set(var1);
      this.cachedValue = (Integer)super.getValue();
      return var2;
   }

   public KeybindSetting onAction(Runnable var1) {
      return (KeybindSetting)super.onAction(() -> {
         var1.run();
         this.cachedValue = (Integer)super.getValue();
      });
   }

   public KeybindSetting onSetVisible(Runnable var1) {
      return (KeybindSetting)super.onSetVisible(var1);
   }

   public Integer get() {
      if (this.cachedValue == null) {
         this.cachedValue = (Integer)super.getValue();
      }

      return this.cachedValue;
   }

   public Integer getValue() {
      if (this.cachedValue == null) {
         this.cachedValue = (Integer)super.getValue();
      }

      return this.cachedValue;
   }
}
