package ru.white.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.white.module.impl.render.OptimizationModule;

@Environment(EnvType.CLIENT)
@Mixin({BlockEntityRenderDispatcher.class})
public abstract class OptimizationBlockEntityMixin {
   @Shadow
   private Vec3 cameraPos;

   @Inject(
      method = {"tryExtractRenderState"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private <E extends BlockEntity, S extends BlockEntityRenderState> void white$cullBlockEntity(
      E var1, float var2, CrumblingOverlay var3, boolean var4, CallbackInfoReturnable<S> var5
   ) {
      if (this.cameraPos != null && !OptimizationModule.allowBlockEntity(var1.getBlockPos().distToCenterSqr(this.cameraPos))) {
         var5.setReturnValue(null);
      }
   }
}
