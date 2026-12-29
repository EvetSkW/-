package ru.white.module.impl.render;

import ru.white.utils.render.StagedImmediateRenderer;
import ru.white.MoluchClient;
import ru.white.manager.event_impl.CooldownTickEvent;
import ru.white.manager.event_impl.WorldRenderEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.FloatSetting;
import ru.white.utils.math.ColorUtils;

import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPipeline.Snippet;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

@ModuleInfoAnnotation(
   name = "Trap ESP",
   category = ModuleCategory.RENDER,
   desc = "Показывает скрытые ловушки"
)
@Environment(EnvType.CLIENT)
public class TrapEsp extends Module {
   private static final int MIN_DEPTH = 5;
   private static final int MAX_DEPTH = 24;
   private static final int COLUMNS_PER_TICK = 16;
   public final FloatSetting radius = new FloatSetting(
      this, "Радиус сканирования", 48.0F, 16.0F, 64.0F, 8.0F
   );
   private final ArrayDeque<BlockPos> scanQueue = new ArrayDeque<>();
   private final Map<Long, AABB> traps = new HashMap<>();
   private final TrapEsp.MoluchClient buffers = new TrapEsp.MoluchClient();
   private long nextScanAt;
   private static final RenderPipeline BOX_PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.DEBUG_FILLED_SNIPPET})
         .withLocation(Identifier.fromNamespaceAndPath("client", "trap_esp"))
         .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, PrimitiveTopology.QUADS)
         .withCull(false)
         .withDepthTestFunction(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withBlend(BlendFunction.TRANSLUCENT)
         .build()
   );
   private static final RenderType BOX_LAYER = RenderType.create("trap_esp", RenderSetup.builder(BOX_PIPELINE).createRenderSetup());

   @Override
   protected void onEnable() {
      this.reset();
   }

   @Override
   protected void onDisable() {
      this.reset();
   }

   @PriorityAnnotation
   public void onTick(CooldownTickEvent var1) {
      if (mc.player != null && mc.level != null) {
         if (this.scanQueue.isEmpty() && System.currentTimeMillis() >= this.nextScanAt) {
            this.enqueueScan();
            this.nextScanAt = System.currentTimeMillis() + 5000L;
         }

         for (int var2 = 0; var2 < 16 && !this.scanQueue.isEmpty(); var2++) {
            BlockPos var3 = this.scanQueue.poll();
            AABB var4 = this.scanColumn(var3);
            long var5 = pack(var3.getX(), var3.getZ());
            if (var4 == null) {
               this.traps.remove(var5);
            } else {
               this.traps.put(var5, var4);
            }
         }
      }
   }

   @PriorityAnnotation
   public void onRender3D(WorldRenderEvent var1) {
      if (mc.level != null && mc.player != null && !this.traps.isEmpty()) {
         StagedImmediateRenderer var2 = this.buffers.allocator;
         VertexConsumer var3 = var2.getBuffer(BOX_LAYER);
         Matrix4f var4 = var1.getMatrixStack().last().pose();
         Vec3 var5 = mc.gameRenderer.mainCamera().position();
         int var6 = ColorUtils.getColor(255, 86, 86, 0.9F);

         for (AABB var8 : this.traps.values()) {
            drawBox(
               var3,
               var4,
               (float)(var8.minX - var5.x),
               (float)(var8.minY - var5.y),
               (float)(var8.minZ - var5.z),
               (float)(var8.maxX - var5.x),
               (float)(var8.maxY - var5.y),
               (float)(var8.maxZ - var5.z),
               var6
            );
         }

         var2.endBatch();
      }
   }

   private void enqueueScan() {
      BlockPos var1 = mc.player.blockPosition();
      int var2 = this.radius.getValue().intValue();

      for (int var3 = -var2; var3 <= var2; var3++) {
         for (int var4 = -var2; var4 <= var2; var4++) {
            this.scanQueue.add(new BlockPos(var1.getX() + var3, var1.getY(), var1.getZ() + var4));
         }
      }
   }

   private AABB scanColumn(BlockPos var1) {
      for (int var2 = 20; var2 >= -20; var2--) {
         BlockPos var3 = var1.offset(0, var2, 0);
         int var4 = this.getShaftDepth(var3);
         if (var4 >= 5) {
            return AABB.encapsulatingFullBlocks(var3.below(var4 - 1), var3).inflate(0.02);
         }
      }

      return null;
   }

   private int getShaftDepth(BlockPos var1) {
      int var2 = 0;

      for (int var3 = 0; var3 < 24 && this.isEnclosedAir(var1.below(var3)); var3++) {
         var2++;
      }

      return var2;
   }

   private boolean isEnclosedAir(BlockPos var1) {
      return mc.level.getBlockState(var1).isAir() && mc.level.getFluidState(var1).isEmpty()
         ? this.hasCollision(var1.north())
            && this.hasCollision(var1.south())
            && this.hasCollision(var1.east())
            && this.hasCollision(var1.west())
         : false;
   }

   private boolean hasCollision(BlockPos var1) {
      return !mc.level.getBlockState(var1).getCollisionShape(mc.level, var1).isEmpty();
   }

   private void reset() {
      this.scanQueue.clear();
      this.traps.clear();
      this.nextScanAt = 0L;
   }

   private static long pack(int var0, int var1) {
      return (long)var0 << 32 ^ (long)var1 & 4294967295L;
   }

   private static void drawBox(VertexConsumer var0, Matrix4f var1, float var2, float var3, float var4, float var5, float var6, float var7, int var8) {
      var0.addVertex(var1, var2, var3, var4).setColor(var8);
      var0.addVertex(var1, var5, var3, var4).setColor(var8);
      var0.addVertex(var1, var5, var3, var7).setColor(var8);
      var0.addVertex(var1, var2, var3, var7).setColor(var8);
      var0.addVertex(var1, var2, var6, var4).setColor(var8);
      var0.addVertex(var1, var2, var6, var7).setColor(var8);
      var0.addVertex(var1, var5, var6, var7).setColor(var8);
      var0.addVertex(var1, var5, var6, var4).setColor(var8);
      var0.addVertex(var1, var2, var3, var7).setColor(var8);
      var0.addVertex(var1, var5, var3, var7).setColor(var8);
      var0.addVertex(var1, var5, var6, var7).setColor(var8);
      var0.addVertex(var1, var2, var6, var7).setColor(var8);
      var0.addVertex(var1, var5, var3, var4).setColor(var8);
      var0.addVertex(var1, var2, var3, var4).setColor(var8);
      var0.addVertex(var1, var2, var6, var4).setColor(var8);
      var0.addVertex(var1, var5, var6, var4).setColor(var8);
      var0.addVertex(var1, var2, var3, var4).setColor(var8);
      var0.addVertex(var1, var2, var3, var7).setColor(var8);
      var0.addVertex(var1, var2, var6, var7).setColor(var8);
      var0.addVertex(var1, var2, var6, var4).setColor(var8);
      var0.addVertex(var1, var5, var3, var7).setColor(var8);
      var0.addVertex(var1, var5, var3, var4).setColor(var8);
      var0.addVertex(var1, var5, var6, var4).setColor(var8);
      var0.addVertex(var1, var5, var6, var7).setColor(var8);
   }

   @Environment(EnvType.CLIENT)
   static final class MoluchClient {
      final StagedImmediateRenderer allocator = new StagedImmediateRenderer(65536);
   }
}

