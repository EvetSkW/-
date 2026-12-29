package ru.white.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.white.module.impl.render.NoRenderModule;

@Environment(EnvType.CLIENT)
@Mixin({Camera.class})
public abstract class CameraSkyEffectMixin {
   @Inject(method = {"extractRenderState"}, at = {@At("RETURN")})
   private void updateSkyEffect(CameraRenderState state, DeltaTracker tracker, CallbackInfo ci) {
      NoRenderModule module = NoRenderModule.getInstance();
      if (module != null && module.isEnabled() && module.ignoreZalupa.getValue()
          && ((Camera) (Object) this).entity() instanceof LivingEntity entity
          && (entity.hasEffect(MobEffects.BLINDNESS) || entity.hasEffect(MobEffects.DARKNESS))) {
         state.entityRenderState.doesMobEffectBlockSky = false;
      }
   }
}
