package ru.white.utils.player;

import ru.white.utils.MinecraftAccessor;

import java.util.Optional;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.fluid.FluidState;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

@Environment(EnvType.CLIENT)
public final class MaceUtils {
   private MaceUtils() {
   }

   public static boolean holdingMace() {
      return MinecraftAccessor.mc.player != null
         && MinecraftAccessor.mc.player.getMainHandStack().isOf(Items.MACE);
   }

   public static Optional<Vec3d> findLanding(ClientPlayerEntity var0, World var1) {
      if (var1 != null
         && !var0.isOnGround()
         && !var0.getAbilities().flying
         && !var0.isGliding()
         && !var0.hasVehicle()
         && !var0.isClimbing()
         && !var0.hasStatusEffect(StatusEffects.LEVITATION)
         && !var0.isTouchingWater()
         && !var0.isInLava()) {
         Box var2 = var0.getBoundingBox();
         Vec3d var3 = var0.getEntityPos();
         Vec3d var4 = var0.getVelocity();
         double var5 = 0.08;

         for (int var7 = 0; var7 < 400; var7++) {
            Vec3d var8 = new Vec3d(var4.x * 0.98, (var4.y - var5) * 0.98, var4.z * 0.98);
            Vec3d var9 = var3.add(var8);
            Box var10 = var2.offset(var9.subtract(var0.getEntityPos()));
            if (var8.y < 0.0 && hitsSolidBlock(var1, var10)) {
               return Optional.of(var9);
            }

            if (touchesHazard(var1, var10)) {
               return Optional.empty();
            }

            var3 = var9;
            var4 = var8;
            if (var8.lengthSquared() < 1.0E-8) {
               break;
            }
         }

         return Optional.empty();
      } else {
         return Optional.empty();
      }
   }

   private static boolean hitsSolidBlock(World var0, Box var1) {
      return var0.getBlockCollisions(null, var1).iterator().hasNext();
   }

   private static boolean touchesHazard(World var0, Box var1) {
      BlockPos var2 = BlockPos.ofFloored(var1.minX, var1.minY, var1.minZ);
      BlockPos var3 = BlockPos.ofFloored(var1.maxX, var1.maxY, var1.maxZ);

      for (BlockPos var5 : BlockPos.iterate(var2, var3)) {
         BlockState var6 = var0.getBlockState(var5);
         if (!var6.isOf(Blocks.COBWEB) && !var6.isOf(Blocks.SWEET_BERRY_BUSH)) {
            FluidState var7 = var6.getFluidState();
            if (var7.isEmpty() || !var7.isIn(FluidTags.WATER) && !var7.isIn(FluidTags.LAVA)) {
               continue;
            }

            return true;
         }

         return true;
      }

      return false;
   }
}
