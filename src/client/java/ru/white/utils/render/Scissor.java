package ru.white.utils.render;

public final class Scissor {
    public static void enable(float x, float y, float width, float height, float guiScale) {
        GlScissorStack.enable(x, y, width, height, guiScale);
    }

    public static void enable(float x, float y, float width, float height) {
        GlScissorStack.enable(x, y, width, height);
    }

    public static void disable() {
        GlScissorStack.disable();
    }

    public static void reset() {
        GlScissorStack.reset();
    }

    private Scissor() {}
}
