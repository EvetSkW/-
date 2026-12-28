package ru.white.mixin;

import ru.white.MoluchClient;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.white.module.impl.render.NoRenderModule;
import ru.white.MoluchClient;
import ru.white.module.impl.render.GammaModule;

@Environment(EnvType.CLIENT)
@Mixin({LightmapRenderStateExtractor.class})
public class LightmapTextureManagerMixin {
   @Redirect(
      method = {"extract"},
      at = @At(
         value = "INVOKE",
         target = "Ljava/lang/Double;floatValue()F",
         ordinal = 1
      )
   )
   private float night$getGammaValue(Double var1) {
      if (MoluchClient.get() != null) {
         GammaModule var2 = MoluchClient.get().moduleManager().get(GammaModule.class);
         if (var2 != null && var2.isEnabled()) {
            return 200.0F;
         }
      }

      return var1.floatValue();
   }

   @Inject(
      method = {"calculateDarknessScale"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void removeDarknessEffect(CallbackInfoReturnable<Float> var1) {
      NoRenderModule var2 = NoRenderModule.getInstance();
      if (var2 != null && var2.isEnabled() && var2.ignoreZalupa.getValue()) {
         var1.setReturnValue(0.0F);
      }
   }
}

