package ru.white.utils.render.shader;

import ru.white.MoluchClient;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.renderpearl.api.GpuFormat;
import java.awt.Color;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import ru.white.utils.render.shader.ScanWorldCompositePipeline;

@Environment(value=EnvType.CLIENT)
public final class ScanWorldRenderer {
    private static ScanWorldRenderer instance;
    private final Minecraft mc = Minecraft.getInstance();
    private final ScanWorldCompositePipeline pipeline = new ScanWorldCompositePipeline();
    private GpuTexture depthTexture;
    private GpuTextureView depthTextureView;
    private int lastWidth;
    private int lastHeight;
    private static final int MAX_SCANS = 12;
    private final List<ru.white.utils.render.shader.ScanWorldRenderer.MoluchClient> scans = new CopyOnWriteArrayList<ru.white.utils.render.shader.ScanWorldRenderer.MoluchClient>();
    private float duration = 2.5f;
    private float width = 10.0f;
    private float maxRadius = 80.0f;
    private float fadeOutPortion = 0.25f;
    private Color outerColor = new Color(0, 0, 0, 255);
    private Color midColor = new Color(0, 0, 0, 255);
    private Color innerColor = new Color(80, 220, 255, 180);
    private Color scanlineColor = new Color(120, 255, 255, 120);

    private ScanWorldRenderer() {
    }

    public static ScanWorldRenderer getInstance() {
        if (instance == null) {
            instance = new ScanWorldRenderer();
        }
        return instance;
    }

    public void startScan(Vec3 vec3d) {
        if (this.scans.size() >= 12) {
            this.scans.remove(0);
        }
        this.scans.add(new ru.white.utils.render.shader.ScanWorldRenderer.MoluchClient(vec3d, System.currentTimeMillis()));
    }

    public void stopScan() {
        this.scans.clear();
    }

    public void setDuration(float f) {
        this.duration = f;
    }

    public void setFadeOutPortion(float f) {
        this.fadeOutPortion = f;
    }

    public void setWidth(float f) {
        this.width = f;
    }

    public void setMaxRadius(float f) {
        this.maxRadius = f;
    }

    public void setOuterColor(Color color) {
        this.outerColor = color;
    }

    public void setMidColor(Color color) {
        this.midColor = color;
    }

    public void setInnerColor(Color color) {
        this.innerColor = color;
    }

    public void setScanlineColor(Color color) {
        this.scanlineColor = color;
    }

    public void render(Matrix4f matrix4f, Matrix4f matrix4f2) {
        if (this.scans.isEmpty()) {
            return;
        }
        long l = System.currentTimeMillis();
        float f = Math.max(this.duration, 0.001f);
        this.scans.removeIf(MoluchClient2 -> (float)(l - MoluchClient2.startTime()) / 1000.0f > f);
        if (this.scans.isEmpty()) {
            return;
        }
        RenderTarget framebuffer = this.mc.gameRenderer.mainRenderTarget();
        if (framebuffer == null || framebuffer.getDepthTexture() == null || framebuffer.getColorTextureView() == null) {
            return;
        }
        int n = framebuffer.width;
        int n2 = framebuffer.height;
        this.ensureDepthTexture(n, n2);
        CommandEncoder commandEncoder = RenderSystem.getDevice().createCommandEncoder();
        commandEncoder.copyTextureToTexture(framebuffer.getDepthTexture(), this.depthTexture, 0, 0, 0, 0, 0, n, n2);
        Matrix4f matrix4f3 = new Matrix4f((Matrix4fc)matrix4f).invert();
        Matrix4f matrix4f4 = new Matrix4f((Matrix4fc)matrix4f2).invert();
        Vec3 vec3d = this.mc.gameRenderer.mainCamera().position();
        float f2 = 1.0f - Math.max(0.01f, Math.min(this.fadeOutPortion, 0.95f));
        for (ru.white.utils.render.shader.ScanWorldRenderer.MoluchClient MoluchClient3 : this.scans) {
            float f3 = (float)(l - MoluchClient3.startTime()) / 1000.0f;
            float f4 = f3 / f;
            float f5 = f4 * this.maxRadius;
            float f6 = 1.0f;
            if (f4 >= f2) {
                float f7 = (f4 - f2) / (1.0f - f2);
                f7 = Math.max(0.0f, Math.min(f7, 1.0f));
                f6 = 1.0f - f7;
                f6 *= f6;
            }
            this.pipeline.render(framebuffer.getColorTextureView(), this.depthTextureView, n, n2, vec3d, MoluchClient3.center(), matrix4f3, matrix4f4, f5, this.width, f6, this.outerColor, this.midColor, this.innerColor, this.scanlineColor);
        }
    }

    private void ensureDepthTexture(int n, int n2) {
        if (this.depthTexture != null && n == this.lastWidth && n2 == this.lastHeight) {
            return;
        }
        this.cleanupDepthTexture();
        this.depthTexture = RenderSystem.getDevice().createTexture(() -> "client:scanworld_depth_copy", 5, GpuFormat.D32_FLOAT, n, n2, 1, 1);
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
        this.pipeline.close();
        this.scans.clear();
    }

    @Environment(value=EnvType.CLIENT)
    record MoluchClient(Vec3 center, long startTime) {}
}


