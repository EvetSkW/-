package ru.white.utils;

import ru.white.SkuikDLC;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public abstract class AutoSubscribeBase {
   public AutoSubscribeBase() {
      SkuikDLC.eventHandler().subscribe(this);
   }
}

