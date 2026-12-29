package ru.white.utils.player;

import ru.white.utils.MinecraftAccessor;

import java.util.Optional;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

@Environment(EnvType.CLIENT)
public final class MaceUtils {
   private MaceUtils() {
   }

   public static boolean holdingMace() {
      return MinecraftAccessor.mc.player != null
         && MinecraftAccessor.mc.player.getMainHandItem().is(Items.MACE);
   }

   public static Optional<Vec3> findLanding(LocalPlayer var0, Level var1) {
      if (var1 != null
         && !var0.onGround()
         && !var0.getAbilities().flying
         && !var0.isFallFlying()
         && !var0.isPassenger()
         && !var0.onClimbable()
         && !var0.hasEffect(MobEffects.LEVITATION)
         && !var0.isInWater()
         && !var0.isInLava()) {
         AABB var2 = var0.getBoundingBox();
         Vec3 var3 = var0.position();
         Vec3 var4 = var0.getDeltaMovement();
         double var5 = 0.08;

         for (int var7 = 0; var7 < 400; var7++) {
            Vec3 var8 = new Vec3(var4.x * 0.98, (var4.y - var5) * 0.98, var4.z * 0.98);
            Vec3 var9 = var3.add(var8);
            AABB var10 = var2.move(var9.subtract(var0.position()));
            if (var8.y < 0.0 && hitsSolidBlock(var1, var10)) {
               return Optional.of(var9);
            }

            if (touchesHazard(var1, var10)) {
               return Optional.empty();
            }

            var3 = var9;
            var4 = var8;
            if (var8.lengthSqr() < 1.0E-8) {
               break;
            }
         }

         return Optional.empty();
      } else {
         return Optional.empty();
      }
   }

   private static boolean hitsSolidBlock(Level var0, AABB var1) {
      return var0.getBlockCollisions(null, var1).iterator().hasNext();
   }

   private static boolean touchesHazard(Level var0, AABB var1) {
      BlockPos var2 = BlockPos.containing(var1.minX, var1.minY, var1.minZ);
      BlockPos var3 = BlockPos.containing(var1.maxX, var1.maxY, var1.maxZ);

      for (BlockPos var5 : BlockPos.betweenClosed(var2, var3)) {
         BlockState var6 = var0.getBlockState(var5);
         if (!var6.is(Blocks.COBWEB) && !var6.is(Blocks.SWEET_BERRY_BUSH)) {
            FluidState var7 = var6.getFluidState();
            if (var7.isEmpty() || !var7.is(FluidTags.WATER) && !var7.is(FluidTags.LAVA)) {
               continue;
            }

            return true;
         }

         return true;
      }

      return false;
   }
}
