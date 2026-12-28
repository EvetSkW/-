package ru.white.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.LivingEntity.SwingDescription;
import net.minecraft.world.item.component.SwingAnimation;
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
   public abstract boolean hasEffect(Holder<MobEffect> var1);

   @Shadow
   @Nullable
   public abstract MobEffectInstance getEffect(Holder<MobEffect> var1);

   @ModifyConstant(
      method = {"aiStep"},
      constant = {@Constant(
         intValue = 10
      )}
   )
   private int modifyJumpTicks(int var1) {
       LivingEntity var2 = ((LivingEntity)(Object)this);
       if (var2 instanceof LocalPlayer) {
          NoDelayModule var3 = NoDelayModule.get();
         if (var3 != null && var3.isEnabled() && var3.jump.getValue()) {
            return RenderMathUtils.randomInt(0, 3);
         }
      }

      return var1;
   }

   @Inject(
      method = {"getCurrentSwing"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void swingProgressHook(CallbackInfoReturnable<SwingDescription> var1) {
       if ((Object)this == mc.player) {
         SwingDurationEvent var2 = new SwingDurationEvent();
         var2.hook();
         if (var2.isCancelled()) {
            float var3 = var2.getAnimation();
            if (MobEffectUtil.hasDigSpeed(mc.player)) {
               var3 *= (float)(6 - (1 + MobEffectUtil.getDigSpeedAmplification(mc.player)));
            } else {
               var3 *= (float)(this.hasEffect(MobEffects.MINING_FATIGUE) ? 6 + (1 + this.getEffect(MobEffects.MINING_FATIGUE).getAmplifier()) * 2 : 6);
            }

            SwingDescription current = var1.getReturnValue();
            if (current != null) {
               int duration = (int)var3;
               var1.setReturnValue(new SwingDescription(current.hand(), new SwingAnimation(current.animation().type(), duration), duration));
            }
         }
      }
   }

   @Inject(
      method = {"jumpFromGround"},
      at = {@At("HEAD")}
   )
   public void jumpYo(CallbackInfo var1) {
       LivingEntity var2 = ((LivingEntity)(Object)this);
       if (var2 instanceof LocalPlayer) {
          new EmptyEvent().hook();
      }
   }
}
