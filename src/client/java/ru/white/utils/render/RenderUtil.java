package ru.white.utils.render;

public final class RenderUtil {
    public static final class Render2D {
        public static void rect(float x, float y, float width, float height, int color) {
            DrawUtils.Shape.rect(x, y, width, height, color);
        }

        public static void rect(float x, float y, float width, float height, int color, float radius) {
            DrawUtils.Shape.rect(x, y, width, height, color, radius);
        }

        public static void rect(float x, float y, float width, float height, int color,
                                float topLeft, float topRight, float bottomRight, float bottomLeft) {
            DrawUtils.Shape.rect(x, y, width, height, color, topLeft, topRight, bottomRight, bottomLeft);
        }

        public static void outline(float x, float y, float width, float height, float thickness, int color) {
            DrawUtils.Shape.outline(x, y, width, height, thickness, color);
        }

        public static void outline(float x, float y, float width, float height, float thickness, int color, float radius) {
            DrawUtils.Shape.outline(x, y, width, height, thickness, color, radius);
        }

        public static void outline(float x, float y, float width, float height, float thickness, int color,
                                   float topLeft, float topRight, float bottomRight, float bottomLeft) {
            DrawUtils.Shape.outline(x, y, width, height, thickness, color, topLeft, topRight, bottomRight, bottomLeft);
        }

        public static void glow(float x, float y, float width, float height,
                                int color, float radius, float glowSize, float strength) {
            DrawUtils.Shape.glow(x, y, width, height, color, radius, glowSize, strength);
        }

        public static void glow(float x, float y, float width, float height,
                                int color, float radius, float glowSize, float strength, float softness) {
            DrawUtils.Shape.glow(x, y, width, height, color, radius, glowSize, strength, softness);
        }

        public static void glow(float x, float y, float width, float height,
                                int color, float topLeft, float topRight, float bottomRight, float bottomLeft,
                                float glowSize, float strength, float softness) {
            DrawUtils.Shape.glow(x, y, width, height, color, topLeft, topRight, bottomRight, bottomLeft, glowSize, strength, softness);
        }

        public static void gradientRect(float x, float y, float width, float height, int[] colors, float radius) {
            DrawUtils.Shape.gradientRect(x, y, width, height, colors, radius);
        }

        private Render2D() {}
    }

    public static final class Blur {
        public static void blur(float x, float y, float width, float height, float alpha, int tintColor) {
            DrawUtils.Blur.blur(x, y, width, height, alpha, tintColor);
        }

        public static void blur(float x, float y, float width, float height, float alpha,
                                float cornerRadius, int tintColor) {
            DrawUtils.Blur.blur(x, y, width, height, alpha, cornerRadius, tintColor);
        }

        public static void blur(float x, float y, float width, float height, float alpha,
                                float topLeft, float topRight, float bottomRight, float bottomLeft, int tintColor) {
            DrawUtils.Blur.blur(x, y, width, height, alpha, topLeft, topRight, bottomRight, bottomLeft, tintColor);
        }

        private Blur() {}
    }

    private RenderUtil() {}
}
