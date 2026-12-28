package ru.white.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ActionResult.Success;
import net.minecraft.util.ActionResult.SwingSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.white.manager.event_impl.SlowEvent;
import ru.white.manager.event_impl.AttackTargetEvent;

@Environment(EnvType.CLIENT)
@Mixin({ClientPlayerInteractionManager.class})
public class ClientPlayerInteractionManagerMixin {
   @Inject(
      method = {"interactItem"},
      at = {@At("RETURN")}
   )
   public void interactItemHook(PlayerEntity var1, Hand var2, CallbackInfoReturnable<ActionResult> var3) {
      if (var3.getReturnValue() instanceof Success var4 && !var4.swingSource().equals(SwingSource.CLIENT)) {
         SlowEvent var6 = new SlowEvent((byte)0);
         var6.hook();
      }
   }

   @Inject(
      method = {"attackEntity"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void onAttackEntity(PlayerEntity var1, Entity var2, CallbackInfo var3) {
      AttackTargetEvent var4 = new AttackTargetEvent(var2);
      var4.hook();
      if (var4.isCancelled()) {
         var3.cancel();
      }
   }

   @Inject(
      method = {"attackEntity"},
      at = {@At("RETURN")}
   )
   private void afterAttackEntity(PlayerEntity var1, Entity var2, CallbackInfo var3) {
   }

   @Inject(
      method = {"stopUsingItem"},
      at = {@At("HEAD")},
      cancellable = true
   )
   public void stopUsingItemHook(CallbackInfo var1) {
      SlowEvent var2 = new SlowEvent((byte)2);
      var2.hook();
      if (var2.isCancelled()) {
         var1.cancel();
      }
   }

   @Inject(
      method = {"interactItem"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void gameModeHook(PlayerEntity var1, Hand var2, CallbackInfoReturnable<ActionResult> var3) {
      SlowEvent var4 = new SlowEvent((byte)-1);
      var4.hook();
      if (var4.isCancelled()) {
         var3.setReturnValue(ActionResult.PASS);
      }
   }
}
