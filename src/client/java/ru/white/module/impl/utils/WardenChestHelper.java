package ru.white.module.impl.utils;

import ru.white.utils.render.StagedImmediateRenderer;
import ru.white.MoluchClient;
import ru.white.manager.event_impl.CooldownTickEvent;
import ru.white.manager.event_impl.EmptyBaseEvent;
import ru.white.manager.event_impl.WorldRenderEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.utils.math.ColorUtils;

import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPipeline.Snippet;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

@ModuleInfoAnnotation(
   name = "Warden Helper",
   desc = "Отслеживание сундуков в Варден зоне: таймеры, ESP и неймтеги",
   category = ModuleCategory.OTHER
)
@Environment(EnvType.CLIENT)
public class WardenChestHelper extends Module {
   private static final Pattern TIME_PATTERN = Pattern.compile("(\\d{1,2}):(\\d{2})(?::(\\d{2}))?");
   private static final Pattern SECONDS_PATTERN = Pattern.compile("(\\d+)\\s*(с|s|сек|sec)");
   private final Map<BlockPos, WardenChestHelper.MoluchClient> trackedChests = new ConcurrentHashMap<>();
   private final Set<BlockPos> gpsNotified = new HashSet<>();
   private final Set<BlockPos> chatNotified = new HashSet<>();
   private static final int COLOR_RED = ColorUtils.getColor(255, 60, 60, 180);
   private static final int COLOR_YELLOW = ColorUtils.getColor(255, 220, 50, 180);
   private static final int COLOR_GREEN = ColorUtils.getColor(60, 255, 60, 180);
   private static final int COLOR_UNKNOWN = ColorUtils.getColor(180, 180, 180, 120);
   private final StagedImmediateRenderer allocator = new StagedImmediateRenderer(262144);
   private static final RenderPipeline BOX_PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.DEBUG_FILLED_SNIPPET})
         .withLocation(Identifier.fromNamespaceAndPath("client", "warden_helper_esp"))
         .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, PrimitiveTopology.QUADS)
         .withCull(false)
         .withDepthTestFunction(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withBlend(BlendFunction.LIGHTNING)
         .build()
   );
   private static final RenderType BOX_LAYER = RenderType.create(
      "warden_helper_esp", RenderSetup.builder(BOX_PIPELINE).createRenderSetup()
   );

   @Override
   public void onEnable() {
      super.onEnable();
      this.trackedChests.clear();
      this.gpsNotified.clear();
      this.chatNotified.clear();
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.trackedChests.clear();
      this.gpsNotified.clear();
      this.chatNotified.clear();
   }

   @PriorityAnnotation
   public void onWorldLoad(EmptyBaseEvent var1) {
      this.trackedChests.clear();
      this.gpsNotified.clear();
      this.chatNotified.clear();
   }

   @PriorityAnnotation
   public void onTick(CooldownTickEvent var1) {
      if (mc.player != null && mc.level != null) {
         if (this.isInWardenZone()) {
            this.updateTimersFromHolograms();
         }
      }
   }

   private boolean isInWardenZone() {
      if (mc.player == null) {
         return false;
      } else {
         double var1 = mc.player.getX();
         double var3 = mc.player.getZ();
         return Math.abs(Math.abs(var1) - 2000.0) <= 150.0 && Math.abs(Math.abs(var3) - 2000.0) <= 150.0;
      }
   }

   private boolean isChestInZone(BlockPos var1) {
      if (mc.player == null) {
         return false;
      } else {
         double var2 = (double)var1.getX();
         double var4 = (double)var1.getY();
         double var6 = (double)var1.getZ();
         boolean var8 = Math.abs(Math.abs(var2) - 2000.0) <= 150.0 && Math.abs(Math.abs(var6) - 2000.0) <= 150.0;
         boolean var9 = Math.abs(var4 - mc.player.getY()) <= 30.0;
         return var8 && var9;
      }
   }

   private void updateTimersFromHolograms() {
      for (Entry var2 : this.trackedChests.entrySet()) {
         BlockPos var3 = (BlockPos)var2.getKey();
         WardenChestHelper.MoluchClient var4 = (WardenChestHelper.MoluchClient)var2.getValue();
         AABB var5 = new AABB(var3).inflate(1.0, 3.0, 1.0);
         List<ArmorStand> var6 = mc.level.getEntitiesOfClass(ArmorStand.class, var5, var0 -> var0.hasCustomName());
         boolean var7 = false;

         for (ArmorStand var9 : var6) {
            String var10 = var9.getCustomName().getString();
            String var11 = ColorUtils.removeFormatting(var10);
            if (var11 != null) {
               long var12 = this.parseTimeToSeconds(var11);
               if (var12 >= 0L) {
                  var4.updateFromHologram(var12);
                  var7 = true;
                  break;
               }
            }
         }

         if (!var7) {
            var4.hologramVisible = false;
         }
      }
   }

   private long parseTimeToSeconds(String var1) {
      Matcher var2 = TIME_PATTERN.matcher(var1);
      if (var2.find()) {
         if (var2.group(3) != null) {
            int var8 = Integer.parseInt(var2.group(1));
            int var10 = Integer.parseInt(var2.group(2));
            int var11 = Integer.parseInt(var2.group(3));
            return (long)var8 * 3600L + (long)var10 * 60L + (long)var11;
         } else {
            int var7 = Integer.parseInt(var2.group(1));
            int var9 = Integer.parseInt(var2.group(2));
            return (long)var7 * 60L + (long)var9;
         }
      } else {
         Matcher var3 = SECONDS_PATTERN.matcher(var1);
         if (var3.find()) {
            return Long.parseLong(var3.group(1));
         } else {
            String var4 = var1.replaceAll("[^0-9:]", "").trim();
            if (!var4.isEmpty() && var4.matches("\\d+")) {
               long var5 = Long.parseLong(var4);
               if (var5 > 0L && var5 < 36000L) {
                  return var5;
               }
            }

            return -1L;
         }
      }
   }

   @PriorityAnnotation(
      priority = -500
   )
   public void onRender3D(WorldRenderEvent var1) {
      if (mc.player != null && mc.level != null) {
         if (this.isInWardenZone()) {
            Matrix4f var2 = var1.getMatrixStack().last().pose();
            Vec3 var3 = mc.gameRenderer.mainCamera().position();
            StagedImmediateRenderer var4 = this.allocator;
            VertexConsumer var5 = var4.getBuffer(BOX_LAYER);
            ChunkPos var6 = mc.player.chunkPosition();
            int var7 = (Integer)mc.options.renderDistance().get();

            for (int var8 = var6.x() - var7; var8 <= var6.x() + var7; var8++) {
               for (int var9 = var6.z() - var7; var9 <= var6.z() + var7; var9++) {
                  LevelChunk var10 = mc.level.getChunk(var8, var9);
                  if (var10 != null) {
                     for (BlockEntity var12 : var10.getBlockEntities().values()) {
                        if (var12 instanceof ChestBlockEntity) {
                           BlockPos var13 = var12.getBlockPos();
                           if (this.isChestInZone(var13)) {
                              if (!this.trackedChests.containsKey(var13)) {
                                 this.trackedChests.put(var13, new WardenChestHelper.MoluchClient(var13));
                              }

                              WardenChestHelper.MoluchClient var14 = this.trackedChests.get(var13);
                              if (var14.hasTimer()) {
                                 int var15 = this.getTimerColor(var14);
                                 float var16 = (float)((double)var13.getX() - var3.x);
                                 float var17 = (float)((double)var13.getY() - var3.y);
                                 float var18 = (float)((double)var13.getZ() - var3.z);
                                 int var19 = ColorUtils.replAlpha(var15, 0.8F);
                                 int var20 = ColorUtils.replAlpha(var15, 0.0F);
                                 this.drawGradientBox(var5, var2, var16, var17, var18, var16 + 1.0F, var17 + 1.0F, var18 + 1.0F, var19, var20);
                              }
                           }
                        }
                     }
                  }
               }
            }

            var4.endBatch();
         }
      }
   }

   private String formatSeconds(int var1) {
      if (var1 <= 0) {
         return "0:00";
      } else {
         int var2 = var1 / 60;
         int var3 = var1 % 60;
         return String.format("%d:%02d", var2, var3);
      }
   }

   private int getTimerColor(WardenChestHelper.MoluchClient var1) {
      if (!var1.hasTimer()) {
         return COLOR_UNKNOWN;
      } else {
         float var2 = var1.getRemainingSeconds();
         if (var2 <= 0.0F) {
            float var6 = (float)(Math.sin((double)System.currentTimeMillis() / 200.0) * 0.3 + 0.7);
            int var4 = (int)(255.0F * var6);
            return ColorUtils.getColor(0, var4, (int)(128.0F * var6), 220);
         } else if (var2 > 120.0F) {
            return COLOR_RED;
         } else if (var2 > 20.0F) {
            float var5 = 1.0F - (var2 - 20.0F) / 100.0F;
            return ColorUtils.interpolateColor(COLOR_RED, COLOR_YELLOW, var5);
         } else {
            float var3 = 1.0F - var2 / 20.0F;
            return ColorUtils.interpolateColor(COLOR_YELLOW, COLOR_GREEN, var3);
         }
      }
   }

   private void drawGradientBox(VertexConsumer var1, Matrix4f var2, float var3, float var4, float var5, float var6, float var7, float var8, int var9, int var10) {
      var1.addVertex(var2, var3, var4, var5).setColor(var9);
      var1.addVertex(var2, var6, var4, var5).setColor(var9);
      var1.addVertex(var2, var6, var4, var8).setColor(var9);
      var1.addVertex(var2, var3, var4, var8).setColor(var9);
      var1.addVertex(var2, var3, var7, var5).setColor(var10);
      var1.addVertex(var2, var3, var7, var8).setColor(var10);
      var1.addVertex(var2, var6, var7, var8).setColor(var10);
      var1.addVertex(var2, var6, var7, var5).setColor(var10);
      var1.addVertex(var2, var3, var4, var5).setColor(var9);
      var1.addVertex(var2, var3, var7, var5).setColor(var10);
      var1.addVertex(var2, var6, var7, var5).setColor(var10);
      var1.addVertex(var2, var6, var4, var5).setColor(var9);
      var1.addVertex(var2, var3, var4, var8).setColor(var9);
      var1.addVertex(var2, var6, var4, var8).setColor(var9);
      var1.addVertex(var2, var6, var7, var8).setColor(var10);
      var1.addVertex(var2, var3, var7, var8).setColor(var10);
      var1.addVertex(var2, var3, var4, var5).setColor(var9);
      var1.addVertex(var2, var3, var4, var8).setColor(var9);
      var1.addVertex(var2, var3, var7, var8).setColor(var10);
      var1.addVertex(var2, var3, var7, var5).setColor(var10);
      var1.addVertex(var2, var6, var4, var5).setColor(var9);
      var1.addVertex(var2, var6, var7, var5).setColor(var10);
      var1.addVertex(var2, var6, var7, var8).setColor(var10);
      var1.addVertex(var2, var6, var4, var8).setColor(var9);
   }

   @Environment(EnvType.CLIENT)
   static class MoluchClient {
      final BlockPos pos;
      long readyAtMs = -1L;
      long lastHologramUpdateMs = 0L;
      boolean hologramVisible = false;
      long lastReadSeconds = -1L;

      MoluchClient(BlockPos var1) {
         this.pos = var1;
      }

      void updateFromHologram(long var1) {
         this.hologramVisible = true;
         this.lastHologramUpdateMs = System.currentTimeMillis();
         long var3 = System.currentTimeMillis() + var1 * 1000L;
         if (this.readyAtMs == -1L) {
            this.readyAtMs = var3;
            this.lastReadSeconds = var1;
         } else {
            float var5 = this.getRemainingSeconds();
            float var6 = Math.abs(var5 - (float)var1);
            if (var6 > 3.0F) {
               this.readyAtMs = var3;
            }

            this.lastReadSeconds = var1;
         }
      }

      boolean hasTimer() {
         return this.readyAtMs > 0L;
      }

      float getRemainingSeconds() {
         if (this.readyAtMs <= 0L) {
            return -1.0F;
         } else {
            float var1 = (float)(this.readyAtMs - System.currentTimeMillis()) / 1000.0F;
            return Math.max(0.0F, var1);
         }
      }

      void reset() {
         this.readyAtMs = -1L;
         this.hologramVisible = false;
         this.lastReadSeconds = -1L;
      }
   }
}
