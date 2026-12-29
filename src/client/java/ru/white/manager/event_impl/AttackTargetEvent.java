package ru.white.manager.event_impl;

import ru.white.manager.events.CancellableEvent;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.world.entity.Entity;

@Environment(EnvType.CLIENT)
public class AttackTargetEvent extends CancellableEvent {
   private Entity target;

      public Entity getTarget() {
      return this.target;
   }

      public void setTarget(Entity var1) {
      this.target = var1;
   }

      public AttackTargetEvent(Entity var1) {
      this.target = var1;
   }
}
