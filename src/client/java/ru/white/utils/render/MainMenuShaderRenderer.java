package ru.white.utils.render;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gl.UniformType;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.OptionalDouble;
import java.util.OptionalInt;

/**
 * Фон главного меню — Topography shader (порт ReactBits).
 * Uniform-блок MainMenuGridData (std140, 14x vec4 = 224 байта).
 */
public class MainMenuShaderRenderer {
    private static final Identifier PIPELINE_ID = Identifier.of("client", "pipeline/main_menu_grid");
    private static final Identifier VERTEX_SHADER = Identifier.of("client", "core/main_menu_grid");
    private static final Identifier FRAGMENT_SHADER = Identifier.of("client", "core/main_menu_grid");
    private static final Vector3f MODEL_OFFSET = new Vector3f(0, 0, 0);
    private static final Matrix4f TEXTURE_MATRIX = new Matrix4f();
    private static final Vector4f COLOR_MODULATOR = new Vector4f(1f, 1f, 1f, 1f);
    private static final float FIXED_GUI_SCALE = 2.0f;
    private static final int BUFFER_SIZE = 14 * 4 * 4; // 224 bytes

    // Параметры Topography
    private static final float SPEED = 0.35f;
    private static final float MORPH_AMOUNT = 3.0f;
    private static final float MORPH_SPEED = 0.05f;
    private static final float BANDS = 2.0f;
    private static final float THICKNESS = 0.01f;
    private static final float SCALE = 2.0f;
    private static final float PIXEL_SIZE = 1.0f;
    private static final float GLOW = 0.5f;
    private static final float CONTRAST = 3.0f;
    private static final float BRIGHTNESS = 1.0f;
    private static final float MOUSE_RADIUS = 0.3f;
    private static final float MOUSE_STRENGTH = 0.4f;
    private static final float GRAIN_INTENSITY = 0.05f;
    private static final float[] LOW = {0x52 / 255f, 0x27 / 255f, 1f};
    private static final float[] MID = {1f, 0x9F / 255f, 0xFC / 255f};
    private static final float[] HIGH = {1f, 1f, 1f};

    private static final int[][] CTRL_INDICES = {
            {1, -2, 3, -4},
            {9, -8, 7, -6},
            {5, 2, 5, -5},
            {-1, -3, 8, 9}
    };

    private static final RenderPipeline PIPELINE = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET)
                    .withLocation(PIPELINE_ID)
                    .withVertexShader(VERTEX_SHADER)
                    .withFragmentShader(FRAGMENT_SHADER)
                    .withVertexFormat(VertexFormats.EMPTY, VertexFormat.DrawMode.TRIANGLES)
                    .withUniform("MainMenuGridData", UniformType.UNIFORM_BUFFER)
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withCull(false)
                    .build()
    );

    private GpuBuffer uniformBuffer;
    private GpuBuffer dummyVertexBuffer;
    private ByteBuffer dataBuffer;
    private boolean initialized;

    private float currentMouseU = 0.5f;
    private float currentMouseV = 0.5f;
    private float mouseActive = 0f;

    private void ensureInitialized() {
        if (initialized) return;
        dataBuffer = MemoryUtil.memAlloc(BUFFER_SIZE);
        ByteBuffer dummyData = MemoryUtil.memAlloc(4);
        dummyData.putInt(0);
        dummyData.flip();
        dummyVertexBuffer = RenderSystem.getDevice().createBuffer(
                () -> "client:main_menu_grid_dummy_vertex",
                GpuBuffer.USAGE_VERTEX,
                dummyData
        );
        MemoryUtil.memFree(dummyData);
        initialized = true;
    }

    public void draw(float alpha, float mouseX, float mouseY) {
        if (alpha <= 0.01f) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.getFramebuffer() == null) return;
        ensureInitialized();

        // Флашим накопленные батчи перед шейдером
        RenderBatchManager.flushPending();

        int framebufferWidth = client.getWindow().getFramebufferWidth();
        int framebufferHeight = client.getWindow().getFramebufferHeight();
        float time = (System.currentTimeMillis() % 100000L) / 1000f;

        float fixedScreenWidth = framebufferWidth / FIXED_GUI_SCALE;
        float fixedScreenHeight = framebufferHeight / FIXED_GUI_SCALE;
        float targetU = mouseX / Math.max(1f, fixedScreenWidth);
        float targetV = 1f - mouseY / Math.max(1f, fixedScreenHeight);
        float targetActive = (targetU >= 0f && targetU <= 1f && targetV >= 0f && targetV <= 1f) ? 1f : 0f;
        currentMouseU += 0.05f * (targetU - currentMouseU);
        currentMouseV += 0.05f * (targetV - currentMouseV);
        mouseActive += 0.05f * (targetActive - mouseActive);

        dataBuffer.clear();
        dataBuffer.putFloat(framebufferWidth);
        dataBuffer.putFloat(framebufferHeight);
        dataBuffer.putFloat(FIXED_GUI_SCALE);
        dataBuffer.putFloat(alpha);

        dataBuffer.putFloat(time);
        dataBuffer.putFloat(currentMouseU);
        dataBuffer.putFloat(currentMouseV);
        dataBuffer.putFloat(mouseActive);

        for (int[] idx : CTRL_INDICES) {
            for (int i : idx) {
                dataBuffer.putFloat(MORPH_AMOUNT * (float) Math.sin(time * SPEED * Math.sin(i * MORPH_SPEED) + i));
            }
        }

        dataBuffer.putFloat(SPEED);
        dataBuffer.putFloat(MORPH_AMOUNT);
        dataBuffer.putFloat(MORPH_SPEED);
        dataBuffer.putFloat(BANDS);

        dataBuffer.putFloat(THICKNESS);
        dataBuffer.putFloat(SCALE);
        dataBuffer.putFloat(PIXEL_SIZE);
        dataBuffer.putFloat(GLOW);

        dataBuffer.putFloat(0f); // colorMode = elevation
        dataBuffer.putFloat(CONTRAST);
        dataBuffer.putFloat(BRIGHTNESS);
        dataBuffer.putFloat(0f); // fillBands

        dataBuffer.putFloat(1f); // opacity
        dataBuffer.putFloat(1f); // grain on
        dataBuffer.putFloat(GRAIN_INTENSITY);
        dataBuffer.putFloat(1f); // mouseEnabled

        dataBuffer.putFloat(MOUSE_RADIUS);
        dataBuffer.putFloat(MOUSE_STRENGTH);
        dataBuffer.putFloat(0f);
        dataBuffer.putFloat(0f);

        dataBuffer.putFloat(LOW[0]); dataBuffer.putFloat(LOW[1]); dataBuffer.putFloat(LOW[2]); dataBuffer.putFloat(1f);
        dataBuffer.putFloat(MID[0]); dataBuffer.putFloat(MID[1]); dataBuffer.putFloat(MID[2]); dataBuffer.putFloat(1f);
        dataBuffer.putFloat(HIGH[0]); dataBuffer.putFloat(HIGH[1]); dataBuffer.putFloat(HIGH[2]); dataBuffer.putFloat(1f);

        dataBuffer.flip();
        uploadAndDraw(client);
    }

    private void uploadAndDraw(MinecraftClient client) {
        int size = dataBuffer.remaining();
        if (uniformBuffer == null || uniformBuffer.size() < size) {
            if (uniformBuffer != null) uniformBuffer.close();
            uniformBuffer = RenderSystem.getDevice().createBuffer(
                    () -> "client:main_menu_grid_uniform",
                    GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST,
                    size
            );
        }

        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        encoder.writeToBuffer(uniformBuffer.slice(), dataBuffer);

        GpuBufferSlice dynamicTransforms = RenderSystem.getDynamicUniforms()
                .write(RenderSystem.getModelViewMatrix(), COLOR_MODULATOR, MODEL_OFFSET, TEXTURE_MATRIX);

        try (RenderPass renderPass = encoder.createRenderPass(
                () -> "client:main_menu_grid_pass",
                client.getFramebuffer().getColorAttachmentView(),
                OptionalInt.empty(),
                client.getFramebuffer().getDepthAttachmentView(),
                OptionalDouble.empty())) {
            renderPass.setPipeline(PIPELINE);
            renderPass.setVertexBuffer(0, dummyVertexBuffer);
            RenderSystem.bindDefaultUniforms(renderPass);
            renderPass.setUniform("DynamicTransforms", dynamicTransforms);
            renderPass.setUniform("MainMenuGridData", uniformBuffer);
            renderPass.draw(0, 6);
        }
    }

    public void close() {
        if (uniformBuffer != null) { uniformBuffer.close(); uniformBuffer = null; }
        if (dummyVertexBuffer != null) { dummyVertexBuffer.close(); dummyVertexBuffer = null; }
        if (dataBuffer != null) { MemoryUtil.memFree(dataBuffer); dataBuffer = null; }
        initialized = false;
    }
}