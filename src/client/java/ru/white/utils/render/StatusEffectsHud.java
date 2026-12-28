package ru.white.utils.render;

import ru.white.MoluchClient;
import ru.white.alt.AccountData;
import ru.white.manager.event_impl.RenderContextEvent;
import ru.white.module.api.settings.HudElementSetting;
import ru.white.module.impl.render.HudSettingsModule;
import ru.white.utils.MinecraftAccessor;
import ru.white.utils.animation.AnimationEasing;
import ru.white.utils.animation.Animator;
import ru.white.utils.animation.EaseOutQuad;
import ru.white.utils.animation.EasingDirection;
import ru.white.utils.animation.EasingFunctions;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.math.TextFormatUtils;
import ru.white.utils.render.font.FontHelper;
import ru.white.utils.render.font.FontRegistry;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.util.Identifier;
import org.joml.Matrix3x2fStack;

@Environment(EnvType.CLIENT)
public class StatusEffectsHud implements MinecraftAccessor {
   private static float S = 1.0F;
   private static float H = 19.0F * S;
   private static float MIN_W = 44.0F * S;
   private static float RADIUS = 7.0F * S;
   private static float TITLE_TEXT = 7.0F * S;
   private static float TITLE_ICON = 5.0F * S;
   private static float ROW_TEXT = 6.5F * S;
   private static float ICON = 7.0F * S;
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
   private static float SEP_PADDING_X = 4.0F * S;
   private static float SEP_OFFSET_Y = 3.2F * S;
   private static float SCROLL_OFFSET_Y = 4.0F * S;
   private AnimationEasing animation1 = new EaseOutQuad(300, 1.0);
   private AnimationEasing animation2 = new EaseOutQuad(300, 1.0);
   private final Map<String, StatusEffectsHud.MoluchClient> displayedEffects = new LinkedHashMap<>();

   public void onRender(HudElementSetting var1, HudSettingsModule var2, RenderContextEvent var3) {
       Collection<StatusEffectInstance> var4 = mc.player.getStatusEffects();
      this.displayedEffects.values().forEach(var0 -> var0.active = false);
      S = HudSettingsModule.getInstance().scaleFor(var1) * var2.textScale();
      H = 19.0F * S;
      MIN_W = 76.0F * S;
      RADIUS = 7.0F * S;
      TITLE_TEXT = 7.0F * S;
      TITLE_ICON = 5.0F * S;
      ROW_TEXT = 6.5F * S;
      ICON = 7.0F * S;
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
      SEP_PADDING_X = 4.0F * S;
      SEP_OFFSET_Y = 3.2F * S;
      SCROLL_OFFSET_Y = 4.0F * S;

      for (StatusEffectInstance var6 : var4) {
         StatusEffectCategory var7 = ((StatusEffect)var6.getEffectType().value()).getCategory();
         if (this.shouldShow(var7, var2)) {
            String var8 = ((StatusEffect)var6.getEffectType().value()).getName().getString();
            int var9 = var6.getAmplifier() + 1;
            String var10 = this.getDurationString(var6);
            boolean var11 = var7 == StatusEffectCategory.HARMFUL;
            StatusEffectsHud.MoluchClient var12 = this.displayedEffects
               .computeIfAbsent(
                  var8, var5 -> new StatusEffectsHud.MoluchClient(var8, var10, var9, var11, var6.getDuration(), var6)
               );
            if (!var10.equals(var12.duration)) {
               var12.prevDuration = var12.duration;
               var12.duration = var10;
               var12.digitAnim.set(0.0);
               var12.digitAnim.run(1.0, 0.18, EasingFunctions.QUAD_OUT);
            }

            var12.durationTicks = var6.getDuration();
            var12.negative = var11;
            var12.effectInstance = var6;
            var12.active = true;
         }
      }

      boolean var32 = this.displayedEffects.isEmpty();
      if (var32 && !var1.hideWhenEmpty && mc.currentScreen instanceof ChatScreen) {
         var1.active = false;
      } else {
         float var33 = var1.position.x;
         float var34 = var1.position.y;
         boolean var35 = var32 && var1.hideWhenEmpty;
         this.animation1.setDirection(var35 ? EasingDirection.BACKWARDS : EasingDirection.FORWARDS);
         this.animation2.setDirection(EasingDirection.BACKWARDS);
         var1.active = !var35;
         float var36 = this.animation1.getOutput();
         if (!var35 || var36 != 0.0F) {
            float var37 = this.animation2.getOutput();
            FontHelper var38 = FontRegistry.sf_regular;
            List<StatusEffectsHud.MoluchClient> var39 = this.displayedEffects
               .values()
               .stream()
               .sorted(
                  Comparator.<StatusEffectsHud.MoluchClient>comparingInt(
                        var0 -> var0.name.length() + var0.duration.length()
                     )
                     .reversed()
               )
               .collect(Collectors.toList());
            float var13 = ROW_START_Y;
            float var14 = 0.0F;
            ArrayList var15 = new ArrayList();

            for (StatusEffectsHud.MoluchClient var17 : var39) {
               var17.animation.update();
               var17.animation.run(var17.active ? 1.0 : 0.0, 0.12F, EasingFunctions.QUAD_OUT);
               var17.digitAnim.update();
               float var18 = var17.animation.get();
               if (var18 <= 0.01F && !var17.active) {
                  var15.add(var17.name);
               } else {
                  float var19 = ROW_BASE_W + var38.getWidth(this.label(var17), ROW_TEXT) + var38.getWidth(var17.duration, ROW_TEXT) + ICON;
                  var14 = Math.max(var14, var19);
                  var13 += ROW_HEIGHT * var18;
               }
            }

            var14 = Math.max(var14, MIN_W);
            var13 = Math.max(var13, H);
            float var42 = var32 ? (var1.hideWhenEmpty ? var37 : 1.0F) : var36;
            HudPanelDrawer.draw(var33, var34, var14, var13, RADIUS, var42);
            DrawUtils.Shape.rect(
               var33 + 7.0F * S, var34 + 7.0F * S, 4.0F * S, 4.0F * S, ColorUtils.replAlpha(ColorUtils.client(), var42), 4.0F * S
            );
            var38.draw("Effects", var33 + 16.0F * S, var34 + TITLE_TEXT_Y, TITLE_TEXT, ColorUtils.multAlpha(ColorUtils.getColor(240), var42));
            float var43 = var34 + ROW_START_Y;
            float var44 = 0.0F;
            boolean var45 = true;

            for (StatusEffectsHud.MoluchClient var21 : var39) {
               float var22 = var21.animation.get();
               if (!(var22 <= 0.01F) || var21.active) {
                  int var23 = var21.effectInstance.getAmplifier() + 1;
                  boolean var24 = var21.negative;
                  int var25 = var24 ? ColorUtils.getColor(235, 70, 70, var36 * var22) : ColorUtils.getColor(240, var36 * var22);
                  int var26 = var24 ? ColorUtils.getColor(170, 55, 55, var36 * var22) : ColorUtils.getColor(150, var36 * var22);
                  int var27 = var24 ? ColorUtils.getColor(200, 60, 60, var36 * var22) : ColorUtils.getColor(200, var36 * var22);
                  String var28 = var21.name + (var23 > 1 ? " " + TextFormatUtils.getColor(var26) + var23 : "");
                  var38.drawFadingText(
                     var28,
                     var33 + ROW_PADDING_X,
                     var43,
                     Math.max(1.0F, var14 - ROW_PADDING_X * 2.0F - this.timeWidthSafe(var38, var21) - ICON - ICON_PADDING - 5.0F * S),
                     var25,
                     ROW_TEXT
                  );
                  String var29 = var21.duration;
                  float var30 = var38.getWidth(var29, ROW_TEXT);
                  float var31 = var33 + var14 - ROW_PADDING_X - var30 - ICON - ICON_PADDING;
                  DrawUtils.Shape.rect(
                     var31 - 3.0F * S, var43 - 1.5F * S, var30 + 6.0F * S, 9.5F * S, ColorUtils.getColor(255, 0.045F * var36 * var22), 4.75F * S
                  );
                  this.drawDuration(var38, var21, var31, var43 + 0.6F * S, ROW_TEXT, var27);
                  this.drawEffectIcon(var3, var21, var33 + var14 - ROW_PADDING_X - ICON, var43, var36 * var22);
                  var45 = false;
                  var43 += ROW_HEIGHT * var22;
                  var44 += ROW_HEIGHT * var22;
               }
            }

            var15.forEach(this.displayedEffects::remove);
            var1.size.set((float)ColorUtils.overCol((int)var14, (int)MIN_W, var37), (float)ColorUtils.overCol((int)var13, (int)H, var37));
         }
      }
   }

   private boolean shouldShow(StatusEffectCategory var1, HudSettingsModule var2) {
      if (var2.potionsEffectFilter.is("Негативные")) {
         return var1 == StatusEffectCategory.HARMFUL;
      } else {
         return var2.potionsEffectFilter.is("Позитивные") ? var1 != StatusEffectCategory.HARMFUL : true;
      }
   }

   private void drawDuration(
      FontHelper var1,
      StatusEffectsHud.MoluchClient var2,
      float var3,
      float var4,
      float var5,
      int var6
   ) {
      float var7 = var2.digitAnim.get();
      String var8 = var2.duration;
      String var9 = var2.prevDuration == null ? var8 : var2.prevDuration;
      float var10 = var3;

      for (int var11 = 0; var11 < var8.length(); var11++) {
         String var12 = var8.substring(var11, var11 + 1);
         int var13 = var9.length() - (var8.length() - var11);
         String var14 = var13 >= 0 && var13 < var9.length() ? var9.substring(var13, var13 + 1) : null;
         if (!(var7 >= 1.0F) && !var12.equals(var14)) {
            var1.draw(var12, var10, var4 + SCROLL_OFFSET_Y * (1.0F - var7), var5, ColorUtils.multAlpha(var6, var7));
            if (var14 != null) {
               var1.draw(var14, var10, var4 - SCROLL_OFFSET_Y * var7, var5, ColorUtils.multAlpha(var6, 1.0F - var7));
            }
         } else {
            var1.draw(var12, var10, var4, var5, var6);
         }

         var10 += var1.getWidth(var12, var5);
      }
   }

   private String label(StatusEffectsHud.MoluchClient var1) {
      int var2 = var1.effectInstance.getAmplifier() + 1;
      return var2 > 1 ? var1.name + " " + var2 : var1.name;
   }

   private float timeWidthSafe(FontHelper var1, StatusEffectsHud.MoluchClient var2) {
      return var1.getWidth(var2.duration == null ? "" : var2.duration, ROW_TEXT);
   }

   private void drawEffectIcon(
      RenderContextEvent var1, StatusEffectsHud.MoluchClient var2, float var3, float var4, float var5
   ) {
      Identifier var6 = InGameHud.getEffectTexture(var2.effectInstance.getEffectType());
      Matrix3x2fStack var7 = var1.getDrawContext().getMatrices();
      var7.pushMatrix();
      var7.translate(var3, var4);
      var7.scale(ICON / 12.0F, ICON / 12.0F);
      var1.getDrawContext().drawGuiTexture(RenderPipelines.GUI_TEXTURED, var6, 0, 0, 12, 12, ColorUtils.getColor(255, var5));
      var7.popMatrix();
   }

   private String getDurationString(StatusEffectInstance var1) {
      if (var1.isInfinite()) {
         return "∞";
      } else {
         int var2 = var1.getDuration() / 20;
         return String.format("%d:%02d", var2 / 60, var2 % 60);
      }
   }

   @Environment(EnvType.CLIENT)
   static class MoluchClient {
      String name;
      String duration;
      String prevDuration;
      final Animator digitAnim = new Animator();
      Animator animation;
      boolean active;
      boolean negative;
      int durationTicks;
      int lvl;
      StatusEffectInstance effectInstance;

      public MoluchClient(String var1, String var2, int var3, boolean var4, int var5, StatusEffectInstance var6) {
         this.name = var1;
         this.duration = var2;
         this.prevDuration = var2;
         this.lvl = var3;
         this.negative = var4;
         this.durationTicks = var5;
         this.animation = new Animator();
         this.active = true;
         this.effectInstance = var6;
      }
   }
}

