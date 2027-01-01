package ru.white.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory.Context;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.entity.PlayerLikeEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.white.utils.render.ChinaHatFeatureRenderer;
import ru.white.utils.render.CustomCarFeatureRenderer;
import ru.white.utils.render.FpvDroneFeatureRenderer;
import ru.white.utils.render.SantaHatFeatureRenderer;
import ru.white.utils.render.WheelchairFeatureRenderer;
import ru.white.module.impl.render.NameTagModule;

@Environment(EnvType.CLIENT)
@Mixin({PlayerEntityRenderer.class})
public class MixinPlayerEntityRenderer {
   @Inject(
      method = {"<init>"},
      at = {@At("TAIL")}
   )
   private void onInit(Context var1, boolean var2, CallbackInfo var3) {
       PlayerEntityRenderer var4 = ((PlayerEntityRenderer)(Object)this);
      var4.addFeature(new ChinaHatFeatureRenderer(var4));
      var4.addFeature(new WheelchairFeatureRenderer(var4));
      var4.addFeature(new FpvDroneFeatureRenderer(var4));
      var4.addFeature(new SantaHatFeatureRenderer(var4));
      var4.addFeature(new CustomCarFeatureRenderer(var4));
   }

   @Inject(
      method = {"updateRenderState"},
      at = {@At("TAIL")}
   )
   private void onUpdateRenderState(PlayerLikeEntity var1, PlayerEntityRenderState var2, float var3, CallbackInfo var4) {
      NameTagModule var5 = NameTagModule.get();
      if (var5 != null && var5.isEnabled() && var5.targets.getValue("Игроков")) {
         if (!var5.targets.getValue("Голых игроков") && var1 instanceof PlayerEntity var6 && !NameTagModule.hasArmor(var6)) {
            return;
         }

         var2.playerName = null;
         var2.displayName = null;
      }
   }
}
