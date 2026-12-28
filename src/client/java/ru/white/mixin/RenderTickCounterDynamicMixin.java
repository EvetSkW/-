package ru.white.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.white.utils.SpeedProvider;

@Environment(EnvType.CLIENT)
@Mixin(
   targets = {"net/minecraft/client/render/RenderTickCounter$Dynamic"}
)
public class RenderTickCounterDynamicMixin implements SpeedProvider {
   @Unique
   private float speed = 1.0F;
   @Shadow
   private float dynamicDeltaTicks;

   @Override
   public float getSpeed() {
      return this.speed;
   }

   @Override
   public void setSpeed(float var1) {
      this.speed = var1;
   }

   @Inject(
      method = {"beginRenderTick(JZ)I"},
      at = {@At("TAIL")}
   )
   private void applySpeedToDelta(long var1, boolean var2, CallbackInfoReturnable<Integer> var3) {
      this.dynamicDeltaTicks = this.dynamicDeltaTicks * this.speed;
   }
}
