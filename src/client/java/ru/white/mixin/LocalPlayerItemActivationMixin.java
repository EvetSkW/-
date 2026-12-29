package ru.white.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.white.module.impl.render.NoRenderModule;

@Environment(EnvType.CLIENT)
@Mixin({LocalPlayer.class})
public abstract class LocalPlayerItemActivationMixin {
   @Inject(method = {"displayItemActivation"}, at = {@At("HEAD")}, cancellable = true)
   private void onShowFloatingItem(ItemStack stack, CallbackInfo ci) {
      NoRenderModule module = NoRenderModule.getInstance();
      if (module != null && module.isEnabled() && module.ignoreTotemPop.getValue()) {
         ci.cancel();
      }
   }
}
