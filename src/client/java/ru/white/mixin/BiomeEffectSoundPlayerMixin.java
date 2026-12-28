package ru.white.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.sound.BiomeEffectSoundPlayer;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import ru.white.manager.rotation.CameraTarget;

@Environment(EnvType.CLIENT)
@Mixin({BiomeEffectSoundPlayer.class})
public class BiomeEffectSoundPlayerMixin {
   @ModifyExpressionValue(
      method = {"tick"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/entity/player/PlayerEntity;getEntityPos()Lnet/minecraft/util/math/Vec3d;"
      )},
      require = 0
   )
   private Vec3d spectator$ambientPos(Vec3d var1) {
      Entity var2 = CameraTarget.getTarget();
      return var2 != null ? var2.getEntityPos() : var1;
   }

   @ModifyExpressionValue(
      method = {"method_75840"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/entity/player/PlayerEntity;getX()D"
      )},
      require = 0
   )
   private double spectator$moodX(double var1) {
      Entity var3 = CameraTarget.getTarget();
      return var3 != null ? var3.getX() : var1;
   }

   @ModifyExpressionValue(
      method = {"method_75840"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/entity/player/PlayerEntity;getEyeY()D"
      )},
      require = 0
   )
   private double spectator$moodY(double var1) {
      Entity var3 = CameraTarget.getTarget();
      return var3 != null ? var3.getEyeY() : var1;
   }

   @ModifyExpressionValue(
      method = {"method_75840"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/entity/player/PlayerEntity;getZ()D"
      )},
      require = 0
   )
   private double spectator$moodZ(double var1) {
      Entity var3 = CameraTarget.getTarget();
      return var3 != null ? var3.getZ() : var1;
   }
}
