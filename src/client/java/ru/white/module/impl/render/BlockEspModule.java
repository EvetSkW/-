package ru.white.module.impl.render;

import ru.white.utils.render.StagedImmediateRenderer;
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
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

@ModuleInfoAnnotation(
   name = "Block ESP",
   category = ModuleCategory.RENDER,
   desc = "Подсвечивает блоки в радиусе"
)
@Environment(EnvType.CLIENT)
public class BlockEspModule extends Module {
   public FloatSetting radius = new FloatSetting(this, "Радиус", 30.0F, 5.0F, 60.0F, 5.0F);
   private static BlockEspModule instance;
   private final List<String> blockIds = new CopyOnWriteArrayList<>();
   private final List<BlockPos> foundBlocks = new CopyOnWriteArrayList<>();
   private final StagedImmediateRenderer allocator = new StagedImmediateRenderer(262144);
   private int scanTick = 0;
   private static final RenderPipeline BOX_PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.DEBUG_FILLED_SNIPPET})
         .withLocation(Identifier.fromNamespaceAndPath("client", "block_esp"))
         .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, PrimitiveTopology.QUADS)
         .withCull(false)
         .withDepthTestFunction(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withBlend(BlendFunction.LIGHTNING)
         .build()
   );
   private static final RenderType BOX_LAYER = RenderType.create("block_esp", RenderSetup.builder(BOX_PIPELINE).createRenderSetup());

   public BlockEspModule() {
      instance = this;
   }

   public static BlockEspModule getInstance() {
      return instance;
   }

   public boolean addBlock(Block var1) {
      String var2 = BuiltInRegistries.BLOCK.getKey(var1).toString();
      if (this.blockIds.contains(var2)) {
         return false;
      } else {
         this.blockIds.add(var2);
         this.rescan();
         return true;
      }
   }

   public boolean removeBlock(Block var1) {
      boolean var2 = this.blockIds.remove(BuiltInRegistries.BLOCK.getKey(var1).toString());
      if (var2) {
         this.rescan();
      }

      return var2;
   }

   public int clearBlocks() {
      int var1 = this.blockIds.size();
      this.blockIds.clear();
      this.rescan();
      return var1;
   }

   public Set<Block> getTargetBlocks() {
      HashSet var1 = new HashSet();

      for (String var3 : this.blockIds) {
         Identifier var4 = Identifier.tryParse(var3);
         if (var4 != null) {
            BuiltInRegistries.BLOCK.getOptional(var4).ifPresent(var1::add);
         }
      }

      return var1;
   }

   @Override
   protected void onDisable() {
      this.foundBlocks.clear();
      this.scanTick = 0;
   }

   public void rescan() {
      this.scanTick = 5;
   }

   @PriorityAnnotation
   public void onTick(CooldownTickEvent var1) {
      if (mc.level != null && mc.player != null) {
         Set var2 = this.getTargetBlocks();
         if (var2.isEmpty()) {
            this.foundBlocks.clear();
         } else if (++this.scanTick >= 5) {
            this.scanTick = 0;
            ArrayList var3 = new ArrayList();
            int var4 = this.radius.getValue().intValue();
            int var5 = mc.player.getBlockX();
            int var6 = mc.player.getBlockY();
            int var7 = mc.player.getBlockZ();
            int var8 = mc.level.getMinY();
            int var9 = mc.level.getMaxY();
            MutableBlockPos var10 = new MutableBlockPos();

            label48:
            for (int var11 = var5 - var4; var11 <= var5 + var4; var11++) {
               for (int var12 = var7 - var4; var12 <= var7 + var4; var12++) {
                  if (mc.level.hasChunk(var11 >> 4, var12 >> 4)) {
                     for (int var13 = Math.max(var8, var6 - var4); var13 <= Math.min(var9, var6 + var4); var13++) {
                        var10.set(var11, var13, var12);
                        Block var14 = mc.level.getBlockState(var10).getBlock();
                        if (var2.contains(var14)) {
                           var3.add(var10.immutable());
                           if (var3.size() >= 2000) {
                              break label48;
                           }
                        }
                     }
                  }
               }
            }

            this.foundBlocks.clear();
            this.foundBlocks.addAll(var3);
         }
      } else {
         this.foundBlocks.clear();
      }
   }

   @PriorityAnnotation
   public void onRender3D(WorldRenderEvent var1) {
      if (mc.level != null && mc.player != null && !this.foundBlocks.isEmpty()) {
         StagedImmediateRenderer var2 = this.allocator;
         Matrix4f var3 = var1.getMatrixStack().last().pose();
         Vec3 var4 = mc.gameRenderer.mainCamera().position();
         int var5 = ColorUtils.fade(1);
         int var6 = ColorUtils.replAlpha(var5, 0.7F);
         int var7 = ColorUtils.replAlpha(var5, 0.0F);
         VertexConsumer var8 = var2.getBuffer(BOX_LAYER);

         for (BlockPos var10 : this.foundBlocks) {
            float var11 = (float)((double)var10.getX() - var4.x);
            float var12 = (float)((double)var10.getY() - var4.y);
            float var13 = (float)((double)var10.getZ() - var4.z);
            drawGradientBox(var8, var3, var11, var12, var13, var11 + 1.0F, var12 + 1.0F, var13 + 1.0F, var6, var7);
         }

         var2.endBatch();
      }
   }

   private static void drawGradientBox(
      VertexConsumer var0, Matrix4f var1, float var2, float var3, float var4, float var5, float var6, float var7, int var8, int var9
   ) {
      var0.addVertex(var1, var2, var3, var4).setColor(var8);
      var0.addVertex(var1, var5, var3, var4).setColor(var8);
      var0.addVertex(var1, var5, var3, var7).setColor(var8);
      var0.addVertex(var1, var2, var3, var7).setColor(var8);
      var0.addVertex(var1, var2, var6, var4).setColor(var9);
      var0.addVertex(var1, var2, var6, var7).setColor(var9);
      var0.addVertex(var1, var5, var6, var7).setColor(var9);
      var0.addVertex(var1, var5, var6, var4).setColor(var9);
      var0.addVertex(var1, var2, var3, var7).setColor(var8);
      var0.addVertex(var1, var5, var3, var7).setColor(var8);
      var0.addVertex(var1, var5, var6, var7).setColor(var9);
      var0.addVertex(var1, var2, var6, var7).setColor(var9);
      var0.addVertex(var1, var5, var3, var4).setColor(var8);
      var0.addVertex(var1, var2, var3, var4).setColor(var8);
      var0.addVertex(var1, var2, var6, var4).setColor(var9);
      var0.addVertex(var1, var5, var6, var4).setColor(var9);
      var0.addVertex(var1, var2, var3, var4).setColor(var8);
      var0.addVertex(var1, var2, var3, var7).setColor(var8);
      var0.addVertex(var1, var2, var6, var7).setColor(var9);
      var0.addVertex(var1, var2, var6, var4).setColor(var9);
      var0.addVertex(var1, var5, var3, var7).setColor(var8);
      var0.addVertex(var1, var5, var3, var4).setColor(var8);
      var0.addVertex(var1, var5, var6, var4).setColor(var9);
      var0.addVertex(var1, var5, var6, var7).setColor(var9);
   }
}
