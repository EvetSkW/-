package ru.white.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.Arrays;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Environment(EnvType.CLIENT)
@Mixin({VideoSettingsScreen.class})
public abstract class VideoOptionsScreenMixin {
   @ModifyReturnValue(
      method = {"displayOptions"},
      at = {@At("RETURN")},
      require = 0
   )
   private static OptionInstance<?>[] white$removeGuiScale(OptionInstance<?>[] var0, Options var1) {
      return Arrays.stream(var0).filter(var1x -> var1x != var1.guiScale()).toArray(OptionInstance[]::new);
   }
}
