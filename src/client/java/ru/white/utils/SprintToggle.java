package ru.white.utils;

import ru.white.manager.event_impl.BaseEvent;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class SprintToggle extends BaseEvent {
   private boolean sprintState;

      public boolean isSprintState() {
      return this.sprintState;
   }

      public void setSprintState(boolean var1) {
      this.sprintState = var1;
   }

      @Override
   public String toString() {
      return "ActionEvent(sprintState=" + this.isSprintState() + ")";
   }

      public SprintToggle(boolean var1) {
      this.sprintState = var1;
   }

      @Override
   public boolean equals(Object var1) {
      if (var1 == this) {
         return true;
      } else if (!(var1 instanceof SprintToggle var2)) {
         return false;
      } else if (!var2.canEqual(this)) {
         return false;
      } else {
         return !super.equals(var1) ? false : this.isSprintState() == var2.isSprintState();
      }
   }

      protected boolean canEqual(Object var1) {
      return var1 instanceof SprintToggle;
   }

      @Override
   public int hashCode() {
      byte var1 = 59;
      int var2 = super.hashCode();
      return var2 * 59 + (this.isSprintState() ? 79 : 97);
   }
}
