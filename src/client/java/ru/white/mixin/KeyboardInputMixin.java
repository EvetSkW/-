package ru.white.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.input.Input;
import net.minecraft.client.input.KeyboardInput;
import net.minecraft.client.option.GameOptions;
import net.minecraft.util.PlayerInput;
import net.minecraft.util.math.Vec2f;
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
public abstract class KeyboardInputMixin extends Input {
   @Shadow
   @Final
   private GameOptions settings;

   @ModifyExpressionValue(
      method = {"tick"},
      at = {@At(
         value = "NEW",
         target = "(ZZZZZZZ)Lnet/minecraft/util/PlayerInput;"
      )}
   )
   private PlayerInput tickHook(PlayerInput var1) {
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
         target = "Lnet/minecraft/client/input/KeyboardInput;playerInput:Lnet/minecraft/util/PlayerInput;",
         ordinal = 0,
         shift = Shift.AFTER
      )},
      cancellable = true
   )
   public void injectInputEvent(CallbackInfo var1) {
      MovementStrafe var2 = new MovementStrafe(
         this.playerInput,
         this.abobaGetMovementMultiplier(this.playerInput.forward(), this.playerInput.backward()),
         this.abobaGetMovementMultiplier(this.playerInput.left(), this.playerInput.right())
      );
      var2.hook();
      if (!var2.isCancelled()) {
         float var3 = var2.getForward();
         float var4 = var2.getStrafe();
         this.movementVector = new Vec2f(var4, var3).normalize();
         PlayerInput var5 = var2.getInput();
         this.playerInput = new PlayerInput(var3 > 0.0F, var3 < 0.0F, var4 > 0.0F, var4 < 0.0F, var5.jump(), var5.sneak(), var5.sprint());
         var1.cancel();
      }
   }
}
