package ru.white.manager.rotation;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.chunk.ChunkStatus;

@Environment(EnvType.CLIENT)
public final class CameraTarget {
   private static Entity target;

   private CameraTarget() {
   }

   public static boolean isActive() {
      return target != null;
   }

   public static Entity getTarget() {
      return target;
   }

   public static boolean start(Entity var0) {
      MinecraftClient var1 = MinecraftClient.getInstance();
      if (var0 == null || var1.player == null || var1.world == null) {
         return false;
      } else if (var0 != var1.player && !var0.isRemoved()) {
         target = var0;
         var1.setCameraEntity(var0);
         if (var1.worldRenderer != null) {
            var1.worldRenderer.scheduleTerrainUpdate();
         }

         return true;
      } else {
         return false;
      }
   }

   public static boolean isTerrainLoaded(Entity var0) {
      MinecraftClient var1 = MinecraftClient.getInstance();
      if (var0 != null && var1.world != null) {
         ChunkPos var2 = var0.getChunkPos();
         return var1.world.getChunkManager().getChunk(var2.x, var2.z, ChunkStatus.FULL, false) != null;
      } else {
         return false;
      }
   }

   public static int loadedChunksAround(Entity var0, int var1) {
      MinecraftClient var2 = MinecraftClient.getInstance();
      if (var0 != null && var2.world != null) {
         ChunkPos var3 = var0.getChunkPos();
         int var4 = 0;

         for (int var5 = -var1; var5 <= var1; var5++) {
            for (int var6 = -var1; var6 <= var1; var6++) {
               if (var2.world.getChunkManager().getChunk(var3.x + var5, var3.z + var6, ChunkStatus.FULL, false) != null) {
                  var4++;
               }
            }
         }

         return var4;
      } else {
         return 0;
      }
   }

   public static int chunksInSquare(int var0) {
      int var1 = var0 * 2 + 1;
      return var1 * var1;
   }

   public static void stop() {
      MinecraftClient var0 = MinecraftClient.getInstance();
      target = null;
      if (var0.player != null) {
         var0.setCameraEntity(var0.player);
      }
   }

   public static void reset() {
      target = null;
   }

   public static boolean validate() {
      if (target == null) {
         return false;
      } else {
         MinecraftClient var0 = MinecraftClient.getInstance();
         label30:
         if (var0.player != null && var0.world != null && !target.isRemoved() && target.getEntityWorld() == var0.world) {
            if (target instanceof LivingEntity var1 && !var1.isAlive()) {
               break label30;
            }

            if (var0.getCameraEntity() != target) {
               var0.setCameraEntity(target);
            }

            return false;
         }

         stop();
         return true;
      }
   }
}
