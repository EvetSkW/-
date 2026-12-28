package ru.white.screen.editor;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import ru.white.utils.math.RenderMathUtils;

@Environment(value=EnvType.CLIENT)
public record Rect(float x, float y, float width, float height) {
    public static final Rect EMPTY = new Rect(0.0f, 0.0f, 0.0f, 0.0f);

    public boolean contains(float f, float f2) {
        return RenderMathUtils.isHovered(f, f2, this.x, this.y, this.width, this.height);}

    public float centerX() {
        return this.x + this.width / 2.0f;
    }

    public float centerY() {
        return this.y + this.height / 2.0f;
    }

    public float distanceSquaredToCenter(float f, float f2) {
        float f3 = f - this.centerX();
        float f4 = f2 - this.centerY();
        return f3 * f3 + f4 * f4;
    }
}

