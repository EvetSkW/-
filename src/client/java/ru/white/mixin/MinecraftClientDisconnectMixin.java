package ru.white.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.white.module.impl.player.PvpSafeModule;

@Environment(EnvType.CLIENT)
@Mixin({Minecraft.class})
public class MinecraftClientDisconnectMixin {
   @Inject(
      method = {"disconnectWithProgressScreen", "disconnectWithSavingScreen"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void pvpSafe$blockLeave(CallbackInfo var1) {
      if (PvpSafeModule.isActive()) {
         var1.cancel();
      }
   }
}
