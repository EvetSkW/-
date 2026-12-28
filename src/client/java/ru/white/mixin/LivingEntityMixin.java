package ru.white.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffectUtil;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.registry.entry.RegistryEntry;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.white.utils.math.RenderMathUtils;
import ru.white.module.impl.player.NoDelayModule;
import ru.white.manager.event_impl.EmptyEvent;
import ru.white.manager.event_impl.SwingDurationEvent;
import ru.white.utils.MinecraftAccessor;

@Environment(EnvType.CLIENT)
@Mixin({LivingEntity.class})
public abstract class LivingEntityMixin implements MinecraftAccessor {
   @Shadow
   public abstract boolean hasStatusEffect(RegistryEntry<StatusEffect> var1);

   @Shadow
   @Nullable
   public abstract StatusEffectInstance getStatusEffect(RegistryEntry<StatusEffect> var1);

   @ModifyConstant(
      method = {"tickMovement"},
      constant = {@Constant(
         intValue = 10
      )}
   )
   private int modifyJumpTicks(int var1) {
       LivingEntity var2 = ((LivingEntity)(Object)this);
       if (var2 instanceof ClientPlayerEntity) {
          NoDelayModule var3 = NoDelayModule.get();
         if (var3 != null && var3.isEnabled() && var3.jump.getValue()) {
            return RenderMathUtils.randomInt(0, 3);
         }
      }

      return var1;
   }

   @Inject(
      method = {"getHandSwingDuration"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void swingProgressHook(CallbackInfoReturnable<Integer> var1) {
       if ((Object)this == mc.player) {
         SwingDurationEvent var2 = new SwingDurationEvent();
         var2.hook();
         if (var2.isCancelled()) {
            float var3 = var2.getAnimation();
            if (StatusEffectUtil.hasHaste(mc.player)) {
               var3 *= (float)(6 - (1 + StatusEffectUtil.getHasteAmplifier(mc.player)));
            } else {
               var3 *= (float)(this.hasStatusEffect(StatusEffects.MINING_FATIGUE) ? 6 + (1 + this.getStatusEffect(StatusEffects.MINING_FATIGUE).getAmplifier()) * 2 : 6);
            }

            var1.setReturnValue((int)var3);
         }
      }
   }

   @Inject(
      method = {"jump"},
      at = {@At("HEAD")}
   )
   public void jumpYo(CallbackInfo var1) {
       LivingEntity var2 = ((LivingEntity)(Object)this);
       if (var2 instanceof ClientPlayerEntity) {
          new EmptyEvent().hook();
      }
   }
}
