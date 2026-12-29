package ru.white.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResult.Success;
import net.minecraft.world.InteractionResult.SwingSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.white.manager.event_impl.SlowEvent;
import ru.white.manager.event_impl.AttackTargetEvent;

@Environment(EnvType.CLIENT)
@Mixin({MultiPlayerGameMode.class})
public class ClientPlayerInteractionManagerMixin {
   @Inject(
      method = {"useItem"},
      at = {@At("RETURN")}
   )
   public void interactItemHook(Player var1, InteractionHand var2, CallbackInfoReturnable<InteractionResult> var3) {
      if (var3.getReturnValue() instanceof Success var4 && !var4.swingSource().equals(SwingSource.PREDICTED)) {
         SlowEvent var6 = new SlowEvent((byte)0);
         var6.hook();
      }
   }

   @Inject(
      method = {"attack"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void onAttackEntity(Player var1, Entity var2, CallbackInfo var3) {
      AttackTargetEvent var4 = new AttackTargetEvent(var2);
      var4.hook();
      if (var4.isCancelled()) {
         var3.cancel();
      }
   }

   @Inject(
      method = {"attack"},
      at = {@At("RETURN")}
   )
   private void afterAttackEntity(Player var1, Entity var2, CallbackInfo var3) {
   }

   @Inject(
      method = {"releaseUsingItem"},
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
      method = {"useItem"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void gameModeHook(Player var1, InteractionHand var2, CallbackInfoReturnable<InteractionResult> var3) {
      SlowEvent var4 = new SlowEvent((byte)-1);
      var4.hook();
      if (var4.isCancelled()) {
         var3.setReturnValue(InteractionResult.PASS);
      }
   }
}
