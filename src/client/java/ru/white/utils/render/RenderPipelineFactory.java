package ru.white.utils.render;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.PolygonMode;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import java.util.Optional;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.resources.Identifier;

public final class RenderPipelineFactory {
   public static final RenderPipeline.Snippet MATRICES_PROJECTION_SNIPPET = RenderPipeline.builder()
      .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
      .withBindGroupLayout(BindGroupLayouts.PROJECTION)
      .buildSnippet();
   public static final RenderPipeline.Snippet DEBUG_FILLED_SNIPPET = RenderPipeline.builder()
      .withBindGroupLayout(BindGroupLayouts.GLOBALS)
      .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
      .withBindGroupLayout(BindGroupLayouts.PROJECTION)
      .withVertexShader("core/position_color")
      .withFragmentShader("core/position_color")
      .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
      .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
      .withPrimitiveTopology(PrimitiveTopology.QUADS)
      .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
      .withCull(false)
      .buildSnippet();
   public static final RenderPipeline.Snippet GUI_TEXTURED_SNIPPET = RenderPipeline.builder()
      .withBindGroupLayout(BindGroupLayouts.GLOBALS)
      .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
      .withBindGroupLayout(BindGroupLayouts.PROJECTION)
      .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
      .withVertexShader("core/position_tex_color")
      .withFragmentShader("core/position_tex_color")
      .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
      .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
      .withPrimitiveTopology(PrimitiveTopology.QUADS)
      .buildSnippet();

   private RenderPipelineFactory() {
   }

   public static Builder builder(RenderPipeline.Snippet... snippets) {
      return new Builder(RenderPipeline.builder(snippets));
   }

   public static final class Builder {
      private final RenderPipeline.Builder delegate;
      private final BindGroupLayout.Builder bindGroupLayout = BindGroupLayout.builder();
      private CompareOp depthTest = CompareOp.GREATER_THAN_OR_EQUAL;
      private boolean depthWrite = true;
      private float depthBiasScaleFactor;
      private float depthBiasConstant;
      private boolean depthStateSet;
      private BlendFunction blendFunction;
      private int colorWriteMask = ColorTargetState.WRITE_ALL;
      private boolean colorStateSet;
      private boolean bindGroupSet;

      private Builder(RenderPipeline.Builder delegate) {
         this.delegate = delegate;
      }

      public Builder withLocation(String location) {
         this.delegate.withLocation(location);
         return this;
      }

      public Builder withLocation(Identifier location) {
         this.delegate.withLocation(location);
         return this;
      }

      public Builder withVertexShader(String shader) {
         this.delegate.withVertexShader(shader);
         return this;
      }

      public Builder withVertexShader(Identifier shader) {
         this.delegate.withVertexShader(shader);
         return this;
      }

      public Builder withFragmentShader(String shader) {
         this.delegate.withFragmentShader(shader);
         return this;
      }

      public Builder withFragmentShader(Identifier shader) {
         this.delegate.withFragmentShader(shader);
         return this;
      }

      public Builder withShaderDefine(String name) {
         this.delegate.withShaderDefine(name);
         return this;
      }

      public Builder withShaderDefine(String name, int value) {
         this.delegate.withShaderDefine(name, value);
         return this;
      }

      public Builder withShaderDefine(String name, float value) {
         this.delegate.withShaderDefine(name, value);
         return this;
      }

      public Builder withSampler(String name) {
         this.bindGroupLayout.withUniform(name, UniformType.COMBINED_IMAGE_SAMPLER);
         this.bindGroupSet = true;
         return this;
      }

      public Builder withUniform(String name, UniformType type) {
         this.bindGroupLayout.withUniform(name, type);
         this.bindGroupSet = true;
         return this;
      }

      public Builder withUniform(String name, UniformType type, GpuFormat format) {
         this.bindGroupLayout.withUniform(name, type, format);
         this.bindGroupSet = true;
         return this;
      }

      public Builder withPolygonMode(PolygonMode mode) {
         this.delegate.withPolygonMode(mode);
         return this;
      }

      public Builder withCull(boolean cull) {
         this.delegate.withCull(cull);
         return this;
      }

      public Builder withVertexFormat(VertexFormat format, PrimitiveTopology mode) {
         if (format != null) {
            this.delegate.withVertexBinding(0, format);
         }
         this.delegate.withPrimitiveTopology(mode);
         return this;
      }

      public Builder withDepthTestFunction(CompareOp compareOp) {
         this.depthTest = compareOp;
         this.depthStateSet = true;
         return this;
      }

      public Builder withDepthWrite(boolean write) {
         this.depthWrite = write;
         this.depthStateSet = true;
         return this;
      }

      public Builder withDepthBias(float scaleFactor, float constant) {
         this.depthBiasScaleFactor = scaleFactor;
         this.depthBiasConstant = constant;
         this.depthStateSet = true;
         return this;
      }

      public Builder withBlend(BlendFunction blendFunction) {
         this.blendFunction = blendFunction;
         this.colorStateSet = true;
         return this;
      }

      public Builder withColorWrite(boolean write) {
         this.colorWriteMask = write ? ColorTargetState.WRITE_ALL : ColorTargetState.WRITE_NONE;
         this.colorStateSet = true;
         return this;
      }

      public RenderPipeline.Snippet buildSnippet() {
         this.applyStates();
         return this.delegate.buildSnippet();
      }

      public RenderPipeline build() {
         this.applyStates();
         return this.delegate.build();
      }

      private void applyStates() {
         if (this.bindGroupSet) {
            this.delegate.withBindGroupLayout(this.bindGroupLayout.build());
         }
         if (this.depthStateSet) {
            this.delegate.withDepthStencilState(new DepthStencilState(
               this.depthTest,
               this.depthWrite,
               this.depthBiasScaleFactor,
               this.depthBiasConstant
            ));
         }
         if (this.colorStateSet) {
            this.delegate.withColorTargetState(new ColorTargetState(
               Optional.ofNullable(this.blendFunction),
               GpuFormat.RGBA8_UNORM,
               this.colorWriteMask
            ));
         }
      }
   }
}
