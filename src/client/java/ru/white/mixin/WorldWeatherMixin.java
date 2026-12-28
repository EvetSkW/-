package ru.white.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.white.module.impl.render.WorldTweaks;

@Environment(EnvType.CLIENT)
@Mixin({Level.class})
public abstract class WorldWeatherMixin {
   private boolean isClientWorld() {
       return ((Object)this) instanceof ClientLevel;
   }

   @Inject(
      method = {"getRainLevel"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void overrideRainGradient(float var1, CallbackInfoReturnable<Float> var2) {
      WorldTweaks var3 = WorldTweaks.get();
      if (this.isClientWorld() && var3 != null && var3.isEnabled()) {
         var2.setReturnValue(var3.forcedRainGradient());
      }
   }

   @Inject(
      method = {"getThunderLevel"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void overrideThunderGradient(float var1, CallbackInfoReturnable<Float> var2) {
      WorldTweaks var3 = WorldTweaks.get();
      if (this.isClientWorld() && var3 != null && var3.isEnabled()) {
         var2.setReturnValue(var3.forcedThunderGradient());
      }
   }

   @Inject(
      method = {"isRaining"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void overrideRaining(CallbackInfoReturnable<Boolean> var1) {
      WorldTweaks var2 = WorldTweaks.get();
      if (this.isClientWorld() && var2 != null && var2.isEnabled()) {
         var1.setReturnValue(var2.isForcedRaining());
      }
   }

   @Inject(
      method = {"isThundering"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void overrideThundering(CallbackInfoReturnable<Boolean> var1) {
      WorldTweaks var2 = WorldTweaks.get();
      if (this.isClientWorld() && var2 != null && var2.isEnabled()) {
         var1.setReturnValue(var2.isForcedThundering());
      }
   }
}
