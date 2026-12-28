package ru.white.utils.render;

import ru.white.MoluchClient;
import ru.white.alt.AccountData;
import ru.white.module.api.settings.HudElementSetting;
import ru.white.module.impl.combat.UseTrackerModule;
import ru.white.module.impl.render.HudSettingsModule;
import ru.white.utils.PotionUsageTracker;
import ru.white.utils.animation.AnimatedText;
import ru.white.utils.animation.AnimationEasing;
import ru.white.utils.animation.Animator;
import ru.white.utils.animation.EaseOutQuad;
import ru.white.utils.animation.EasingDirection;
import ru.white.utils.animation.EasingFunctions;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.render.font.FontHelper;
import ru.white.utils.render.font.FontRegistry;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;

@Environment(EnvType.CLIENT)
public class TargetTrackerHud implements HudRenderer {
   private static float S = 1.0F;
   private static float H = 24.0F * S;
   private static float MIN_W = 78.0F * S;
   private static float RADIUS = 7.0F * S;
   private static float BASE_H = 24.0F * S;
   private static float TITLE_TEXT = 6.5F * S;
   private static float TITLE_ICON = 5.0F * S;
   private static float ROW_TEXT = 6.5F * S;
   private static float TITLE_ICON_X = 5.0F * S;
   private static float TITLE_ICON_Y = 7.0F * S;
   private static float TITLE_TEXT_X = 12.5F * S;
   private static float TITLE_TEXT_Y = 5.0F * S;
   private static float ROW_HEIGHT = 13.0F * S;
   private static float ROW_BASE_W = 25.0F * S;
   private static float ROW_PADDING_X = 7.0F * S;
   private static float ROW_START_Y = 24.0F * S;
   private static float ROW_ANIM_OFFSET = 10.0F * S;
   private static float HEAD_TEXT_X = 15.0F * S;
   private static float HEAD_ICON_Y = 0.9F * S;
   private static float SEP_PADDING_X = 4.0F * S;
   private static float SEP_OFFSET_Y = 3.2F * S;
   private final AnimationEasing animation1 = new EaseOutQuad(300, 1.0);
   private final AnimationEasing animation2 = new EaseOutQuad(300, 1.0);
   private float widthAnim = 0.0F;
   private final Animator headAnimation = new Animator();
   private String head = "";
   private final Map<String, TargetTrackerHud.MoluchClient> rows = new LinkedHashMap<>();

   @Override
   public void onRender(HudElementSetting var1, HudSettingsModule var2) {
      UseTrackerModule var3 = UseTrackerModule.getInstance();
      S = HudSettingsModule.getInstance().scaleFor(var1) * var2.textScale();
      H = 24.0F * S;
      MIN_W = 78.0F * S;
      RADIUS = 7.0F * S;
      BASE_H = 24.0F * S;
      TITLE_TEXT = 6.5F * S;
      TITLE_ICON = 5.0F * S;
      ROW_TEXT = 6.5F * S;
      TITLE_ICON_X = 5.0F * S;
      TITLE_ICON_Y = 7.0F * S;
      TITLE_TEXT_X = 12.5F * S;
      TITLE_TEXT_Y = 5.0F * S;
      ROW_HEIGHT = 13.0F * S;
      ROW_BASE_W = 25.0F * S;
      ROW_PADDING_X = 7.0F * S;
      ROW_START_Y = 24.0F * S;
      ROW_ANIM_OFFSET = 10.0F * S;
      HEAD_TEXT_X = 15.0F * S;
      HEAD_ICON_Y = 0.9F * S;
      SEP_PADDING_X = 4.0F * S;
      SEP_OFFSET_Y = 3.2F * S;
      this.rows.values().forEach(var0 -> var0.active = false);
      boolean var4 = var3.hasTarget();
      if (var4) {
         for (PotionUsageTracker.iiliilliliilliliilliliillilliililliililiililli var8 : PotionUsageTracker.iiliilliliilliliilliliillilliililliililiililli.values()) {
            int var9 = var3.remaining(var8);
            if (var9 > 0) {
               TargetTrackerHud.MoluchClient var10 = this.rows
                  .computeIfAbsent(var8.name(), var0 -> new TargetTrackerHud.MoluchClient());
               var10.label = var8.label;
               var10.color = ColorUtils.getColor(240);
               var10.time.set(time(var9));
               var10.active = true;
            }
         }

         PlayerEntity var25 = var3.getTargetPlayer();
         if (var25 != null) {
            for (PotionUsageTracker.MoluchClient var33 : PotionUsageTracker.MoluchClient.values()) {
               if (var3.buffs.getValue(var33.label)) {
                  StatusEffectInstance var35 = var25.getStatusEffect(var33.effect);
                  if (var35 != null) {
                     TargetTrackerHud.MoluchClient var11 = this.rows
                        .computeIfAbsent(var33.name(), var0 -> new TargetTrackerHud.MoluchClient());
                     var11.label = var33.label + roman(var35.getAmplifier() + 1);
                     var11.color = var33.color;
                     var11.time.set(time(var35.getDuration() / 20));
                     var11.active = true;
                  }
               }
            }
         }
      }

      String var26 = var4 ? var3.getTargetName() : "";
      if (!var26.isEmpty()) {
         this.head = var26;
      }

      this.headAnimation.update();
      this.headAnimation.run(var26.isEmpty() ? 0.0 : 1.0, 0.12F, EasingFunctions.QUAD_OUT);
      float var28 = this.headAnimation.get();
      boolean var30 = var28 <= 0.01F && this.rows.values().stream().noneMatch(var0 -> var0.active);
      if (var30 && !var1.hideWhenEmpty && mc.currentScreen instanceof ChatScreen) {
         var1.active = false;
      } else {
         float var32 = var1.position.x;
         float var34 = var1.position.y;
         boolean var36 = var30 && var1.hideWhenEmpty;
         this.animation1.setDirection(var36 ? EasingDirection.BACKWARDS : EasingDirection.FORWARDS);
         this.animation2.setDirection(EasingDirection.BACKWARDS);
         var1.active = !var36;
         float var37 = this.animation1.getOutput();
         if (var36 && var37 == 0.0F) {
            this.rows.clear();
            this.head = "";
         } else {
            float var12 = this.animation2.getOutput();
            FontHelper var13 = FontRegistry.sf_regular;
            float var14 = BASE_H;
            float var15 = 0.0F;
            ArrayList var16 = new ArrayList();

            for (Entry var18 : this.rows.entrySet()) {
               TargetTrackerHud.MoluchClient var19 = (TargetTrackerHud.MoluchClient)var18.getValue();
               var19.animation.update();
               var19.animation.run(var19.active ? 1.0 : 0.0, 0.12F, EasingFunctions.QUAD_OUT);
               float var20 = var19.animation.get();
               if (var20 <= 0.01F && !var19.active) {
                  var16.add((String)var18.getKey());
               } else {
                  float var21 = ROW_BASE_W + var13.getWidth(var19.label, ROW_TEXT) + var19.time.width(var13, ROW_TEXT);
                  var15 = Math.max(var15, var21 * var20);
                  var14 += ROW_HEIGHT * var20;
               }
            }

            var16.forEach(this.rows::remove);
            if (var28 > 0.01F) {
               var15 = Math.max(var15, (ROW_BASE_W + var13.getWidth(this.head, ROW_TEXT)) * var28);
               var14 += ROW_HEIGHT * var28;
            }

            var15 = Math.max(var15, MIN_W);
            var14 = Math.max(var14, H);
            this.widthAnim = this.widthAnim + (var15 - this.widthAnim) * 0.2F;
            float var40 = var30 ? (var1.hideWhenEmpty ? var12 : 1.0F) : var37;
            HudPanelDrawer.draw(var32, var34, this.widthAnim, var14, RADIUS, var40);
            FontRegistry.nightix_2
               .draw("V", var32 + TITLE_ICON_X, var34 + TITLE_ICON_Y, TITLE_ICON, ColorUtils.replAlpha(ColorUtils.client(), var40));
            var13.draw(
                    var2.useTracker.getName(),
               var32 + TITLE_TEXT_X,
               var34 + TITLE_TEXT_Y,
               TITLE_TEXT,
               ColorUtils.multAlpha(ColorUtils.getColor(240), var40)
            );
            float var41 = var34 + ROW_START_Y;
            float var42 = 0.0F;
            if (var28 > 0.01F) {
               float var43 = 0.0F;
               FontRegistry.category
                  .draw(
                     "Q",
                     var32 + ROW_PADDING_X - var43,
                     var41 + HEAD_ICON_Y,
                     ROW_TEXT,
                     ColorUtils.replAlpha(ColorUtils.client(), var37 * var28)
                  );
               var13.drawFadingText(
                  this.head,
                  var32 + HEAD_TEXT_X - var43,
                  var41,
                  this.widthAnim - HEAD_TEXT_X - ROW_PADDING_X,
                  ColorUtils.getColor(240, var37 * var28),
                  ROW_TEXT
               );
               var41 += ROW_HEIGHT * var28;
               var42 += ROW_HEIGHT * var28;
            }

            boolean var44 = var28 <= 0.01F;

            for (TargetTrackerHud.MoluchClient var22 : this.rows.values()) {
               float var23 = var22.animation.get();
               if (!(var23 <= 0.01F) || var22.active) {
                  float var24 = ROW_ANIM_OFFSET - ROW_ANIM_OFFSET * var23;
                  DrawUtils.Shape.rect(
                     var32 + ROW_PADDING_X - var24, var41 + 2.0F * S, 2.0F * S, 5.0F * S, ColorUtils.replAlpha(var22.color, var37 * var23), 1.0F * S
                  );
                  var13.draw(var22.label, var32 + ROW_PADDING_X + 5.0F * S - var24, var41, ROW_TEXT, ColorUtils.replAlpha(var22.color, var37 * var23));
                  var22.time
                     .draw(
                        var13,
                        var32 + var24 - ROW_PADDING_X + this.widthAnim - var22.time.width(var13, ROW_TEXT),
                        var41,
                        ROW_TEXT,
                        ColorUtils.getColor(200, var37 * var23)
                     );
                  var44 = false;
                  var41 += ROW_HEIGHT * var23;
                  var42 += ROW_HEIGHT * var23;
               }
            }

            var1.size
               .set(
                  (float)ColorUtils.overCol((int)Math.max(this.widthAnim, MIN_W), (int)MIN_W, var12),
                  (float)ColorUtils.overCol((int)var14, (int)H, var12)
               );
         }
      }
   }

   private static String time(int var0) {
      return String.format("%d:%02d", var0 / 60, var0 % 60);
   }

   private static String roman(int var0) {
      return switch (var0) {
         case 1 -> "";
         case 2 -> " II";
         case 3 -> " III";
         case 4 -> " IV";
         case 5 -> " V";
         default -> " " + var0;
      };
   }

   @Environment(EnvType.CLIENT)
   static class MoluchClient {
      final AnimatedText time = new AnimatedText();
      final Animator animation = new Animator();
      boolean active;
      String label = "";
      int color;
   }
}

