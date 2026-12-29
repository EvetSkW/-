package ru.white.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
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
      method = {"submitNameDisplay"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void onRenderLabelIfPresent(S var1, PoseStack var2, SubmitNodeCollector var3, CameraRenderState var4, CallbackInfo var5) {
      NameTagModule var6 = NameTagModule.get();
      if (var6 != null && var6.isEnabled()) {
         if (var1.entityType == EntityTypes.PLAYER && var6.targets.getValue("Игроков")) {
            if (var1.nameTag == null) {
               var5.cancel();
            }
         }
      }
   }

   @Inject(
      method = {"getNameTag"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void hookNametag(T var1, CallbackInfoReturnable<Component> var2) {
      NameTagModule var3 = NameTagModule.get();
      if (var3 != null && var3.isEnabled()) {
         if (var1 instanceof Player var4 && var3.targets.getValue("Игроков")) {
            if (!var3.targets.getValue("Голых игроков") && !NameTagModule.hasArmor(var4)) {
               return;
            }

            var2.setReturnValue(null);
         }
      }
   }
}
