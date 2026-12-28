package ru.white.screen;

import ru.white.MoluchClient;
import ru.white.alt.AccountData;
import ru.white.lang.LanguageManager;
import ru.white.screen.editor.Rect;
import ru.white.utils.animation.AnimationEasing;
import ru.white.utils.animation.EaseOutQuad;
import ru.white.utils.animation.EasingDirection;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.render.DrawUtils;
import ru.white.utils.render.font.FontRegistry;

import java.util.HashMap;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class UiWidgetState {
   private final Map<String, AnimationEasing> anims = new HashMap<>();
   private final Map<String, float[]> smoothVals = new HashMap<>();
   private float mouseX;
   private float mouseY;

   public void setMouse(float var1, float var2) {
      this.mouseX = var1;
      this.mouseY = var2;
   }

   public float mouseX() {
      return this.mouseX;
   }

   public float mouseY() {
      return this.mouseY;
   }

   public AnimationEasing anim(String var1) {
      return this.anims.computeIfAbsent(var1, var0 -> new EaseOutQuad(300, 1.0));
   }

   public float rowHover(String var1, Rect var2) {
      AnimationEasing var3 = this.anim(var1 + ":hover");
      var3.setDirection(var2.contains(this.mouseX, this.mouseY) ? EasingDirection.FORWARDS : EasingDirection.BACKWARDS);
      return var3.getOutput();
   }

   public float smooth(String var1, float var2) {
      float[] var3 = this.smoothVals.computeIfAbsent(var1, var1x -> new float[]{var2});
      var3[0] += (var2 - var3[0]) * 0.2F;
      return var3[0];
   }

   public void drawRowBackground(Rect var1, float var2, float var3) {
      DrawUtils.Shape.glow(
         var1.x(), var1.y(), var1.width(), var1.height(), ColorUtils.getColor(0, 0.06F * var3), 4.0F, 6.0F, 1.0F
      );
      DrawUtils.Shape.rect(var1.x(), var1.y(), var1.width(), var1.height(), ColorUtils.getColor(40, 0.15F * var3), 4.0F);
      DrawUtils.Shape.outline(
         var1.x(), var1.y(), var1.width(), var1.height(), 0.5F, ColorUtils.replAlpha(ColorUtils.client(), var3 * var2), 4.0F
      );
   }

   public void drawToggleRow(Rect var1, String var2, boolean var3, String var4, float var5) {
      if (!(var1.width() <= 0.0F) && !(var5 <= 0.01F)) {
         float var6 = this.rowHover(var4, var1);
         this.drawRowBackground(var1, var6, var5);
         FontRegistry.sf_regular
            .draw(var2, var1.x() + 6.0F, var1.y() + 3.2F, 6.0F, ColorUtils.getColor(255, var5 * (0.5F + 0.5F * var6)));
         AnimationEasing var7 = this.anim(var4 + ":on");
         var7.setDirection(var3 ? EasingDirection.FORWARDS : EasingDirection.BACKWARDS);
         float var8 = var7.getOutput();
         DrawUtils.Shape.rect(
            var1.x() + var1.width() - 6.0F - 11.0F,
            var1.y() + 3.5F,
            11.0F,
            6.0F,
            ColorUtils.overCol(
               ColorUtils.getColor(0, 0.2F * var5), ColorUtils.replAlpha(ColorUtils.client(), var5 * (0.5F + 0.5F * var6)), var8
            ),
            3.0F
         );
         DrawUtils.Shape.rect(
            var1.x() + var1.width() - 6.0F - 11.0F + 1.0F + 4.5F * var8,
            var1.y() + 4.5F,
            4.0F,
            4.0F,
            ColorUtils.getColor(255, var5 * (0.2F + 0.4F * var8 + 0.4F * var6)),
            2.0F
         );
      }
   }

   public void drawButton(ClickButton var1, float var2) {
      float var3 = var1.hoverValue();
      float var4 = var1.pressValue();
      float var5 = Math.max(var3, var4);
      DrawUtils.Shape.glow(
         var1.x(), var1.y(), var1.width(), var1.height(), ColorUtils.getColor(0, 0.15F * var2), 5.0F, 10.0F, 1.0F
      );
      DrawUtils.Blur.blur(
         var1.x(),
         var1.y(),
         var1.width(),
         var1.height(),
         var2,
         5.0F,
         ColorUtils.multAlpha(ColorUtils.multDark(ColorUtils.background(), 0.6F), var2)
      );
      if (var1.accent()) {
         DrawUtils.Shape.rect(
            var1.x(), var1.y(), var1.width(), var1.height(), ColorUtils.replAlpha(ColorUtils.client(), var2 * (0.2F + 0.2F * var5)), 5.0F
         );
      }

      DrawUtils.Shape.outline(
         var1.x(),
         var1.y(),
         var1.width(),
         var1.height(),
         0.5F,
         ColorUtils.replAlpha(ColorUtils.client(), var2 * (var1.accent() ? 0.5F + 0.5F * var5 : var5)),
         5.0F
      );
      FontRegistry.sf_regular
         .drawCentered(
            LanguageManager.tr(var1.label()),
            var1.x() + var1.width() / 2.0F,
            var1.y() + var1.height() / 2.0F - 3.8F,
            6.5F,
            ColorUtils.getColor(255, var2 * (0.6F + 0.4F * var5))
         );
   }
}

