package ru.white.manager.event_impl;

import ru.white.MoluchClient;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class BaseEvent {
   public String getName() {
      return this.getClass().getSimpleName().toLowerCase();
   }

   public void hook() {
      MoluchClient.eventHandler().post(this);
   }
}

