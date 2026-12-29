package ru.white.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.white.module.impl.player.PvpSafeModule;

@Environment(EnvType.CLIENT)
@Mixin({PauseScreen.class})
public class GameMenuScreenMixin {
   @Shadow
   private Button disconnectButton;

   @Inject(
      method = {"extractRenderState"},
      at = {@At("HEAD")}
   )
   private void pvpSafe$disableExit(GuiGraphicsExtractor var1, int var2, int var3, float var4, CallbackInfo var5) {
      if (this.disconnectButton != null) {
         this.disconnectButton.active = !PvpSafeModule.isActive();
      }
   }
}
