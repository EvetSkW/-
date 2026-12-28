package ru.white.mixin;

import ru.white.MoluchClient;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.white.screen.WindowsDarkMode;
import ru.white.MoluchClient;
import ru.white.manager.event_impl.CooldownTickEvent;

@Environment(EnvType.CLIENT)
@Mixin({Minecraft.class})
public class ClientMixin {
   @Inject(
      method = {"resizeGui"},
      at = {@At("TAIL")}
   )
   private void applyDarkMode(CallbackInfo var1) {
      Minecraft var2 = Minecraft.getInstance();
      WindowsDarkMode.enableImmersiveDarkMode(var2.getWindow().handle());
   }

   @Inject(
      method = {"tick"},
      at = {@At("TAIL")}
   )
   private void publishClientTick(CallbackInfo var1) {
       Minecraft var2 = ((Minecraft)(Object)this);
      if ((Integer)var2.options.guiScale().get() != 2) {
         var2.options.guiScale().set(2);
         var2.options.save();
      }

      MoluchClient.updateWindowTitle();
      if (!var2.isPaused()) {
         LocalPlayer var3 = var2.player;
         ClientLevel var4 = var2.level;
         if (var3 != null && var4 != null) {
            MoluchClient.eventHandler().post(new CooldownTickEvent());
         }
      }
   }

   @Inject(
      method = {"createTitle"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void getWindowTitle(CallbackInfoReturnable<String> var1) {
      var1.setReturnValue(MoluchClient.getWindowTitle());
   }
}

