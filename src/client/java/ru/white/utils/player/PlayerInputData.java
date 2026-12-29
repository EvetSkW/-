package ru.white.utils.player;

import ru.white.manager.events.CancellableEvent;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.world.entity.player.Input;

@Environment(EnvType.CLIENT)
public class PlayerInputData extends CancellableEvent {
   private Input input;

   public void setJumping(boolean var1) {
      this.input = new Input(
         this.input.forward(), this.input.backward(), this.input.left(), this.input.right(), var1, this.input.shift(), this.input.sprint()
      );
   }

   public void setDirectional(boolean var1, boolean var2, boolean var3, boolean var4) {
      this.input = new Input(var1, var2, var3, var4, this.input.jump(), this.input.shift(), this.input.sprint());
   }

   public void inputNone() {
      this.input = new Input(false, false, false, false, false, false, false);
   }

   public int forward() {
      return this.input.forward() ? 1 : (this.input.backward() ? -1 : 0);
   }

   public float sideways() {
      return this.input.left() ? 1.0F : (this.input.right() ? -1.0F : 0.0F);
   }

      public Input getInput() {
      return this.input;
   }

      public void setInput(Input var1) {
      this.input = var1;
   }

      public PlayerInputData(Input var1) {
      this.input = var1;
   }
}
