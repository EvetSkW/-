package ru.white.utils.render.font;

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
import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import org.lwjgl.system.MemoryUtil;
import ru.white.utils.render.font.FontAtlas;
import ru.white.utils.animation.AnimationState;
import ru.white.utils.math.TextFormatUtils;
import ru.white.utils.render.font.FontGlyph;
import ru.white.utils.render.RenderBatchManager;

@Environment(value=EnvType.CLIENT)
public class MSDFTextRenderer
implements RenderBatchManager.MoluchClient {
    private static final Identifier PIPELINE_ID = Identifier.fromNamespaceAndPath((String)"client", (String)"pipeline/msdf");
    private static final Identifier SHADER_ID = Identifier.fromNamespaceAndPath((String)"client", (String)"core/msdf");
    private static final float FIXED_GUI_SCALE = 2.0f;
    private static final RenderPipeline PIPELINE = RenderPipelines.register((RenderPipeline)ru.white.utils.render.RenderPipelineFactory.builder((RenderPipeline.Snippet[])new RenderPipeline.Snippet[]{ru.white.utils.render.RenderPipelineFactory.MATRICES_PROJECTION_SNIPPET}).withLocation(PIPELINE_ID).withVertexShader(SHADER_ID).withFragmentShader(SHADER_ID).withVertexFormat(null, PrimitiveTopology.TRIANGLES).withUniform("FontData", UniformType.UNIFORM_BUFFER).withSampler("Sampler0").withBlend(BlendFunction.TRANSLUCENT).withDepthTestFunction(CompareOp.ALWAYS_PASS).withDepthWrite(false).withCull(false).build());
    private static final int[] LEGACY_COLORS = new int[32];
    private static final String LEGACY_CODE_CHARS;
    private static final int MAX_CHARS = 255;
    private static final int BUFFER_SIZE = 16384;
    private static final int PREPROCESS_CACHE_SIZE = 256;
    private static final Map<String, String> preprocessCache;
    private static final int UNIFORM_RING = 32;
    private GpuBuffer[] uniformBuffers;
    private int uniformRingIndex = 0;
    private GpuBuffer dummyVertexBuffer;
    private ByteBuffer dataBuffer;
    private boolean initialized = false;
    private final Map<GpuTexture, GpuTextureView> textureViewCache = new HashMap<GpuTexture, GpuTextureView>();
    private static final int HEADER_SIZE = 64;
    private int batchedChars = 0;
    private FontAtlas currentAtlas = null;
    private float currentOutlineWidth = 0.0f;
    private int currentOutlineColor = 0;
    private final ArrayList<iiliilliliilliliilliliillilliililliililiililli> chunks = new ArrayList();
    private static final Map<Integer, Integer> SMALL_CAPS_MAP;
    private static final int LIGHTNING_CP;

    private void appendGlyph(float f, float f2, float f3, float f4, float f5, float f6, float f7, float f8, int n, float f9, float f10, float f11, float f12) {
        if (this.batchedChars == 0) {
            this.dataBuffer.clear();
            this.dataBuffer.position(64);
        }
        this.dataBuffer.putFloat(f);
        this.dataBuffer.putFloat(f2);
        this.dataBuffer.putFloat(f3);
        this.dataBuffer.putFloat(f4);
        this.dataBuffer.putFloat(f5);
        this.dataBuffer.putFloat(f6);
        this.dataBuffer.putFloat(f7);
        this.dataBuffer.putFloat(f8);
        float f13 = (float)(n >> 24 & 0xFF) / 255.0f * AnimationState.alpha();
        float f14 = (float)(n >> 16 & 0xFF) / 255.0f;
        float f15 = (float)(n >> 8 & 0xFF) / 255.0f;
        float f16 = (float)(n & 0xFF) / 255.0f;
        this.dataBuffer.putFloat(f14);
        this.dataBuffer.putFloat(f15);
        this.dataBuffer.putFloat(f16);
        this.dataBuffer.putFloat(f13);
        this.dataBuffer.putFloat(f9);
        this.dataBuffer.putFloat(f10);
        this.dataBuffer.putFloat(f11);
        this.dataBuffer.putFloat(f12);
        ++this.batchedChars;
    }

    private int getFixedScaledWidth() {
        Minecraft minecraftClient = Minecraft.getInstance();
        if (minecraftClient == null || minecraftClient.getWindow() == null) {
            return 960;
        }
        return (int)Math.ceil((double)minecraftClient.getWindow().getWidth() / 2.0);
    }

    private int getFixedScaledHeight() {
        Minecraft minecraftClient = Minecraft.getInstance();
        if (minecraftClient == null || minecraftClient.getWindow() == null) {
            return 540;
        }
        return (int)Math.ceil((double)minecraftClient.getWindow().getHeight() / 2.0);
    }

    private void ensureInitialized() {
        if (this.initialized) {
            return;
        }
        this.dataBuffer = MemoryUtil.memAlloc(BUFFER_SIZE);
        ByteBuffer byteBuffer = MemoryUtil.memAlloc((int)4);
        byteBuffer.putInt(0);
        byteBuffer.flip();
        this.dummyVertexBuffer = RenderSystem.getDevice().createBuffer(() -> "client:font_dummy_vertex", 32, byteBuffer);
        MemoryUtil.memFree((Buffer)byteBuffer);
        this.uniformBuffers = new GpuBuffer[32];
        this.initialized = true;
    }

    private GpuBuffer nextUniformBuffer() {
        GpuBuffer gpuBuffer = this.uniformBuffers[this.uniformRingIndex];
        if (gpuBuffer == null) {
            int n = this.uniformRingIndex;
            this.uniformBuffers[this.uniformRingIndex] = gpuBuffer = RenderSystem.getDevice().createBuffer(() -> "client:font_uniform_" + n, 136, (long)BUFFER_SIZE);
        }
        this.uniformRingIndex = (this.uniformRingIndex + 1) % 32;
        return gpuBuffer;
    }

    public void drawText(FontAtlas FontAtlas2, String string, float f, float f2, float f3, int n) {
        this.drawText(FontAtlas2, string, f, f2, f3, n, 0.0f, 0, 0.0f);
    }

    public void drawText(FontAtlas FontAtlas2, String string, float f, float f2, float f3, int n, float f4, int n2, float f5) {
        Minecraft minecraftClient = Minecraft.getInstance();
        if (minecraftClient.gameRenderer.mainRenderTarget() == null) {
            return;
        }
        if (string == null || string.isEmpty()) {
            return;
        }
        string = this.preprocessText(string);
        string = TextFormatUtils.get(string);
        FontAtlas2.ensureLoaded();
        if (FontAtlas2.getGlyphCount() == 0) {
            return;
        }
        this.ensureInitialized();
        if (RenderBatchManager.isEnabled()) {
            RenderBatchManager.register(this);
        }
        if (this.currentAtlas != null && (this.currentAtlas != FontAtlas2 || this.currentOutlineWidth != f4 || this.currentOutlineColor != n2)) {
            this.flush();
        }
        this.currentAtlas = FontAtlas2;
        this.currentOutlineWidth = f4;
        this.currentOutlineColor = n2;
        float f6 = f3 / FontAtlas2.getFontSize();
        float f7 = f;
        float f8 = f2;
        float f9 = (float)Math.toRadians(f5);
        float f10 = 0.0f;
        float f11 = 0.0f;
        if (f5 != 0.0f) {
            f10 = f + this.getTextWidth(FontAtlas2, string, f3) / 2.0f;
            f11 = f2 + this.getTextHeight(FontAtlas2, string, f3) / 2.0f;
        }
        int n3 = n;
        int n4 = 0;
        while (n4 < string.length()) {
            ru.white.utils.render.font.MSDFTextRenderer.MoluchClient MoluchClient2 = this.tryParseColorCode(string, n4, n, n3);
            if (MoluchClient2.matched()) {
                n3 = MoluchClient2.color();
                n4 += MoluchClient2.skip();
                continue;
            }
            int n5 = string.codePointAt(n4);
            int n6 = Character.charCount(n5);
            if (n5 == 10) {
                f7 = f;
                f8 += FontAtlas2.getLineHeight() * f6;
                n4 += n6;
                continue;
            }
            FontGlyph illiilliliillilliiliilililliilliillililliilill2 = FontAtlas2.getGlyph(n5);
            if (illiilliliillilliiliilililliilliillililliilill2 == null) {
                FontGlyph illiilliliillilliiliilililliilliillililliilill3 = FontAtlas2.getGlyph(63);
                f7 = illiilliliillilliiliilililliilliillililliilill3 != null ? (f7 += illiilliliillilliiliilililliilliillililliilill3.xAdvance * f6) : (f7 += f3 * 0.5f);
                n4 += n6;
                continue;
            }
            float f12 = f7 + illiilliliillilliiliilililliilliillililliilill2.xOffset * f6;
            float f13 = f8 + illiilliliillilliiliilililliilliillililliilill2.yOffset * f6;
            float f14 = illiilliliillilliiliilililliilliillililliilill2.width * f6;
            float f15 = illiilliliillilliiliilililliilliillililliilill2.height * f6;
            if (illiilliliillilliiliilililliilliillililliilill2.width > 0.0f && illiilliliillilliiliilililliilliillililliilill2.height > 0.0f) {
                this.appendGlyph(f12, f13, f14, f15, illiilliliillilliiliilililliilliillililliilill2.u0, illiilliliillilliiliilililliilliillililliilill2.v0, illiilliliillilliiliilililliilliillililliilill2.u1, illiilliliillilliiliilililliilliillililliilill2.v1, n3, f9, f10, f11, f6);
            }
            f7 += illiilliliillilliiliilililliilliillililliilill2.xAdvance * f6;
            if (this.batchedChars >= MAX_CHARS) {
                this.flush();
                this.currentAtlas = FontAtlas2;
            }
            n4 += n6;
        }
        if (!RenderBatchManager.isEnabled()) {
            this.flush();
        }
    }

    public void drawTextFading(FontAtlas FontAtlas2, String string, float f, float f2, float f3, float f4, int n) {
        Minecraft minecraftClient = Minecraft.getInstance();
        if (minecraftClient.gameRenderer.mainRenderTarget() == null) {
            return;
        }
        if (string == null || string.isEmpty()) {
            return;
        }
        if (this.getTextWidth(FontAtlas2, string, f3) <= f4) {
            this.drawText(FontAtlas2, string, f, f2, f3, n, 0.0f, 0, 0.0f);
            return;
        }
        int n2 = n >> 24 & 0xFF;
        if (n2 == 0) {
            return;
        }
        int n3 = n & 0xFFFFFF;
        float f5 = f4 - 40.0f;
        string = this.preprocessText(string);
        string = TextFormatUtils.get(string);
        FontAtlas2.ensureLoaded();
        if (FontAtlas2.getGlyphCount() == 0) {
            return;
        }
        this.ensureInitialized();
        if (RenderBatchManager.isEnabled()) {
            RenderBatchManager.register(this);
        }
        if (this.currentAtlas != null && (this.currentAtlas != FontAtlas2 || this.currentOutlineWidth != 0.0f || this.currentOutlineColor != 0)) {
            this.flush();
        }
        this.currentAtlas = FontAtlas2;
        this.currentOutlineWidth = 0.0f;
        this.currentOutlineColor = 0;
        float f6 = f3 / FontAtlas2.getFontSize();
        float f7 = 0.0f;
        int n4 = 0;
        while (n4 < string.length()) {
            float f8;
            ru.white.utils.render.font.MSDFTextRenderer.MoluchClient MoluchClient2 = this.trySkipColorCode(string, n4);
            if (MoluchClient2.matched()) {
                n4 += MoluchClient2.skip();
                continue;
            }
            int n5 = string.codePointAt(n4);
            int n6 = Character.charCount(n5);
            FontGlyph illiilliliillilliiliilililliilliillililliilill2 = FontAtlas2.getGlyph(n5);
            if (illiilliliillilliiliilililliilliillililliilill2 != null) {
                f8 = illiilliliillilliiliilililliilliillililliilill2.xAdvance * f6;
            } else {
                FontGlyph illiilliliillilliiliilililliilliillililliilill3 = FontAtlas2.getGlyph(63);
                float f9 = f8 = illiilliliillilliiliilililliilliillililliilill3 != null ? illiilliliillilliiliilililliilliillililliilill3.xAdvance * f6 : f3 * 0.5f;
            }
            if (f7 + f8 > f4) break;
            int n7 = n2;
            if (f7 > f5) {
                float f10 = (f7 - f5) / (f4 - f5);
                n7 = (int)((float)n2 * (1.0f - f10));
            }
            if (n7 > 0 && illiilliliillilliiliilililliilliillililliilill2 != null && illiilliliillilliiliilililliilliillililliilill2.width > 0.0f && illiilliliillilliiliilililliilliillililliilill2.height > 0.0f) {
                this.appendGlyph(f + f7 + illiilliliillilliiliilililliilliillililliilill2.xOffset * f6, f2 + illiilliliillilliiliilililliilliillililliilill2.yOffset * f6, illiilliliillilliiliilililliilliillililliilill2.width * f6, illiilliliillilliiliilililliilliillililliilill2.height * f6, illiilliliillilliiliilililliilliillililliilill2.u0, illiilliliillilliiliilililliilliillililliilill2.v0, illiilliliillilliiliilililliilliillililliilill2.u1, illiilliliillilliiliilililliilliillililliilill2.v1, n7 << 24 | n3, 0.0f, 0.0f, 0.0f, f6);
                if (this.batchedChars >= MAX_CHARS) {
                    this.flush();
                    this.currentAtlas = FontAtlas2;
                }
            }
            f7 += f8;
            n4 += n6;
        }
        if (!RenderBatchManager.isEnabled()) {
            this.flush();
        }
    }

    public void drawTextFadingReverse(FontAtlas FontAtlas2, String string, float f, float f2, float f3, float f4, int n) {
        Minecraft minecraftClient = Minecraft.getInstance();
        if (minecraftClient.gameRenderer.mainRenderTarget() == null) {
            return;
        }
        if (string == null || string.isEmpty()) {
            return;
        }
        if (this.getTextWidth(FontAtlas2, string, f3) <= f4) {
            this.drawText(FontAtlas2, string, f, f2, f3, n, 0.0f, 0, 0.0f);
            return;
        }
        int n2 = n >> 24 & 0xFF;
        if (n2 == 0) {
            return;
        }
        int n3 = n & 0xFFFFFF;
        float f5 = 40.0f;
        string = this.preprocessText(string);
        string = TextFormatUtils.get(string);
        FontAtlas2.ensureLoaded();
        if (FontAtlas2.getGlyphCount() == 0) {
            return;
        }
        this.ensureInitialized();
        if (RenderBatchManager.isEnabled()) {
            RenderBatchManager.register(this);
        }
        if (this.currentAtlas != null && (this.currentAtlas != FontAtlas2 || this.currentOutlineWidth != 0.0f || this.currentOutlineColor != 0)) {
            this.flush();
        }
        this.currentAtlas = FontAtlas2;
        this.currentOutlineWidth = 0.0f;
        this.currentOutlineColor = 0;
        float f6 = f3 / FontAtlas2.getFontSize();
        float f7 = this.getTextWidth(FontAtlas2, string, f3);
        float f8 = f7 - f4;
        float f9 = 0.0f;
        float f10 = 0.0f;
        int n4 = 0;
        while (n4 < string.length()) {
            float f11;
            ru.white.utils.render.font.MSDFTextRenderer.MoluchClient MoluchClient2 = this.trySkipColorCode(string, n4);
            if (MoluchClient2.matched()) {
                n4 += MoluchClient2.skip();
                continue;
            }
            int n5 = string.codePointAt(n4);
            int n6 = Character.charCount(n5);
            FontGlyph illiilliliillilliiliilililliilliillililliilill2 = FontAtlas2.getGlyph(n5);
            if (illiilliliillilliiliilililliilliillililliilill2 != null) {
                f11 = illiilliliillilliiliilililliilliillililliilill2.xAdvance * f6;
            } else {
                FontGlyph illiilliliillilliiliilililliilliillililliilill3 = FontAtlas2.getGlyph(63);
                float f12 = f11 = illiilliliillilliiliilililliilliillililliilill3 != null ? illiilliliillilliiliilililliilliillililliilill3.xAdvance * f6 : f3 * 0.5f;
            }
            if (f9 < f8) {
                f9 += f11;
                n4 += n6;
                continue;
            }
            if (f10 + f11 > f4) break;
            int n7 = n2;
            if (f10 < f5) {
                n7 = (int)((float)n2 * (f10 / f5));
            }
            if (n7 > 0 && illiilliliillilliiliilililliilliillililliilill2 != null && illiilliliillilliiliilililliilliillililliilill2.width > 0.0f && illiilliliillilliiliilililliilliillililliilill2.height > 0.0f) {
                this.appendGlyph(f + f10 + illiilliliillilliiliilililliilliillililliilill2.xOffset * f6, f2 + illiilliliillilliiliilililliilliillililliilill2.yOffset * f6, illiilliliillilliiliilililliilliillililliilill2.width * f6, illiilliliillilliiliilililliilliillililliilill2.height * f6, illiilliliillilliiliilililliilliillililliilill2.u0, illiilliliillilliiliilililliilliillililliilill2.v0, illiilliliillilliiliilililliilliillililliilill2.u1, illiilliliillilliiliilililliilliillililliilill2.v1, n7 << 24 | n3, 0.0f, 0.0f, 0.0f, f6);
                if (this.batchedChars >= MAX_CHARS) {
                    this.flush();
                    this.currentAtlas = FontAtlas2;
                }
            }
            f10 += f11;
            n4 += n6;
        }
        if (!RenderBatchManager.isEnabled()) {
            this.flush();
        }
    }

    public void drawTextRightAlignFadeLeft(FontAtlas FontAtlas2, String string, float f, float f2, float f3, float f4, int n) {
        Minecraft minecraftClient = Minecraft.getInstance();
        if (minecraftClient.gameRenderer.mainRenderTarget() == null) {
            return;
        }
        if (string == null || string.isEmpty()) {
            return;
        }
        float f5 = this.getTextWidth(FontAtlas2, string, f3);
        float f6 = f - f5;
        if (f6 >= f4) {
            this.drawText(FontAtlas2, string, f6, f2, f3, n, 0.0f, 0, 0.0f);
            return;
        }
        int n2 = n >> 24 & 0xFF;
        if (n2 == 0) {
            return;
        }
        int n3 = n & 0xFFFFFF;
        float f7 = Math.min(32.0f, f5 * 0.45f);
        if (f7 < 1.0f) {
            f7 = 1.0f;
        }
        string = this.preprocessText(string);
        string = TextFormatUtils.get(string);
        FontAtlas2.ensureLoaded();
        if (FontAtlas2.getGlyphCount() == 0) {
            return;
        }
        this.ensureInitialized();
        if (RenderBatchManager.isEnabled()) {
            RenderBatchManager.register(this);
        }
        if (this.currentAtlas != null && (this.currentAtlas != FontAtlas2 || this.currentOutlineWidth != 0.0f || this.currentOutlineColor != 0)) {
            this.flush();
        }
        this.currentAtlas = FontAtlas2;
        this.currentOutlineWidth = 0.0f;
        this.currentOutlineColor = 0;
        float f8 = f3 / FontAtlas2.getFontSize();
        float f9 = 0.0f;
        int n4 = 0;
        while (n4 < string.length()) {
            FontGlyph illiilliliillilliiliilililliilliillililliilill2;
            ru.white.utils.render.font.MSDFTextRenderer.MoluchClient MoluchClient2 = this.trySkipColorCode(string, n4);
            if (MoluchClient2.matched()) {
                n4 += MoluchClient2.skip();
                continue;
            }
            int n5 = string.codePointAt(n4);
            int n6 = Character.charCount(n5);
            FontGlyph illiilliliillilliiliilililliilliillililliilill3 = FontAtlas2.getGlyph(n5);
            float f10 = illiilliliillilliiliilililliilliillililliilill3 != null ? illiilliliillilliiliilililliilliillililliilill3.xAdvance * f8 : ((illiilliliillilliiliilililliilliillililliilill2 = FontAtlas2.getGlyph(63)) != null ? illiilliliillilliiliilililliilliillililliilill2.xAdvance * f8 : f3 * 0.5f);
            float f11 = f6 + f9;
            float f12 = f11 + f10;
            int n7 = n2;
            if (f12 <= f4) {
                n7 = 0;
            } else if (f11 < f4 + f7) {
                float f13 = (f12 - f4) / f7;
                if (f13 < 0.0f) {
                    f13 = 0.0f;
                }
                if (f13 > 1.0f) {
                    f13 = 1.0f;
                }
                n7 = (int)((float)n2 * f13);
            }
            if (n7 > 0 && illiilliliillilliiliilililliilliillililliilill3 != null && illiilliliillilliiliilililliilliillililliilill3.width > 0.0f && illiilliliillilliiliilililliilliillililliilill3.height > 0.0f) {
                this.appendGlyph(f11 + illiilliliillilliiliilililliilliillililliilill3.xOffset * f8, f2 + illiilliliillilliiliilililliilliillililliilill3.yOffset * f8, illiilliliillilliiliilililliilliillililliilill3.width * f8, illiilliliillilliiliilililliilliillililliilill3.height * f8, illiilliliillilliiliilililliilliillililliilill3.u0, illiilliliillilliiliilililliilliillililliilill3.v0, illiilliliillilliiliilililliilliillililliilill3.u1, illiilliliillilliiliilililliilliillililliilill3.v1, n7 << 24 | n3, 0.0f, 0.0f, 0.0f, f8);
                if (this.batchedChars >= MAX_CHARS) {
                    this.flush();
                    this.currentAtlas = FontAtlas2;
                }
            }
            f9 += f10;
            n4 += n6;
        }
        if (!RenderBatchManager.isEnabled()) {
            this.flush();
        }
    }

    public void drawTextRotatedAroundPoint(FontAtlas FontAtlas2, String string, float f, float f2, float f3, int n, float f4, int n2, float f5, float f6, float f7) {
        Minecraft minecraftClient = Minecraft.getInstance();
        if (minecraftClient.gameRenderer.mainRenderTarget() == null) {
            return;
        }
        if (string == null || string.isEmpty()) {
            return;
        }
        string = this.preprocessText(string);
        string = TextFormatUtils.get(string);
        FontAtlas2.ensureLoaded();
        if (FontAtlas2.getGlyphCount() == 0) {
            return;
        }
        this.ensureInitialized();
        if (RenderBatchManager.isEnabled()) {
            RenderBatchManager.register(this);
        }
        if (this.currentAtlas != null && (this.currentAtlas != FontAtlas2 || this.currentOutlineWidth != f4 || this.currentOutlineColor != n2)) {
            this.flush();
        }
        this.currentAtlas = FontAtlas2;
        this.currentOutlineWidth = f4;
        this.currentOutlineColor = n2;
        float f8 = f3 / FontAtlas2.getFontSize();
        float f9 = f;
        float f10 = f2;
        float f11 = (float)Math.toRadians(f5);
        int n3 = n;
        int n4 = 0;
        while (n4 < string.length()) {
            ru.white.utils.render.font.MSDFTextRenderer.MoluchClient MoluchClient2 = this.tryParseColorCode(string, n4, n, n3);
            if (MoluchClient2.matched()) {
                n3 = MoluchClient2.color();
                n4 += MoluchClient2.skip();
                continue;
            }
            int n5 = string.codePointAt(n4);
            int n6 = Character.charCount(n5);
            if (n5 == 10) {
                f9 = f;
                f10 += FontAtlas2.getLineHeight() * f8;
                n4 += n6;
                continue;
            }
            FontGlyph illiilliliillilliiliilililliilliillililliilill2 = FontAtlas2.getGlyph(n5);
            if (illiilliliillilliiliilililliilliillililliilill2 == null) {
                FontGlyph illiilliliillilliiliilililliilliillililliilill3 = FontAtlas2.getGlyph(63);
                f9 = illiilliliillilliiliilililliilliillililliilill3 != null ? (f9 += illiilliliillilliiliilililliilliillililliilill3.xAdvance * f8) : (f9 += f3 * 0.5f);
                n4 += n6;
                continue;
            }
            float f12 = f9 + illiilliliillilliiliilililliilliillililliilill2.xOffset * f8;
            float f13 = f10 + illiilliliillilliiliilililliilliillililliilill2.yOffset * f8;
            float f14 = illiilliliillilliiliilililliilliillililliilill2.width * f8;
            float f15 = illiilliliillilliiliilililliilliillililliilill2.height * f8;
            if (illiilliliillilliiliilililliilliillililliilill2.width > 0.0f && illiilliliillilliiliilililliilliillililliilill2.height > 0.0f) {
                this.appendGlyph(f12, f13, f14, f15, illiilliliillilliiliilililliilliillililliilill2.u0, illiilliliillilliiliilililliilliillililliilill2.v0, illiilliliillilliiliilililliilliillililliilill2.u1, illiilliliillilliiliilililliilliillililliilill2.v1, n3, f11, f6, f7, f8);
            }
            f9 += illiilliliillilliiliilililliilliillililliilill2.xAdvance * f8;
            if (this.batchedChars >= MAX_CHARS) {
                this.flush();
                this.currentAtlas = FontAtlas2;
            }
            n4 += n6;
        }
        if (!RenderBatchManager.isEnabled()) {
            this.flush();
        }
    }

    @Override
    public int batchLayer() {
        return 3;
    }

    private void sealChunk() {
        GpuTexture gpuTexture;
        if (this.batchedChars == 0 || this.currentAtlas == null) {
            this.batchedChars = 0;
            this.currentAtlas = null;
            return;
        }
        Minecraft minecraftClient = Minecraft.getInstance();
        if (minecraftClient.gameRenderer.mainRenderTarget() == null) {
            this.batchedChars = 0;
            this.currentAtlas = null;
            return;
        }
        AbstractTexture abstractTexture = minecraftClient.getTextureManager().getTexture(this.currentAtlas.getTextureId());
        if (abstractTexture == null) {
            this.batchedChars = 0;
            this.currentAtlas = null;
            return;
        }
        try {
            gpuTexture = abstractTexture.getTexture();
        }
        catch (Exception exception) {
            this.batchedChars = 0;
            this.currentAtlas = null;
            return;
        }
        if (this.chunks.size() >= 31) {
            RenderBatchManager.drawImmediate(this, false);
        }
        int n = this.batchedChars;
        int n2 = this.dataBuffer.position();
        this.dataBuffer.position(0);
        this.dataBuffer.putFloat(this.getFixedScaledWidth());
        this.dataBuffer.putFloat(this.getFixedScaledHeight());
        this.dataBuffer.putFloat(2.0f);
        this.dataBuffer.putFloat(this.currentOutlineWidth);
        this.dataBuffer.putFloat((float)(this.currentOutlineColor >> 16 & 0xFF) / 255.0f);
        this.dataBuffer.putFloat((float)(this.currentOutlineColor >> 8 & 0xFF) / 255.0f);
        this.dataBuffer.putFloat((float)(this.currentOutlineColor & 0xFF) / 255.0f);
        this.dataBuffer.putFloat((float)(this.currentOutlineColor >> 24 & 0xFF) / 255.0f);
        this.dataBuffer.putFloat(this.currentAtlas.getAtlasWidth());
        this.dataBuffer.putFloat(this.currentAtlas.getAtlasHeight());
        this.dataBuffer.putFloat(this.currentAtlas.getDistanceRange());
        this.dataBuffer.putFloat(this.currentAtlas.getFontSize());
        this.dataBuffer.putInt(n);
        this.dataBuffer.putInt(0);
        this.dataBuffer.putInt(0);
        this.dataBuffer.putInt(0);
        this.dataBuffer.position(0);
        this.dataBuffer.limit(n2);
        GpuBuffer gpuBuffer = this.nextUniformBuffer();
        RenderSystem.getDevice().createCommandEncoder().writeToBuffer(gpuBuffer.slice(0L, (long)this.dataBuffer.remaining()), this.dataBuffer);
        this.dataBuffer.limit(this.dataBuffer.capacity());
        this.chunks.add(new iiliilliliilliliilliliillilliililliililiililli(gpuBuffer, this.getCachedTextureView(gpuTexture), n));
        this.batchedChars = 0;
        this.currentAtlas = null;
    }

    @Override
    public void uploadBatch(CommandEncoder commandEncoder) {
        this.sealChunk();
    }

    @Override
    public void drawBatch(RenderPass renderPass) {
        if (this.chunks.isEmpty()) {
            return;
        }
        GpuSampler gpuSampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        renderPass.setPipeline(com.mojang.blaze3d.systems.RenderSystem.getCompiledPipeline(PIPELINE));
        renderPass.setVertexBuffer(0, this.dummyVertexBuffer.slice());
        for (iiliilliliilliliilliliillilliililliililiililli iiliilliliilliliilliliillilliililliililiililli2 : this.chunks) {
            if (iiliilliliilliliilliliillilliililliililiililli2.view().isClosed()) continue;
            renderPass.setUniform("Sampler0", iiliilliliilliliilliliillilliililliililiililli2.view(), gpuSampler);
            renderPass.setUniform("FontData", iiliilliliilliliilliliillilliililliililiililli2.buffer());
            renderPass.draw(iiliilliliilliliilliliillilliililliililiililli2.count() * 6, 1, 0, 0);
        }
        this.chunks.clear();
    }

    @Override
    public void discardBatch() {
        this.chunks.clear();
    }

    public void flush() {
        this.sealChunk();
        if (!RenderBatchManager.isEnabled() && !this.chunks.isEmpty()) {
            RenderBatchManager.drawImmediate(this, false);
        }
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

    public float getTextWidth(FontAtlas FontAtlas2, String string, float f) {
        Float f2;
        FontAtlas2.ensureLoaded();
        float f3 = f / FontAtlas2.getFontSize();
        string = this.preprocessText(string);
        Float f4 = FontAtlas2.widthCache.get(string);
        if (f4 != null) {
            return f4.floatValue() * f3;
        }
        String string2 = TextFormatUtils.stripForWidth(string);
        Float f5 = f2 = string2.equals(string) ? null : FontAtlas2.widthCache.get(string2);
        if (f2 == null) {
            f2 = Float.valueOf(this.computeBaseWidth(FontAtlas2, string2));
            FontAtlas2.widthCache.put(string2, f2);
        }
        FontAtlas2.widthCache.put(string, f2);
        return f2.floatValue() * f3;
    }

    private float computeBaseWidth(FontAtlas FontAtlas2, String string) {
        float f = 0.0f;
        float f2 = 0.0f;
        int n = 0;
        while (n < string.length()) {
            FontGlyph illiilliliillilliiliilililliilliillililliilill2;
            ru.white.utils.render.font.MSDFTextRenderer.MoluchClient MoluchClient2 = this.trySkipColorCode(string, n);
            if (MoluchClient2.matched()) {
                n += MoluchClient2.skip();
                continue;
            }
            int n2 = string.codePointAt(n);
            int n3 = Character.charCount(n2);
            if (n2 == 10) {
                f2 = Math.max(f2, f);
                f = 0.0f;
                n += n3;
                continue;
            }
            FontGlyph illiilliliillilliiliilililliilliillililliilill3 = FontAtlas2.getGlyph(n2);
            f = illiilliliillilliiliilililliilliillililliilill3 != null ? (f += illiilliliillilliiliilililliilliillililliilill3.xAdvance) : ((illiilliliillilliiliilililliilliillililliilill2 = FontAtlas2.getGlyph(63)) != null ? (f += illiilliliillilliiliilililliilliillililliilill2.xAdvance) : (f += FontAtlas2.getFontSize() * 0.5f));
            n += n3;
        }
        return Math.max(f2, f);
    }

    public float getTextHeight(FontAtlas FontAtlas2, String string, float f) {
        FontAtlas2.ensureLoaded();
        float f2 = f / FontAtlas2.getFontSize();
        int n = 1;
        for (int i = 0; i < string.length(); ++i) {
            if (string.charAt(i) != '\n') continue;
            ++n;
        }
        return (float)n * FontAtlas2.getLineHeight() * f2;
    }

    private String preprocessText(String string) {
        int n;
        String string2 = preprocessCache.get(string);
        if (string2 != null) {
            return string2;
        }
        StringBuilder stringBuilder = null;
        for (int i = 0; i < string.length(); i += n) {
            int n2 = string.codePointAt(i);
            n = Character.charCount(n2);
            if (n2 == LIGHTNING_CP) {
                if (stringBuilder != null) continue;
                stringBuilder = new StringBuilder(string.substring(0, i));
                continue;
            }
            Integer n3 = SMALL_CAPS_MAP.get(n2);
            if (n3 != null) {
                if (stringBuilder == null) {
                    stringBuilder = new StringBuilder(string.substring(0, i));
                }
                stringBuilder.appendCodePoint(n3);
                continue;
            }
            if (stringBuilder == null) continue;
            stringBuilder.appendCodePoint(n2);
        }
        String string3 = stringBuilder != null ? stringBuilder.toString() : string;
        preprocessCache.put(string, string3);
        return string3;
    }

    private ru.white.utils.render.font.MSDFTextRenderer.MoluchClient tryParseColorCode(String string, int n, int n2, int n3) {
        TextFormatUtils.MoluchClient MoluchClient2 = TextFormatUtils.parseTag(string, n, n2);
        if (MoluchClient2 != null) {
            return new ru.white.utils.render.font.MSDFTextRenderer.MoluchClient(MoluchClient2.length(), MoluchClient2.color(), true);
        }
        int n4 = string.codePointAt(n);
        int n5 = Character.charCount(n4);
        if ((n4 == 167 || n4 == 38) && n + n5 < string.length()) {
            int n6;
            int n7 = string.codePointAt(n + n5);
            if (n7 == 35 && n + n5 + 6 < string.length()) {
                try {
                    String string2 = string.substring(n + n5 + 1, n + n5 + 7);
                    int n8 = 0xFF000000 | Integer.parseInt(string2, 16);
                    return new ru.white.utils.render.font.MSDFTextRenderer.MoluchClient(n5 + 7, n8, true);
                }
                catch (Exception exception) {
                    // empty catch block
                }
            }
            if ((n6 = LEGACY_CODE_CHARS.indexOf(Character.toLowerCase((char)n7))) >= 0) {
                int n9 = n6 < 16 ? LEGACY_COLORS[n6] : (n6 == 21 ? n2 : n3);
                return new ru.white.utils.render.font.MSDFTextRenderer.MoluchClient(n5 + Character.charCount(n7), n9, true);
            }
        }
        return new ru.white.utils.render.font.MSDFTextRenderer.MoluchClient(0, n3, false);
    }

    private ru.white.utils.render.font.MSDFTextRenderer.MoluchClient trySkipColorCode(String string, int n) {
        return this.tryParseColorCode(string, n, 0, 0);
    }

    public void close() {
        this.batchedChars = 0;
        this.currentAtlas = null;
        this.discardBatch();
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

    static {
        for (int i = 0; i < 16; ++i) {
            int n = (i >> 3 & 1) * 85;
            int n2 = (i >> 2 & 1) * 170 + n;
            int n3 = (i >> 1 & 1) * 170 + n;
            int n4 = (i & 1) * 170 + n;
            if (i == 6) {
                n2 += 85;
            }
            MSDFTextRenderer.LEGACY_COLORS[i] = 0xFF000000 | n2 << 16 | n3 << 8 | n4;
            MSDFTextRenderer.LEGACY_COLORS[i + 16] = (n2 & 0xFCFCFC) >> 2 << 24 | n2 << 16 | n3 << 8 | n4;
        }
        LEGACY_CODE_CHARS = new String(new char[]{'0', '1', '2', '3', '4', '5', '6', '7', '8', '9', 'a', 'b', 'c', 'd', 'e', 'f', 'k', 'l', 'm', 'n', 'o', 'r'});
        preprocessCache = new LinkedHashMap<String, String>(257, 0.75f, true){

            @Override
            protected boolean removeEldestEntry(Map.Entry<String, String> entry) {
                return this.size() > 256;
            }
        };
        SMALL_CAPS_MAP = new HashMap<Integer, Integer>();
        SMALL_CAPS_MAP.put(7424, 97);
        SMALL_CAPS_MAP.put(665, 98);
        SMALL_CAPS_MAP.put(7428, 99);
        SMALL_CAPS_MAP.put(7429, 100);
        SMALL_CAPS_MAP.put(7431, 101);
        SMALL_CAPS_MAP.put(1171, 102);
        SMALL_CAPS_MAP.put(610, 103);
        SMALL_CAPS_MAP.put(668, 104);
        SMALL_CAPS_MAP.put(618, 105);
        SMALL_CAPS_MAP.put(7434, 106);
        SMALL_CAPS_MAP.put(7435, 107);
        SMALL_CAPS_MAP.put(671, 108);
        SMALL_CAPS_MAP.put(7437, 109);
        SMALL_CAPS_MAP.put(628, 110);
        SMALL_CAPS_MAP.put(7439, 111);
        SMALL_CAPS_MAP.put(7448, 112);
        SMALL_CAPS_MAP.put(491, 113);
        SMALL_CAPS_MAP.put(640, 114);
        SMALL_CAPS_MAP.put(7451, 116);
        SMALL_CAPS_MAP.put(7452, 117);
        SMALL_CAPS_MAP.put(7456, 118);
        SMALL_CAPS_MAP.put(7457, 119);
        SMALL_CAPS_MAP.put(655, 121);
        SMALL_CAPS_MAP.put(7458, 122);
        LIGHTNING_CP = "\u26a1".codePointAt(0);
    }

    @Environment(value=EnvType.CLIENT)
    record MoluchClient(int skip, int color, boolean matched) {}

    @Environment(value=EnvType.CLIENT)
    record iiliilliliilliliilliliillilliililliililiililli(GpuBuffer buffer, GpuTextureView view, int count) {}
}


