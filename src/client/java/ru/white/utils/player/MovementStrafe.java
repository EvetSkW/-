package ru.white.utils.player;

import ru.white.manager.events.CancellableEvent;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.PlayerInput;

@Environment(EnvType.CLIENT)
public class MovementStrafe extends CancellableEvent {
   private PlayerInput input;
   private float forward;
   private float strafe;

   public void setDirectionalLow(boolean var1, boolean var2, boolean var3, boolean var4) {
      this.input = new PlayerInput(var1, var2, var3, var4, this.input.jump(), this.input.sneak(), this.input.sprint());
   }

      public PlayerInput getInput() {
      return this.input;
   }

      public float getForward() {
      return this.forward;
   }

      public float getStrafe() {
      return this.strafe;
   }

      public void setInput(PlayerInput var1) {
      this.input = var1;
   }

      public void setForward(float var1) {
      this.forward = var1;
   }

      public void setStrafe(float var1) {
      this.strafe = var1;
   }

      public MovementStrafe(PlayerInput var1, float var2, float var3) {
      this.input = var1;
      this.forward = var2;
      this.strafe = var3;
   }
}
