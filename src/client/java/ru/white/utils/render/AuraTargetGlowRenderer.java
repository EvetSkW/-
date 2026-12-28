package ru.white.utils.render;

import ru.white.MoluchClient;

import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.BlendFactor;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import java.util.Optional;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.util.OptionalInt;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;
import org.joml.Vector4fc;
import org.lwjgl.system.MemoryUtil;

@Environment(value=EnvType.CLIENT)
public final class AuraTargetGlowRenderer {
    private static final Identifier PIPELINE_ID = Identifier.fromNamespaceAndPath((String)"client", (String)"pipeline/aura_target_glow");
    private static final Identifier SHADER_ID = Identifier.fromNamespaceAndPath((String)"client", (String)"core/aura_target_glow");
    private static final BlendFunction ADD_BLEND = new BlendFunction(BlendFactor.ONE, BlendFactor.ONE, BlendFactor.ONE, BlendFactor.ONE);
    private static final RenderPipeline PIPELINE = RenderPipelines.register((RenderPipeline)ru.white.utils.render.RenderPipelineFactory.builder((RenderPipeline.Snippet[])new RenderPipeline.Snippet[]{ru.white.utils.render.RenderPipelineFactory.MATRICES_PROJECTION_SNIPPET}).withLocation(PIPELINE_ID).withVertexShader(SHADER_ID).withFragmentShader(SHADER_ID).withVertexFormat(null, PrimitiveTopology.TRIANGLES).withUniform("AuraData", UniformType.UNIFORM_BUFFER).withSampler("DepthSampler").withBlend(ADD_BLEND).withDepthTestFunction(CompareOp.ALWAYS_PASS).withDepthWrite(false).withCull(false).build());
    private static final Vector4f COLOR_MODULATOR = new Vector4f(1.0f, 1.0f, 1.0f, 1.0f);
    private static final Vector3f MODEL_OFFSET = new Vector3f(0.0f, 0.0f, 0.0f);
    private static final Matrix4f TEXTURE_MATRIX = new Matrix4f();
    private static final int BUFFER_SIZE = 288;
    private static final int UNIFORM_RING = 16;
    private static AuraTargetGlowRenderer instance;
    private final Minecraft mc = Minecraft.getInstance();
    private GpuBuffer[] uniformBuffers;
    private int uniformRingIndex;
    private GpuBuffer dummyVertexBuffer;
    private ByteBuffer dataBuffer;
    private GpuTexture depthTexture;
    private GpuTextureView depthTextureView;
    private int lastWidth;
    private int lastHeight;
    private boolean initialized;

    private AuraTargetGlowRenderer() {
    }

    public static AuraTargetGlowRenderer getInstance() {
        if (instance == null) {
            instance = new AuraTargetGlowRenderer();
        }
        return instance;
    }

    public void render(Matrix4f matrix4f, Matrix4f matrix4f2, ru.white.utils.render.AuraTargetGlowRenderer.MoluchClient MoluchClient2) {
        this.ensureInitialized();
        RenderTarget framebuffer = this.mc.gameRenderer.mainRenderTarget();
        if (framebuffer == null || framebuffer.getDepthTexture() == null || framebuffer.getColorTextureView() == null) {
            return;
        }
        int n = framebuffer.width;
        int n2 = framebuffer.height;
        this.ensureDepthTexture(n, n2);
        CommandEncoder commandEncoder = RenderSystem.getDevice().createCommandEncoder();
        commandEncoder.copyTextureToTexture(framebuffer.getDepthTexture(), this.depthTexture, 0, 0, 0, 0, 0, n, n2);
        this.prepareUniformData(n, n2, matrix4f, matrix4f2, MoluchClient2);
        GpuBuffer gpuBuffer = this.nextUniformBuffer();
        commandEncoder.writeToBuffer(gpuBuffer.slice(0L, (long)this.dataBuffer.remaining()), this.dataBuffer);
        GpuBufferSlice gpuBufferSlice = RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrixCopy(), COLOR_MODULATOR, MODEL_OFFSET, TEXTURE_MATRIX);
        GpuSampler gpuSampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
        try (RenderPass renderPass = commandEncoder.createRenderPass(() -> "client:aura_target_pass", framebuffer.getColorTextureView(), Optional.empty());){
            renderPass.setPipeline(com.mojang.blaze3d.systems.RenderSystem.getCompiledPipeline(PIPELINE));
            renderPass.setVertexBuffer(0, this.dummyVertexBuffer.slice());
            renderPass.setUniform("DepthSampler", this.depthTextureView, gpuSampler);
            RenderSystem.bindDefaultUniforms((RenderPass)renderPass);
            renderPass.setUniform("DynamicTransforms", gpuBufferSlice);
            renderPass.setUniform("AuraData", gpuBuffer);
            renderPass.draw(6, 1, 0, 0);
        }
    }

    private void ensureInitialized() {
        if (this.initialized) {
            return;
        }
        this.dataBuffer = MemoryUtil.memAlloc((int)288);
        ByteBuffer byteBuffer = MemoryUtil.memAlloc((int)4);
        byteBuffer.putInt(0).flip();
        this.dummyVertexBuffer = RenderSystem.getDevice().createBuffer(() -> "client:aura_target_dummy_vertex", 32, byteBuffer);
        MemoryUtil.memFree((Buffer)byteBuffer);
        this.uniformBuffers = new GpuBuffer[16];
        this.initialized = true;
    }

    private GpuBuffer nextUniformBuffer() {
        GpuBuffer gpuBuffer = this.uniformBuffers[this.uniformRingIndex];
        if (gpuBuffer == null) {
            int n = this.uniformRingIndex;
            this.uniformBuffers[this.uniformRingIndex] = gpuBuffer = RenderSystem.getDevice().createBuffer(() -> "client:aura_target_uniform_" + n, 136, 288L);
        }
        this.uniformRingIndex = (this.uniformRingIndex + 1) % 16;
        return gpuBuffer;
    }

    private void prepareUniformData(int n, int n2, Matrix4f matrix4f, Matrix4f matrix4f2, ru.white.utils.render.AuraTargetGlowRenderer.MoluchClient MoluchClient2) {
        this.dataBuffer.clear();
        AuraTargetGlowRenderer.putMatrix(this.dataBuffer, new Matrix4f((Matrix4fc)matrix4f).invert());
        AuraTargetGlowRenderer.putMatrix(this.dataBuffer, new Matrix4f((Matrix4fc)matrix4f2).invert());
        Camera camera = this.mc.gameRenderer.mainCamera();
        this.dataBuffer.putFloat((float)camera.position().x);
        this.dataBuffer.putFloat((float)camera.position().y);
        this.dataBuffer.putFloat((float)camera.position().z);
        this.dataBuffer.putFloat(0.0f);
        this.dataBuffer.putFloat(MoluchClient2.centerX());
        this.dataBuffer.putFloat(MoluchClient2.centerY());
        this.dataBuffer.putFloat(MoluchClient2.centerZ());
        this.dataBuffer.putFloat(MoluchClient2.height());
        this.dataBuffer.putFloat(MoluchClient2.radius());
        this.dataBuffer.putFloat(MoluchClient2.time());
        this.dataBuffer.putFloat(MoluchClient2.alpha());
        this.dataBuffer.putFloat(MoluchClient2.hurt());
        this.dataBuffer.putFloat(MoluchClient2.mode());
        this.dataBuffer.putFloat(MoluchClient2.size());
        this.dataBuffer.putFloat(MoluchClient2.halfWidth());
        this.dataBuffer.putFloat(MoluchClient2.speed());
        this.dataBuffer.putFloat(MoluchClient2.scanProgress());
        this.dataBuffer.putFloat(MoluchClient2.scanBand());
        this.dataBuffer.putFloat(MoluchClient2.scanGlow());
        this.dataBuffer.putFloat(n);
        this.dataBuffer.putFloat(n2);
        this.dataBuffer.putFloat(MoluchClient2.extra());
        this.dataBuffer.putFloat(MoluchClient2.fallbackBox() ? 1.0f : 0.0f);
        this.dataBuffer.putFloat(0.0f);
        AuraTargetGlowRenderer.putColor(this.dataBuffer, MoluchClient2.colorA());
        AuraTargetGlowRenderer.putColor(this.dataBuffer, MoluchClient2.colorB());
        this.dataBuffer.flip();
    }

    private static void putColor(ByteBuffer byteBuffer, int n) {
        byteBuffer.putFloat((float)(n >> 16 & 0xFF) / 255.0f);
        byteBuffer.putFloat((float)(n >> 8 & 0xFF) / 255.0f);
        byteBuffer.putFloat((float)(n & 0xFF) / 255.0f);
        byteBuffer.putFloat((float)(n >> 24 & 0xFF) / 255.0f);
    }

    private static void putMatrix(ByteBuffer byteBuffer, Matrix4f matrix4f) {
        byteBuffer.putFloat(matrix4f.m00()).putFloat(matrix4f.m01()).putFloat(matrix4f.m02()).putFloat(matrix4f.m03());
        byteBuffer.putFloat(matrix4f.m10()).putFloat(matrix4f.m11()).putFloat(matrix4f.m12()).putFloat(matrix4f.m13());
        byteBuffer.putFloat(matrix4f.m20()).putFloat(matrix4f.m21()).putFloat(matrix4f.m22()).putFloat(matrix4f.m23());
        byteBuffer.putFloat(matrix4f.m30()).putFloat(matrix4f.m31()).putFloat(matrix4f.m32()).putFloat(matrix4f.m33());
    }

    private void ensureDepthTexture(int n, int n2) {
        if (this.depthTexture != null && n == this.lastWidth && n2 == this.lastHeight) {
            return;
        }
        this.cleanupDepthTexture();
        this.depthTexture = RenderSystem.getDevice().createTexture(() -> "client:aura_target_depth_copy", 5, GpuFormat.D32_FLOAT, n, n2, 1, 1);
        this.depthTextureView = RenderSystem.getDevice().createTextureView(this.depthTexture);
        this.lastWidth = n;
        this.lastHeight = n2;
    }

    private void cleanupDepthTexture() {
        if (this.depthTextureView != null) {
            this.depthTextureView.close();
            this.depthTextureView = null;
        }
        if (this.depthTexture != null) {
            this.depthTexture.close();
            this.depthTexture = null;
        }
    }

    public void close() {
        this.cleanupDepthTexture();
        if (this.uniformBuffers != null) {
            for (int i = 0; i < this.uniformBuffers.length; ++i) {
                if (this.uniformBuffers[i] == null) continue;
                this.uniformBuffers[i].close();
                this.uniformBuffers[i] = null;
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
    public record MoluchClient(int mode, float centerX, float centerY, float centerZ, float height, float halfWidth, float radius, float extra, float time, float alpha, float hurt, float size, float speed, float scanProgress, float scanBand, float scanGlow, boolean fallbackBox, int colorA, int colorB) {}
}


