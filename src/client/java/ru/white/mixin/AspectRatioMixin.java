package ru.white.mixin;

import ru.white.MoluchClient;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.white.MoluchClient;
import ru.white.module.impl.render.AspectRatioModule;

@Environment(EnvType.CLIENT)
@Mixin({GameRenderer.class})
public class AspectRatioMixin {
   @Inject(
      method = {"getBasicProjectionMatrix"},
      at = {@At("RETURN")},
      require = 0
   )
   private void applyAspectRatio(float var1, CallbackInfoReturnable<Matrix4f> var2) {
      AspectRatioModule var3 = MoluchClient.get().moduleManager().get(AspectRatioModule.class);
      if (var3 != null && var3.isEnabled()) {
         MinecraftClient var4 = MinecraftClient.getInstance();
         int var5 = var4.getWindow().getFramebufferWidth();
         int var6 = var4.getWindow().getFramebufferHeight();
         if (var5 > 0 && var6 > 0) {
            float var7 = (float)var5 / (float)var6;
            ((Matrix4f)var2.getReturnValue()).scale(var7 / var3.ratio.getValue(), 1.0F, 1.0F);
         }
      }
   }
}

