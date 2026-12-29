package ru.white.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.white.module.impl.render.OptimizationModule;

@Environment(EnvType.CLIENT)
@Mixin({ParticleEngine.class})
public abstract class OptimizationParticleMixin {
   @Inject(
      method = {"add(Lnet/minecraft/client/particle/Particle;)V"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void white$cullParticle(Particle var1, CallbackInfo var2) {
      AABB var3 = var1.getBoundingBox();
      if (!OptimizationModule.allowParticle(
         (var3.minX + var3.maxX) * 0.5, (var3.minY + var3.maxY) * 0.5, (var3.minZ + var3.maxZ) * 0.5
      )) {
         var2.cancel();
      }
   }
}
