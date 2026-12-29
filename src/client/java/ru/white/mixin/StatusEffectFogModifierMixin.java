package ru.white.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.fog.environment.MobEffectFogEnvironment;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.FogType;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.white.module.impl.render.NoRenderModule;

@Environment(EnvType.CLIENT)
@Mixin({MobEffectFogEnvironment.class})
public abstract class StatusEffectFogModifierMixin {
   @Shadow
   public abstract Holder<MobEffect> getMobEffect();

   @Inject(
      method = {"isApplicable"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void onShouldApply(@Nullable FogType var1, Entity var2, CallbackInfoReturnable<Boolean> var3) {
      NoRenderModule var4 = NoRenderModule.getInstance();
      if (var4.isEnabled()) {
         Holder var5 = this.getMobEffect();
         if (var4.ignoreZalupa.getValue() && var5 == MobEffects.BLINDNESS) {
            var3.setReturnValue(false);
         }

         if (var4.ignoreZalupa.getValue() && var5 == MobEffects.DARKNESS) {
            var3.setReturnValue(false);
         }
      }
   }
}
