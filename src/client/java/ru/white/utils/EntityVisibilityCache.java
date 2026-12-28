package ru.white.utils;

import ru.white.MoluchClient;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.BlockPos.Mutable;

@Environment(EnvType.CLIENT)
public final class EntityVisibilityCache {
   private static final int[] BUDGET = new int[]{16, 24, 32};
   private static final long[] HIDDEN_TTL = new long[]{150L, 120L, 90L};
   private static final long[] VISIBLE_TTL = new long[]{450L, 350L, 250L};
   private static final Map<Integer, EntityVisibilityCache.MoluchClient> CACHE = new HashMap<>();
   private static final Mutable POS = new Mutable();
   private static ClientWorld lastWorld;
   private static int checksThisFrame;
   private static long lastSweep;

   private EntityVisibilityCache() {
   }

   public static boolean isVisible(Entity var0, double var1, double var3, double var5, int var7) {
      MinecraftClient var8 = MinecraftClient.getInstance();
      ClientWorld var9 = var8.world;
      if (var9 != null && var0 != var8.player && !var0.isGlowing()) {
         double var10 = var0.getX() - var1;
         double var12 = var0.getY() - var3;
         double var14 = var0.getZ() - var5;
         if (!(var10 * var10 + var12 * var12 + var14 * var14 < 64.0)
            && !(var0.getBoundingBox().getLengthX() > 6.0)
            && !(var0.getBoundingBox().getLengthY() > 6.0)
            && !(var0.getBoundingBox().getLengthZ() > 6.0)) {
            int var16 = MathHelper.clamp(var7, 0, 2);
            long var17 = System.currentTimeMillis();
            EntityVisibilityCache.MoluchClient var19 = CACHE.get(var0.getId());
            if (var19 != null && var17 < var19.nextCheck) {
               return var19.visible;
            } else if (checksThisFrame < BUDGET[var16]) {
               checksThisFrame++;
               boolean var20 = raycastVisible(var9, var1, var3, var5, var0.getBoundingBox().expand(0.1));
               if (var19 == null) {
                  var19 = new EntityVisibilityCache.MoluchClient();
                  CACHE.put(var0.getId(), var19);
               }

               var19.visible = var20;
               var19.nextCheck = var17 + (var20 ? VISIBLE_TTL[var16] : HIDDEN_TTL[var16]) + ((long)var0.getId() * 31L & 63L);
               return var20;
            } else {
               return var19 == null || var19.visible;
            }
         } else {
            return true;
         }
      } else {
         return true;
      }
   }

   public static void beginFrame() {
      checksThisFrame = 0;
      MinecraftClient var0 = MinecraftClient.getInstance();
      if (var0.world != lastWorld) {
         CACHE.clear();
         lastWorld = var0.world;
      }

      long var1 = System.currentTimeMillis();
      if (var1 - lastSweep > 5000L) {
         lastSweep = var1;
         Iterator var3 = CACHE.values().iterator();

         while (var3.hasNext()) {
            if (var1 - ((EntityVisibilityCache.MoluchClient)var3.next()).nextCheck > 5000L) {
               var3.remove();
            }
         }
      }
   }

   private static boolean raycastVisible(ClientWorld var0, double var1, double var3, double var5, Box var7) {
      if (!sightBlocked(var0, var1, var3, var5, var7.getCenter().x, var7.getCenter().y, var7.getCenter().z)) {
         return true;
      } else {
         for (int var8 = 0; var8 < 8; var8++) {
            double var9 = (var8 & 1) == 0 ? var7.minX : var7.maxX;
            double var11 = (var8 & 2) == 0 ? var7.minY : var7.maxY;
            double var13 = (var8 & 4) == 0 ? var7.minZ : var7.maxZ;
            if (!sightBlocked(var0, var1, var3, var5, var9, var11, var13)) {
               return true;
            }
         }

         return false;
      }
   }

   private static boolean sightBlocked(ClientWorld var0, double var1, double var3, double var5, double var7, double var9, double var11) {
      double var13 = var7 - var1;
      double var15 = var9 - var3;
      double var17 = var11 - var5;
      int var19 = var13 > 0.0 ? 1 : (var13 < 0.0 ? -1 : 0);
      int var20 = var15 > 0.0 ? 1 : (var15 < 0.0 ? -1 : 0);
      int var21 = var17 > 0.0 ? 1 : (var17 < 0.0 ? -1 : 0);
      double var22 = var19 == 0 ? Double.MAX_VALUE : Math.abs(1.0 / var13);
      double var24 = var20 == 0 ? Double.MAX_VALUE : Math.abs(1.0 / var15);
      double var26 = var21 == 0 ? Double.MAX_VALUE : Math.abs(1.0 / var17);
      double var28 = var19 == 0 ? Double.MAX_VALUE : (var19 > 0 ? Math.floor(var1) + 1.0 - var1 : var1 - Math.floor(var1)) * var22;
      double var30 = var20 == 0 ? Double.MAX_VALUE : (var20 > 0 ? Math.floor(var3) + 1.0 - var3 : var3 - Math.floor(var3)) * var24;
      double var32 = var21 == 0 ? Double.MAX_VALUE : (var21 > 0 ? Math.floor(var5) + 1.0 - var5 : var5 - Math.floor(var5)) * var26;
      int var34 = MathHelper.floor(var1);
      int var35 = MathHelper.floor(var3);
      int var36 = MathHelper.floor(var5);
      int var37 = MathHelper.floor(var7);
      int var38 = MathHelper.floor(var9);
      int var39 = MathHelper.floor(var11);

      for (int var40 = 0; var40 < 172; var40++) {
         if (Math.min(var28, Math.min(var30, var32)) >= 1.0) {
            return false;
         }

         if (var28 <= var30 && var28 <= var32) {
            var34 += var19;
            var28 += var22;
         } else if (var30 <= var32) {
            var35 += var20;
            var30 += var24;
         } else {
            var36 += var21;
            var32 += var26;
         }

         if (var34 == var37 && var35 == var38 && var36 == var39) {
            return false;
         }

         BlockState var41 = var0.getBlockState(POS.set(var34, var35, var36));
         if (!var41.isAir() && var41.isOpaque()) {
            return true;
         }
      }

      return false;
   }

   @Environment(EnvType.CLIENT)
   static final class MoluchClient {
      boolean visible;
      long nextCheck;
   }
}

