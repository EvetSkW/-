package ru.white.utils.render;

import ru.white.MoluchClient;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.OutlineVertexConsumerProvider;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import ru.white.module.impl.render.ShaderESP;

@Environment(value=EnvType.CLIENT)
public final class OutlineVertexConsumer {
    private OutlineVertexConsumer() {
    }

    public static VertexConsumerProvider wrap(Object object, VertexConsumerProvider vertexConsumerProvider) {
        return vertexConsumerProvider;
    }

    @Environment(value=EnvType.CLIENT)
    static final class iiliilliliilliliilliliillilliililliililiililli
    implements VertexConsumerProvider {
        private final VertexConsumerProvider parent;
        private final OutlineVertexConsumerProvider outline;
        private final int color;

        iiliilliliilliliilliliillilliililliililiililli(VertexConsumerProvider vertexConsumerProvider, OutlineVertexConsumerProvider outlineVertexConsumerProvider, int n) {
            this.parent = vertexConsumerProvider;
            this.outline = outlineVertexConsumerProvider;
            this.color = n;
        }

        public VertexConsumer getBuffer(RenderLayer renderLayer) {
            VertexConsumer vertexConsumer = this.parent.getBuffer(renderLayer);
            if (!renderLayer.isOutline() && renderLayer.getAffectedOutline().isEmpty()) {
                return vertexConsumer;
            }
            this.outline.setColor(this.color);
            return new MoluchClient(vertexConsumer, this.outline.getBuffer(renderLayer));
        }
    }

    @Environment(value=EnvType.CLIENT)
    record MoluchClient(VertexConsumer real, VertexConsumer mask) implements VertexConsumer
    {
        public VertexConsumer vertex(float f, float f2, float f3) {
            this.real.vertex(f, f2, f3);
            this.mask.vertex(f, f2, f3);
            return this;
        }

        public VertexConsumer color(int n, int n2, int n3, int n4) {
            this.real.color(n, n2, n3, n4);
            return this;
        }

        public VertexConsumer color(int n) {
            this.real.color(n);
            return this;
        }

        public VertexConsumer texture(float f, float f2) {
            this.real.texture(f, f2);
            this.mask.texture(f, f2);
            return this;
        }

        public VertexConsumer overlay(int n, int n2) {
            this.real.overlay(n, n2);
            return this;
        }

        public VertexConsumer light(int n, int n2) {
            this.real.light(n, n2);
            return this;
        }

        public VertexConsumer normal(float f, float f2, float f3) {
            this.real.normal(f, f2, f3);
            return this;
        }

        public VertexConsumer lineWidth(float f) {
            this.real.lineWidth(f);
            this.mask.lineWidth(f);
            return this;
        }
    }
}


