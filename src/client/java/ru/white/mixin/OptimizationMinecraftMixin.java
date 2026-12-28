package ru.white.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import ru.white.module.impl.render.OptimizationModule;

@Environment(EnvType.CLIENT)
@Mixin({GameRenderer.class})
public abstract class OptimizationMinecraftMixin {
   @ModifyReturnValue(
      method = {"useImprovedTransparency"},
      at = {@At("RETURN")},
      require = 0
   )
   private boolean white$fastTransparency(boolean var0) {
      return OptimizationModule.shaderTransparency(var0);
   }
}
