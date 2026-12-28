package ru.white.utils.player;

import ru.white.manager.rotation.RotationState;
import ru.white.utils.MinecraftAccessor;
import ru.white.utils.aura.RayTraceUtil;
import ru.white.utils.math.RenderMathUtils;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Blocks;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.Window;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec2f;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;
import org.joml.Vector2f;
import org.joml.Vector4f;

@Environment(EnvType.CLIENT)
public final class PlayerUtil implements MinecraftAccessor {
   public static Vec3d getNearestPoint(LivingEntity var0) {
      Vec3d var1 = mc.player.getEyePos();
      return new Vec3d(
         MathHelper.clamp(var1.x, var0.getBoundingBox().minX, var0.getBoundingBox().maxX),
         MathHelper.clamp(var1.y, var0.getBoundingBox().minY, var0.getBoundingBox().maxY),
         MathHelper.clamp(var1.z, var0.getBoundingBox().minZ, var0.getBoundingBox().maxZ)
      );
   }

   public static double[] calculateDirection(double var0) {
      float[] var2 = getMovementFromKeys();
      return calculateDirection(var2[0], var2[1], var0);
   }

   public static boolean nullCheck() {
      return mc.player == null || mc.world == null;
   }

   public static boolean isPlayerInWeb() {
      Box var0 = mc.player.getBoundingBox();
      BlockPos var1 = mc.player.getBlockPos();
      return getNearbyBlockPositions(var1).stream().anyMatch(var1x -> isBlockCobweb(var0, var1x));
   }

   private static boolean isBlockCobweb(Box var0, BlockPos var1) {
      if (!mc.world.getBlockState(var1).isOf(Blocks.COBWEB)) {
         return false;
      } else {
         Box var2 = new Box(var1);
         return var0.intersects(var2);
      }
   }

   private static List<BlockPos> getNearbyBlockPositions(BlockPos var0) {
      ArrayList var1 = new ArrayList();

      for (int var2 = var0.getX() - 2; var2 <= var0.getX() + 2; var2++) {
         for (int var3 = var0.getY() - 1; var3 <= var0.getY() + 4; var3++) {
            for (int var4 = var0.getZ() - 2; var4 <= var0.getZ() + 2; var4++) {
               var1.add(new BlockPos(var2, var3, var4));
            }
         }
      }

      return var1;
   }

   public static double[] calculateDirection(float var0, float var1, double var2) {
      float var4 = mc.player.getYaw();
      if (var0 != 0.0F) {
         if (var1 > 0.0F) {
            var4 += var0 > 0.0F ? -45.0F : 45.0F;
         } else if (var1 < 0.0F) {
            var4 += var0 > 0.0F ? 45.0F : -45.0F;
         }

         var1 = 0.0F;
         var0 = var0 > 0.0F ? 1.0F : -1.0F;
      }

      double var5 = Math.sin(Math.toRadians((double)(var4 + 90.0F)));
      double var7 = Math.cos(Math.toRadians((double)(var4 + 90.0F)));
      double var9 = (double)var0 * var2 * var7 + (double)var1 * var2 * var5;
      double var11 = (double)var0 * var2 * var5 - (double)var1 * var2 * var7;
      return new double[]{var9, var11};
   }

   public static float[] getMovementFromKeys() {
      float var0 = 0.0F;
      float var1 = 0.0F;
      Window var2 = mc.getWindow();
      if (InputUtil.isKeyPressed(var2, mc.options.forwardKey.getDefaultKey().getCode())) {
         var0++;
      }

      if (InputUtil.isKeyPressed(var2, mc.options.backKey.getDefaultKey().getCode())) {
         var0--;
      }

      if (InputUtil.isKeyPressed(var2, mc.options.leftKey.getDefaultKey().getCode())) {
         var1++;
      }

      if (InputUtil.isKeyPressed(var2, mc.options.rightKey.getDefaultKey().getCode())) {
         var1--;
      }

      return new float[]{var0, var1};
   }

   public static float calculateCorrectYawOffset(float var0) {
      double var1 = mc.player.getX() - mc.player.lastX;
      double var3 = mc.player.getZ() - mc.player.lastZ;
      float var5 = (float)(var1 * var1 + var3 * var3);
      float var6 = mc.player.lastBodyYaw;
      float var7 = var6;
      if (var5 > 0.0025000002F) {
         var7 = (float)MathHelper.atan2(var3, var1) * 180.0F / (float) Math.PI - 90.0F;
      }

      if (mc.player != null && mc.player.handSwingProgress > 0.0F) {
         var7 = var0;
      }

      float var8 = MathHelper.wrapDegrees(var0 - (var6 + MathHelper.wrapDegrees(var7 - var6) * 0.3F));
      var8 = MathHelper.clamp(var8, -15.0F, 15.0F);
      var6 = var0 - var8;
      if (var8 * var8 > 2500.0F) {
         var6 += var8 * 0.2F;
      }

      return var6;
   }

   public static boolean collideWith(LivingEntity var0, float var1) {
      Box var2 = mc.player.getBoundingBox();
      Box var3 = var0.getBoundingBox().expand((double)var1, 0.0, (double)var1);
      return var2.maxX > var3.minX
         && var2.maxY > var3.minY
         && var2.maxZ > var3.minZ
         && var2.minX < var3.maxX
         && var2.minY < var3.maxY
         && var2.minZ < var3.maxZ;
   }

   public static float getAngleDiff(float var0, float var1) {
      float var2 = var0 - var1;

      while (var2 <= -180.0F) {
         var2 += 360.0F;
      }

      while (var2 > 180.0F) {
         var2 -= 360.0F;
      }

      return Math.abs(var2);
   }

   public static BlockHitResult raycast(Vec3d var0, Vec3d var1, ShapeType var2, Entity var3) {
      return mc.world.raycast(new RaycastContext(var0, var1, var2, FluidHandling.NONE, var3));
   }

   public static RotationState getOffset(RotationState var0, float var1) {
      float var2 = 3.0F;
      float var3 = 1.0F - (float)Math.cos((double)var1 * Math.PI);
      float var4 = Math.signum(var0.getYaw());
      float var5 = Math.signum(var0.getPitch());
      float var6 = 0.0F;
      float var7 = 0.0F;
      boolean var8 = Math.abs(var0.getYaw()) < 1.5F && Math.abs(var0.getYaw()) > 10.0F;
      if (var8) {
         var6 = var5 * var2 * (1.0F - var1);
         var7 = 0.0F;
      } else if (var5 > 0.0F && var4 >= 0.0F) {
         var6 = -var2 * (1.0F - var1);
         var7 = -var2 * var3;
      } else if (var5 > 0.0F && var4 < 0.0F) {
         var6 = var2 * (1.0F - var1);
         var7 = -var2 * var3;
      } else if (var5 < 0.0F && var4 >= 0.0F) {
         var6 = -var2 * (1.0F - var1);
         var7 = var2 * var3;
      } else if (var5 < 0.0F && var4 < 0.0F) {
         var6 = var2 * (1.0F - var1);
         var7 = var2 * var3;
      }

      return new RotationState(var6, var7);
   }

   public static double getStrictDistance(Entity var0) {
      return getClosestVec(var0).length();
   }

   public static RotationState cameraAngle() {
      return new RotationState(mc.player.getYaw(), mc.player.getPitch());
   }

   public static float interpolate(double var0, double var2, double var4) {
      return (float)(var0 + (var2 - var0) * var4);
   }

   public static boolean validDistance(Entity var0, float var1, boolean var2) {
      return getStrictDistance(var0) < (double)var1;
   }

   public static Vec3d getClosestVec(Entity var0) {
      Vec3d var1 = mc.player.getEyePos();
      return getClosestVec(var1, var0).subtract(var1);
   }

   public static Vec3d getClosestVec(Vec3d var0, Box var1) {
      return new Vec3d(
         RenderMathUtils.clamp(var0.x, var1.minX, var1.maxX),
         RenderMathUtils.clamp(var0.y, var1.minY, var1.maxY),
         RenderMathUtils.clamp(var0.z, var1.minZ, var1.maxZ)
      );
   }

   public static Vec3d getClosestVec(Vec3d var0, Entity var1) {
      return getClosestVec(var0, var1.getBoundingBox());
   }

   public static Vec3d getVector4(LivingEntity var0) {
      double var1 = (double)(var0.getWidth() / 2.0F);
      double var3 = MathHelper.clamp(var0.getY() - 6.0, 0.0, (double)var0.getHeight());
      double var5 = MathHelper.clamp(mc.player.getX() - var0.getX(), -var1, var1);
      double var7 = MathHelper.clamp(mc.player.getZ() - var0.getZ(), -var1, var1);
      return new Vec3d(
         var0.getX() - mc.player.getX() + var5,
         var0.getY() - mc.player.getY() - 0.8F,
         var0.getZ() - mc.player.getZ() + var7
      );
   }

   public static Vec3d getVector3(LivingEntity var0) {
      double var1 = MathHelper.clamp(var0.getY() - var0.getY(), 0.0, (double)var0.getHeight());
      double var3 = MathHelper.clamp(mc.player.getX() - var0.getX(), 0.0, 0.0);
      double var5 = MathHelper.clamp(mc.player.getZ() - var0.getZ(), 0.0, 0.0);
      return new Vec3d(
         var0.getX() - mc.player.getX() + var3,
         var0.getY() - mc.player.getY() - 0.8F,
         var0.getZ() - mc.player.getZ() + var5
      );
   }

   public static Vec2f getVecTAKSA1(Vec3d var0) {
      double var1 = var0.getX();
      double var3 = var0.getY();
      double var5 = var0.getZ();
      double var7 = var1 - mc.player.getX();
      double var9 = var3 - (mc.player.getY() + (double)mc.player.getEyeHeight(mc.player.getPose()));
      double var11 = var5 - mc.player.getZ();
      double var13 = Math.sqrt(var7 * var7 + var11 * var11);
      float var15 = (float)Math.toDegrees(Math.atan2(var11, var7)) - 90.0F;
      float var16 = (float)(-Math.toDegrees(Math.atan2(var9, var13)));
      return new Vec2f(var15, var16);
   }

   public static float wrapAngleTo180(float var0) {
      var0 %= 360.0F;
      if (var0 >= 180.0F) {
         var0 -= 360.0F;
      }

      if (var0 < -180.0F) {
         var0 += 360.0F;
      }

      return var0;
   }

   public static Vec3d getVector2(LivingEntity var0) {
      double var1 = MathHelper.clamp(var0.getEyeY() - var0.getY(), 0.0, (double)var0.getHeight());
      double var3 = MathHelper.clamp(mc.player.getX() - var0.getX(), 0.0, 0.0);
      double var5 = MathHelper.clamp(mc.player.getZ() - var0.getZ(), 0.0, 0.0);
      return new Vec3d(
         var0.getX() - mc.player.getX() + var3,
         var0.getY() - mc.player.getEyeY() + var1,
         var0.getZ() - mc.player.getZ() + var5
      );
   }

   public static Vec3d getVector(LivingEntity var0) {
      double var1 = (double)(var0.getWidth() / 2.0F);
      double var3 = MathHelper.clamp(var0.getEyeY() - var0.getY(), 0.0, (double)var0.getHeight());
      double var5 = MathHelper.clamp(mc.player.getX() - var0.getX(), -var1, var1);
      double var7 = MathHelper.clamp(mc.player.getZ() - var0.getZ(), -var1, var1);
      return new Vec3d(
         var0.getX() - mc.player.getX() + var5,
         var0.getY() - mc.player.getEyeY() + var3,
         var0.getZ() - mc.player.getZ() + var7
      );
   }

   public static double direction(float var0, float var1, float var2) {
      if (var1 < 0.0F) {
         var0 += 180.0F;
      }

      float var3 = 1.0F;
      if (var1 < 0.0F) {
         var3 = -0.5F;
      }

      if (var1 > 0.0F) {
         var3 = 0.5F;
      }

      if (var2 > 0.0F) {
         var0 -= 90.0F * var3;
      }

      if (var2 < 0.0F) {
         var0 += 90.0F * var3;
      }

      return Math.toRadians((double)var0);
   }

   public static Vec3d getClosestTargetPoint(Vec3d var0, Entity var1, float var2) {
      if (var1 == null) {
         return Vec3d.ZERO;
      } else {
         Box var3 = var1.getBoundingBox().expand((double)(-var2));
         Vec3d var4 = var3.getCenter();
         Vec3d var5 = null;
         double var6 = Double.MAX_VALUE;

         for (double var8 = 0.0; var8 <= (var3.maxX - var3.minX) / 2.0; var8 += 0.1) {
            for (double var10 = 0.0; var10 <= (var3.maxY - var3.minY) / 2.0; var10 += 0.1) {
               for (double var12 = 0.0; var12 <= (var3.maxZ - var3.minZ) / 2.0; var12 += 0.1) {
                  for (int var17 : new int[]{-1, 1}) {
                     for (int var21 : new int[]{-1, 1}) {
                        for (int var25 : new int[]{-1, 1}) {
                           double var26 = var4.x + (double)var17 * var8;
                           double var28 = var4.y + (double)var21 * var10;
                           double var30 = var4.z + (double)var25 * var12;
                           Vec3d var32 = new Vec3d(var26, var28, var30);
                           Vector2f var33 = calculate(var32);
                           HitResult var34 = RayTraceUtil.calculateRayTrace(6.0, var33.x, var33.y, mc.player, false);
                           if (var34 instanceof EntityHitResult) {
                              EntityHitResult var35 = (EntityHitResult)var34;
                              if (var35.getEntity().equals(var1)) {
                                 double var36 = var0.distanceTo(var32);
                                 if (var36 < var6) {
                                    var6 = var36;
                                    var5 = var32;
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         }

         if (var5 != null) {
            return var5;
         } else {
            double var38 = RenderMathUtils.clamp(var0.x, var3.minX, var3.maxX);
            double var39 = RenderMathUtils.clamp(var0.y, var3.minY, var3.maxY);
            double var40 = RenderMathUtils.clamp(var0.z, var3.minZ, var3.maxZ);
            return new Vec3d(var38, var39, var40);
         }
      }
   }

   public static Vector2f calculate(Vec3d var0) {
      return calculate(mc.player.getEntityPos().add(0.0, mc.player.getEyeY(), 0.0), var0);
   }

   public static Vector2f calculate(Vec3d var0, Vec3d var1) {
      double var2 = 180.0 / Math.PI;
      Vec3d var4 = var1.subtract(var0);
      double var5 = Math.hypot(var4.x, var4.z);
      float var7 = (float)(MathHelper.atan2(var4.z, var4.x) * (180.0 / Math.PI)) - 90.0F;
      float var8 = (float)(-(MathHelper.atan2(var4.y, var5) * (180.0 / Math.PI)));
      return new Vector2f(var7, var8);
   }

   public static Vec3d getClosestTargetPoint(Entity var0) {
      float var1 = mc.getRenderTickCounter().getTickProgress(false);
      return getClosestTargetPoint(mc.player.getCameraPosVec(var1), var0, Math.min(var0.getWidth(), var0.getHeight()) / 4.0F);
   }

   public static Vector4f calculateRotationFromCamera(LivingEntity var0) {
      float var1 = mc.getRenderTickCounter().getTickProgress(false);
      Vec3d var2 = mc.player.getCameraPosVec(var1);
      Vec3d var3 = getClosestTargetPoint(var0).subtract(var2);
      float var4 = MathHelper.wrapDegrees((float)(Math.toDegrees(Math.atan2(var3.z, var3.x)) - 90.0));
      float var5 = (float)(-Math.toDegrees(Math.atan2(var3.y, Math.sqrt(var3.x * var3.x + var3.z * var3.z))));
      float var6 = MathHelper.wrapDegrees(var4 - mc.player.getYaw());
      float var7 = var5 - mc.player.getPitch();
      return new Vector4f(var4, var5, var6, var7);
   }

   public static double calculateFOVFromCamera(LivingEntity var0) {
      Vector4f var1 = calculateRotationFromCamera(var0);
      float var2 = var1.z;
      float var3 = var1.w;
      return Math.sqrt((double)(var2 * var2 + var3 * var3));
   }

      private PlayerUtil() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }
}
