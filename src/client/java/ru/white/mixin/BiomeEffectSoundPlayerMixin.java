package ru.white.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.resources.sounds.BiomeAmbientSoundsHandler;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import ru.white.manager.rotation.CameraTarget;

@Environment(EnvType.CLIENT)
@Mixin({BiomeAmbientSoundsHandler.class})
public class BiomeEffectSoundPlayerMixin {
   @ModifyExpressionValue(
      method = {"tick"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/player/Player;position()Lnet/minecraft/world/phys/Vec3;"
      )},
      require = 0
   )
   private Vec3 spectator$ambientPos(Vec3 var1) {
      Entity var2 = CameraTarget.getTarget();
      return var2 != null ? var2.position() : var1;
   }

   @ModifyExpressionValue(
      method = {"lambda$tick$1"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/player/Player;getX()D"
      )},
      require = 0
   )
   private double spectator$moodX(double var1) {
      Entity var3 = CameraTarget.getTarget();
      return var3 != null ? var3.getX() : var1;
   }

   @ModifyExpressionValue(
      method = {"lambda$tick$1"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/player/Player;getEyeY()D"
      )},
      require = 0
   )
   private double spectator$moodY(double var1) {
      Entity var3 = CameraTarget.getTarget();
      return var3 != null ? var3.getEyeY() : var1;
   }

   @ModifyExpressionValue(
      method = {"lambda$tick$1"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/player/Player;getZ()D"
      )},
      require = 0
   )
   private double spectator$moodZ(double var1) {
      Entity var3 = CameraTarget.getTarget();
      return var3 != null ? var3.getZ() : var1;
   }
}
