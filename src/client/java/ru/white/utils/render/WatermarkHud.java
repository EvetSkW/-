package ru.white.utils.render;

import ru.white.MoluchClient;
import ru.white.alt.AccountData;
import ru.white.module.api.Module;
import ru.white.module.api.settings.HudElementSetting;
import ru.white.module.impl.render.HudSettingsModule;
import ru.white.theme.ThemeColors;
import ru.white.utils.KeyName;
import ru.white.utils.animation.Animator;
import ru.white.utils.animation.EasingDirection;
import ru.white.utils.animation.EasingFunctions;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.render.font.FontHelper;
import ru.white.utils.render.font.FontRegistry;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screen.ChatScreen;

@Environment(EnvType.CLIENT)
public class WatermarkHud implements HudRenderer {
   private static float S = 1.0F;
   private static float H = 19.0F * S;
   private static float MIN_W = 50.0F * S;
   private static float RADIUS = 7.0F * S;
   private static float TITLE_TEXT = 7.0F * S;
   private static float TITLE_ICON = 5.0F * S;
   private static float ROW_TEXT = 6.5F * S;
   private static float TITLE_ICON_X = 5.0F * S;
   private static float TITLE_ICON_Y = 5.5F * S;
   private static float TITLE_TEXT_X = 12.5F * S;
   private static float TITLE_TEXT_Y = 4.4F * S;
   private static float ROW_HEIGHT = 13.0F * S;
   private static float ROW_BASE_W = 31.0F * S;
   private static float ROW_PADDING_X = 5.0F * S;
   private static float ROW_START_Y = 22.0F * S;
   private static float ROW_ANIM_OFFSET = 15.0F * S;
   private static float ICON_PADDING = 4.0F * S;
   private static float ICON_OFFSET_Y = 0.9F * S;
   private static float SEP_PADDING_X = 4.0F * S;
   private static float SEP_OFFSET_Y = 3.2F * S;
   private final Animator visibility = new Animator();
   private boolean chatPreviewVisible;

   @Override
   public void onRender(HudElementSetting var1, HudSettingsModule var2) {
      S = var2.scaleFor(var1) * var2.textScale();
      H = 19.0F * S;
      MIN_W = 58.0F * S;
      RADIUS = 7.0F * S;
      TITLE_TEXT = 7.0F * S;
      TITLE_ICON = 5.0F * S;
      ROW_TEXT = 6.5F * S;
      TITLE_ICON_X = 5.0F * S;
      TITLE_ICON_Y = 5.5F * S;
      TITLE_TEXT_X = 12.5F * S;
      TITLE_TEXT_Y = 4.4F * S;
      ROW_HEIGHT = 13.0F * S;
      ROW_BASE_W = 31.0F * S;
      ROW_PADDING_X = 5.0F * S;
      ROW_START_Y = 22.0F * S;
      ROW_ANIM_OFFSET = 15.0F * S;
      ICON_PADDING = 4.0F * S;
      ICON_OFFSET_Y = 0.9F * S;
      SEP_PADDING_X = 4.0F * S;
      SEP_OFFSET_Y = 3.2F * S;
       List<Module> var3 = MoluchClient.get()
         .moduleManager()
         .values()
         .stream()
         .filter(var0 -> var0.getKey() > 0 && !var0.getName().equalsIgnoreCase("ClickGui") && (var0.isEnabled() || var0.animation.getOutput() > 0.0F))
         .sorted(
            Comparator.<Module>comparingInt(
                  var0 -> var0.getName().length() + KeyName.keyName(var0.getKey()).length()
               )
               .reversed()
         )
         .collect(Collectors.toList());
      boolean var4 = var3.isEmpty();
      boolean var5 = mc.currentScreen instanceof ChatScreen;
      boolean var6 = !var4 || !var1.hideWhenEmpty || var5;
      this.visibility.update();
      this.visibility.run(var6 ? 1.0 : 0.0, 0.1F, EasingFunctions.LINEAR, true);
      float var7 = this.visibility.get();
      if (var4 && var5) {
         this.chatPreviewVisible = true;
      }

      if (!var4) {
         this.chatPreviewVisible = false;
      }

      if (var7 <= 0.01F) {
         this.chatPreviewVisible = false;
         var1.active = false;
      } else {
         float var8 = var1.position.x;
         float var9 = var1.position.y;
         FontHelper var10 = FontRegistry.sf_regular;
         float var11 = ROW_START_Y;
         float var12 = 0.0F;

         for (Module var14 : var3) {
            var14.animation.setDirection(var14.isEnabled() ? EasingDirection.FORWARDS : EasingDirection.BACKWARDS);
            float var15 = var14.getAnimation().getOutput();
            if (!(var15 <= 0.0F)) {
               float var16 = ROW_BASE_W
                  + var10.getWidth(var14.getBigName(), ROW_TEXT)
                  + var10.getWidth(KeyName.keyName(var14.getKey()), ROW_TEXT);
               var12 = Math.max(var12, var16);
               var11 += ROW_HEIGHT * var15;
            }
         }

         String[] var25 = new String[]{"Attack Aura", "Auto Sprint", "Free Look"};
         String[] var26 = new String[]{"R", "G", "ALT"};
         if (this.chatPreviewVisible) {
            for (int var27 = 0; var27 < var25.length; var27++) {
               float var29 = ROW_BASE_W + var10.getWidth(var25[var27], ROW_TEXT) + var10.getWidth(var26[var27], ROW_TEXT);
               var12 = Math.max(var12, var29);
               var11 += ROW_HEIGHT;
            }
         }

         var12 = Math.max(var12, MIN_W);
         var11 = Math.max(var11, H);
         var1.active = true;
         HudPanelDrawer.draw(var8, var9, var12, var11, RADIUS, var7);
         DrawUtils.Shape.rect(
            var8 + 7.0F * S, var9 + 7.0F * S, 4.0F * S, 4.0F * S, ThemeColors.getHudColor(var7), 4.0F * S
         );
         var10.draw(
                 var2.keyBind.getName(),
            var8 + 16.0F * S,
            var9 + TITLE_TEXT_Y,
            TITLE_TEXT,
            ColorUtils.multAlpha(ColorUtils.getColor(240), var7)
         );
         float var28 = var9 + ROW_START_Y;
         float var30 = 0.0F;

         for (Module var18 : var3) {
            float var19 = var18.getAnimation().getOutput();
            if (!(var19 <= 0.0F)) {
               var10.drawFadingText(
                  var18.getBigName(),
                  var8 + ROW_PADDING_X,
                  var28,
                  Math.max(1.0F, var12 - ROW_PADDING_X * 2.0F - 18.0F * S),
                  ColorUtils.getColor(240, var7 * var19),
                  ROW_TEXT
               );
               String var20 = KeyName.keyName(var18.getKey());
               float var21 = var10.getWidth(var20, ROW_TEXT);
               float var22 = var8 + var12 - ROW_PADDING_X - var21 - 2.0F * S;
               HudPanelDrawer.drawChip(var22 - 3.0F * S, var28 - 1.5F * S, var21 + 6.0F * S, 9.5F * S, 4.75F * S, var7 * var19);
               var10.draw(var20, var22, var28 - 0.2F * S, ROW_TEXT, ThemeColors.getHudColor(var7 * var19));
               var28 += ROW_HEIGHT * var19;
               var30 += ROW_HEIGHT * var19;
            }
         }

         if (this.chatPreviewVisible) {
            for (int var31 = 0; var31 < var25.length; var31++) {
               var10.drawFadingText(
                  var25[var31],
                  var8 + ROW_PADDING_X,
                  var28,
                  Math.max(1.0F, var12 - ROW_PADDING_X * 2.0F - 18.0F * S),
                  ColorUtils.getColor(240, var7),
                  ROW_TEXT
               );
               float var32 = var10.getWidth(var26[var31], ROW_TEXT);
               float var33 = var8 + var12 - ROW_PADDING_X - var32 - 2.0F * S;
               HudPanelDrawer.drawChip(var33 - 3.0F * S, var28 - 1.5F * S, var32 + 6.0F * S, 9.5F * S, 4.75F * S, var7);
               var10.draw(var26[var31], var33, var28 - 0.2F * S, ROW_TEXT, ThemeColors.getHudColor(var7));
               var28 += ROW_HEIGHT;
            }
         }

         var1.size.set(var12, var11);
      }
   }
}

