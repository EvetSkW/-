package ru.white.utils.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class OutlineVertexConsumer {
   private OutlineVertexConsumer() {
   }

   public static VertexConsumer wrap(VertexConsumer real, VertexConsumer outline) {
      return new MoluchClient(real, outline);
   }

   @Environment(EnvType.CLIENT)
   record MoluchClient(VertexConsumer real, VertexConsumer mask) implements VertexConsumer {
      @Override
      public VertexConsumer addVertex(float x, float y, float z) {
         this.real.addVertex(x, y, z);
         this.mask.addVertex(x, y, z);
         return this;
      }

      @Override
      public VertexConsumer setColor(int red, int green, int blue, int alpha) {
         this.real.setColor(red, green, blue, alpha);
         return this;
      }

      @Override
      public VertexConsumer setColor(int color) {
         this.real.setColor(color);
         return this;
      }

      @Override
      public VertexConsumer setUv(float u, float v) {
         this.real.setUv(u, v);
         this.mask.setUv(u, v);
         return this;
      }

      @Override
      public VertexConsumer setUv1(int u, int v) {
         this.real.setUv1(u, v);
         return this;
      }

      @Override
      public VertexConsumer setUv2(int u, int v) {
         this.real.setUv2(u, v);
         return this;
      }

      @Override
      public VertexConsumer setUv3(float u, float v) {
         this.real.setUv3(u, v);
         this.mask.setUv3(u, v);
         return this;
      }

      @Override
      public VertexConsumer setNormal(float x, float y, float z) {
         this.real.setNormal(x, y, z);
         return this;
      }

      @Override
      public VertexConsumer setLineWidth(float width) {
         this.real.setLineWidth(width);
         this.mask.setLineWidth(width);
         return this;
      }
   }
}
