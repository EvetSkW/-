package ru.white.mixin;

import com.mojang.renderpearl.api.pipeline.ShaderType;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.white.utils.render.ShaderSourceLoader;

@Environment(EnvType.CLIENT)
@Mixin(targets = {"net.minecraft.client.renderer.ShaderManager$Configs"})
public class ShaderLoaderMixin {
   @Inject(
      method = {"getShader"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void white$provideEmbeddedSource(Identifier var1, ShaderType var2, CallbackInfoReturnable<String> var3) {
      String var4 = ShaderSourceLoader.getSource(var1, var2);
      if (var4 != null) {
         var3.setReturnValue(var4);
      }
   }
}
