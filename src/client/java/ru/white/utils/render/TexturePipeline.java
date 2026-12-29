package ru.white.utils.render;

import ru.white.MoluchClient;

import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import org.lwjgl.system.MemoryUtil;
import ru.white.utils.animation.AnimationState;
import ru.white.utils.render.RenderBatchManager;

@Environment(value=EnvType.CLIENT)
public class TexturePipeline
implements RenderBatchManager.MoluchClient {
    private static final Identifier PIPELINE_ID = Identifier.fromNamespaceAndPath((String)"client", (String)"pipeline/texture");
    private static final Identifier VERTEX_SHADER = Identifier.fromNamespaceAndPath((String)"client", (String)"core/texture");
    private static final Identifier FRAGMENT_SHADER = Identifier.fromNamespaceAndPath((String)"client", (String)"core/texture");
    private static final float FIXED_GUI_SCALE = 2.0f;
    private static final RenderPipeline PIPELINE = RenderPipelines.register((RenderPipeline)ru.white.utils.render.RenderPipelineFactory.builder((RenderPipeline.Snippet[])new RenderPipeline.Snippet[]{ru.white.utils.render.RenderPipelineFactory.MATRICES_PROJECTION_SNIPPET}).withLocation(PIPELINE_ID).withVertexShader(VERTEX_SHADER).withFragmentShader(FRAGMENT_SHADER).withVertexFormat(null, PrimitiveTopology.TRIANGLES).withUniform("TextureData", UniformType.UNIFORM_BUFFER).withSampler("Sampler0").withBlend(BlendFunction.TRANSLUCENT).withDepthTestFunction(CompareOp.ALWAYS_PASS).withDepthWrite(false).withCull(false).build());
    private static final RenderPipeline GLOW_PIPELINE = RenderPipelines.register((RenderPipeline)ru.white.utils.render.RenderPipelineFactory.builder((RenderPipeline.Snippet[])new RenderPipeline.Snippet[]{ru.white.utils.render.RenderPipelineFactory.MATRICES_PROJECTION_SNIPPET}).withLocation(Identifier.fromNamespaceAndPath((String)"client", (String)"pipeline/texture_glow")).withVertexShader(VERTEX_SHADER).withFragmentShader(FRAGMENT_SHADER).withVertexFormat(null, PrimitiveTopology.TRIANGLES).withUniform("TextureData", UniformType.UNIFORM_BUFFER).withSampler("Sampler0").withBlend(BlendFunction.LIGHTNING).withDepthTestFunction(CompareOp.ALWAYS_PASS).withDepthWrite(false).withCull(false).build());
    private static final int BUFFER_SIZE = 8208;
    private static final int UNIFORM_RING = 64;
    private GpuBuffer[] uniformBuffers;
    private int uniformRingIndex = 0;
    private GpuBuffer dummyVertexBuffer;
    private ByteBuffer dataBuffer;
    private boolean initialized = false;
    private final ArrayList<ru.white.utils.render.TexturePipeline.MoluchClient> pendingDraws = new ArrayList();
    private final Map<GpuTexture, GpuTextureView> textureViewCache = new HashMap<GpuTexture, GpuTextureView>();

    private void ensureInitialized() {
        if (this.initialized) {
            return;
        }
        this.dataBuffer = MemoryUtil.memAlloc(BUFFER_SIZE);
        ByteBuffer byteBuffer = MemoryUtil.memAlloc((int)4);
        byteBuffer.putInt(0);
        byteBuffer.flip();
        this.dummyVertexBuffer = RenderSystem.getDevice().createBuffer(() -> "minecraft:texture_dummy_vertex", 32, byteBuffer);
        MemoryUtil.memFree((Buffer)byteBuffer);
        this.uniformBuffers = new GpuBuffer[64];
        this.initialized = true;
    }

    private GpuBuffer nextUniformBuffer() {
        GpuBuffer gpuBuffer = this.uniformBuffers[this.uniformRingIndex];
        if (gpuBuffer == null) {
            int n = this.uniformRingIndex;
            this.uniformBuffers[this.uniformRingIndex] = gpuBuffer = RenderSystem.getDevice().createBuffer(() -> "minecraft:texture_uniform_" + n, 136, (long)BUFFER_SIZE);
        }
        this.uniformRingIndex = (this.uniformRingIndex + 1) % 64;
        return gpuBuffer;
    }

    public void drawGlowTexture(Identifier identifier, float f, float f2, float f3, float f4, float f5, float f6, float f7, float f8, int[] nArray, float[] fArray, float f9, float f10) {
        this.queueDraw(identifier, f, f2, f3, f4, f5, f6, f7, f8, nArray, fArray, f9, f10, GLOW_PIPELINE);
    }

    public void drawTexture(Identifier identifier, float f, float f2, float f3, float f4, float f5, float f6, float f7, float f8, int[] nArray, float[] fArray, float f9) {
        this.drawTexture(identifier, f, f2, f3, f4, f5, f6, f7, f8, nArray, fArray, f9, 0.0f);
    }

    public void drawTexture(Identifier identifier, float f, float f2, float f3, float f4, float f5, float f6, float f7, float f8, int[] nArray, float[] fArray, float f9, float f10) {
        this.queueDraw(identifier, f, f2, f3, f4, f5, f6, f7, f8, nArray, fArray, f9, f10, PIPELINE);
    }

    private void queueDraw(Identifier identifier, float f, float f2, float f3, float f4, float f5, float f6, float f7, float f8, int[] nArray, float[] fArray, float f9, float f10, RenderPipeline renderPipeline) {
        Minecraft minecraftClient = Minecraft.getInstance();
        if (minecraftClient.gameRenderer.mainRenderTarget() == null) {
            return;
        }
        AbstractTexture abstractTexture = minecraftClient.getTextureManager().getTexture(identifier);
        if (abstractTexture == null) {
            return;
        }
        GpuTexture gpuTexture = abstractTexture.getTexture();
        if (gpuTexture == null) {
            return;
        }
        this.ensureInitialized();
        float f11 = (float)minecraftClient.getWindow().getWidth() / 2.0f;
        float f12 = (float)minecraftClient.getWindow().getHeight() / 2.0f;
        this.prepareUniformData(f, f2, f3, f4, f5, f6, f7, f8, f11, f12, 2.0f, nArray, fArray, f9, f10);
        GpuBuffer gpuBuffer = this.nextUniformBuffer();
        RenderSystem.getDevice().createCommandEncoder().writeToBuffer(gpuBuffer.slice(0L, (long)this.dataBuffer.remaining()), this.dataBuffer);
        this.pendingDraws.add(new ru.white.utils.render.TexturePipeline.MoluchClient(renderPipeline, this.getCachedTextureView(gpuTexture), gpuBuffer));
        if (RenderBatchManager.isEnabled()) {
            RenderBatchManager.register(this);
            if (this.pendingDraws.size() >= 64) {
                RenderBatchManager.drawImmediate(this);
            }
        } else {
            RenderBatchManager.flushPending();
            RenderBatchManager.drawImmediate(this);
        }
    }

    @Override
    public int batchLayer() {
        return 2;
    }

    @Override
    public void uploadBatch(CommandEncoder commandEncoder) {
    }

    @Override
    public void drawBatch(RenderPass renderPass) {
        if (this.pendingDraws.isEmpty()) {
            return;
        }
        GpuSampler gpuSampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        RenderPipeline renderPipeline = null;
        for (ru.white.utils.render.TexturePipeline.MoluchClient MoluchClient2 : this.pendingDraws) {
            if (MoluchClient2.view().isClosed()) continue;
            if (MoluchClient2.pipeline() != renderPipeline) {
                renderPass.setPipeline(com.mojang.blaze3d.systems.RenderSystem.getCompiledPipeline(MoluchClient2.pipeline()));
                renderPass.setVertexBuffer(0, this.dummyVertexBuffer.slice());
                renderPipeline = MoluchClient2.pipeline();
            }
            renderPass.setUniform("Sampler0", MoluchClient2.view(), gpuSampler);
            renderPass.setUniform("TextureData", MoluchClient2.uniformBuffer());
            renderPass.draw(6, 1, 0, 0);
        }
        this.pendingDraws.clear();
    }

    @Override
    public void discardBatch() {
        this.pendingDraws.clear();
    }

    public void flush() {
        if (this.pendingDraws.isEmpty()) {
            return;
        }
        RenderBatchManager.drawImmediate(this);
    }

    private void prepareUniformData(float f, float f2, float f3, float f4, float f5, float f6, float f7, float f8, float f9, float f10, float f11, int[] nArray, float[] fArray, float f12, float f13) {
        this.dataBuffer.clear();
        this.dataBuffer.putFloat(f9);
        this.dataBuffer.putFloat(f10);
        this.dataBuffer.putFloat(f12);
        this.dataBuffer.putFloat(f11);
        this.dataBuffer.putFloat(f);
        this.dataBuffer.putFloat(f2);
        this.dataBuffer.putFloat(f3);
        this.dataBuffer.putFloat(f4);
        this.dataBuffer.putFloat(f5);
        this.dataBuffer.putFloat(f6);
        this.dataBuffer.putFloat(f7);
        this.dataBuffer.putFloat(f8);
        this.dataBuffer.putFloat(fArray[0]);
        this.dataBuffer.putFloat(fArray[1]);
        this.dataBuffer.putFloat(fArray[2]);
        this.dataBuffer.putFloat(fArray[3]);
        float f14 = (float)Math.toRadians(f13);
        this.dataBuffer.putFloat(f14);
        this.dataBuffer.putFloat(0.0f);
        this.dataBuffer.putFloat(0.0f);
        this.dataBuffer.putFloat(0.0f);
        for (int i = 0; i < 4; ++i) {
            int n = i < nArray.length ? nArray[i] : nArray[nArray.length - 1];
            float f15 = (float)(n >> 24 & 0xFF) / 255.0f * AnimationState.alpha();
            float f16 = (float)(n >> 16 & 0xFF) / 255.0f;
            float f17 = (float)(n >> 8 & 0xFF) / 255.0f;
            float f18 = (float)(n & 0xFF) / 255.0f;
            this.dataBuffer.putFloat(f16);
            this.dataBuffer.putFloat(f17);
            this.dataBuffer.putFloat(f18);
            this.dataBuffer.putFloat(f15);
        }
        this.dataBuffer.flip();
    }

    private GpuTextureView getCachedTextureView(GpuTexture gpuTexture) {
        GpuTextureView gpuTextureView = this.textureViewCache.get(gpuTexture);
        if (gpuTextureView == null || gpuTextureView.isClosed()) {
            this.textureViewCache.entrySet().removeIf(entry -> {
                if (((GpuTexture)entry.getKey()).isClosed() || ((GpuTextureView)entry.getValue()).isClosed()) {
                    if (!((GpuTextureView)entry.getValue()).isClosed()) {
                        ((GpuTextureView)entry.getValue()).close();
                    }
                    return true;
                }
                return false;
            });
            gpuTextureView = RenderSystem.getDevice().createTextureView(gpuTexture);
            this.textureViewCache.put(gpuTexture, gpuTextureView);
        }
        return gpuTextureView;
    }

    public void close() {
        this.pendingDraws.clear();
        for (GpuTextureView gpuTextureView : this.textureViewCache.values()) {
            if (gpuTextureView.isClosed()) continue;
            gpuTextureView.close();
        }
        this.textureViewCache.clear();
        if (this.uniformBuffers != null) {
            for (GpuBuffer gpuBuffer : this.uniformBuffers) {
                if (gpuBuffer == null) continue;
                gpuBuffer.close();
            }
            this.uniformBuffers = null;
        }
        this.uniformRingIndex = 0;
        if (this.dummyVertexBuffer != null) {
            this.dummyVertexBuffer.close();
            this.dummyVertexBuffer = null;
        }
        if (this.dataBuffer != null) {
            MemoryUtil.memFree((Buffer)this.dataBuffer);
            this.dataBuffer = null;
        }
        this.initialized = false;
    }

    @Environment(value=EnvType.CLIENT)
    record MoluchClient(RenderPipeline pipeline, GpuTextureView view, GpuBuffer uniformBuffer) {}
}


