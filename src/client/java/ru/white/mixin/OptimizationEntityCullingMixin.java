package ru.white.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import ru.white.module.impl.render.OptimizationModule;

@Environment(EnvType.CLIENT)
@Mixin({EntityRenderDispatcher.class})
public abstract class OptimizationEntityCullingMixin {
   @ModifyReturnValue(
      method = {"shouldRender"},
      at = {@At("RETURN")},
      require = 0
   )
   private boolean white$occlusionCull(boolean var1, Entity var2, Frustum var3, double var4, double var6, double var8, float var10) {
      return OptimizationModule.shouldRenderEntity(var1, var2, var4, var6, var8);
   }
}
