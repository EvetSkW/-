package ru.white.utils.aura;

import ru.white.utils.MinecraftAccessor;

import java.util.Optional;
import java.util.function.Predicate;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;

@Environment(EnvType.CLIENT)
public final class RayTraceUtil implements MinecraftAccessor {
   public static EntityHitResult traceEntities(Entity var0, Vec3d var1, Vec3d var2, Box var3, Predicate<Entity> var4, double var5) {
      World var7 = var0.getEntityWorld();
      double var8 = var5;
      Entity var10 = null;
      Vec3d var11 = null;

      for (Entity var13 : var7.getOtherEntities(var0, var3, var4)) {
         Box var14 = var13.getBoundingBox().expand((double)var13.getTargetingMargin());
         Optional<Vec3d> var15 = var14.raycast(var1, var2);
         if (var14.contains(var1) || var15.isPresent()) {
            double var16 = var15.<Double>map((Vec3d v) -> var1.squaredDistanceTo(v)).orElse(0.0);
            var16 = Math.sqrt(var16);
            if ((var16 < var8 || var8 == 0.0) && var13.getRootVehicle() != var0.getRootVehicle()) {
               var10 = var13;
               var11 = var15.orElse(var1);
               var8 = var16;
            }
         }
      }

      return var10 == null ? null : new EntityHitResult(var10, var11);
   }

   public static HitResult calculateRayTrace(double var0, float var2, float var3, Entity var4, boolean var5) {
      float var6 = mc.getRenderTickCounter().getTickProgress(true);
      Vec3d var7 = mc.player.getCameraPosVec(var6);
      Vec3d var8 = getVectorForRotation(var3, var2);
      Vec3d var9 = var7.add(var8.multiply(var0));
      HitResult var10 = traceBlock(var7, var9, ShapeType.COLLIDER, FluidHandling.NONE);
      double var11 = var10.getPos().squaredDistanceTo(var7);
      Box var13 = var4.getBoundingBox().stretch(var8.multiply(var0)).expand(1.0);
      EntityHitResult var14 = ProjectileUtil.raycast(
         var4, var7, var9, var13, var0x -> !var0x.isSpectator() && var0x.isAlive() && var0x.canHit(), var0 * var0
      );
      return (HitResult)(var14 == null || !var5 && !(var14.getPos().squaredDistanceTo(var7) < var11) ? var10 : var14);
   }

   public static boolean rayTraceEntity(float var0, float var1, double var2, Entity var4) {
      float var5 = mc.getRenderTickCounter().getTickProgress(true);
      Vec3d var6 = mc.player.getCameraPosVec(var5);
      Vec3d var7 = getVectorForRotation(var1, var0);
      Vec3d var8 = var6.add(var7.multiply(var2));
      if (mc.player != null && mc.player.isGliding() && (double)var4.distanceTo(var4) > var2 * 3.0) {
         return true;
      } else {
         Box var9 = var4.getBoundingBox();
         return var9.contains(var6) || var9.raycast(var6, var8).isPresent();
      }
   }

   public static Vec3d getVectorForRotation(float var0, float var1) {
      float var2 = -var1 * (float) (Math.PI / 180.0) - (float) Math.PI;
      float var3 = -var0 * (float) (Math.PI / 180.0);
      float var4 = MathHelper.cos((double)var2);
      float var5 = MathHelper.sin((double)var2);
      float var6 = -MathHelper.cos((double)var3);
      float var7 = MathHelper.sin((double)var3);
      return new Vec3d((double)(var5 * var6), (double)var7, (double)(var4 * var6));
   }

   public static HitResult traceBlock(Vec3d var0, Vec3d var1, ShapeType var2, FluidHandling var3) {
      return mc.world.raycast(new RaycastContext(var0, var1, var2, var3, mc.player));
   }

   public static Vec3d calculateViewVector(float var0, float var1) {
      float var2 = (float)((double)var1 * (Math.PI / 180.0));
      float var3 = (float)((double)(-var0) * (Math.PI / 180.0));
      float var4 = MathHelper.cos((double)var3);
      float var5 = MathHelper.sin((double)var3);
      float var6 = MathHelper.cos((double)var2);
      float var7 = MathHelper.sin((double)var2);
      return new Vec3d((double)(var5 * var6), (double)(-var7), (double)(var4 * var6));
   }

      private RayTraceUtil() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }
}
