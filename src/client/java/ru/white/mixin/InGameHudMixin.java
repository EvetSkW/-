package ru.white.mixin;

import ru.white.MoluchClient;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.white.module.impl.render.CrosshairModule;
import ru.white.module.impl.render.NoRenderModule;
import ru.white.module.impl.render.HudSettingsModule;
import ru.white.module.impl.render.BoardSpoofer;

@Environment(EnvType.CLIENT)
@Mixin({Hud.class})
public abstract class InGameHudMixin {
   @Inject(
      method = {"extractEffects"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void onRenderStatusEffectOverlay(GuiGraphicsExtractor var1, DeltaTracker var2, CallbackInfo var3) {
      var3.cancel();
   }

   @Inject(
      method = {"extractCrosshair"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void removeVanillaCrosshair(GuiGraphicsExtractor var1, DeltaTracker var2, CallbackInfo var3) {
      try {
         CrosshairModule var4 = CrosshairModule.getInstance();
         if (var4.isEnabled()) {
            var3.cancel();
         }
      } catch (Exception var5) {
      }
   }

   @Inject(
      method = {"extractConfusionOverlay"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void onRenderNauseaOverlay(GuiGraphicsExtractor var1, float var2, CallbackInfo var3) {
      NoRenderModule var4 = NoRenderModule.getInstance();
      if (var4 != null && var4.isEnabled() && var4.ignoreZalupa.getValue()) {
         var3.cancel();
      }
   }

   @Inject(
      method = {"extractItemHotbar"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void onRenderHotbar(GuiGraphicsExtractor var1, DeltaTracker var2, CallbackInfo var3) {
      HudSettingsModule var4 = MoluchClient.get().moduleManager().get(HudSettingsModule.class);
      if (var4 != null && var4.isEnabled() && var4.element.getValue("Hotbar")) {
         var3.cancel();
      }
   }

   @ModifyArg(
      method = {"lambda$displayScoreboardSidebar$1"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/Hud$1DisplayEntry;<init>(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/Component;I)V"
      ),
      index = 0
   )
   private Component spoofBoardEntry(Component var1) {
      BoardSpoofer var2 = MoluchClient.get().moduleManager().get(BoardSpoofer.class);
      if (var2 != null && var2.isEnabled()) {
         try {
            return var2.replace(var1);
         } catch (Exception var4) {
            return var1;
         }
      } else {
         return var1;
      }
   }

   @Inject(
      method = {"extractBossOverlay"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void onRenderBossBar(GuiGraphicsExtractor var1, DeltaTracker var2, CallbackInfo var3) {
      NoRenderModule var4 = NoRenderModule.getInstance();
      if (var4 != null && var4.isEnabled() && var4.ignoreBossBar.getValue()) {
         var3.cancel();
      }
   }
}

