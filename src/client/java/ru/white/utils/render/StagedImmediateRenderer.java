package ru.white.utils.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.StagedVertexBuffer;
import net.minecraft.client.renderer.rendertype.PreparedRenderType;
import net.minecraft.client.renderer.rendertype.RenderType;

public final class StagedImmediateRenderer implements AutoCloseable {
   private final StagedVertexBuffer buffer;
   private final Map<RenderType, StagedVertexBuffer.Draw> draws = new LinkedHashMap<>();
   private final Map<RenderType, PreparedRenderType> preparedTypes = new LinkedHashMap<>();

   public StagedImmediateRenderer(int capacity) {
      this.buffer = new StagedVertexBuffer(() -> "client:immediate", capacity);
   }

   public VertexConsumer getBuffer(RenderType renderType) {
      StagedVertexBuffer.Draw draw = this.draws.get(renderType);
      if (draw == null) {
         PrimitiveTopology topology = renderType.primitiveTopology();
         VertexSorting sorting = renderType.sortOnUpload() && topology == PrimitiveTopology.QUADS
            ? RenderSystem.getProjectionType().vertexSorting()
            : null;
         draw = this.buffer.appendDraw(renderType.format(), topology, sorting);
         this.draws.put(renderType, draw);
         this.preparedTypes.put(renderType, renderType.prepare());
      }
      return this.buffer.getVertexBuilder(draw);
   }

   public void endBatch() {
      if (this.draws.isEmpty()) {
         return;
      }
      Minecraft mc = Minecraft.getInstance();
      if (mc.gameRenderer.mainRenderTarget() == null) {
         this.clear();
         return;
      }
      this.buffer.upload();
      CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
      try (RenderPass pass = encoder.createRenderPass(
         () -> "client:immediate",
         mc.gameRenderer.mainRenderTarget().getColorTextureView(),
         Optional.empty(),
         mc.gameRenderer.mainRenderTarget().getDepthTextureView(),
         OptionalDouble.empty()
      )) {
         for (Map.Entry<RenderType, StagedVertexBuffer.Draw> entry : this.draws.entrySet()) {
            StagedVertexBuffer.ExecuteInfo info = this.buffer.getExecuteInfo(entry.getValue());
            if (info != null) {
               this.preparedTypes.get(entry.getKey()).drawFromBuffer(info, pass);
            }
         }
      } finally {
         this.buffer.endDraw();
         this.draws.clear();
         this.preparedTypes.clear();
      }
   }

   public void endBatch(RenderType renderType) {
      this.endBatch();
   }

   public void clear() {
      this.buffer.endDraw();
      this.draws.clear();
      this.preparedTypes.clear();
   }

   @Override
   public void close() {
      this.buffer.close();
   }
}
