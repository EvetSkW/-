package ru.white.manager.event_impl;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.resources.sounds.SoundInstance;

@Environment(EnvType.CLIENT)
public class SoundPlayEvent extends BaseEvent {
   private SoundInstance sound;

      public SoundInstance getSound() {
      return this.sound;
   }

      public SoundPlayEvent(SoundInstance var1) {
      this.sound = var1;
   }
}
