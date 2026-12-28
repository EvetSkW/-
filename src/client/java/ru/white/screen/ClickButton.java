package ru.white.screen;

import ru.white.utils.animation.Animator;
import ru.white.utils.animation.EasingFunctions;
import ru.white.utils.math.RenderMathUtils;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class ClickButton {
   private final String label;
   private final boolean accent;
   private final Animator hover = new Animator();
   private final Animator press = new Animator();
   private float x;
   private float y;
   private float width;
   private float height;

   public ClickButton(String var1, boolean var2) {
      this.label = var1;
      this.accent = var2;
   }

   public String label() {
      return this.label;
   }

   public boolean accent() {
      return this.accent;
   }

   public float x() {
      return this.x;
   }

   public float y() {
      return this.y;
   }

   public float width() {
      return this.width;
   }

   public float height() {
      return this.height;
   }

   public float hoverValue() {
      return this.hover.get();
   }

   public float pressValue() {
      return this.press.get();
   }

   public void set(float var1, float var2, float var3, float var4) {
      this.x = var1;
      this.y = var2;
      this.width = var3;
      this.height = var4;
   }

   public void update(float var1, float var2) {
      this.hover.update();
      this.hover.run(this.contains(var1, var2) ? 1.0 : 0.0, 0.18F, EasingFunctions.QUAD_OUT, true);
      this.press.update();
   }

   public boolean contains(float var1, float var2) {
      return RenderMathUtils.isHovered(var1, var2, this.x, this.y, this.width, this.height);
   }

   public void press() {
      this.press.set(1.0);
      this.press.run(0.0, 0.35F, EasingFunctions.QUAD_OUT);
   }
}
