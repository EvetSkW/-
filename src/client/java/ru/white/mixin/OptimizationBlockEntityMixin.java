package ru.white.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.render.block.entity.BlockEntityRenderManager;
import net.minecraft.client.render.block.entity.state.BlockEntityRenderState;
import net.minecraft.client.render.command.ModelCommandRenderer.CrumblingOverlayCommand;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.white.module.impl.render.OptimizationModule;

@Environment(EnvType.CLIENT)
@Mixin({BlockEntityRenderManager.class})
public abstract class OptimizationBlockEntityMixin {
   @Shadow
   private Vec3d cameraPos;

   @Inject(
      method = {"getRenderState"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private <E extends BlockEntity, S extends BlockEntityRenderState> void white$cullBlockEntity(
      E var1, float var2, CrumblingOverlayCommand var3, CallbackInfoReturnable<S> var4
   ) {
      if (this.cameraPos != null && !OptimizationModule.allowBlockEntity(var1.getPos().getSquaredDistance(this.cameraPos))) {
         var4.setReturnValue(null);
      }
   }
}
