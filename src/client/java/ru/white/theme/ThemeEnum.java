package ru.white.theme;

import ru.white.utils.animation.AnimationEasing;
import ru.white.utils.animation.EaseOutQuad;
import ru.white.utils.math.ColorUtils;

import java.awt.Color;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public enum ThemeEnum {
   NIGHT(
      "Blue",
      new Color(9151231).getRGB(),
      new Color(-1726867157, true).getRGB(),
      ColorUtils.getColor(240),
      ColorUtils.getColor(160),
      ColorUtils.getColor(24, 24, 27),
      new Color(9151231).getRGB()
   ),
   AKAR(
      "Red",
      new Color(16747403).getRGB(),
      new Color(-1726280692, true).getRGB(),
      ColorUtils.getColor(240),
      ColorUtils.getColor(160),
      ColorUtils.getColor(24, 24, 27),
      new Color(16747403).getRGB()
   ),
   VIOLKA(
      "Violet",
      new Color(10521599).getRGB(),
      new Color(-1726672860, true).getRGB(),
      ColorUtils.getColor(240),
      ColorUtils.getColor(160),
      ColorUtils.getColor(24, 24, 27),
      new Color(10521599).getRGB()
   ),
   TOXIS(
      "Toxis",
      new Color(9961355).getRGB(),
      new Color(-1726996979, true).getRGB(),
      ColorUtils.getColor(240),
      ColorUtils.getColor(160),
      ColorUtils.getColor(24, 24, 27),
      new Color(12189579).getRGB()
   ),
   White(
      "White",
      new Color(14671839).getRGB(),
      new Color(-1728053248, true).getRGB(),
      ColorUtils.getColor(240),
      ColorUtils.getColor(160),
      ColorUtils.getColor(24, 24, 27),
      new Color(14671839).getRGB()
   ),
   Turquoise(
      "Turquoise",
      new Color(96, 255, 198).getRGB(),
      new Color(-1726797010, true).getRGB(),
      ColorUtils.getColor(240),
      ColorUtils.getColor(160),
      ColorUtils.getColor(24, 24, 27),
      new Color(96, 255, 198).getRGB()
   ),
   Purple(
      "Purple",
      new Color(216, 68, 234).getRGB(),
      new Color(-1725690581, true).getRGB(),
      ColorUtils.getColor(240),
      ColorUtils.getColor(160),
      ColorUtils.getColor(24, 24, 27),
      new Color(216, 68, 234).getRGB()
   );

   private final String name;
   private final int client;
   private final int rect;
   private final int text;
   private final int text_dark;
   private final int rect_two;
   private final int text_client_c;
   public AnimationEasing animation = new EaseOutQuad(300, 1.0);

   private ThemeEnum(String var3, int var4, int var5, int var6, int var7, int var8, int var9) {
      this.name = var3;
      this.client = var4;
      this.rect = var5;
      this.text = var6;
      this.text_dark = var7;
      this.rect_two = var8;
      this.text_client_c = var9;
   }

   public String getName() {
      return this.name;
   }

   public int getClient() {
      return this.client;
   }

   public int getRect() {
      return this.rect;
   }

   public int getText() {
      return this.text;
   }

   public int getText_dark() {
      return this.text_dark;
   }

   public int getRect_two() {
      return this.rect_two;
   }

   public int getText_client_c() {
      return this.text_client_c;
   }
}
