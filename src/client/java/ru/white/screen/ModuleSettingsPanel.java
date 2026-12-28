package ru.white.screen;

import ru.white.MoluchClient;
import ru.white.alt.AccountData;
import ru.white.lang.LanguageManager;
import ru.white.module.api.Module;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.FloatSetting;
import ru.white.module.api.settings.Setting;
import ru.white.module.api.settings.impl.ButtonSetting;
import ru.white.module.api.settings.impl.ColorSetting;
import ru.white.module.api.settings.impl.ModeSetting;
import ru.white.module.api.settings.impl.StringSetting;
import ru.white.screen.editor.Rect;
import ru.white.utils.animation.AnimationEasing;
import ru.white.utils.animation.EasingDirection;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.math.RenderMathUtils;
import ru.white.utils.render.DrawUtils;
import ru.white.utils.render.GlScissorStack;
import ru.white.utils.render.font.FontHelper;
import ru.white.utils.render.font.FontRegistry;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.MathHelper;

@Environment(EnvType.CLIENT)
public final class ModuleSettingsPanel {
   private Module module;
   private String title = "";
   private float x;
   private float y;
   private boolean placed;
   private Rect bounds = Rect.EMPTY;
   private Rect headerBounds = Rect.EMPTY;
   private Rect enableBounds = Rect.EMPTY;
   private final List<ModuleSettingsPanel.MoluchClient> rows = new ArrayList<>();
   private float scroll;
   private float scrollTarget;
   private float maxScroll;
   private float bottomInset = 82.0F;
   private boolean showEnableRow = true;
   private boolean draggingSelf;
   private float dragOffsetX;
   private float dragOffsetY;
   private FloatSetting draggingSlider;
   private Rect draggingSliderBounds = Rect.EMPTY;
   private ColorSetting draggingColor;
   private int draggingColorBar;
   private Rect draggingColorBounds = Rect.EMPTY;

   public Module module() {
      return this.module;
   }

   public Rect bounds() {
      return this.bounds;
   }

   public void setBottomInset(float var1) {
      this.bottomInset = var1;
   }

   public void setShowEnableRow(boolean var1) {
      this.showEnableRow = var1;
   }

   public void reset() {
      this.scroll = 0.0F;
      this.scrollTarget = 0.0F;
      this.releaseDrag();
      this.closePickers();
   }

   public void unplace() {
      this.placed = false;
   }

   public boolean isDragging() {
      return this.draggingSelf || this.draggingSlider != null || this.draggingColor != null;
   }

   public void releaseDrag() {
      this.draggingSelf = false;
      this.draggingSlider = null;
      this.draggingColor = null;
   }

   public void closePickers() {
      for (ModuleSettingsPanel.MoluchClient var2 : this.rows) {
         if (var2.setting instanceof ColorSetting var3) {
            var3.pickerOpen = false;
         }
      }

      this.draggingColor = null;
   }

   public void layout(
      Module var1,
      String var2,
      float var3,
      float var4,
      float var5,
      float var6,
      UiWidgetState var7
   ) {
      this.scroll = this.scroll + (this.scrollTarget - this.scroll) * 0.2F;
      this.rows.clear();
      this.module = var1;
      this.title = var2;
      if (var1 == null) {
         this.bounds = Rect.EMPTY;
         this.enableBounds = Rect.EMPTY;
         this.headerBounds = Rect.EMPTY;
      } else {
         if (!this.placed) {
            this.x = var3;
            this.y = var4;
            this.placed = true;
         }

         this.x = RenderMathUtils.clamp(this.x, 4.0F, Math.max(4.0F, var5 - 168.0F - 4.0F));
         this.y = RenderMathUtils.clamp(this.y, 4.0F, Math.max(4.0F, var6 - 16.0F - 30.0F));
         float var8 = this.x + 6.0F;
         float var9 = 156.0F;
         float var10 = this.y + 5.0F + 16.0F + 3.0F;
         this.headerBounds = new Rect(var8, this.y + 5.0F, var9, 16.0F);
         float var11 = var6 - this.bottomInset;
         float var12 = Math.max(60.0F, var11 - var10);
         float var13 = var10 - this.scroll;
         if (this.showEnableRow) {
            this.enableBounds = new Rect(var8, var13, var9, 13.0F);
            var13 += 16.0F;
         } else {
            this.enableBounds = Rect.EMPTY;
         }

         for (Setting var15 : var1.getSettings()) {
            boolean var16 = var15 instanceof BoolSetting
               || var15 instanceof FloatSetting
               || var15 instanceof ModeSetting
               || var15 instanceof ColorSetting
               || var15 instanceof ButtonSetting
               || var15 instanceof StringSetting;
            if (var16) {
               AnimationEasing var17 = var7.anim(var1.getName() + ":" + var15.getName() + ":vis");
                var17.setDirection((Boolean)var15.getVisible().get() ? EasingDirection.FORWARDS : EasingDirection.BACKWARDS);
               float var18 = var17.getOutput();
               if (!(var18 <= 0.01F)) {
                  ModuleSettingsPanel.MoluchClient var19 = new ModuleSettingsPanel.MoluchClient(
                     var15, var15.getName()
                  );
                  var19.vis = var18;
                  float var20 = 13.0F;
                  if (var15 instanceof FloatSetting) {
                     var20 = 20.0F;
                  } else if (var15 instanceof StringSetting) {
                     var20 = 11.0F;
                  } else if (var15 instanceof ModeSetting var21) {
                     var20 = 15.0F + this.chipsHeight(var21.values, var9 - 12.0F) + 2.0F;
                  } else if (var15 instanceof ColorSetting) {
                     ColorSetting var22 = (ColorSetting)var15;
                     if (var22.pickerOpen) {
                        var20 = 40.0F;
                     }
                  }

                  var19.bounds = new Rect(var8, var13, var9, var20);
                  if (var15 instanceof ModeSetting var25) {
                     this.layoutChips(var19, var25, var8 + 6.0F, var13 + 13.0F + 2.0F, var9 - 12.0F);
                  }

                  this.rows.add(var19);
                  var13 += (var20 + 3.0F) * var18;
               }
            }
         }

         float var23 = var13 + this.scroll - var10;
         this.maxScroll = Math.max(0.0F, var23 - var12);
         this.scrollTarget = RenderMathUtils.clamp(this.scrollTarget, 0.0F, this.maxScroll);
         float var24 = 24.0F + Math.min(var23, var12) + 5.0F;
         this.bounds = new Rect(this.x, this.y, 168.0F, var24);
      }
   }

   private void layoutChips(
      ModuleSettingsPanel.MoluchClient var1, ModeSetting var2, float var3, float var4, float var5
   ) {
      var1.chips.clear();
      FontHelper var6 = FontRegistry.sf_regular;
      float var7 = 0.0F;
      float var8 = 0.0F;

      for (String var10 : var2.values) {
         float var11 = var6.getWidth(LanguageManager.tr(var10), 5.5F) + 7.0F;
         if (var7 + var11 > var5 && var7 > 0.0F) {
            var7 = 0.0F;
            var8 += 10.5F;
         }

         var1.chips.add(new Rect(var3 + var7, var4 + var8, var11, 9.0F));
         var7 += var11 + 2.5F;
      }
   }

   private float chipsHeight(List<String> var1, float var2) {
      FontHelper var3 = FontRegistry.sf_regular;
      float var4 = 0.0F;
      float var5 = 0.0F;

      for (String var7 : var1) {
         float var8 = var3.getWidth(LanguageManager.tr(var7), 5.5F) + 7.0F;
         if (var4 + var8 > var2 && var4 > 0.0F) {
            var4 = 0.0F;
            var5 += 10.5F;
         }

         var4 += var8 + 2.5F;
      }

      return var5 + 9.0F;
   }

   public void draw(UiWidgetState var1, float var2) {
      if (this.module != null && !(this.bounds.width() <= 0.0F)) {
         Rect var3 = this.bounds;
         DrawUtils.Shape.glow(
            var3.x(), var3.y(), var3.width(), var3.height() - 0.5F, ColorUtils.getColor(0, 0.15F * var2), 8.0F, 15.0F, 1.0F
         );
         DrawUtils.Blur.blur(
            var3.x(),
            var3.y(),
            var3.width(),
            var3.height(),
            var2,
            8.0F,
            ColorUtils.multAlpha(ColorUtils.multDark(ColorUtils.background(), 0.6F), var2)
         );
         DrawUtils.Shape.outline(
            var3.x(), var3.y(), var3.width(), var3.height(), 0.5F, ColorUtils.replAlpha(ColorUtils.client(), var2 * 0.35F), 8.0F
         );
         Rect var4 = this.headerBounds;
         var1.drawRowBackground(var4, var1.rowHover(this.module.getName() + ":header", var4), var2);
         FontRegistry.category
            .draw("U", var4.x() + 6.0F, var4.y() + 5.2F, 6.5F, ColorUtils.multAlpha(ColorUtils.client(), var2));
         FontRegistry.sf_regular
            .draw(this.title, var4.x() + 17.0F, var4.y() + 4.4F, 6.5F, ColorUtils.getColor(200, var2));
         GlScissorStack.enable(var3.x(), var3.y() + 5.0F + 16.0F + 3.0F, var3.width(), var3.height() - 24.0F - 5.0F, 2.0F);
         if (this.showEnableRow) {
            var1.drawToggleRow(
               this.enableBounds, LanguageManager.tr("Вкл/Выкл"), this.module.isEnabled(), this.module.getName() + ":enabled", var2
            );
         }

         for (ModuleSettingsPanel.MoluchClient var6 : this.rows) {
            this.drawRow(var1, var6, var2);
         }

         GlScissorStack.disable();
      }
   }

   private void drawRow(
      UiWidgetState var1, ModuleSettingsPanel.MoluchClient var2, float var3
   ) {
      String var4 = this.module.getName() + ":" + var2.label;
      Setting var5 = var2.setting;
      Rect var6 = var2.bounds;
      float var7 = var3 * var2.vis;
      if (!(var7 <= 0.01F)) {
         if (var5 instanceof StringSetting) {
            FontHelper var39 = FontRegistry.sf_regular;
            String var43 = LanguageManager.tr(var2.label);
            float var47 = var39.getWidth(var43, 5.5F);
            var39.draw(var43, var6.x() + 2.0F, var6.y() + 4.0F, 5.5F, ColorUtils.replAlpha(ColorUtils.client(), var7 * 0.85F));
            DrawUtils.Shape.rect(
               var6.x() + var47 + 6.0F,
               var6.y() + 5.75F,
               Math.max(0.0F, var6.width() - var47 - 8.0F),
               0.5F,
               ColorUtils.getColor(255, var7 * 0.12F),
               0.25F
            );
         } else if (var5 instanceof BoolSetting var38) {
            var1.drawToggleRow(var6, LanguageManager.tr(var2.label), var38.getValue(), var4, var7);
         } else if (var5 instanceof FloatSetting var37) {
            float var42 = var1.rowHover(var4, var6);
            var1.drawRowBackground(var6, var42, var7);
            FontHelper var46 = FontRegistry.sf_regular;
            var46.draw(
               LanguageManager.tr(var2.label),
               var6.x() + 6.0F,
               var6.y() + 3.2F,
               6.0F,
               ColorUtils.getColor(255, var7 * (0.5F + 0.5F * var42))
            );
            String var50 = String.valueOf((double)Math.round((double)var37.getValue().floatValue() * 100.0) / 100.0);
            var46.draw(
               var50,
               var6.x() + var6.width() - 6.0F - var46.getWidth(var50, 5.5F),
               var6.y() + 3.5F,
               5.5F,
               ColorUtils.replAlpha(ColorUtils.client(), var7 * (0.6F + 0.4F * var42))
            );
            float var52 = var6.width() - 12.0F;
            float var54 = MathHelper.clamp((var37.getValue() - var37.min) / (var37.max - var37.min), 0.0F, 1.0F);
            float var56 = var1.smooth(var4 + ":pc", var54);
            DrawUtils.Shape.rect(
               var6.x() + 6.0F, var6.y() + 13.0F, var52, 2.5F, ColorUtils.getColor(0, var7 * 0.15F), 1.25F
            );
            DrawUtils.Shape.rect(
               var6.x() + 6.0F,
               var6.y() + 13.0F,
               var52 * var56,
               2.5F,
               ColorUtils.replAlpha(ColorUtils.client(), var7 * (0.5F + 0.5F * var42)),
               1.25F
            );
            DrawUtils.Shape.rect(
               var6.x() + 6.0F + var52 * var56 - 2.5F, var6.y() + 11.75F, 5.0F, 5.0F, ColorUtils.getColor((int)(200.0F + 55.0F * var42), var7), 5.0F
            );
            DrawUtils.Shape.rect(
               var6.x() + 6.0F + var52 * var56 - 1.75F,
               var6.y() + 12.5F,
               3.5F,
               3.5F,
               ColorUtils.replAlpha(ColorUtils.client(), var7 * (0.7F + 0.3F * var42)),
               5.0F
            );
         } else if (var5 instanceof ModeSetting var36) {
            float var41 = var1.rowHover(var4, var6);
            var1.drawRowBackground(var6, var41, var7);
            FontHelper var45 = FontRegistry.sf_regular;
            String var49 = LanguageManager.tr(var36.getValue());
            var45.drawFadingText(
               LanguageManager.tr(var2.label),
               var6.x() + 6.0F,
               var6.y() + 3.2F,
               var6.width() - var45.getWidth(var49, 5.5F) - 16.0F,
               ColorUtils.getColor(255, var7 * (0.5F + 0.5F * var41)),
               6.0F
            );
            var45.draw(
               var49,
               var6.x() + var6.width() - 6.0F - var45.getWidth(var49, 5.5F),
               var6.y() + 3.5F,
               5.5F,
               ColorUtils.replAlpha(ColorUtils.client(), var7 * (0.6F + 0.4F * var41))
            );

            for (int var51 = 0; var51 < var2.chips.size(); var51++) {
               Rect var53 = var2.chips.get(var51);
               String var55 = var36.values.get(var51);
               AnimationEasing var57 = var1.anim(var4 + ":chip:" + var55);
               var57.setDirection(var55.equals(var36.getValue()) ? EasingDirection.FORWARDS : EasingDirection.BACKWARDS);
               float var58 = var57.getOutput();
               DrawUtils.Shape.rect(
                  var53.x(),
                  var53.y(),
                  var53.width(),
                  var53.height(),
                  ColorUtils.overCol(
                     ColorUtils.getColor(0, 0.25F * var7),
                     ColorUtils.replAlpha(ColorUtils.client(), var7 * (0.5F + 0.5F * var41)),
                     var58
                  ),
                  2.5F
               );
               var45.drawCentered(
                  LanguageManager.tr(var55),
                  var53.centerX(),
                  var53.y() + 1.4F,
                  5.5F,
                  ColorUtils.getColor(255, var7 * (0.35F + 0.65F * var58) * (0.7F + 0.3F * var41))
               );
            }
         } else if (!(var5 instanceof ColorSetting var8)) {
            if (var5 instanceof ButtonSetting var35) {
               float var40 = var1.rowHover(var4, var6);
               var35.pressAnim.update();
               float var44 = var35.pressAnim.get();
               float var48 = Math.max(var40, var44);
               DrawUtils.Shape.glow(
                  var6.x(), var6.y(), var6.width(), var6.height(), ColorUtils.getColor(0, 0.06F * var7), 5.0F, 7.0F, 1.0F
               );
               DrawUtils.Shape.rect(
                  var6.x(),
                  var6.y(),
                  var6.width(),
                  var6.height(),
                  ColorUtils.overCol(
                     ColorUtils.getColor(40, 0.15F * var7), ColorUtils.replAlpha(ColorUtils.client(), 0.25F * var7), var48
                  ),
                  5.0F
               );
               DrawUtils.Shape.outline(
                  var6.x(), var6.y(), var6.width(), var6.height(), 0.5F, ColorUtils.replAlpha(ColorUtils.client(), var7 * var48), 4.0F
               );
               FontRegistry.sf_regular
                  .drawCentered(
                     LanguageManager.tr(var2.label),
                     var6.centerX(),
                     var6.y() + 3.2F,
                     6.0F,
                     ColorUtils.getColor(255, var7 * (0.5F + 0.5F * var40))
                  );
            }
         } else {
            float var9 = var1.rowHover(var4, var6);
            var1.drawRowBackground(var6, var9, var7);
            FontHelper var10 = FontRegistry.sf_regular;
            var10.drawFadingText(
               LanguageManager.tr(var2.label),
               var6.x() + 6.0F,
               var6.y() + 3.2F,
               var6.width() - 30.0F,
               ColorUtils.getColor(255, var7 * (0.5F + 0.5F * var9)),
               6.0F
            );
            int var11 = var8.getValue();
            int var12 = (int)var1.smooth(var4 + ":r", (float)(var11 >> 16 & 0xFF));
            int var13 = (int)var1.smooth(var4 + ":g", (float)(var11 >> 8 & 0xFF));
            int var14 = (int)var1.smooth(var4 + ":b", (float)(var11 & 0xFF));
            float var15 = var6.x() + var6.width() - 6.0F - 7.0F;
            float var16 = var6.y() + 3.0F;
            DrawUtils.Shape.rect(var15, var16, 7.0F, 7.0F, ColorUtils.getColor(var12, var13, var14, var7), 7.0F);
            DrawUtils.Shape.outline(
               var15 - 0.75F, var16 - 0.75F, 8.5F, 8.5F, 0.25F, ColorUtils.getColor(var12, var13, var14, var7 * (0.4F + 0.6F * var9)), 7.0F
            );
            DrawUtils.Shape.glow(
               var15, var16, 7.0F, 7.0F, ColorUtils.getColor(var12, var13, var14, 0.1F * var7), 7.0F, 6.0F, 1.0F
            );
            if (var8.pickerOpen) {
               float[] var17 = Color.RGBtoHSB(var11 >> 16 & 0xFF, var11 >> 8 & 0xFF, var11 & 0xFF, null);
               float var18 = var1.smooth(var4 + ":h", var17[0]);
               float var19 = var1.smooth(var4 + ":s", var17[1]);
               float var20 = var1.smooth(var4 + ":v", var17[2]);
               float[] var21 = new float[]{var18, var19, var20};
               float var22 = var6.x() + 6.0F;
               float var23 = var6.width() - 12.0F;
               byte var24 = 16;
               float var25 = var23 / (float)var24;

               for (int var26 = 0; var26 < 3; var26++) {
                  float var27 = var6.y() + 13.0F + 2.0F + (float)var26 * 10.0F;

                  for (int var28 = 0; var28 < var24; var28++) {
                     float var29 = (float)var28 / (float)var24;
                     float var30 = (float)(var28 + 1) / (float)var24;

                     int var31 = switch (var26) {
                        case 0 -> Color.HSBtoRGB(var29, 1.0F, 1.0F);
                        case 1 -> Color.HSBtoRGB(var18, var29, var20);
                        default -> Color.HSBtoRGB(var18, var19, var29);
                     };

                     int var32 = switch (var26) {
                        case 0 -> Color.HSBtoRGB(var30, 1.0F, 1.0F);
                        case 1 -> Color.HSBtoRGB(var18, var30, var20);
                        default -> Color.HSBtoRGB(var18, var19, var30);
                     };
                     int var33 = ColorUtils.replAlpha(var31, var7);
                     int var34 = ColorUtils.replAlpha(var32, var7);
                     DrawUtils.Shape.gradientRect(
                        var22 + (float)var28 * var25,
                        var27,
                        var25 + (var28 == var24 - 1 ? 0.0F : 0.5F),
                        3.5F,
                        new int[]{var33, var34, var34, var33},
                        var28 == 0 ? 2.0F : 0.0F,
                        var28 == var24 - 1 ? 2.0F : 0.0F,
                        var28 == var24 - 1 ? 2.0F : 0.0F,
                        var28 == 0 ? 2.0F : 0.0F
                     );
                  }

                  float var59 = var22 + var23 * var21[var26];
                  int var60 = var26 == 0 ? Color.HSBtoRGB(var18, 1.0F, 1.0F) : Color.HSBtoRGB(var18, var19, var20);
                  DrawUtils.Shape.rect(var59 - 2.5F, var27 - 0.75F, 5.0F, 5.0F, ColorUtils.getColor(255, var7), 5.0F);
                  DrawUtils.Shape.rect(var59 - 1.75F, var27, 3.5F, 3.5F, ColorUtils.replAlpha(var60, var7), 5.0F);
               }
            }
         }
      }
   }

   public boolean handleClick(float var1, float var2, int var3) {
      if (this.module != null && this.bounds.contains(var1, var2)) {
         if (this.headerBounds.contains(var1, var2)) {
            if (var3 == 0) {
               this.draggingSelf = true;
               this.dragOffsetX = var1 - this.x;
               this.dragOffsetY = var2 - this.y;
            }

            return true;
         } else if (this.showEnableRow && this.enableBounds.contains(var1, var2)) {
            if (var3 == 0) {
               this.module.setEnabled(!this.module.isEnabled(), false);
            }

            return true;
         } else {
            for (ModuleSettingsPanel.MoluchClient var5 : this.rows) {
               if (var5.bounds.contains(var1, var2)) {
                  Setting var6 = var5.setting;
                  if (var6 instanceof BoolSetting var7) {
                     if (var3 == 0) {
                        var7.set(!var7.getValue());
                     }
                  } else if (var6 instanceof FloatSetting var8) {
                     if (var3 == 0) {
                        this.draggingSlider = var8;
                        this.draggingSliderBounds = var5.bounds;
                        this.applySlider(var8, var5.bounds, var1);
                     }
                  } else if (var6 instanceof ModeSetting var9) {
                     if (var3 == 0) {
                        for (int var12 = 0; var12 < var5.chips.size(); var12++) {
                           if (var5.chips.get(var12).contains(var1, var2)) {
                              var9.set(var9.values.get(var12));
                              break;
                           }
                        }
                     }
                  } else if (var6 instanceof ColorSetting var10) {
                     if (var3 == 0) {
                        if (var2 <= var5.bounds.y() + 13.0F) {
                           var10.pickerOpen = !var10.pickerOpen;
                        } else if (var10.pickerOpen) {
                           for (int var14 = 0; var14 < 3; var14++) {
                              float var13 = var5.bounds.y() + 13.0F + 2.0F + (float)var14 * 10.0F;
                              if (RenderMathUtils.isHovered(var1, var2, var5.bounds.x() + 6.0F, var13 - 2.5F, var5.bounds.width() - 12.0F, 9.0F)) {
                                 this.draggingColor = var10;
                                 this.draggingColorBar = var14;
                                 this.draggingColorBounds = var5.bounds;
                                 this.applyColorDrag(var1);
                              }
                           }
                        }
                     }
                  } else if (var6 instanceof ButtonSetting var11 && var3 == 0) {
                     var11.press();
                  }

                  return true;
               }
            }

            return true;
         }
      } else {
         return false;
      }
   }

   public boolean handleScroll(float var1, float var2, double var3) {
      if (this.module != null && this.bounds.contains(var1, var2)) {
         this.scrollTarget = RenderMathUtils.clamp((float)((double)this.scrollTarget - var3 * 18.0), 0.0F, this.maxScroll);
         return true;
      } else {
         return false;
      }
   }

   public boolean rawMouseMoved(float var1, float var2) {
      if (this.draggingSelf) {
         this.x = var1 - this.dragOffsetX;
         this.y = var2 - this.dragOffsetY;
         return true;
      } else if (this.draggingSlider != null) {
         this.applySlider(this.draggingSlider, this.draggingSliderBounds, var1);
         return true;
      } else if (this.draggingColor != null) {
         this.applyColorDrag(var1);
         return true;
      } else {
         return false;
      }
   }

   private void applySlider(FloatSetting var1, Rect var2, float var3) {
      float var4 = var2.x() + 6.0F;
      float var5 = Math.max(1.0F, var2.width() - 12.0F);
      float var6 = MathHelper.clamp((var3 - var4) / var5, 0.0F, 1.0F);
      var1.set(MathHelper.clamp(RenderMathUtils.round(var1.min + (var1.max - var1.min) * var6, var1.increment), var1.min, var1.max));
   }

   private void applyColorDrag(float var1) {
      if (this.draggingColor != null) {
         int var2 = this.draggingColor.getValue();
         float[] var3 = Color.RGBtoHSB(var2 >> 16 & 0xFF, var2 >> 8 & 0xFF, var2 & 0xFF, null);
         float var4 = RenderMathUtils.clamp(
            (var1 - (this.draggingColorBounds.x() + 6.0F)) / Math.max(1.0F, this.draggingColorBounds.width() - 12.0F), 0.0F, 1.0F
         );
         float[] var5 = new float[]{var3[0], var3[1], var3[2]};
         var5[this.draggingColorBar] = var4;
         int var6 = Color.HSBtoRGB(var5[0], var5[1], var5[2]);
         this.draggingColor.set(var2 & 0xFF000000 | var6 & 16777215);
      }
   }

   @Environment(EnvType.CLIENT)
   static final class MoluchClient {
      final Setting<?> setting;
      final String label;
      final List<Rect> chips = new ArrayList<>();
      Rect bounds = Rect.EMPTY;
      float vis = 1.0F;

      MoluchClient(Setting<?> var1, String var2) {
         this.setting = var1;
         this.label = var2;
      }
   }
}

