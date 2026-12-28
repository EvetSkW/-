package ru.white.manager.events;

import ru.white.manager.event_impl.BaseEvent;
import ru.white.manager.event_impl.Cancellable;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class CancellableEvent extends BaseEvent implements Cancellable {
   private boolean cancelled;

   @Override
   public void setCancelled(boolean var1) {
      this.cancelled = var1;
   }

   @Override
   public void cancel() {
      Cancellable.super.cancel();
   }

   @Override
   public boolean isCancelled() {
      return this.cancelled;
   }
}
