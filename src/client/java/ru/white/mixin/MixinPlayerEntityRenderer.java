package ru.white.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.white.utils.render.ChinaHatFeatureRenderer;
import ru.white.module.impl.render.NameTagModule;

@Environment(EnvType.CLIENT)
@Mixin({AvatarRenderer.class})
public class MixinPlayerEntityRenderer {
   @Inject(
      method = {"<init>"},
      at = {@At("TAIL")}
   )
   private void onInit(Context var1, boolean var2, CallbackInfo var3) {
       AvatarRenderer var4 = ((AvatarRenderer)(Object)this);
      var4.addLayer(new ChinaHatFeatureRenderer(var4));
   }

   @Inject(
      method = {"extractRenderState"},
      at = {@At("TAIL")}
   )
   private void onUpdateRenderState(Avatar var1, AvatarRenderState var2, float var3, CallbackInfo var4) {
      NameTagModule var5 = NameTagModule.get();
      if (var5 != null && var5.isEnabled() && var5.targets.getValue("Игроков")) {
         if (!var5.targets.getValue("Голых игроков") && var1 instanceof Player var6 && !NameTagModule.hasArmor(var6)) {
            return;
         }

         var2.scoreText = null;
         var2.nameTag = null;
      }
   }
}
