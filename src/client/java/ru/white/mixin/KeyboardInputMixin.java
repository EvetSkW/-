package ru.white.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Options;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.white.utils.player.MovementStrafe;
import ru.white.utils.player.PlayerInputData;

@Environment(EnvType.CLIENT)
@Mixin({KeyboardInput.class})
public abstract class KeyboardInputMixin extends ClientInput {
   @Shadow
   @Final
   private Options options;

   @ModifyExpressionValue(
      method = {"tick"},
      at = {@At(
         value = "NEW",
         target = "(ZZZZZZZ)Lnet/minecraft/world/entity/player/Input;"
      )}
   )
   private Input tickHook(Input var1) {
      PlayerInputData var2 = new PlayerInputData(var1);
      var2.hook();
      return var2.getInput();
   }

   @Unique
   private float abobaGetMovementMultiplier(boolean var1, boolean var2) {
      if (var1 == var2) {
         return 0.0F;
      } else {
         return var1 ? 1.0F : -1.0F;
      }
   }

   @Inject(
      method = {"tick"},
      at = {@At(
         value = "FIELD",
         target = "Lnet/minecraft/client/player/KeyboardInput;keyPresses:Lnet/minecraft/world/entity/player/Input;",
         ordinal = 0,
         shift = Shift.AFTER
      )},
      cancellable = true
   )
   public void injectInputEvent(CallbackInfo var1) {
      MovementStrafe var2 = new MovementStrafe(
         this.keyPresses,
         this.abobaGetMovementMultiplier(this.keyPresses.forward(), this.keyPresses.backward()),
         this.abobaGetMovementMultiplier(this.keyPresses.left(), this.keyPresses.right())
      );
      var2.hook();
      if (!var2.isCancelled()) {
         float var3 = var2.getForward();
         float var4 = var2.getStrafe();
         this.moveVector = new Vec2(var4, var3).normalized();
         Input var5 = var2.getInput();
         this.keyPresses = new Input(var3 > 0.0F, var3 < 0.0F, var4 > 0.0F, var4 < 0.0F, var5.jump(), var5.shift(), var5.sprint());
         var1.cancel();
      }
   }
}
