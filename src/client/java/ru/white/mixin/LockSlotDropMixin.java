package ru.white.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.white.MoluchClient;
import ru.white.module.impl.player.LockSlotModule;

@Environment(EnvType.CLIENT)
@Mixin({MultiPlayerGameMode.class})
public abstract class LockSlotDropMixin {
   @Inject(method = {"dropItem"}, at = {@At("HEAD")}, cancellable = true)
   private void onDropSelectedItem(LocalPlayer player, boolean dropAll, CallbackInfo ci) {
      LockSlotModule module = MoluchClient.get().moduleManager().get(LockSlotModule.class);
      if (module != null && module.isEnabled()) {
         int slot = player.getInventory().getSelectedSlot();
         if (module.isSlotLocked(slot) || module.isDropProtected(player.getMainHandItem(), slot)) {
            ci.cancel();
         }
      }
   }
}
