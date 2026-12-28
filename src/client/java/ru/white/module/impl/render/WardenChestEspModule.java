package ru.white.module.impl.render;

import ru.white.MoluchClient;
import ru.white.manager.event_impl.CooldownTickEvent;
import ru.white.manager.event_impl.RenderContextEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.math.ProjectionUtils;
import ru.white.utils.player.ServerInfoTracker;
import ru.white.utils.render.HudPanelDrawer;
import ru.white.utils.render.font.FontRegistry;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

@ModuleInfoAnnotation(
        name = "Warden ESP",
        desc = "Отображает таймер возрождения сундуков в городе варденов",
        category = ModuleCategory.RENDER
)
@Environment(EnvType.CLIENT)
public class WardenChestEspModule extends Module {
   private static final Pattern TIMER_PATTERN = Pattern.compile("(\\d{2}):(\\d{2})");
   private final List<WardenChestEspModule.iiliilliliilliliilliliillilliililliililiililli> trackedChests = new ArrayList<>();

   @Override
   public void onEnable() {
      super.onEnable();
      this.trackedChests.clear();
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.trackedChests.clear();
   }

   @PriorityAnnotation
   public void onTick(CooldownTickEvent var1) {
      if (mc.player != null && mc.level != null) {
         if (this.isOverworld()) {
            List var2 = this.scanChests();

            for (ArmorStand var4 : mc.level.getEntitiesOfClass(ArmorStand.class, mc.player.getBoundingBox().inflate(256.0), var0 -> true)) {
               Matcher var5 = TIMER_PATTERN.matcher(var4.getName().getString());
               if (var5.find()) {
                  int var6 = Integer.parseInt(var5.group(1));
                  int var7 = Integer.parseInt(var5.group(2));
                  long var8 = ((long)var6 * 60L + (long)var7) * 1000L;
                  BlockPos var10 = this.findNearestChest(var2, var4.blockPosition());
                  if (var10 != null) {
                     WardenChestEspModule.iiliilliliilliliilliliillilliililliililiililli var11 = this.findTrackedInfo(var10);
                     if (var11 != null) {
                        var11.updateTimer(var8);
                     } else {
                        this.trackedChests.add(new WardenChestEspModule.iiliilliliilliliilliliillilliililliililiililli(var10, var8));
                     }
                  }
               }
            }

            this.trackedChests.removeIf(var0 -> var0.getRemainingTime() <= 0L);
         }
      }
   }

   @PriorityAnnotation
   public void onDisplay(RenderContextEvent var1) {
      if (mc.player != null && mc.level != null) {
         if (this.isOverworld()) {
            for (BlockPos var3 : this.scanChests()) {
               WardenChestEspModule.iiliilliliilliliilliliillilliililliililiililli var4 = this.findTrackedInfo(var3);
               if (var4 != null) {
                  Vec3 var5 = Vec3.atCenterOf(var3).add(0.0, 0.6, 0.0);
                  Vec3 var6 = ProjectionUtils.worldSpaceToScreenSpace(var5);
                  if (Double.isFinite(var6.x) && Double.isFinite(var6.y) && !(var6.z < 0.0) && !(var6.z > 1.0)) {
                     int var7 = (int)(var4.getRemainingTime() / 1000L);
                     String var8 = String.format(Locale.US, "%02d:%02d", var7 / 60, var7 % 60);
                     float var9 = 6.5F;
                     float var10 = FontRegistry.sf_regular.getWidth(var8, var9);
                     float var11 = var10 + 7.0F;
                     float var12 = (float)var6.x - var11 / 2.0F;
                     float var13 = (float)var6.y - 6.0F;
                     HudPanelDrawer.draw(var12, var13, var11, 12.0F, 3.5F, 1.0F);
                     FontRegistry.sf_regular
                             .draw(
                                     var8,
                                     var12 + 3.5F,
                                     var13 + (12.0F - FontRegistry.sf_regular.getHeight(var9)) / 2.0F,
                                     var9,
                                     ColorUtils.getColor(240, 240, 240, 255)
                             );
                  }
               }
            }
         }
      }
   }

   private boolean isOverworld() {
      return mc.level.dimension().identifier().toString().equals("minecraft:overworld");
   }

   private BlockPos findNearestChest(List<BlockPos> var1, BlockPos var2) {
      for (BlockPos var4 : var1) {
         if (var2.getX() == var4.getX() && var2.getZ() == var4.getZ()) {
            return var4;
         }
      }

      return null;
   }

   private WardenChestEspModule.iiliilliliilliliilliliillilliililliililiililli findTrackedInfo(BlockPos var1) {
      int var2 = ServerInfoTracker.getAnarchy();

      for (WardenChestEspModule.iiliilliliilliliilliliillilliililliililiililli var4 : this.trackedChests) {
         if (var4.getChestPos().equals(var1) && var4.getAnarchy() == var2) {
            return var4;
         }
      }

      return null;
   }

   public long getRemainingTime(BlockPos var1) {
      if (mc.player != null && mc.level != null) {
         for (ArmorStand var3 : mc.level.getEntitiesOfClass(ArmorStand.class, mc.player.getBoundingBox().inflate(256.0), var0 -> true)) {
            if (var3.blockPosition().getX() == var1.getX() && var3.blockPosition().getZ() == var1.getZ()) {
               Matcher var4 = TIMER_PATTERN.matcher(var3.getName().getString());
               if (var4.find()) {
                  return ((long)Integer.parseInt(var4.group(1)) * 60L + (long)Integer.parseInt(var4.group(2))) * 1000L;
               }
            }
         }

         WardenChestEspModule.iiliilliliilliliilliliillilliililliililiililli var5 = this.findTrackedInfo(var1);
         return var5 == null ? -1L : var5.getRemainingTime();
      } else {
         return -1L;
      }
   }

   public List<BlockPos> scanChests() {
      ArrayList var1 = new ArrayList();
      if (mc.player != null && mc.level != null) {
         ChunkPos var2 = mc.player.chunkPosition();
         int var3 = (Integer)mc.options.renderDistance().get();

         for (int var4 = var2.x() - var3; var4 <= var2.x() + var3; var4++) {
            for (int var5 = var2.z() - var3; var5 <= var2.z() + var3; var5++) {
               LevelChunk var6 = mc.level.getChunk(var4, var5);
               if (var6 != null) {
                  for (BlockEntity var8 : var6.getBlockEntities().values()) {
                     if (var8 instanceof ChestBlockEntity) {
                        BlockPos var9 = var8.getBlockPos();
                        if (var9.getY() >= -60
                                && var9.getY() <= -35
                                && var9.getX() >= -2070
                                && var9.getX() <= -1921
                                && var9.getZ() >= -2076
                                && var9.getZ() <= -1929) {
                           var1.add(var9);
                        }
                     }
                  }
               }
            }
         }

         return var1;
      } else {
         return var1;
      }
   }

   @Environment(EnvType.CLIENT)
   public static class iiliilliliilliliilliliillilliililliililiililli {
      private final BlockPos chestPos;
      private final WardenChestEspModule.MoluchClient counter = new WardenChestEspModule.MoluchClient();
      private long time;
      private int anarchy = ServerInfoTracker.getAnarchy();

      public iiliilliliilliliilliliillilliililliililiililli(BlockPos var1, long var2) {
         this.chestPos = var1;
         this.time = var2;
         this.counter.reset();
      }

      public WardenChestEspModule.MoluchClient getCounter() {
         return this.counter;
      }

      public BlockPos getChestPos() {
         return this.chestPos;
      }

      public long getTime() {
         return this.time;
      }

      public int getAnarchy() {
         return this.anarchy;
      }

      public void updateTimer(long var1) {
         if (Math.abs(var1 / 1000L - this.getRemainingTime() / 1000L) > 5L) {
            this.time = var1;
            this.counter.reset();
            this.anarchy = ServerInfoTracker.getAnarchy();
         }
      }

      public long getRemainingTime() {
         return Math.max(0L, this.time - this.counter.elapsed());
      }
   }

   @Environment(EnvType.CLIENT)
   public static class MoluchClient {
      private long lastMillis;

      public void reset() {
         this.lastMillis = System.currentTimeMillis();
      }

      public long elapsed() {
         return System.currentTimeMillis() - this.lastMillis;
      }
   }
}