package ru.white.utils.render;

import ru.white.MoluchClient;
import ru.white.module.api.settings.HudElementSetting;
import ru.white.module.impl.render.HudSettingsModule;
import ru.white.module.impl.render.MoggEffectModule;
import ru.white.theme.ThemeColors;
import ru.white.utils.animation.AnimatedText;
import ru.white.utils.animation.Animator;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.player.ServerInfoTracker;
import ru.white.utils.render.font.FontHelper;
import ru.white.utils.render.font.FontRegistry;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.resources.Identifier;

@Environment(EnvType.CLIENT)
public class WatermarkHudRenderer implements HudRenderer {
   private static final Identifier ICON_NICK = Identifier.fromNamespaceAndPath("client", "textures/watermark/nickname.png");
   private static final Identifier ICON_FPS = Identifier.fromNamespaceAndPath("client", "textures/watermark/fps.png");
   private static final Identifier ICON_PING = Identifier.fromNamespaceAndPath("client", "textures/watermark/ping.png");
   private static final Identifier ICON_BPS = Identifier.fromNamespaceAndPath("client", "textures/watermark/bps.png");
   private static final Identifier ICON_TPS = Identifier.fromNamespaceAndPath("client", "textures/watermark/tps.png");
   private static final Identifier ICON_TIME = Identifier.fromNamespaceAndPath("client", "textures/watermark/time.png");
   private static final float ICON_SIZE = 7.0F;
   private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm", Locale.US);

   private final AnimatedText nickText = new AnimatedText(3.0F);
   private final AnimatedText fpsText = new AnimatedText(3.0F);
   private final AnimatedText pingText = new AnimatedText(3.0F);
   private final AnimatedText bpsText = new AnimatedText(3.0F);
   private final AnimatedText tpsText = new AnimatedText(3.0F);
   private final AnimatedText timeText = new AnimatedText(3.0F);
   private final Animator textWidthAnim = new Animator();
   private boolean textWidthReady;

   @Override
   public void onRender(HudElementSetting var1, HudSettingsModule var2) {
      float var3 = var2.scaleFor(var1) * 1.1F;
      String var4 = "SkuikDLC";
      float var5 = 6.0F * var3 * var2.watermarkTextSize.getValue();
      float var6 = 6.0F * var3;
      float var7 = 17.0F * var3;
      float var8 = var1.position.x;
      float var9 = var1.position.y;
      FontHelper var10 = FontRegistry.sf_regular;
      FontHelper var11 = FontRegistry.sf_regular;
      int var12 = 0;
      if (mc.getConnection() != null && mc.player != null) {
         PlayerInfo var13 = mc.getConnection().getPlayerInfo(mc.player.getUUID());
         if (var13 != null) {
            var12 = var13.getLatency();
         }
      }

      this.fpsText.set(MoggEffectModule.replaceDigits(String.valueOf(mc.getFps())));
      this.pingText.set(MoggEffectModule.replaceDigits(String.valueOf(var12)));
      double var40 = mc.player.getX() - mc.player.xo;
      double var15 = mc.player.getZ() - mc.player.zo;
      float var17 = (float)(Math.sqrt(var40 * var40 + var15 * var15) * 20.0);
      this.bpsText.set(MoggEffectModule.replaceDigits(String.format(Locale.US, "%.1f", var17)));
      this.tpsText.set(MoggEffectModule.replaceDigits(String.format(Locale.US, "%.1f", ServerInfoTracker.TPS)));
      this.nickText.set(mc.player.getName().getString());
      this.timeText.set(MoggEffectModule.replaceDigits(LocalTime.now().format(TIME_FORMAT)));
      boolean var18 = var2.watermarkMetrics.getValue("NICK");
      boolean var19 = var2.watermarkMetrics.getValue("FPS");
      boolean var20 = var2.watermarkMetrics.getValue("PING");
      boolean var21 = var2.watermarkMetrics.getValue("BPS");
      boolean var22 = var2.watermarkMetrics.getValue("TPS");
      boolean var23 = var2.watermarkMetrics.getValue("TIME");
      boolean var24 = var2.watermarkIcons.getValue();

      // Убрана анимация цикла — просто всегда показываем var4
      String shownText = var4;

      boolean var25 = true;
      int var26 = ThemeColors.getVisualColor();
      int var27 = ColorUtils.getColor(255);
      float var29 = var10.getWidth(shownText, var5);

      float var31 = 7.0F * var3;
      boolean var32 = var18 || var19 || var20 || var21 || var22 || var23;
      float var33 = var32 ? var31 : 0.0F;
      float var34 = var6 * 2.0F + var29 + var33;
      boolean var35 = false;
      if (var18) {
         var34 += (var35 ? var31 : 0.0F) + this.metricWidth(var11, "", this.nickText, var3, var5, var24);
         var35 = true;
      }

      if (var19) {
         var34 += (var35 ? var31 : 0.0F) + this.metricWidth(var11, "FPS", this.fpsText, var3, var5, var24);
         var35 = true;
      }

      if (var20) {
         var34 += (var35 ? var31 : 0.0F) + this.metricWidth(var11, "PING", this.pingText, var3, var5, var24);
         var35 = true;
      }

      if (var21) {
         var34 += (var35 ? var31 : 0.0F) + this.metricWidth(var11, "BPS", this.bpsText, var3, var5, var24);
         var35 = true;
      }

      if (var22) {
         var34 += (var35 ? var31 : 0.0F) + this.metricWidth(var11, "TPS", this.tpsText, var3, var5, var24);
         var35 = true;
      }

      if (var23) {
         var34 += (var35 ? var31 : 0.0F) + this.metricWidth(var11, "", this.timeText, var3, var5, var24);
      }

      var1.customSize.x = -1.0F;
      var7 = var1.height(var7);
      HudPanelDrawer.draw(var8, var9, var34, var7, 7.0F * var3, 1.0F);
      float var36 = var8 + var6;
      float var37 = var9 + 5.0F * var3;
      this.drawStaticText(var10, var36, var37, var5, var26, var27, shownText);
      var36 += var29 + var33;
      boolean var38 = false;
      if (var18) {
         var36 += this.drawMetric(ICON_NICK, "", this.nickText, var36, var9, var37, var11, var3, var5, var7, var26, var24);
         var38 = true;
      }

      if (var19) {
         if (var38) {
            var36 += var31;
         }

         var36 += this.drawMetric(ICON_FPS, "FPS", this.fpsText, var36, var9, var37, var11, var3, var5, var7, var26, var24);
         var38 = true;
      }

      if (var20) {
         if (var38) {
            var36 += var31;
         }

         var36 += this.drawMetric(ICON_PING, "PING", this.pingText, var36, var9, var37, var11, var3, var5, var7, var26, var24);
         var38 = true;
      }

      if (var21) {
         if (var38) {
            var36 += var31;
         }

         var36 += this.drawMetric(ICON_BPS, "BPS", this.bpsText, var36, var9, var37, var11, var3, var5, var7, var26, var24);
         var38 = true;
      }

      if (var22) {
         if (var38) {
            var36 += var31;
         }

         var36 += this.drawMetric(ICON_TPS, "TPS", this.tpsText, var36, var9, var37, var11, var3, var5, var7, var26, var24);
         var38 = true;
      }

      if (var23) {
         if (var38) {
            var36 += var31;
         }

         this.drawMetric(ICON_TIME, "", this.timeText, var36, var9, var37, var11, var3, var5, var7, var26, var24);
      }

      var1.size.set(var34, var7);
   }

   private void drawStaticText(FontHelper var1, float var2, float var3, float var4, int var6, int var7, String text) {
      int var8 = ThemeColors.getTextColor();
      if (!text.isEmpty()) {
         var1.drawGradient(text, var2, var3, var6, var7, var4, 7);
      }
   }

   private float metricWidth(
           FontHelper var1, String var2, AnimatedText var3, float var4, float var5, boolean var6
   ) {
      float var7 = var6 ? 7.0F * var4 + 3.0F * var4 : 0.0F;
      var7 += var3.width(var1, var5);
      if (!var2.isEmpty()) {
         var7 += 3.0F * var4 + var1.getWidth(var2, var5);
      }

      return var7;
   }

   private float drawMetric(
           Identifier var1,
           String var2,
           AnimatedText var3,
           float var4,
           float var5,
           float var6,
           FontHelper var7,
           float var8,
           float var9,
           float var10,
           int var11,
           boolean var12
   ) {
      float var13 = var4;
      if (var12) {
         float var14 = 7.0F * var8;
         DrawUtils.Texture.texture(var1, var4, var5 + (var10 - var14) * 0.5F, var14, var14, var11);
         var13 = var4 + var14 + 3.0F * var8;
      }

      var3.draw(var7, var13, var6, var9, ThemeColors.getTextColor());
      var13 += var3.width(var7, var9);
      if (!var2.isEmpty()) {
         var13 += 3.0F * var8;
         var7.draw(var2, var13, var6, var9, ThemeColors.getDarkTextColor());
         var13 += var7.getWidth(var2, var9);
      }

      return var13 - var4;
   }
}