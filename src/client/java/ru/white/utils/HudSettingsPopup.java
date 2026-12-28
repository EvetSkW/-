package ru.white.utils;

import ru.white.MoluchClient;
import ru.white.alt.AccountData;
import ru.white.manager.event_impl.MouseButtonEvent;
import ru.white.manager.event_impl.MouseClickedEvent;
import ru.white.module.api.settings.HudElementSetting;
import ru.white.module.impl.render.ClickGuiModule;
import ru.white.module.impl.render.HudSettingsModule;
import ru.white.utils.animation.AnimationEasing;
import ru.white.utils.animation.EaseOutQuad;
import ru.white.utils.animation.EasingDirection;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.math.RenderMathUtils;
import ru.white.utils.render.DrawUtils;
import ru.white.utils.render.HudPanelDrawer;
import ru.white.utils.render.font.FontHelper;
import ru.white.utils.render.font.FontRegistry;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.util.math.MathHelper;
import org.joml.Vector2f;

@Environment(EnvType.CLIENT)
public final class HudSettingsPopup {
   private static final float WIDTH = 124.0F;
   private static final float HEADER_H = 15.0F;
   private static final float SLIDER_H = 17.0F;
   private static final float ROW_H = 13.0F;
   private static final float BUTTON_H = 13.0F;
   private static final float PAD = 6.0F;
   private static final float MIN_SCALE = 0.4F;
   private static final float MAX_SCALE = 1.6F;
   private static HudSettingsPopup active;
   private HudElementSetting bound;
   private boolean global;
   private String title = "";
   private final AnimationEasing openAnim = new EaseOutQuad(150, 1.0);
   private final Vector2f position = new Vector2f();
   private final HudSettingsPopup.MoluchClient bounds = new HudSettingsPopup.MoluchClient();
   private boolean draggingHeader;
   private float dragOffsetX;
   private float dragOffsetY;
   private boolean draggingScale;

   public HudSettingsPopup() {
      active = this;
   }

   public boolean isOpen() {
      return this.openAnim.getOutput() > 0.01F && (this.bound != null || this.global);
   }

   public static boolean blocksDrag(float var0, float var1) {
      HudSettingsPopup var2 = active;
      return var2 != null && var2.isOpen() && var2.bounds.contains(var0, var1);
   }

   public void open(HudElementSetting var1, String var2, float var3, float var4) {
      this.global = false;
      this.bound = var1;
      this.title = var2 != null && !var2.isBlank() ? var2 : var1.getName();
      this.position.set(0.0F, 0.0F);
      this.draggingHeader = false;
      this.draggingScale = false;
      this.openAnim.setDirection(EasingDirection.FORWARDS);
   }

   public void openGlobal(float var1, float var2) {
      this.global = true;
      this.bound = null;
      this.title = "Настройки HUD";
      this.position.set(0.0F, 0.0F);
      this.draggingHeader = false;
      this.draggingScale = false;
      this.openAnim.setDirection(EasingDirection.FORWARDS);
   }

   public void close() {
      this.openAnim.setDirection(EasingDirection.BACKWARDS);
      this.draggingHeader = false;
      this.draggingScale = false;
   }

   public void render() {
      if (this.bound != null || this.global) {
         this.openAnim.getOutput();
         float var1 = this.openAnim.getOutput();
         if (!(var1 <= 0.01F)) {
            int var2 = MinecraftAccessor.mc.getWindow().getScaleFactor();
            float var3 = (float)(MinecraftAccessor.mc.getWindow().getScaledWidth() * var2) / 2.0F;
            float var4 = (float)(MinecraftAccessor.mc.getWindow().getScaledHeight() * var2) / 2.0F;
            float var5 = (float)MinecraftAccessor.mc.mouse.getX() / 2.0F;
            float var6 = (float)MinecraftAccessor.mc.mouse.getY() / 2.0F;
            if (this.draggingScale) {
               if (this.global) {
                  this.applyGlobalScale(var5);
               } else {
                  this.applyScale(var5);
               }
            }

            float var7 = this.global ? 116.0F : 124.0F;
            boolean var8 = !this.global
               && (
                  this.bound == HudSettingsModule.getInstance().targetHudDrag
                     || this.bound == HudSettingsModule.getInstance().itemHud
                     || this.bound == HudSettingsModule.getInstance().notifications
               );
            int var9 = !this.global && this.bound == HudSettingsModule.getInstance().waterMark
               ? 7
               : (
                  !this.global && this.bound == HudSettingsModule.getInstance().targetHudDrag
                     ? 6
                     : (
                        !this.global && this.bound == HudSettingsModule.getInstance().potion
                           ? 1
                           : (!this.global && this.bound == HudSettingsModule.getInstance().totemCounter ? 1 : 0)
                     )
               );
            float var10 = this.global ? 72.0F : 38.0F + 13.0F * ((float)var9 + (var8 ? 1.0F : 2.0F)) + 13.0F + 12.0F;
            float var11 = Math.max(2.0F, var3 - var7 - 10.0F);
            float var12 = Math.max(2.0F, var4 - var10 - 10.0F);
            this.position.set(var11, var12);
            this.bounds.set(var11, var12, var7, var10);
            var12 += (1.0F - var1) * 5.0F;
            DrawUtils.Shape.glow(var11, var12, var7, var10, ColorUtils.getColor(0, 0.18F * var1), 10.0F, 12.0F, 1.0F);
            HudPanelDrawer.draw(var11, var12, var7, var10, 8.0F, var1);
            FontHelper var13 = FontRegistry.sf_regular;
            var13.draw(this.title, var11 + 6.0F, var12 + 4.6F, 6.0F, ColorUtils.replAlpha(ColorUtils.client(), var1));
            String var14 = this.global ? "общие" : "элемент";
            var13.draw(var14, var11 + var7 - 6.0F - var13.getWidth(var14, 3.8F), var12 + 5.8F, 3.8F, ColorUtils.getColor(140, var1));
            if (this.global) {
               this.renderGlobal(var13, var11, var12, var7, var1);
            } else {
               float var15 = var12 + 15.0F + 6.0F;
               if (this.rowHover(var11, var15, 124.0F, 17.0F)) {
                  DrawUtils.Shape.rect(
                     var11 + 2.0F, var15, 120.0F, 15.0F, ColorUtils.getColor(255, 0.035F * var1), 5.0F
                  );
               }

               var13.draw("Размер", var11 + 6.0F, var15 + 1.6F, 5.0F, ColorUtils.getColor(220, var1));
               String var16 = Math.round(this.bound.elementScale * 100.0F) + "%";
               var13.draw(
                  var16,
                  var11 + 124.0F - 6.0F - var13.getWidth(var16, 5.0F),
                  var15 + 1.6F,
                  5.0F,
                  ColorUtils.replAlpha(ColorUtils.client(), var1)
               );
               float var17 = 112.0F;
               float var18 = MathHelper.clamp((this.bound.elementScale - 0.4F) / 1.2F, 0.0F, 1.0F);
               float var19 = var15 + 11.0F;
               DrawUtils.Shape.rect(var11 + 6.0F, var19, var17, 2.5F, ColorUtils.getColor(0, 0.25F * var1), 1.25F);
               DrawUtils.Shape.rect(
                  var11 + 6.0F, var19, var17 * var18, 2.5F, ColorUtils.replAlpha(ColorUtils.client(), var1 * 0.9F), 1.25F
               );
               DrawUtils.Shape.rect(
                  var11 + 6.0F + var17 * var18 - 2.5F, var19 - 1.25F, 5.0F, 5.0F, ColorUtils.getColor(255, var1), 5.0F
               );
               float var20 = var15 + 17.0F;
               HudSettingsModule var21 = HudSettingsModule.getInstance();
               if (this.bound == var21.waterMark) {
                  this.drawToggle("FPS", var21.watermarkMetrics.getValue("FPS"), var11, var20, 124.0F, 13.0F, var1);
                  var20 += 13.0F;
                  this.drawToggle("PING", var21.watermarkMetrics.getValue("PING"), var11, var20, 124.0F, 13.0F, var1);
                  var20 += 13.0F;
                  this.drawToggle("BPS", var21.watermarkMetrics.getValue("BPS"), var11, var20, 124.0F, 13.0F, var1);
                  var20 += 13.0F;
                  this.drawToggle("TPS", var21.watermarkMetrics.getValue("TPS"), var11, var20, 124.0F, 13.0F, var1);
                  var20 += 13.0F;
                  this.drawToggle("Ник", var21.watermarkMetrics.getValue("NICK"), var11, var20, 124.0F, 13.0F, var1);
                  var20 += 13.0F;
                  this.drawToggle("Время", var21.watermarkMetrics.getValue("TIME"), var11, var20, 124.0F, 13.0F, var1);
                  var20 += 13.0F;
                  this.drawToggle("Иконки", var21.watermarkIcons.getValue(), var11, var20, 124.0F, 13.0F, var1);
                  var20 += 13.0F;
               } else if (this.bound == var21.targetHudDrag) {
                  this.drawToggle("Правая рука", var21.targetShowMainHand.getValue(), var11, var20, 124.0F, 13.0F, var1);
                  var20 += 13.0F;
                  this.drawToggle("Левая рука", var21.targetShowOffHand.getValue(), var11, var20, 124.0F, 13.0F, var1);
                  var20 += 13.0F;
                  this.drawToggle("Броня", var21.targetShowArmor.getValue(), var11, var20, 124.0F, 13.0F, var1);
                  var20 += 13.0F;
                  this.drawToggle("Золотая полоса сердец", var21.targetAbsorptionBar.getValue(), var11, var20, 124.0F, 13.0F, var1);
                  var20 += 13.0F;
                  this.drawToggle("Полоска прочности брони", var21.targetArmorDurabilityBar.getValue(), var11, var20, 124.0F, 13.0F, var1);
                  var20 += 13.0F;
                  this.drawColorModeSwitch(var13, var21, var11, var20, 124.0F, var1);
                  var20 += 13.0F;
               } else if (this.bound == var21.potion) {
                  this.drawPotionEffectSwitch(var13, var21, var11, var20, 124.0F, var1);
                  var20 += 13.0F;
               } else if (this.bound == var21.totemCounter) {
                  this.drawTotemModeSwitch(var13, var21, var11, var20, 124.0F, var1);
                  var20 += 13.0F;
               }

               if (!var8) {
                  this.drawToggle("Скрывать если нету значения", this.bound.hideWhenEmpty, var11, var20, 124.0F, 13.0F, var1);
                  var20 += 13.0F;
               }

               this.drawToggle("Закрепить", this.bound.locked, var11, var20, 124.0F, 13.0F, var1);
               var20 += 13.0F;
               float var22 = var20 + 6.0F;
               float var23 = 112.0F;
               DrawUtils.Shape.rect(
                  var11 + 6.0F,
                  var22,
                  var23,
                  13.0F,
                  ColorUtils.getColor(255, var1 * (this.rowHover(var11 + 6.0F, var22, var23, 13.0F) ? 0.1F : 0.05F)),
                  5.0F
               );
               FontRegistry.sf_regular
                  .drawCentered("Сбросить размер", var11 + 62.0F, var22 + 3.4F, 5.0F, ColorUtils.getColor(235, var1));
            }
         }
      }
   }

   public void render(DrawContext var1) {
      this.render();
   }

   private void renderGlobal(FontHelper var1, float var2, float var3, float var4, float var5) {
      HudSettingsModule var6 = HudSettingsModule.getInstance();
      ClickGuiModule var7 = ru.white.MoluchClient.get().moduleManager().get(ClickGuiModule.class);
      float var8 = var3 + 15.0F + 6.0F;
      this.drawHudEffectSwitch(var1, var7, var2, var8, var4, var5);
      var8 += 13.0F;
      String var9 = "Размер HUD: " + Math.round(var6.sizeHud.getValue() * 100.0F) + "%";
      if (this.rowHover(var2, var8, var4, 13.0F)) {
         DrawUtils.Shape.rect(var2 + 2.0F, var8, var4 - 4.0F, 12.0F, ColorUtils.getColor(255, 0.04F * var5), 5.0F);
      }

      var1.draw(var9, var2 + 6.0F, var8 + 2.2F, 5.0F, ColorUtils.getColor(220, var5));
      float var10 = var4 - 12.0F;
      float var11 = MathHelper.clamp((var6.sizeHud.getValue() - var6.sizeHud.min) / (var6.sizeHud.max - var6.sizeHud.min), 0.0F, 1.0F);
      DrawUtils.Shape.rect(var2 + 6.0F, var8 + 13.0F - 3.0F, var10, 2.5F, ColorUtils.getColor(0, 0.25F * var5), 1.25F);
      DrawUtils.Shape.rect(
         var2 + 6.0F, var8 + 13.0F - 3.0F, var10 * var11, 2.5F, ColorUtils.replAlpha(ColorUtils.client(), var5 * 0.9F), 1.25F
      );
      var8 += 13.0F;
      boolean var12 = var6.elementDrags().stream().filter(var1x -> !this.isAlwaysHidden(var1x)).allMatch(var0 -> var0.hideWhenEmpty);
      this.drawToggle("Скрывать пустые", var12, var2, var8, var4, 13.0F, var5);
   }

   private boolean rowHover(float var1, float var2, float var3, float var4) {
      float var5 = (float)MinecraftAccessor.mc.mouse.getX() / 2.0F;
      float var6 = (float)MinecraftAccessor.mc.mouse.getY() / 2.0F;
      return var1 <= var5 && var5 <= var1 + var3 && var2 <= var6 && var6 <= var2 + var4;
   }

   private void drawToggle(String var1, boolean var2, float var3, float var4, float var5, float var6, float var7) {
      FontHelper var8 = FontRegistry.sf_regular;
      if (this.rowHover(var3, var4, var5, var6)) {
         DrawUtils.Shape.rect(var3 + 2.0F, var4, var5 - 4.0F, var6 - 1.0F, ColorUtils.getColor(255, 0.04F * var7), 5.0F);
      }

      var8.draw(var1, var3 + 6.0F, var4 + 3.6F, 5.0F, ColorUtils.getColor(220, var7));
      float var9 = 14.0F;
      float var10 = 7.0F;
      float var11 = var3 + var5 - 6.0F - var9;
      float var12 = var4 + var6 / 2.0F - var10 / 2.0F;
      DrawUtils.Shape.rect(
         var11,
         var12,
         var9,
         var10,
         var2 ? ColorUtils.replAlpha(ColorUtils.client(), var7 * 0.8F) : ColorUtils.getColor(0, 0.35F * var7),
         3.5F
      );
      float var13 = var11 + 1.0F + (var9 - var10) * (var2 ? 1.0F : 0.0F);
      DrawUtils.Shape.rect(var13, var12 + 1.0F, var10 - 2.0F, var10 - 2.0F, ColorUtils.getColor(255, var7), 5.0F);
   }

   private void drawHudEffectSwitch(
      FontHelper var1, ClickGuiModule var2, float var3, float var4, float var5, float var6
   ) {
      float var7 = var3 + 6.0F;
      float var8 = var4 + 1.0F;
      float var9 = var5 - 12.0F;
      float var10 = 11.0F;
      float var11 = var9 / 2.0F;
      boolean var12 = var2 != null && var2.hudEffect.is("Искажение");
      DrawUtils.Shape.rect(var7, var8, var9, var10, ColorUtils.getColor(0, 0.28F * var6), 5.0F);
      DrawUtils.Shape.rect(
         var7 + (var12 ? var11 : 0.0F), var8, var11, var10, ColorUtils.replAlpha(ColorUtils.client(), 0.72F * var6), 5.0F
      );
      DrawUtils.Shape.outline(var7, var8, var9, var10, 0.4F, ColorUtils.getColor(255, 0.12F * var6), 5.0F);
      var1.drawCentered("Блюр", var7 + var11 / 2.0F, var8 + 3.0F, 5.0F, ColorUtils.getColor(255, var6 * (var12 ? 0.55F : 0.95F)));
      var1.drawCentered("Искажение", var7 + var11 + var11 / 2.0F, var8 + 3.0F, 5.0F, ColorUtils.getColor(255, var6 * (var12 ? 0.95F : 0.55F)));
   }

   private void drawPotionEffectSwitch(
      FontHelper var1, HudSettingsModule var2, float var3, float var4, float var5, float var6
   ) {
      String[] var7 = new String[]{"Все", "Негативные", "Позитивные"};
      float var8 = var3 + 6.0F;
      float var9 = var4 + 1.0F;
      float var10 = var5 - 12.0F;
      float var11 = 11.0F;
      float var12 = var10 / (float)var7.length;
      int var13 = var2.potionsEffectFilter.getIndex();
      DrawUtils.Shape.rect(var8, var9, var10, var11, ColorUtils.getColor(0, 0.28F * var6), 5.0F);
      DrawUtils.Shape.rect(
         var8 + (float)var13 * var12, var9, var12, var11, ColorUtils.replAlpha(ColorUtils.client(), 0.72F * var6), 5.0F
      );
      DrawUtils.Shape.outline(var8, var9, var10, var11, 0.4F, ColorUtils.getColor(255, 0.12F * var6), 5.0F);

      for (int var14 = 0; var14 < var7.length; var14++) {
         var1.drawCentered(
            var7[var14], var8 + var12 * ((float)var14 + 0.5F), var9 + 3.0F, 4.5F, ColorUtils.getColor(255, var6 * (var14 == var13 ? 0.95F : 0.55F))
         );
      }
   }

   private void drawTotemModeSwitch(
      FontHelper var1, HudSettingsModule var2, float var3, float var4, float var5, float var6
   ) {
      String[] var7 = new String[]{"Обычные", "Все"};
      float var8 = var3 + 6.0F;
      float var9 = var4 + 1.0F;
      float var10 = var5 - 12.0F;
      float var11 = 11.0F;
      float var12 = var10 / (float)var7.length;
      int var13 = var2.totemFilter.getIndex();
      DrawUtils.Shape.rect(var8, var9, var10, var11, ColorUtils.getColor(0, 0.28F * var6), 5.0F);
      DrawUtils.Shape.rect(
         var8 + (float)var13 * var12, var9, var12, var11, ColorUtils.replAlpha(ColorUtils.client(), 0.72F * var6), 5.0F
      );
      DrawUtils.Shape.outline(var8, var9, var10, var11, 0.4F, ColorUtils.getColor(255, 0.12F * var6), 5.0F);

      for (int var14 = 0; var14 < var7.length; var14++) {
         var1.drawCentered(
            var7[var14], var8 + var12 * ((float)var14 + 0.5F), var9 + 3.0F, 4.5F, ColorUtils.getColor(255, var6 * (var14 == var13 ? 0.95F : 0.55F))
         );
      }
   }

   private void drawColorModeSwitch(
      FontHelper var1, HudSettingsModule var2, float var3, float var4, float var5, float var6
   ) {
      String[] var7 = new String[]{"Тема", "Здоровье"};
      float var8 = var3 + 6.0F;
      float var9 = var4 + 1.0F;
      float var10 = var5 - 12.0F;
      float var11 = 11.0F;
      float var12 = var10 / (float)var7.length;
      int var13 = var2.targetHealthColor.getIndex();
      DrawUtils.Shape.rect(var8, var9, var10, var11, ColorUtils.getColor(0, 0.28F * var6), 5.0F);
      DrawUtils.Shape.rect(
         var8 + (float)var13 * var12, var9, var12, var11, ColorUtils.replAlpha(ColorUtils.client(), 0.72F * var6), 5.0F
      );
      DrawUtils.Shape.outline(var8, var9, var10, var11, 0.4F, ColorUtils.getColor(255, 0.12F * var6), 5.0F);

      for (int var14 = 0; var14 < var7.length; var14++) {
         var1.drawCentered(
            var7[var14], var8 + var12 * ((float)var14 + 0.5F), var9 + 3.0F, 4.5F, ColorUtils.getColor(255, var6 * (var14 == var13 ? 0.95F : 0.55F))
         );
      }
   }

   private void applyScale(float var1) {
      float var2 = RenderMathUtils.clamp((var1 - (this.position.x + 6.0F)) / Math.max(1.0F, 112.0F), 0.0F, 1.0F);
      float var3 = RenderMathUtils.round(0.4F + 1.2F * var2, 0.05F);
      this.bound.elementScale = MathHelper.clamp(var3, 0.4F, 1.6F);
   }

   private void applyGlobalScale(float var1) {
      HudSettingsModule var2 = HudSettingsModule.getInstance();
      float var3 = Math.max(1.0F, this.bounds.width - 12.0F);
      float var4 = MathHelper.clamp((var1 - (this.bounds.x + 6.0F)) / var3, 0.0F, 1.0F);
      float var5 = var2.sizeHud.min + (var2.sizeHud.max - var2.sizeHud.min) * var4;
      var2.sizeHud.set(RenderMathUtils.round(var5, var2.sizeHud.increment));
   }

   private boolean isAlwaysHidden(HudElementSetting var1) {
      HudSettingsModule var2 = HudSettingsModule.getInstance();
      return var1 == var2.targetHudDrag || var1 == var2.itemHud || var1 == var2.notifications;
   }

   public boolean onPress(MouseButtonEvent var1) {
      if (!(var1.getScreen() instanceof ChatScreen)) {
         return false;
      } else if (!this.isOpen()) {
         return false;
      } else {
         Vector2f var2 = this.hudMouse(var1.getMouseX(), var1.getMouseY());
         float var3 = this.bounds.x;
         float var4 = var2.y - this.bounds.y;
         if (!this.bounds.contains(var2.x, var2.y)) {
            this.close();
            return true;
         } else if (var1.getButton() != 0) {
            return true;
         } else if (this.global) {
            HudSettingsModule var24 = HudSettingsModule.getInstance();
            ClickGuiModule var25 = ru.white.MoluchClient.get().moduleManager().get(ClickGuiModule.class);
            if (var4 <= 15.0F) {
               return true;
            } else {
               float var26 = 21.0F;
               if (var4 < var26 + 13.0F) {
                  if (var25 != null) {
                     float var32 = this.bounds.x + this.bounds.width / 2.0F;
                     var25.hudEffect.set(var2.x < var32 ? "Блюр" : "Искажение");
                  }

                  return true;
               } else {
                  var26 += 13.0F;
                  if (var4 < var26 + 13.0F) {
                     this.draggingScale = true;
                     this.applyGlobalScale(var2.x);
                     return true;
                  } else {
                     var26 += 13.0F;
                     if (var4 < var26 + 13.0F) {
                        boolean var31 = !var24.elementDrags().stream().filter(var1x -> !this.isAlwaysHidden(var1x)).allMatch(var0 -> var0.hideWhenEmpty);
                        var24.elementDrags().stream().filter(var1x -> !this.isAlwaysHidden(var1x)).forEach(var1x -> var1x.hideWhenEmpty = var31);
                        return true;
                     } else {
                        return true;
                     }
                  }
               }
            }
         } else if (var4 <= 15.0F) {
            return true;
         } else {
            float var5 = 21.0F;
            boolean var6 = this.bound == HudSettingsModule.getInstance().targetHudDrag
               || this.bound == HudSettingsModule.getInstance().itemHud
               || this.bound == HudSettingsModule.getInstance().notifications;
            if (var4 < var5 + 17.0F) {
               this.draggingScale = true;
               this.applyScale(var2.x);
               return true;
            } else {
               var5 += 17.0F;
               HudSettingsModule var7 = HudSettingsModule.getInstance();
               if (this.bound == var7.waterMark) {
                  if (var4 < var5 + 13.0F) {
                     this.toggleMetric(var7, "FPS");
                     return true;
                  }

                  var5 += 13.0F;
                  if (var4 < var5 + 13.0F) {
                     this.toggleMetric(var7, "PING");
                     return true;
                  }

                  var5 += 13.0F;
                  if (var4 < var5 + 13.0F) {
                     this.toggleMetric(var7, "BPS");
                     return true;
                  }

                  var5 += 13.0F;
                  if (var4 < var5 + 13.0F) {
                     this.toggleMetric(var7, "TPS");
                     return true;
                  }

                  var5 += 13.0F;
                  if (var4 < var5 + 13.0F) {
                     this.toggleMetric(var7, "NICK");
                     return true;
                  }

                  var5 += 13.0F;
                  if (var4 < var5 + 13.0F) {
                     this.toggleMetric(var7, "TIME");
                     return true;
                  }

                  var5 += 13.0F;
                  if (var4 < var5 + 13.0F) {
                     var7.watermarkIcons.set(!var7.watermarkIcons.getValue());
                     return true;
                  }

                  var5 += 13.0F;
               } else if (this.bound == var7.targetHudDrag) {
                  if (var4 < var5 + 13.0F) {
                     var7.targetShowMainHand.set(!var7.targetShowMainHand.getValue());
                     return true;
                  }

                  var5 += 13.0F;
                  if (var4 < var5 + 13.0F) {
                     var7.targetShowOffHand.set(!var7.targetShowOffHand.getValue());
                     return true;
                  }

                  var5 += 13.0F;
                  if (var4 < var5 + 13.0F) {
                     var7.targetShowArmor.set(!var7.targetShowArmor.getValue());
                     return true;
                  }

                  var5 += 13.0F;
                  if (var4 < var5 + 13.0F) {
                     var7.targetAbsorptionBar.set(!var7.targetAbsorptionBar.getValue());
                     return true;
                  }

                  var5 += 13.0F;
                  if (var4 < var5 + 13.0F) {
                     var7.targetArmorDurabilityBar.set(!var7.targetArmorDurabilityBar.getValue());
                     return true;
                  }

                  var5 += 13.0F;
                  if (var4 < var5 + 13.0F) {
                     float var8 = this.bounds.x + this.bounds.width / 2.0F;
                     var7.targetHealthColor.set(var7.targetHealthColor.values.get(var2.x < var8 ? 0 : 1));
                     return true;
                  }

                  var5 += 13.0F;
               } else if (this.bound == var7.potion) {
                  if (var4 < var5 + 13.0F) {
                     float var29 = (this.bounds.width - 12.0F) / 3.0F;
                     int var9 = MathHelper.clamp((int)((var2.x - this.bounds.x - 6.0F) / var29), 0, 2);
                     var7.potionsEffectFilter.set(var7.potionsEffectFilter.values.get(var9));
                     return true;
                  }

                  var5 += 13.0F;
               } else if (this.bound == var7.totemCounter) {
                  if (var4 < var5 + 13.0F) {
                     float var30 = this.bounds.x + this.bounds.width / 2.0F;
                     var7.totemFilter.set(var7.totemFilter.values.get(var2.x < var30 ? 0 : 1));
                     return true;
                  }

                  var5 += 13.0F;
               }

               if (!var6 && var4 < var5 + 13.0F) {
                  this.bound.hideWhenEmpty = !this.bound.hideWhenEmpty;
                  return true;
               } else {
                  var5 += 13.0F;
                  if (var4 < var5 + 13.0F) {
                     this.bound.locked = !this.bound.locked;
                     return true;
                  } else {
                     var5 += 19.0F;
                     if (var4 < var5 + 13.0F) {
                        this.bound.elementScale = 1.0F;
                        this.bound.customSize.set(-1.0F, -1.0F);
                        this.bound.size.set(0.0F, 0.0F);
                        return true;
                     } else {
                        return true;
                     }
                  }
               }
            }
         }
      }
   }

   private void toggleMetric(HudSettingsModule var1, String var2) {
      var1.watermarkMetrics.get(var2).set(!var1.watermarkMetrics.getValue(var2));
   }

   public void onRelease(MouseClickedEvent var1) {
      if (var1.getButton() == 0) {
         this.draggingHeader = false;
         this.draggingScale = false;
      }
   }

   private Vector2f hudMouse(double var1, double var3) {
      float var5 = (float)MinecraftAccessor.mc.getWindow().getScaleFactor();
      return new Vector2f((float)(var1 * (double)var5 / 2.0), (float)(var3 * (double)var5 / 2.0));
   }

   @Environment(EnvType.CLIENT)
   static final class MoluchClient {
      float x;
      float y;
      float width;
      private float height;

      void set(float var1, float var2, float var3, float var4) {
         this.x = var1;
         this.y = var2;
         this.width = var3;
         this.height = var4;
      }

      boolean contains(float var1, float var2) {
         return var1 >= this.x && var2 >= this.y && var1 <= this.x + this.width && var2 <= this.y + this.height;
      }
   }
}

