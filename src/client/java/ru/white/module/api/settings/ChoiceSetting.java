package ru.white.module.api.settings;

import ru.white.module.api.Module;
import ru.white.utils.animation.AnimationEasing;
import ru.white.utils.animation.EaseOutQuad;

import java.util.List;
import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class ChoiceSetting extends Setting<String> {
   public List<String> values;
   private String cachedValue;
   public AnimationEasing animation = new EaseOutQuad(300, 1.0);
   public boolean opened;

   public ChoiceSetting(Module var1, String var2, String... var3) {
      super(var1, var2, var3[0]);
      this.values = List.of(var3);
      this.set(var3[0]);
      this.cachedValue = var3[0];
   }

   public int getIndex() {
      int var1 = 0;

      for (String var3 : this.values) {
         if (var3.equalsIgnoreCase(this.getValue())) {
            return var1;
         }

         var1++;
      }

      return 0;
   }

   public boolean is(String var1) {
      return this.getValue().equalsIgnoreCase(var1) && this.getVisible().get();
   }

   public ChoiceSetting set(String var1) {
      ChoiceSetting var2 = (ChoiceSetting)super.set(var1);
      this.cachedValue = (String)super.getValue();
      return var2;
   }

   public ChoiceSetting setVisible(Supplier<Boolean> var1) {
      return (ChoiceSetting)super.setVisible(var1);
   }

   public ChoiceSetting onAction(Runnable var1) {
      return (ChoiceSetting)super.onAction(() -> {
         var1.run();
         this.cachedValue = (String)super.getValue();
      });
   }

   public ChoiceSetting onSetVisible(Runnable var1) {
      return (ChoiceSetting)super.onSetVisible(var1);
   }

   public String getValue() {
      if (this.cachedValue == null) {
         this.cachedValue = (String)super.getValue();
      }

      return this.cachedValue;
   }
}
