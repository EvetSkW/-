package ru.white.module.impl.render;

import ru.white.MoluchClient;
import ru.white.alt.AccountData;
import ru.white.manager.event_impl.RenderContextEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.ModuleRegistry;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.FloatSetting;
import ru.white.module.api.settings.GridSetting;
import ru.white.module.api.settings.impl.ButtonSetting;
import ru.white.module.api.settings.impl.ColorSetting;
import ru.white.module.api.settings.impl.ModeSetting;
import ru.white.screen.CrosshairEditor;
import ru.white.theme.ThemeColors;
import ru.white.utils.animation.Animator;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.render.DrawUtils;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.hit.HitResult.Type;

@ModuleInfoAnnotation(
   name = "Cross Hair",
   desc = "Кастомный прицел",
   category = ModuleCategory.RENDER
)
@Environment(EnvType.CLIENT)
public class CrosshairModule extends Module {
   public static final int GRID_SIZE = 21;
   public ButtonSetting openEditor = new ButtonSetting(this, "Редактор прицела", () -> {
      if (mc.currentScreen instanceof ClickGuiScreen var0) {
         var0.openCrosshairEditor();
      }
   }).setVisible(() -> this.isDrawing() && !this.isEditorOpen());
   public ModeSetting type = new ModeSetting(this, "Режим", "Кастомный", "Точка", "Кружочек");
   public final GridSetting grid = new GridSetting(this, "Рисунок", 21);
   public final FloatSetting pixelSize = new FloatSetting(
         this, "Размер пикселя", 1.0F, 0.5F, 4.0F, 0.5F
      )
      .setVisible(this::isEditorSettingVisible);
   public final BoolSetting pixelOutline = new BoolSetting(this, "Обводка рисунка", true)
      .setVisible(this::isEditorSettingVisible);
   public final ModeSetting pixelColorMode = new ModeSetting(this, "Цвет рисунка", "Тема", "Свой", "Градиент")
      .setVisible(this::isEditorSettingVisible);
   public final ColorSetting pixelTint = new ColorSetting(this, "Свой цвет", -1)
      .setVisible(() -> this.isEditorSettingVisible() && "Свой".equalsIgnoreCase(this.pixelColorMode.getValue()));
   public final ModeSetting gradientMode = new ModeSetting(this, "Режим градиента", "Статический", "Анимированный")
      .setVisible(() -> this.isEditorSettingVisible() && "Градиент".equalsIgnoreCase(this.pixelColorMode.getValue()));
   public final ColorSetting gradientColor1 = new ColorSetting(this, "Цвет градиента 1", -65536)
      .setVisible(() -> this.isEditorSettingVisible() && "Градиент".equalsIgnoreCase(this.pixelColorMode.getValue()));
   public final ColorSetting gradientColor2 = new ColorSetting(this, "Цвет градиента 2", -16776961)
      .setVisible(() -> this.isEditorSettingVisible() && "Градиент".equalsIgnoreCase(this.pixelColorMode.getValue()));
   public final FloatSetting gradientSpeed = new FloatSetting(
         this, "Скорость градиента", 1.0F, 0.1F, 4.0F, 0.1F
      )
      .setVisible(
         () -> this.isEditorSettingVisible()
               && "Градиент".equalsIgnoreCase(this.pixelColorMode.getValue())
               && "Анимированный".equalsIgnoreCase(this.gradientMode.getValue())
      );
   public final BoolSetting targetColorToggle = new BoolSetting(this, "Цвет при наведении", false)
      .setVisible(this::isEditorSettingVisible);
   public final ModeSetting targetColorMode = new ModeSetting(this, "Цвет сущности", "Тема", "Свой", "Градиент")
      .setVisible(() -> this.isEditorSettingVisible() && this.targetColorToggle.getValue());
   public final ColorSetting targetTint = new ColorSetting(this, "Свой цвет сущности", -65536)
      .setVisible(() -> this.isEditorSettingVisible() && this.targetColorToggle.getValue() && "Свой".equalsIgnoreCase(this.targetColorMode.getValue()));
   public final ModeSetting targetGradientMode = new ModeSetting(this, "Градиент сущности", "Статический", "Анимированный")
      .setVisible(() -> this.isEditorSettingVisible() && this.targetColorToggle.getValue() && "Градиент".equalsIgnoreCase(this.targetColorMode.getValue()));
   public final ColorSetting targetGradient1 = new ColorSetting(this, "Цвет сущности 1", -65536)
      .setVisible(() -> this.isEditorSettingVisible() && this.targetColorToggle.getValue() && "Градиент".equalsIgnoreCase(this.targetColorMode.getValue()));
   public final ColorSetting targetGradient2 = new ColorSetting(this, "Цвет сущности 2", -256)
      .setVisible(() -> this.isEditorSettingVisible() && this.targetColorToggle.getValue() && "Градиент".equalsIgnoreCase(this.targetColorMode.getValue()));
   public final FloatSetting targetGradientSpeed = new FloatSetting(
         this, "Скорость сущности", 1.0F, 0.1F, 4.0F, 0.1F
      )
      .setVisible(
         () -> this.isEditorSettingVisible()
               && this.targetColorToggle.getValue()
               && "Градиент".equalsIgnoreCase(this.targetColorMode.getValue())
               && "Анимированный".equalsIgnoreCase(this.targetGradientMode.getValue())
      );
   public final FloatSetting silaAnim = new FloatSetting(
         this, "Сила анимации при ударе", 5.0F, 0.0F, 10.0F, 1.0F
      )
      .setVisible(this::isEditorSettingVisible);
   public Animator animation = new Animator();

   public static CrosshairModule getInstance() {
      return ModuleRegistry.get(CrosshairModule.class);
   }

   public boolean isDrawing() {
      return this.type.is("Кастомный");
   }

   public boolean isEditorOpen() {
      return CrosshairEditor.getInstance() != null && CrosshairEditor.getInstance().isActive();
   }

   public boolean isEditorSettingVisible() {
      if (!this.isDrawing()) {
         return false;
      } else {
         boolean var1 = mc.currentScreen instanceof ClickGuiScreen && !this.isEditorOpen();
         return !var1;
      }
   }

   public float expandFor(float var1) {
      return this.silaAnim.getValue() * var1;
   }

   @PriorityAnnotation
   public void onRender(RenderContextEvent var1) {
      float var2 = 2.0F;
      float var3 = (float)mc.getWindow().getScaleFactor();
      float var4 = var2 / var3;
      int var5 = (int)((float)mc.getWindow().getScaledWidth() / var4);
      int var6 = (int)((float)mc.getWindow().getScaledHeight() / var4);
      float var7 = (float)(var5 / 2);
      float var8 = (float)(var6 / 2);
      if (this.type.is("Кастомный")) {
         this.animation.update();
         float var10 = 1.0F - mc.player.getAttackCooldownProgress(0.0F);
         this.animation.run((double)var10, 0.001F);
         this.drawPixelCrosshair(var7, var8, this.expandFor(this.animation.get()), 1.0F);
      } else {
         if (this.type.is("Кружочек")) {
            this.animation.update();
            float var9 = 1.0F - mc.player.getAttackCooldownProgress(0.0F);
            this.animation.run((double)var9, 0.01F);
            DrawUtils.Shape.roundedCircleProgress(
               var1.getDrawContext(),
               var7,
               var8,
               4.0F,
               1.0F,
               this.animation.get(),
               ThemeColors.getHudColor(),
               ColorUtils.getColor(0),
               ColorUtils.getColor(0)
            );
         }

         if (this.type.is("Точка")) {
            DrawUtils.Shape.gradientRect(
               var7 - 1.5F,
               var8 - 1.5F,
               3.0F,
               3.0F,
               new int[]{
                  ColorUtils.getColor(255), ColorUtils.getColor(255), ColorUtils.getColor(255), ColorUtils.getColor(255)
               },
               4.0F
            );
            DrawUtils.Shape.outline(var7 - 2.0F, var8 - 2.0F, 4.0F, 4.0F, 0.5F, ColorUtils.getColor(0), 4.0F);
         }
      }
   }

   public void drawPixelCrosshair(float var1, float var2, float var3, float var4) {
      if (!(var4 <= 0.01F)) {
         float var5 = Math.max(0.5F, this.pixelSize.getValue());
         int var6 = this.grid.center();
         if (this.pixelOutline.getValue()) {
            int var7 = ColorUtils.getColor(0, var4 * 0.85F);
            this.forEachPixel(
               var1,
               var2,
               var5,
               var6,
               var3,
               (var2x, var3x, var4x, var5x) -> DrawUtils.Shape.rect(var2x - 0.5F, var3x - 0.5F, var5 + 1.0F, var5 + 1.0F, var7)
            );
         }

         this.forEachPixel(var1, var2, var5, var6, var3, (var3x, var4x, var5x, var6x) -> {
            int var7x = this.resolvePixelColor(var5x, var6x, var4);
            DrawUtils.Shape.rect(var3x, var4x, var5, var5, var7x);
         });
      }
   }

   private void forEachPixel(
      float var1, float var2, float var3, int var4, float var5, CrosshairModule.MoluchClient var6
   ) {
      for (int var7 = 0; var7 < this.grid.size; var7++) {
         for (int var8 = 0; var8 < this.grid.size; var8++) {
            if (this.grid.get(var8, var7)) {
               int var9 = var8 - var4;
               int var10 = var7 - var4;
               float var11 = var1 + (float)var9 * var3 + Math.signum((float)var9) * var5 - var3 / 2.0F;
               float var12 = var2 + (float)var10 * var3 + Math.signum((float)var10) * var5 - var3 / 2.0F;
               var6.accept(var11, var12, var8, var7);
            }
         }
      }
   }

   public int resolvePixelColor(int var1, int var2, float var3) {
      boolean var4 = this.targetColorToggle.getValue() && mc.crosshairTarget != null && mc.crosshairTarget.getType() == Type.ENTITY;
      String var5 = var4 ? this.targetColorMode.getValue() : this.pixelColorMode.getValue();

      int var6 = switch (var5) {
         case "Свой" -> var4 ? this.targetTint.getValue() : this.pixelTint.getValue();
         case "Градиент" -> {
            float var9 = (float)(var1 + var2) / (float)Math.max(1, this.grid.size * 2 - 2);
            String var11 = var4 ? this.targetGradientMode.getValue() : this.gradientMode.getValue();
            float var10;
            if ("Анимированный".equalsIgnoreCase(var11)) {
               double var12 = (var4 ? this.targetGradientSpeed : this.gradientSpeed).getValue().doubleValue();
               double var14 = (double)System.currentTimeMillis() * var12 / 1000.0;
               var10 = (float)((Math.sin(((double)var9 + var14) * Math.PI * 2.0) + 1.0) / 2.0);
            } else {
               var10 = var9;
            }

            int var16 = var4 ? this.targetGradient1.getValue() : this.gradientColor1.getValue();
            int var13 = var4 ? this.targetGradient2.getValue() : this.gradientColor2.getValue();
            yield ColorUtils.interpolateColor(var16, var13, var10);
         }
         default -> ColorUtils.getClientColor1(1);
      };
      return ColorUtils.replAlpha(var6, var3);
   }

   public int resolvePixelColor(float var1) {
      return this.resolvePixelColor(this.grid.center(), this.grid.center(), var1);
   }

   @FunctionalInterface
   @Environment(EnvType.CLIENT)
   interface MoluchClient {
      void accept(float var1, float var2, int var3, int var4);
   }
}

