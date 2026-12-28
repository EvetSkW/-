package ru.white.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.white.module.impl.render.NameTagModule;

@Environment(EnvType.CLIENT)
@Mixin({EntityRenderer.class})
public class EntityRendererMixin<T extends Entity, S extends EntityRenderState> {
   @Inject(
      method = {"renderLabelIfPresent"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void onRenderLabelIfPresent(S var1, MatrixStack var2, OrderedRenderCommandQueue var3, CameraRenderState var4, CallbackInfo var5) {
      NameTagModule var6 = NameTagModule.get();
      if (var6 != null && var6.isEnabled()) {
         if (var1.entityType == EntityType.PLAYER && var6.targets.getValue("Игроков")) {
            if (var1.displayName == null) {
               var5.cancel();
            }
         }
      }
   }

   @Inject(
      method = {"getDisplayName"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void hookNametag(T var1, CallbackInfoReturnable<Text> var2) {
      NameTagModule var3 = NameTagModule.get();
      if (var3 != null && var3.isEnabled()) {
         if (var1 instanceof PlayerEntity var4 && var3.targets.getValue("Игроков")) {
            if (!var3.targets.getValue("Голых игроков") && !NameTagModule.hasArmor(var4)) {
               return;
            }

            var2.setReturnValue(null);
         }
      }
   }
}
