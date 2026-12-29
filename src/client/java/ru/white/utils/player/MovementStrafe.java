package ru.white.utils.player;

import ru.white.manager.events.CancellableEvent;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.world.entity.player.Input;

@Environment(EnvType.CLIENT)
public class MovementStrafe extends CancellableEvent {
   private Input input;
   private float forward;
   private float strafe;

   public void setDirectionalLow(boolean var1, boolean var2, boolean var3, boolean var4) {
      this.input = new Input(var1, var2, var3, var4, this.input.jump(), this.input.shift(), this.input.sprint());
   }

      public Input getInput() {
      return this.input;
   }

      public float getForward() {
      return this.forward;
   }

      public float getStrafe() {
      return this.strafe;
   }

      public void setInput(Input var1) {
      this.input = var1;
   }

      public void setForward(float var1) {
      this.forward = var1;
   }

      public void setStrafe(float var1) {
      this.strafe = var1;
   }

      public MovementStrafe(Input var1, float var2, float var3) {
      this.input = var1;
      this.forward = var2;
      this.strafe = var3;
   }
}
