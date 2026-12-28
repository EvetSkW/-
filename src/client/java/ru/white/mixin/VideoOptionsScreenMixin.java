package ru.white.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.Arrays;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screen.option.VideoOptionsScreen;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.SimpleOption;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Environment(EnvType.CLIENT)
@Mixin({VideoOptionsScreen.class})
public abstract class VideoOptionsScreenMixin {
   @ModifyReturnValue(
      method = {"getDisplayOptions"},
      at = {@At("RETURN")},
      require = 0
   )
   private static SimpleOption<?>[] white$removeGuiScale(SimpleOption<?>[] var0, GameOptions var1) {
      return Arrays.stream(var0).filter(var1x -> var1x != var1.getGuiScale()).toArray(SimpleOption[]::new);
   }
}
