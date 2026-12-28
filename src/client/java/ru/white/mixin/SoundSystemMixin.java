package ru.white.mixin;

import ru.white.MoluchClient;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.sound.SoundSystem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.white.MoluchClient;
import ru.white.manager.event_impl.SoundPlayEvent;

@Environment(EnvType.CLIENT)
@Mixin({SoundSystem.class})
public class SoundSystemMixin {
   @Inject(
      method = {"play(Lnet/minecraft/client/sound/SoundInstance;)Lnet/minecraft/client/sound/SoundSystem$PlayResult;"},
      at = {@At("HEAD")},
      require = 0
   )
   private void onPlay(SoundInstance var1, CallbackInfoReturnable<Object> var2) {
      if (var1 != null) {
         MoluchClient.eventHandler().post(new SoundPlayEvent(var1));
      }
   }

   @Inject(
      method = {"play(Lnet/minecraft/client/sound/SoundInstance;I)V"},
      at = {@At("HEAD")},
      require = 0
   )
   private void onPlayDelayed(SoundInstance var1, int var2, CallbackInfo var3) {
      if (var1 != null) {
         MoluchClient.eventHandler().post(new SoundPlayEvent(var1));
      }
   }
}

