package ru.white.module.api.settings;

import ru.white.module.api.Module;
import ru.white.utils.animation.Animator;
import ru.white.utils.math.EncodingRepairer;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class MultiBoolSetting extends Setting<Map<String, BoolSetting>> {
   private final Map<String, BoolSetting> settingsMap = new LinkedHashMap<>();
   public Animator animation = new Animator();
   public boolean opened;

   public MultiBoolSetting(Module var1, String var2, BoolSetting... var3) {
      super(var1, var2, new LinkedHashMap<>());

      for (BoolSetting var7 : var3) {
         this.getValue().put(var7.getName().toLowerCase(), var7);
         this.settingsMap.put(var7.getName().toLowerCase(), var7);
      }

      this.captureDefault();
   }

   @Override
   public void reset() {
      for (BoolSetting var2 : this.settingsMap.values()) {
         var2.reset();
      }
   }

   public BoolSetting get(String var1) {
      return this.settingsMap.get(EncodingRepairer.repair(var1).toLowerCase());
   }

   public boolean getValue(String var1) {
      BoolSetting var2 = this.get(var1);
      return var2 != null && var2.getValue() && this.getVisible().get();
   }

   public Collection<BoolSetting> getValues() {
      return this.getValue().values();
   }

   public MultiBoolSetting setVisible(Supplier<Boolean> var1) {
      return (MultiBoolSetting)super.setVisible(var1);
   }

   public MultiBoolSetting onAction(Runnable var1) {
      return (MultiBoolSetting)super.onAction(var1);
   }

   public MultiBoolSetting onSetVisible(Runnable var1) {
      return (MultiBoolSetting)super.onSetVisible(var1);
   }

   public String getNames() {
      ArrayList var1 = new ArrayList();

      for (BoolSetting var3 : this.getValues()) {
         if (var3.getValue()) {
            var1.add(var3.getName());
         }
      }

      return String.join(", ", var1);
   }

   public boolean isAnyTrue() {
      for (BoolSetting var2 : this.settingsMap.values()) {
         if (var2.getValue()) {
            return true;
         }
      }

      return false;
   }

      @Override
   public Animator getAnimation() {
      return this.animation;
   }
}
