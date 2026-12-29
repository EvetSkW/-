package ru.white.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.white.manager.event_impl.KeyPressEvent;
import ru.white.utils.KeyCodeConverter;

@Environment(EnvType.CLIENT)
@Mixin({KeyboardHandler.class})
public class KeyboardMixin {

   @Shadow
   @Final
   private Minecraft minecraft;

   @Inject(
           method = {"keyPress"},
           at = {@At("HEAD")}
   )
   private void onKey(long var1, int var3, KeyEvent var4, CallbackInfo var5) {
      Screen var6 = this.minecraft.gui.screen();
      int var7 = KeyCodeConverter.fromSdl(var4.key());

      if (var7 != -1 && var7 != 0) {
         if (var7 < 0 || var7 > 7) {
            if (var3 == 1 && var6 == null) {
               KeyPressEvent var8 = new KeyPressEvent(var7);
               var8.hook();
            }
         }
      }
   }
}