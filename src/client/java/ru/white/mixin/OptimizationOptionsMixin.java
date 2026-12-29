package ru.white.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import ru.white.module.impl.render.OptimizationModule;

@Environment(EnvType.CLIENT)
@Mixin({Options.class})
public abstract class OptimizationOptionsMixin {
   @ModifyReturnValue(
      method = {"getEffectiveRenderDistance"},
      at = {@At("RETURN")},
      require = 0
   )
   private int white$capDistance(int var1) {
      return OptimizationModule.capEffectiveRenderDistance(var1);
   }
}
