package ru.white.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.render.fog.StatusEffectFogModifier;
import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.registry.entry.RegistryEntry;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.white.module.impl.render.NoRenderModule;

@Environment(EnvType.CLIENT)
@Mixin({StatusEffectFogModifier.class})
public abstract class StatusEffectFogModifierMixin {
   @Shadow
   public abstract RegistryEntry<StatusEffect> getStatusEffect();

   @Inject(
      method = {"shouldApply"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void onShouldApply(@Nullable CameraSubmersionType var1, Entity var2, CallbackInfoReturnable<Boolean> var3) {
      NoRenderModule var4 = NoRenderModule.getInstance();
      if (var4.isEnabled()) {
         RegistryEntry var5 = this.getStatusEffect();
         if (var4.ignoreZalupa.getValue() && var5 == StatusEffects.BLINDNESS) {
            var3.setReturnValue(false);
         }

         if (var4.ignoreZalupa.getValue() && var5 == StatusEffects.DARKNESS) {
            var3.setReturnValue(false);
         }
      }
   }
}
