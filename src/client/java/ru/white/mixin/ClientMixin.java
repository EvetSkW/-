package ru.white.mixin;

import ru.white.MoluchClient;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.white.screen.WindowsDarkMode;
import ru.white.MoluchClient;
import ru.white.manager.event_impl.CooldownTickEvent;

@Environment(EnvType.CLIENT)
@Mixin({MinecraftClient.class})
public class ClientMixin {
   @Inject(
      method = {"onResolutionChanged"},
      at = {@At("TAIL")}
   )
   private void applyDarkMode(CallbackInfo var1) {
      MinecraftClient var2 = MinecraftClient.getInstance();
      WindowsDarkMode.enableImmersiveDarkMode(var2.getWindow().getHandle());
   }

   @Inject(
      method = {"tick"},
      at = {@At("TAIL")}
   )
   private void publishClientTick(CallbackInfo var1) {
       MinecraftClient var2 = ((MinecraftClient)(Object)this);
      if ((Integer)var2.options.getGuiScale().getValue() != 2) {
         var2.options.getGuiScale().setValue(2);
         var2.options.write();
      }

      MoluchClient.updateWindowTitle();
      if (!var2.isPaused()) {
         ClientPlayerEntity var3 = var2.player;
         ClientWorld var4 = var2.world;
         if (var3 != null && var4 != null) {
            MoluchClient.eventHandler().post(new CooldownTickEvent());
         }
      }
   }

   @Inject(
      method = {"getWindowTitle"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void getWindowTitle(CallbackInfoReturnable<String> var1) {
      var1.setReturnValue(MoluchClient.getWindowTitle());
   }
}

