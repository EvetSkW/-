package ru.white.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.white.utils.SpeedProvider;

@Environment(EnvType.CLIENT)
@Mixin(targets = {"net.minecraft.client.DeltaTracker$Timer"})
public class RenderTickCounterDynamicMixin implements SpeedProvider {
   @Unique
   private float speed = 1.0F;
   @Shadow
   private float deltaTicks;

   @Override
   public float getSpeed() {
      return this.speed;
   }

   @Override
   public void setSpeed(float var1) {
      this.speed = var1;
   }

   @Inject(
      method = {"advanceGameTime(J)I"},
      at = {@At("TAIL")}
   )
   private void applySpeedToDelta(long var1, CallbackInfoReturnable<Integer> var3) {
      this.deltaTicks = this.deltaTicks * this.speed;
   }
}
