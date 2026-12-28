package ru.white.utils.aura;

import ru.white.utils.MinecraftAccessor;

import java.util.Optional;
import java.util.function.Predicate;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

@Environment(EnvType.CLIENT)
public final class RayTraceUtil implements MinecraftAccessor {
   public static EntityHitResult traceEntities(Entity var0, Vec3 var1, Vec3 var2, AABB var3, Predicate<Entity> var4, double var5) {
      Level var7 = var0.level();
      double var8 = var5;
      Entity var10 = null;
      Vec3 var11 = null;

      for (Entity var13 : var7.getEntities(var0, var3, var4)) {
         AABB var14 = var13.getBoundingBox().inflate((double)var13.getPickRadius());
         Optional<Vec3> var15 = var14.clip(var1, var2);
         if (var14.contains(var1) || var15.isPresent()) {
            double var16 = var15.<Double>map((Vec3 v) -> var1.distanceToSqr(v)).orElse(0.0);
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
      float var6 = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
      Vec3 var7 = mc.player.getEyePosition(var6);
      Vec3 var8 = getVectorForRotation(var3, var2);
      Vec3 var9 = var7.add(var8.scale(var0));
      HitResult var10 = traceBlock(var7, var9, Block.COLLIDER, Fluid.NONE);
      double var11 = var10.getLocation().distanceToSqr(var7);
      AABB var13 = var4.getBoundingBox().expandTowards(var8.scale(var0)).inflate(1.0);
      EntityHitResult var14 = ProjectileUtil.getEntityHitResult(
         var4, var7, var9, var13, var0x -> !var0x.isSpectator() && var0x.isAlive() && var0x.isPickable(), var0 * var0
      );
      return (HitResult)(var14 == null || !var5 && !(var14.getLocation().distanceToSqr(var7) < var11) ? var10 : var14);
   }

   public static boolean rayTraceEntity(float var0, float var1, double var2, Entity var4) {
      float var5 = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
      Vec3 var6 = mc.player.getEyePosition(var5);
      Vec3 var7 = getVectorForRotation(var1, var0);
      Vec3 var8 = var6.add(var7.scale(var2));
      if (mc.player != null && mc.player.isFallFlying() && (double)var4.distanceTo(var4) > var2 * 3.0) {
         return true;
      } else {
         AABB var9 = var4.getBoundingBox();
         return var9.contains(var6) || var9.clip(var6, var8).isPresent();
      }
   }

   public static Vec3 getVectorForRotation(float var0, float var1) {
      float var2 = -var1 * (float) (Math.PI / 180.0) - (float) Math.PI;
      float var3 = -var0 * (float) (Math.PI / 180.0);
      float var4 = Mth.cos((double)var2);
      float var5 = Mth.sin((double)var2);
      float var6 = -Mth.cos((double)var3);
      float var7 = Mth.sin((double)var3);
      return new Vec3((double)(var5 * var6), (double)var7, (double)(var4 * var6));
   }

   public static HitResult traceBlock(Vec3 var0, Vec3 var1, Block var2, Fluid var3) {
      return mc.level.clip(new ClipContext(var0, var1, var2, var3, mc.player));
   }

   public static Vec3 calculateViewVector(float var0, float var1) {
      float var2 = (float)((double)var1 * (Math.PI / 180.0));
      float var3 = (float)((double)(-var0) * (Math.PI / 180.0));
      float var4 = Mth.cos((double)var3);
      float var5 = Mth.sin((double)var3);
      float var6 = Mth.cos((double)var2);
      float var7 = Mth.sin((double)var2);
      return new Vec3((double)(var5 * var6), (double)(-var7), (double)(var4 * var6));
   }

      private RayTraceUtil() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }
}
