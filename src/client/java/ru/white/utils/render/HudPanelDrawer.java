package ru.white.utils.render;

import ru.white.MoluchClient;
import ru.white.alt.AccountData;
import ru.white.module.api.settings.HudElementSetting;
import ru.white.module.impl.render.ClickGuiModule;
import ru.white.module.impl.render.HudSettingsModule;
import ru.white.theme.ThemeColors;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.render.font.FontRegistry;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class HudPanelDrawer {
   private static final float DISTORTION = 190.0F;
   private static final float WAVE_SIZE = 22.0F;

   private HudPanelDrawer() {
   }

   public static void draw(float var0, float var1, float var2, float var3, float var4, float var5) {
      draw(var0, var1, var2, var3, var4, var5, null);
   }

   public static void draw(float var0, float var1, float var2, float var3, float var4, float var5, Integer var6) {
      if (!(var2 <= 0.0F) && !(var3 <= 0.0F) && !(var5 <= 0.0F)) {
         float var7 = Math.min(1.0F, var5);
         ClickGuiModule var8 = ru.white.MoluchClient.get().moduleManager().get(ClickGuiModule.class);
         boolean var9 = var8 != null && var8.hudEffect.is("Искажение") && !HudPanelDrawer.MoluchClient.isWaterOverlay();
         boolean var10 = var8 != null && var8.hudEffect.is("Блюр");
         int var11 = var6 == null
            ? ColorUtils.replAlpha(ColorUtils.background(), 0.42F * var7)
            : ColorUtils.replAlpha(var6, 0.42F * var7);
         float var12 = Math.max(var4, 6.0F * safeScale());
         float var13 = 0.055F;
         float var14 = 0.12F;
         RenderUtils.glow(
            var0 + 1.0F, var1 + 1.5F, var2 - 2.0F, var3 - 2.5F, ColorUtils.getColor(0, var13 * var7), var12, 7.0F, 0.42F
         );
         if (var9) {
            RenderUtils.glass(var0, var1, var2, var3, var7, var12, var12, var12, var12, var11, 190.0F, 22.0F, 0.75F, 0.58F);
         } else if (var10) {
            RenderUtils.blurPlain(var0, var1, var2, var3, var7, var12, var11);
         } else {
            RenderUtils.rect(var0, var1, var2, var3, var11, var12);
         }

         RenderUtils.rect(
            var0 + 0.7F, var1 + 0.7F, var2 - 1.4F, var3 - 1.4F, ColorUtils.getColor(255, 0.012F * var7), Math.max(0.0F, var12 - 0.7F)
         );
         RenderUtils.outline(var0, var1, var2, var3, 0.3F, ColorUtils.getColor(255, var14 * var7), var12);
      }
   }

   public static void drawChip(float var0, float var1, float var2, float var3, float var4, float var5) {
      if (!(var2 <= 0.0F) && !(var3 <= 0.0F) && !(var5 <= 0.0F)) {
         ClickGuiModule var6 = ru.white.MoluchClient.get().moduleManager().get(ClickGuiModule.class);
         boolean var7 = var6 != null && var6.hudEffect.is("Искажение") && !HudPanelDrawer.MoluchClient.isWaterOverlay();
         boolean var8 = var6 != null && var6.hudEffect.is("Блюр");
         int var9 = ColorUtils.replAlpha(ColorUtils.background(), 0.34F * Math.min(1.0F, var5));
         if (var7) {
            RenderUtils.glass(var0, var1, var2, var3, var5, var4, var4, var4, var4, var9, 190.0F, 18.0F, 0.7F, 0.5F);
         } else if (var8) {
            RenderUtils.blurPlain(var0, var1, var2, var3, var5, var4, var9);
         } else {
            RenderUtils.rect(var0, var1, var2, var3, var9, var4);
         }

         RenderUtils.outline(
            var0, var1, var2, var3, 0.25F, ColorUtils.getColor(255, 0.08F * Math.min(1.0F, var5)), var4
         );
      }
   }

   public static void drawTrack(float var0, float var1, float var2, float var3, float var4, float var5) {
      if (!(var2 <= 0.0F) && !(var3 <= 0.0F) && !(var5 <= 0.0F)) {
         ClickGuiModule var6 = ru.white.MoluchClient.get().moduleManager().get(ClickGuiModule.class);
         boolean var7 = var6 != null && var6.hudEffect.is("Искажение") && !HudPanelDrawer.MoluchClient.isWaterOverlay();
         boolean var8 = var6 != null && var6.hudEffect.is("Блюр");
         int var9 = ColorUtils.replAlpha(ColorUtils.background(), 0.58F * Math.min(1.0F, var5));
         if (var7) {
            RenderUtils.glass(var0, var1, var2, var3, var5, var4, var4, var4, var4, var9, 190.0F, 18.0F, 0.7F, 0.5F);
         } else if (var8) {
            RenderUtils.blurPlain(var0, var1, var2, var3, var5, var4, var9);
         } else {
            RenderUtils.rect(var0, var1, var2, var3, var9, var4);
         }

         RenderUtils.outline(
            var0, var1, var2, var3, 0.25F, ColorUtils.getColor(255, 0.08F * Math.min(1.0F, var5)), var4
         );
      }
   }

   public static void drawEmpty(HudElementSetting var0, String var1, float var2, float var3, float var4, float var5) {
      if (!(var2 <= 0.0F) && !(var3 <= 0.0F)) {
         float var6 = var0.position.x;
         float var7 = var0.position.y;
         draw(var6, var7, var2, var3, var4, 1.0F);
         DrawUtils.Shape.rect(
            var6 + 7.0F * var5, var7 + var3 / 2.0F - 2.0F * var5, 4.0F * var5, 4.0F * var5, ThemeColors.getHudColor(), 4.0F * var5
         );
         if (var1 != null && !var1.isBlank()) {
            FontRegistry.sf_regular
               .draw(
                  var1,
                  var6 + 16.0F * var5,
                  var7 + var3 / 2.0F - FontRegistry.sf_regular.getHeight(7.0F * var5) / 2.0F,
                  7.0F * var5,
                  ThemeColors.getTextColor()
               );
         }

         var0.active = true;
         var0.size.set(var2, var3);
      }
   }

   private static float safeScale() {
      return HudSettingsModule.getInstance() == null ? 1.0F : HudSettingsModule.getInstance().sizeHud.getValue();
   }

   @Environment(EnvType.CLIENT)
public final class MoluchClient {
      private static final ThreadLocal<Boolean> WATER_OVERLAY = ThreadLocal.withInitial(() -> false);

      private MoluchClient() {
      }

      public static void beginWaterOverlay() {
         WATER_OVERLAY.set(true);
      }

      public static void endWaterOverlay() {
         WATER_OVERLAY.set(false);
      }

      public static boolean isWaterOverlay() {
         return WATER_OVERLAY.get();
      }
   }
}

