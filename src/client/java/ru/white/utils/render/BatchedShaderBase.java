package ru.white.utils.render;

import ru.white.MoluchClient;

import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import org.lwjgl.system.MemoryUtil;
import ru.white.utils.render.RenderBatchManager;

@Environment(value=EnvType.CLIENT)
public abstract class BatchedShaderBase
implements RenderBatchManager.MoluchClient {
    protected static final float FIXED_GUI_SCALE = 2.0f;
    private static final int HEADER_SIZE = 16;
    private final String debugName;
    private final RenderPipeline renderPipeline;
    private final String uniformName;
    private final int maxItems;
    private final int bufferSize;
    private final int uniformRing;
    private GpuBuffer[] uniformBuffers;
    private int uniformRingIndex = 0;
    private GpuBuffer dummyVertexBuffer;
    private ByteBuffer dataBuffer;
    private boolean initialized = false;
    private int batchedItems = 0;
    private final ArrayList<ru.white.utils.render.BatchedShaderBase.MoluchClient> chunks = new ArrayList();

    protected BatchedShaderBase(String string, RenderPipeline renderPipeline, String string2, int n, int n2, int n3) {
        this.debugName = string;
        this.renderPipeline = renderPipeline;
        this.uniformName = string2;
        this.maxItems = n;
        this.bufferSize = 16 + n * n2;
        this.uniformRing = n3;
    }

    private void ensureInitialized() {
        if (this.initialized) {
            return;
        }
        this.dataBuffer = MemoryUtil.memAlloc((int)this.bufferSize);
        ByteBuffer byteBuffer = MemoryUtil.memAlloc((int)4);
        byteBuffer.putInt(0);
        byteBuffer.flip();
        this.dummyVertexBuffer = RenderSystem.getDevice().createBuffer(() -> "client:" + this.debugName + "_dummy_vertex", 32, byteBuffer);
        MemoryUtil.memFree((Buffer)byteBuffer);
        this.uniformBuffers = new GpuBuffer[this.uniformRing];
        this.initialized = true;
    }

    private GpuBuffer nextUniformBuffer() {
        GpuBuffer gpuBuffer = this.uniformBuffers[this.uniformRingIndex];
        if (gpuBuffer == null) {
            int n = this.uniformRingIndex;
            this.uniformBuffers[this.uniformRingIndex] = gpuBuffer = RenderSystem.getDevice().createBuffer(() -> "client:" + this.debugName + "_uniform_" + n, 136, (long)this.bufferSize);
        }
        this.uniformRingIndex = (this.uniformRingIndex + 1) % this.uniformRing;
        return gpuBuffer;
    }

    protected final ByteBuffer beginItem() {
        this.ensureInitialized();
        if (this.batchedItems == 0) {
            this.dataBuffer.clear();
            this.dataBuffer.position(16);
        }
        return this.dataBuffer;
    }

    protected final void endItem() {
        ++this.batchedItems;
        if (RenderBatchManager.isEnabled()) {
            RenderBatchManager.register(this);
            if (this.batchedItems >= this.maxItems) {
                if (this.chunks.size() >= this.uniformRing - 1) {
                    RenderBatchManager.drawImmediate(this);
                } else {
                    this.sealChunk();
                }
            }
        } else {
            RenderBatchManager.drawImmediate(this);
        }
    }

    private void sealChunk() {
        if (this.batchedItems == 0) {
            return;
        }
        Minecraft minecraftClient = Minecraft.getInstance();
        float f = (float)minecraftClient.getWindow().getWidth() / 2.0f;
        float f2 = (float)minecraftClient.getWindow().getHeight() / 2.0f;
        int n = this.dataBuffer.position();
        this.dataBuffer.position(0);
        this.dataBuffer.putFloat(f);
        this.dataBuffer.putFloat(f2);
        this.dataBuffer.putFloat(2.0f);
        this.dataBuffer.putFloat(0.0f);
        this.dataBuffer.position(0);
        this.dataBuffer.limit(n);
        GpuBuffer gpuBuffer = this.nextUniformBuffer();
        RenderSystem.getDevice().createCommandEncoder().writeToBuffer(gpuBuffer.slice(0L, (long)this.dataBuffer.remaining()), this.dataBuffer);
        this.dataBuffer.limit(this.dataBuffer.capacity());
        this.chunks.add(new ru.white.utils.render.BatchedShaderBase.MoluchClient(gpuBuffer, this.batchedItems));
        this.batchedItems = 0;
    }

    @Override
    public final void uploadBatch(CommandEncoder commandEncoder) {
        this.sealChunk();
    }

    @Override
    public final void drawBatch(RenderPass renderPass) {
        if (this.chunks.isEmpty()) {
            return;
        }
        renderPass.setPipeline(com.mojang.blaze3d.systems.RenderSystem.getCompiledPipeline(this.renderPipeline));
        renderPass.setVertexBuffer(0, this.dummyVertexBuffer.slice());
        for (ru.white.utils.render.BatchedShaderBase.MoluchClient MoluchClient2 : this.chunks) {
            renderPass.setUniform(this.uniformName, MoluchClient2.buffer());
            renderPass.draw(MoluchClient2.count() * 6, 1, 0, 0);
        }
        this.chunks.clear();
    }

    @Override
    public final void discardBatch() {
        this.chunks.clear();
    }

    public final void flush() {
        if (this.batchedItems == 0 && this.chunks.isEmpty()) {
            return;
        }
        RenderBatchManager.drawImmediate(this);
    }

    public void close() {
        this.batchedItems = 0;
        this.discardBatch();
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
    record MoluchClient(GpuBuffer buffer, int count) {}
}


