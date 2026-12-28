package ru.white.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import ru.white.module.impl.render.OptimizationModule;

@Environment(EnvType.CLIENT)
@Mixin({MinecraftClient.class})
public abstract class OptimizationMinecraftMixin {
   @ModifyReturnValue(
      method = {"usesImprovedTransparency"},
      at = {@At("RETURN")},
      require = 0
   )
   private static boolean white$fastTransparency(boolean var0) {
      return OptimizationModule.shaderTransparency(var0);
   }
}
