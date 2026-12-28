package ru.white.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.ClientClockManager.ClientClockInstance;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.clock.WorldClocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.white.module.impl.render.WorldTweaks;

import java.util.Optional;

@Environment(EnvType.CLIENT)
@Mixin({ClientClockInstance.class})
public abstract class ClientWorldPropertiesMixin {
   @Inject(
      method = {"totalTicks"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void hookGetTime(CallbackInfoReturnable<Long> var1) {
      WorldTweaks tweaks = WorldTweaks.get();
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft == null || minecraft.level == null || tweaks == null || !tweaks.isEnabled() || !tweaks.times.getValue()) {
         return;
      }

      Optional<Holder.Reference<WorldClock>> clock = minecraft.level.registryAccess().get(WorldClocks.OVERWORLD);
      if (clock.isPresent() && minecraft.level.clockManager().getInstance(clock.get()) == (Object)this) {
         var1.setReturnValue((long)(tweaks.time.getValue() * 1000.0F));
      }
   }
}
