package ru.white.utils.render;

import ru.white.module.api.settings.HudElementSetting;
import ru.white.module.impl.render.HudSettingsModule;
import ru.white.theme.ThemeColors;
import ru.white.utils.animation.AnimatedText;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.render.font.FontHelper;
import ru.white.utils.render.font.FontRegistry;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class HudPositionDisplay implements HudRenderer {
   private static final long WIDTH_HOLD_MS = 200L;

   private final AnimatedText coordX = new AnimatedText(3.0F);
   private final AnimatedText coordY = new AnimatedText(3.0F);
   private final AnimatedText coordZ = new AnimatedText(3.0F);
   private float scale = 1.0F;
   private float textSize = 5.5F;
   private float peakWidth = 0.0F;
   private long peakUntil = 0L;

   @Override
   public void onRender(HudElementSetting var1, HudSettingsModule var2) {
      this.scale = var2.scaleFor(var1) * 1.1F;
      this.textSize = 5.5F * this.scale * var2.textScale();
      float var3 = var1.position.x;
      float var4 = var1.position.y;
      float var5 = 18.0F * this.scale;
      float var6 = 7.0F * this.scale;
      float var7 = 6.0F * this.scale;
      float var9 = 3.0F * this.scale;

      String var15 = String.valueOf((int)mc.player.getX());
      String var16 = String.valueOf((int)mc.player.getY());
      String var17 = String.valueOf((int)mc.player.getZ());
      this.coordX.set(var15);
      this.coordY.set(var16);
      this.coordZ.set(var17);

      FontHelper var10 = FontRegistry.sf_regular;
      float var11 = var10.getWidth("POS", this.textSize)
              + var9
              + this.axisWidth(var10, "X", this.coordX, var15)
              + var9
              + this.axisWidth(var10, "Y", this.coordY, var16)
              + var9
              + this.axisWidth(var10, "Z", this.coordZ, var17);

      // одинаковый отступ слева и справа — фон заканчивается сразу за текстом
      float var19 = var7 + var11 + var7;

      long var20 = System.currentTimeMillis();
      if (var19 >= this.peakWidth) {
         this.peakWidth = var19;
         this.peakUntil = var20 + WIDTH_HOLD_MS;
      } else if (var20 >= this.peakUntil) {
         this.peakWidth = var19;
      }

      float var12 = Math.max(var19, this.peakWidth);
      var12 = Math.max(var12, var1.width(var12));
      var5 = var1.height(var5);

      HudPanelDrawer.draw(var3, var4, var12, var5, var6, 1.0F);
      float var13 = var4 + 5.4F * this.scale;
      float var14 = var3 + var7;
      var10.draw("POS", var14, var13, this.textSize, ColorUtils.getClientColor(1));
      var14 += var10.getWidth("POS", this.textSize) + var9;
      var14 += this.drawAxis(var10, "X", this.coordX, var14, var13) + var9;
      var14 += this.drawAxis(var10, "Y", this.coordY, var14, var13) + var9;
      this.drawAxis(var10, "Z", this.coordZ, var14, var13);
      var1.size.set(var12, var5);
   }

   private float axisWidth(FontHelper var1, String var2, AnimatedText var3, String var4) {
      return var1.getWidth(var2, this.textSize)
              + Math.max(var3.width(var1, this.textSize), var1.getWidth(var4, this.textSize));
   }

   private float drawAxis(FontHelper var1, String var2, AnimatedText var3, float var4, float var5) {
      var1.draw(var2, var4, var5, this.textSize, ThemeColors.getDarkTextColor());
      float var6 = var4 + var1.getWidth(var2, this.textSize);
      var3.draw(var1, var6, var5, this.textSize, ThemeColors.getTextColor());
      return var6 + var3.width(var1, this.textSize) - var4;
   }
}