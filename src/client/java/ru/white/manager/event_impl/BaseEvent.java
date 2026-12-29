package ru.white.manager.event_impl;

import ru.white.SkuikDLC;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class BaseEvent {
   public String getName() {
      return this.getClass().getSimpleName().toLowerCase();
   }

   public void hook() {
      SkuikDLC.eventHandler().post(this);
   }
}

