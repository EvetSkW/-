package ru.white.utils.math;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.jetbrains.annotations.NotNull;

@Environment(value=EnvType.CLIENT)
public record BorderRadius(float topLeftRadius, float topRightRadius, float bottomRightRadius, float bottomLeftRadius) {
    public static final BorderRadius ZERO = new BorderRadius(0.0f, 0.0f, 0.0f, 0.0f);

    public static BorderRadius all(float f) {
        return new BorderRadius(f, f, f, f);}

    public static BorderRadius topLeft(float f) {
        return new BorderRadius(f, 0.0f, 0.0f, 0.0f);
    }

    public static BorderRadius topRight(float f) {
        return new BorderRadius(0.0f, f, 0.0f, 0.0f);
    }

    public static BorderRadius bottomRight(float f) {
        return new BorderRadius(0.0f, 0.0f, f, 0.0f);
    }

    public static BorderRadius bottomLeft(float f) {
        return new BorderRadius(0.0f, 0.0f, 0.0f, f);
    }

    public static BorderRadius top(float f, float f2) {
        return new BorderRadius(f, f2, 0.0f, 0.0f);
    }

    public static BorderRadius bottom(float f, float f2) {
        return new BorderRadius(0.0f, 0.0f, f2, f);
    }

    public static BorderRadius left(float f, float f2) {
        return new BorderRadius(f, 0.0f, 0.0f, f2);
    }

    public static BorderRadius right(float f, float f2) {
        return new BorderRadius(0.0f, f, f2, 0.0f);
    }

    @Override
    @NotNull
    public String toString() {
        return "BorderRadius{topLeftRadius=" + this.topLeftRadius + ", topRightRadius=" + this.topRightRadius + ", bottomRightRadius=" + this.bottomRightRadius + ", bottomLeftRadius=" + this.bottomLeftRadius + "}";
    }
}

