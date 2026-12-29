package ru.white.utils.math;

import ru.white.alt.AltManager;
import ru.white.module.impl.render.AspectRatioModule;
import ru.white.utils.MinecraftAccessor;
import ru.white.utils.render.DrawUtils;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4d;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4d;
import org.joml.Vector4f;

@Environment(EnvType.CLIENT)
public final class ProjectionUtils implements MinecraftAccessor {
   private static final double NEAR_PLANE = 0.05;

   public static Matrix4f getProjectionMatrix(float fov) {
      float viewDistance = mc.options.getEffectiveRenderDistance() * 64.0F;
      float cloudDistance = mc.options.cloudRange().get() * 16.0F;
      float aspectRatio = (float)mc.getWindow().getWidth() / (float)mc.getWindow().getHeight();
      Matrix4f projection = new Matrix4f().perspective(fov * 0.017453292F, aspectRatio, (float)NEAR_PLANE, Math.max(viewDistance, cloudDistance));
      if (ru.white.MoluchClient.get() != null && ru.white.MoluchClient.get().moduleManager() != null) {
         AspectRatioModule module = ru.white.MoluchClient.get().moduleManager().get(AspectRatioModule.class);
         if (module != null) {
            module.apply(projection);
         }
      }

      return projection;
   }

   public static Vec3 worldSpaceToScreenSpace(Vec3 var0) {
      Camera var1 = mc.getEntityRenderDispatcher().camera;
      if (var1 == null) {
         return Vec3.ZERO;
      } else {
         int var2 = mc.getWindow().getHeight();
         int[] var3 = new int[]{0, 0, mc.getWindow().getWidth(), var2};
         Vector3f var4 = new Vector3f();
         double var5 = var0.x - var1.position().x;
         double var7 = var0.y - var1.position().y;
         double var9 = var0.z - var1.position().z;
         Vector4f var11 = new Vector4f((float)var5, (float)var7, (float)var9, 1.0F);
         var11.mul(DrawUtils.Matrix.lastWorldSpaceMatrix);
         Matrix4f var12 = new Matrix4f(DrawUtils.Matrix.lastProjMat);
         Matrix4f var13 = new Matrix4f(DrawUtils.Matrix.lastModMat);
         var12.mul(var13).project(var11.x(), var11.y(), var11.z(), var3, var4);
         return new Vec3((double)var4.x / 2.0, (double)((float)var2 - var4.y) / 2.0, (double)var4.z);
      }
   }

   private static Matrix4d toMatrix4d(Matrix4f var0) {
      Matrix4d var1 = new Matrix4d();
      var1.m00((double)var0.m00()).m01((double)var0.m01()).m02((double)var0.m02()).m03((double)var0.m03());
      var1.m10((double)var0.m10()).m11((double)var0.m11()).m12((double)var0.m12()).m13((double)var0.m13());
      var1.m20((double)var0.m20()).m21((double)var0.m21()).m22((double)var0.m22()).m23((double)var0.m23());
      var1.m30((double)var0.m30()).m31((double)var0.m31()).m32((double)var0.m32()).m33((double)var0.m33());
      return var1;
   }

   private static double getViewZ(Vec3 var0, Vec3 var1) {
      double var2 = var0.x - var1.x;
      double var4 = var0.y - var1.y;
      double var6 = var0.z - var1.z;
      Matrix4d var8 = toMatrix4d(DrawUtils.Matrix.lastWorldSpaceMatrix);
      Vector4d var9 = new Vector4d(var2, var4, var6, 1.0);
      var8.transform(var9);
      return -var9.z;
   }

   private static ProjectionUtils.MoluchClient worldSpaceToClipSpaceDouble(Vec3 var0, Vec3 var1) {
      double var2 = var0.x - var1.x;
      double var4 = var0.y - var1.y;
      double var6 = var0.z - var1.z;
      Matrix4d var8 = toMatrix4d(DrawUtils.Matrix.lastWorldSpaceMatrix);
      Vector4d var9 = new Vector4d(var2, var4, var6, 1.0);
      var8.transform(var9);
      Matrix4d var10 = toMatrix4d(DrawUtils.Matrix.lastProjMat);
      Matrix4d var11 = toMatrix4d(DrawUtils.Matrix.lastModMat);
      Matrix4d var12 = new Matrix4d(var10).mul(var11);
      double var13 = var12.m00() * var9.x + var12.m10() * var9.y + var12.m20() * var9.z + var12.m30() * var9.w;
      double var15 = var12.m01() * var9.x + var12.m11() * var9.y + var12.m21() * var9.z + var12.m31() * var9.w;
      double var17 = var12.m02() * var9.x + var12.m12() * var9.y + var12.m22() * var9.z + var12.m32() * var9.w;
      double var19 = var12.m03() * var9.x + var12.m13() * var9.y + var12.m23() * var9.z + var12.m33() * var9.w;
      return new ProjectionUtils.MoluchClient(var13, var15, var17, var19, -var9.z);
   }

   private static Vec3 clipToScreenDouble(ProjectionUtils.MoluchClient var0, int[] var1, int var2, double var3) {
      double var5 = var0.w;
      if (Math.abs(var5) < 1.0E-14) {
         return new Vec3((double)var1[2] / var3 / 2.0, (double)var2 / var3 / 2.0, 0.0);
      } else {
         double var7 = 1.0 / var5;
         double var9 = var0.x * var7;
         double var11 = var0.y * var7;
         double var13 = var0.z * var7;
         double var15 = (var9 * 0.5 + 0.5) * (double)var1[2] / var3;
         double var17 = ((double)var2 - (var11 * 0.5 + 0.5) * (double)var1[3]) / var3;
         double var19 = var13 * 0.5 + 0.5;
         return new Vec3(var15, var17, var5 > 0.0 ? var19 : -1.0);
      }
   }

   public static double getDistanceToGround() {
      if (mc.player != null && mc.level != null) {
         for (double var0 = mc.player.getY(); var0 > 0.0; var0 -= 0.1) {
            if (!mc.level.getBlockState(mc.player.blockPosition().below((int)(mc.player.getY() - var0 + 1.0))).isAir()) {
               return mc.player.getY() - var0;
            }
         }

         return 256.0;
      } else {
         return 256.0;
      }
   }

   public static Vec3 interpolate(Entity var0) {
      float var1 = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
      return var0.getPosition(var1);
   }

   public static Vec3 interpolate(Entity var0, float var1) {
      return var0.getPosition(var1);
   }

   public static Vector4d getVector4D(Entity var0) {
      return getVector4D(var0, mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
   }

   public static Vector4d getVector4D(Entity var0, float var1) {
      if (var0 == null) {
         return null;
      } else {
         Camera var2 = mc.getEntityRenderDispatcher().camera;
         if (var2 == null) {
            return null;
         } else {
            Vec3 var3 = var2.position();
            Vec3 var4 = var0.getPosition(var1);
            Vec3 var5 = var0.position();
            AABB var6 = var0.getBoundingBox().move(var4.subtract(var5));
            Vec3 var7 = var6.getCenter();
            double var8 = getViewZ(var7, var3);
            if (var8 < -5.0) {
               return null;
            } else {
               int var10 = mc.getWindow().getHeight();
               int[] var11 = new int[]{0, 0, mc.getWindow().getWidth(), var10};
               double var12 = 2.0;
               double var14 = (double)mc.getWindow().getWidth() / 2.0;
               double var16 = (double)mc.getWindow().getHeight() / 2.0;
               Vec3[] var18 = new Vec3[]{
                  new Vec3(var6.minX, var6.minY, var6.minZ),
                  new Vec3(var6.minX, var6.minY, var6.maxZ),
                  new Vec3(var6.maxX, var6.minY, var6.minZ),
                  new Vec3(var6.maxX, var6.minY, var6.maxZ),
                  new Vec3(var6.minX, var6.maxY, var6.minZ),
                  new Vec3(var6.minX, var6.maxY, var6.maxZ),
                  new Vec3(var6.maxX, var6.maxY, var6.minZ),
                  new Vec3(var6.maxX, var6.maxY, var6.maxZ)
               };
               int[][] var19 = new int[][]{{0, 1}, {0, 2}, {1, 3}, {2, 3}, {4, 5}, {4, 6}, {5, 7}, {6, 7}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};
               ProjectionUtils.MoluchClient[] var20 = new ProjectionUtils.MoluchClient[8];

               for (int var21 = 0; var21 < 8; var21++) {
                  var20[var21] = worldSpaceToClipSpaceDouble(var18[var21], var3);
                  if (var20[var21] == null) {
                     return null;
                  }
               }

               double var48 = Double.MAX_VALUE;
               double var23 = Double.MAX_VALUE;
               double var25 = -Double.MAX_VALUE;
               double var27 = -Double.MAX_VALUE;
               int var29 = 0;

               for (int var30 = 0; var30 < 8; var30++) {
                  ProjectionUtils.MoluchClient var31 = var20[var30];
                  if (var31.viewZ > 0.05) {
                     var29++;
                     Vec3 var32 = clipToScreenDouble(var31, var11, var10, var12);
                     double var33 = clampScreenX(var32.x, var14);
                     double var35 = clampScreenY(var32.y, var16);
                     var48 = Math.min(var48, var33);
                     var23 = Math.min(var23, var35);
                     var25 = Math.max(var25, var33);
                     var27 = Math.max(var27, var35);
                  }
               }

               for (int[] var56 : var19) {
                  ProjectionUtils.MoluchClient var34 = var20[var56[0]];
                  ProjectionUtils.MoluchClient var57 = var20[var56[1]];
                  boolean var36 = var34.viewZ > 0.05;
                  boolean var37 = var57.viewZ > 0.05;
                  if (var36 != var37) {
                     double var38 = var57.viewZ - var34.viewZ;
                     if (!(Math.abs(var38) < 1.0E-14)) {
                        double var40 = (0.05 - var34.viewZ) / var38;
                        var40 = Math.max(0.0, Math.min(1.0, var40));
                        ProjectionUtils.MoluchClient var42 = new ProjectionUtils.MoluchClient(
                           var34.x + var40 * (var57.x - var34.x),
                           var34.y + var40 * (var57.y - var34.y),
                           var34.z + var40 * (var57.z - var34.z),
                           var34.w + var40 * (var57.w - var34.w),
                           0.05
                        );
                        Vec3 var43 = clipToScreenDouble(var42, var11, var10, var12);
                        double var44 = clampScreenX(var43.x, var14);
                        double var46 = clampScreenY(var43.y, var16);
                        var48 = Math.min(var48, var44);
                        var23 = Math.min(var23, var46);
                        var25 = Math.max(var25, var44);
                        var27 = Math.max(var27, var46);
                     }
                  }
               }

               if (var29 == 0 && var48 == Double.MAX_VALUE) {
                  return null;
               } else if (!(var25 <= var48) && !(var27 <= var23)) {
                  var48 = Math.max(-var14, var48);
                  var23 = Math.max(-var16, var23);
                  var25 = Math.min(var14 * 2.0, var25);
                  var27 = Math.min(var16 * 2.0, var27);
                  return new Vector4d(var48, var23, var25, var27);
               } else {
                  return null;
               }
            }
         }
      }
   }

   private static double clampScreenX(double var0, double var2) {
      return Math.max(-var2 * 2.0, Math.min(var2 * 3.0, var0));
   }

   private static double clampScreenY(double var0, double var2) {
      return Math.max(-var2 * 2.0, Math.min(var2 * 3.0, var0));
   }

   private static boolean isPointInFrontDouble(Vec3 var0, Vec3 var1, Camera var2) {
      double var3 = var0.x - var1.x;
      double var5 = var0.y - var1.y;
      double var7 = var0.z - var1.z;
      double var9 = (double)var2.yRot();
      double var11 = (double)var2.xRot();
      double var13 = Math.toRadians(var9);
      double var15 = Math.toRadians(var11);
      double var17 = Math.cos(var15);
      double var19 = -Math.sin(var13) * var17;
      double var21 = -Math.sin(var15);
      double var23 = Math.cos(var13) * var17;
      double var25 = var19 * var3 + var21 * var5 + var23 * var7;
      return var25 > -10.0;
   }

   public static boolean canSee(Vec3 var0) {
      Camera var1 = mc.gameRenderer.mainCamera();
      if (var1 == null) {
         return false;
      } else {
         Vec2 var2 = fromVec3d(var0.subtract(var1.position()));
         return Math.abs(Mth.wrapDegrees(var2.x - var1.yRot())) < 90.0F
               && Math.abs(Mth.wrapDegrees(var2.y - var1.xRot())) < 60.0F
            || canSee(new AABB(BlockPos.containing(var0)));
      }
   }

   public static Vec2 fromVec3d(Vec3 var0) {
      return new Vec2(
         (float)Mth.wrapDegrees(Math.toDegrees(Math.atan2(var0.z, var0.x)) - 90.0),
         (float)Mth.wrapDegrees(Math.toDegrees(-Math.atan2(var0.y, Math.hypot(var0.x, var0.z))))
      );
   }

   public static boolean canSee(AABB var0) {
      if (var0 != null && mc.gameRenderer != null) {
         Camera var1 = mc.gameRenderer.mainCamera();
         if (var1 != null && var1.isInitialized()) {
            Vec3 var2 = var1.position();
            Matrix4f var3 = new Matrix4f().rotation(var1.rotation());
            Matrix4f var4 = ru.white.utils.math.ProjectionUtils.getProjectionMatrix(((Integer)mc.options.fov().get()).floatValue());
            Frustum var5 = new Frustum(var3, var4);
            var5.prepare(var2.x, var2.y, var2.z);
            return var5.isVisible(var0);
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static boolean cantSee(Vector4d var0) {
      if (var0 == null) {
         return true;
      } else {
         double var1 = (double)mc.getWindow().getWidth() / 2.0;
         double var3 = (double)mc.getWindow().getHeight() / 2.0;
         if (Double.isNaN(var0.x) || Double.isNaN(var0.y) || Double.isNaN(var0.z) || Double.isNaN(var0.w)) {
            return true;
         } else if (Double.isInfinite(var0.x) || Double.isInfinite(var0.y) || Double.isInfinite(var0.z) || Double.isInfinite(var0.w)) {
            return true;
         } else {
            return var0.z < -var1 || var0.x > var1 * 2.0 ? true : var0.w < -var3 || var0.y > var3 * 2.0;
         }
      }
   }

   public static double centerX(Vector4d var0) {
      return var0.x + (var0.z - var0.x) / 2.0;
   }

   public static boolean isInFrontOfCamera(Vec3 var0) {
      Camera var1 = mc.gameRenderer.mainCamera();
      return var1 != null && var1.isInitialized() ? isPointInFrontDouble(var0, var1.position(), var1) : false;
   }

      private ProjectionUtils() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }

   @Environment(EnvType.CLIENT)
public static final class MoluchClient  {
      final double x;
      final double y;
      final double z;
      final double w;
      final double viewZ;

      MoluchClient(double var1, double var3, double var5, double var7, double var9) {
         this.x = var1;
         this.y = var3;
         this.z = var5;
         this.w = var7;
         this.viewZ = var9;
      }
   }
}

