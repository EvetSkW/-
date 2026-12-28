package ru.white.utils.animation;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public enum EasingDirection {
   FORWARDS,
   BACKWARDS;

   public EasingDirection opposite() {
      return this == FORWARDS ? BACKWARDS : FORWARDS;
   }
}
