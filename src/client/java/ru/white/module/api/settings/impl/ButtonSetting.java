package ru.white.module.api.settings.impl;

import ru.white.module.api.Module;
import ru.white.module.api.settings.Setting;
import ru.white.utils.animation.Animator;
import ru.white.utils.animation.EasingFunctions;

import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class ButtonSetting extends Setting<Boolean> {
   private final Runnable action;
   public final Animator pressAnim = new Animator();

   public ButtonSetting(Module var1, String var2, Runnable var3) {
      super(var1, var2, false);
      this.action = var3;
   }

   public void press() {
      if (this.action != null) {
         this.action.run();
      }

      this.pressAnim.set(1.0);
      this.pressAnim.run(0.0, 0.45F, EasingFunctions.QUAD_OUT);
   }

   public ButtonSetting setVisible(Supplier<Boolean> var1) {
      return (ButtonSetting)super.setVisible(var1);
   }
}
