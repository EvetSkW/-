package ru.white.utils;

import ru.white.MoluchClient;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public abstract class AutoSubscribeBase {
   public AutoSubscribeBase() {
      MoluchClient.eventHandler().subscribe(this);
   }
}

