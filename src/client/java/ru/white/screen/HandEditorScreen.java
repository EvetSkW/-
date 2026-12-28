package ru.white.screen;

import ru.white.MoluchClient;
import ru.white.alt.AccountData;
import ru.white.lang.LanguageManager;
import ru.white.module.api.settings.FloatSetting;
import ru.white.module.impl.render.GlassHandsModule;
import ru.white.module.impl.render.HandsModule;
import ru.white.module.impl.render.SwingAnimationModule;
import ru.white.screen.editor.Rect;
import ru.white.utils.animation.Animator;
import ru.white.utils.animation.EasingFunctions;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.math.RenderMathUtils;
import ru.white.utils.render.DrawUtils;
import ru.white.utils.render.GlassHandsRenderer;
import ru.white.utils.render.font.FontRegistry;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix4f;
import org.joml.Vector4f;

@Environment(EnvType.CLIENT)
public final class HandEditorScreen implements GuiEditor {
   private static final HandEditorScreen INSTANCE = new HandEditorScreen();
   private static final long BOUNDS_TTL_MS = 250L;
   private static final long AUTO_SWING_INTERVAL_MS = 500L;
   private ItemStack rightPreviewStack;
   private ItemStack leftPreviewStack;
   private static final float[][] HAND_SAMPLE_POINTS = new float[][]{
      {-0.55F, -0.55F, -0.35F},
      {-0.55F, -0.55F, 0.35F},
      {-0.55F, 0.55F, -0.35F},
      {-0.55F, 0.55F, 0.35F},
      {0.55F, -0.55F, -0.35F},
      {0.55F, -0.55F, 0.35F},
      {0.55F, 0.55F, -0.35F},
      {0.55F, 0.55F, 0.35F}
   };
   private final HandEditorScreen.MoluchClient leftBounds = new HandEditorScreen.MoluchClient();
   private final HandEditorScreen.MoluchClient rightBounds = new HandEditorScreen.MoluchClient();
   private final Animator visibility = new Animator();
   private final Animator leftHover = new Animator();
   private final Animator rightHover = new Animator();
   private final ClickButton saveButton = new ClickButton("Выйти и сохранить", true);
   private final ClickButton resetAllButton = new ClickButton("Сбросить обе руки", false);
   private final ClickButton resetLeftButton = new ClickButton("Сбросить левую", false);
   private final ClickButton resetRightButton = new ClickButton("Сбросить правую", false);
   private boolean active;
   private HumanoidArm hoveredArm;
   private HumanoidArm draggingArm;
   private int draggingButton = -1;
   private boolean autoSwingPreview;
   private long nextAutoSwingAt;
   private float dragStartMouseX;
   private float dragStartMouseY;
   private float dragStartValueX;
   private float dragStartValueY;
   private float screenWidth;
   private float screenHeight;
   private Rect autoSwingBounds = Rect.EMPTY;
   private final UiWidgetState widgets = new UiWidgetState();
   private final ModuleSettingsPanel swingPanel = new ModuleSettingsPanel();
   private final ModuleSettingsPanel glassPanel = new ModuleSettingsPanel();

   private HandEditorScreen() {
   }

   public static HandEditorScreen getInstance() {
      return INSTANCE;
   }

   @Override
   public boolean isActive() {
      return this.active;
   }

   public ItemStack previewStackFor(HumanoidArm var1) {
      if (var1 == HumanoidArm.RIGHT) {
         if (this.rightPreviewStack == null) {
            this.rightPreviewStack = new ItemStack(Items.NETHERITE_SWORD);
         }

         return this.rightPreviewStack;
      } else {
         if (this.leftPreviewStack == null) {
            this.leftPreviewStack = new ItemStack(Items.TOTEM_OF_UNDYING);
         }

         return this.leftPreviewStack;
      }
   }

   public void open() {
      if (!this.active) {
         this.active = true;
         this.hoveredArm = null;
         this.draggingArm = null;
         this.draggingButton = -1;
         this.autoSwingPreview = false;
         this.nextAutoSwingAt = 0L;
         this.swingPanel.reset();
         this.glassPanel.reset();
         this.closePickers();
         this.leftBounds.invalidate();
         this.rightBounds.invalidate();
         this.visibility.set(0.0);
         this.visibility.run(1.0, 0.24F, EasingFunctions.EXPO_OUT);
         HandsModule var1 = HandsModule.get();
         if (var1 != null) {
            var1.setEditorActive(true);
         }
      }
   }

   @Override
   public void saveAndExit() {
      if (this.active) {
         if (ru.white.MoluchClient.get() != null && ru.white.MoluchClient.get().configManager() != null) {
            ru.white.MoluchClient.get().configManager().autoSave();
         }

         this.deactivate();
      }
   }

   @Override
   public void closeFromMenuRemoval() {
      if (this.active) {
         if (ru.white.MoluchClient.get() != null && ru.white.MoluchClient.get().configManager() != null) {
            ru.white.MoluchClient.get().configManager().autoSave();
         }

         this.deactivate();
      }
   }

   private void deactivate() {
      this.active = false;
      this.hoveredArm = null;
      this.draggingArm = null;
      this.draggingButton = -1;
      this.swingPanel.releaseDrag();
      this.glassPanel.releaseDrag();
      this.autoSwingPreview = false;
      this.nextAutoSwingAt = 0L;
      this.closePickers();
      HandsModule var1 = HandsModule.get();
      if (var1 != null) {
         var1.setEditorActive(false);
      }

      this.restoreGlassHandsRenderer();
   }

   private void closePickers() {
      GlassHandsModule var1 = GlassHandsModule.getInstance();
      if (var1 != null) {
         var1.tintColor.pickerOpen = false;
      }

      this.swingPanel.closePickers();
      this.glassPanel.closePickers();
   }

   @Override
   public void render(float var1, float var2, float var3, float var4, float var5) {
      if (this.active) {
         this.screenWidth = var1;
         this.screenHeight = var2;
         this.widgets.setMouse(var3, var4);
         this.layoutButtons(var1, var2);
         this.swingPanel.layout(SwingAnimationModule.get(), "Swing Animation", var1 - 168.0F - 16.0F, 14.0F, var1, var2, this.widgets);
         this.glassPanel.layout(GlassHandsModule.getInstance(), "GlassHands", 16.0F, 14.0F, var1, var2, this.widgets);
         this.updateAutoSwingPreview();
         this.visibility.update();
         float var6 = this.visibility.get() * var5;
         this.hoveredArm = this.draggingArm != null ? this.draggingArm : this.findHoveredArm(var3, var4);
         this.updateHover(this.leftHover, this.hoveredArm == HumanoidArm.LEFT);
         this.updateHover(this.rightHover, this.hoveredArm == HumanoidArm.RIGHT);
         this.saveButton.update(var3, var4);
         this.resetAllButton.update(var3, var4);
         this.resetLeftButton.update(var3, var4);
         this.resetRightButton.update(var3, var4);
         DrawUtils.Shape.rect(0.0F, 0.0F, var1, var2, ColorUtils.getColor(0, 0.3F * var6));
         ru.white.MoluchClient.get().render2D().flushAll();
         GlassHandsRenderer.getInstance().restoreHandsAfterOverlay();
         this.drawHeader(var1, var6);
         this.widgets.drawButton(this.resetLeftButton, var6);
         this.widgets.drawButton(this.resetRightButton, var6);
         this.widgets.drawButton(this.resetAllButton, var6);
         this.widgets.drawButton(this.saveButton, var6);
         this.widgets
            .drawToggleRow(
               this.autoSwingBounds, LanguageManager.tr("Авто-взмах правой руки"), this.autoSwingPreview, "editor:autoswing", var6
            );
         this.swingPanel.draw(this.widgets, var6);
         this.glassPanel.draw(this.widgets, var6);
      }
   }

   private void drawHeader(float var1, float var2) {
      ru.white.MoluchClient.get().render2D().flushAll();
      FontRegistry.sf_regular
         .drawCentered(LanguageManager.tr("Редактор рук"), var1 / 2.0F, 16.0F, 8.0F, ColorUtils.getColor(240, var2));
      FontRegistry.sf_regular
         .drawCentered(
            LanguageManager.tr("Наведите курсор на руку"), var1 / 2.0F, 29.0F, 6.0F, ColorUtils.getColor(255, var2 * 0.45F)
         );
      FontRegistry.sf_regular
         .drawCentered(
            LanguageManager.tr("ЛКМ / ПКМ + движение — переместить")
               + "   •   "
               + LanguageManager.tr("Колесо — изменить размер"),
            var1 / 2.0F,
            39.0F,
            5.5F,
            ColorUtils.getColor(255, var2 * 0.3F)
         );
   }

   private void layoutButtons(float var1, float var2) {
      float var3 = 18.0F;
      float var4 = 100.0F;
      float var5 = 120.0F;
      float var6 = 112.0F;
      float var7 = var2 - 30.0F;
      this.saveButton.set(var1 / 2.0F - var5 / 2.0F, var7, var5, var3);
      this.resetAllButton.set(var1 / 2.0F - var6 / 2.0F, var7 - 25.0F, var6, var3);
      this.resetLeftButton.set(20.0F, var7, var4, var3);
      this.resetRightButton.set(var1 - 20.0F - var4, var7, var4, var3);
      this.autoSwingBounds = new Rect(var1 / 2.0F - 80.0F, var7 - 52.0F, 160.0F, 13.0F);
   }

   @Override
   public boolean mouseClicked(float var1, float var2, int var3) {
      if (!this.active) {
         return false;
      } else if (var3 != 0 && var3 != 1 || !this.glassPanel.handleClick(var1, var2, var3) && !this.swingPanel.handleClick(var1, var2, var3)) {
         if (var3 == 0) {
            if (this.autoSwingBounds.contains(var1, var2)) {
               this.autoSwingPreview = !this.autoSwingPreview;
               this.nextAutoSwingAt = 0L;
               return true;
            } else {
               HandsModule var6 = HandsModule.get();
               if (this.saveButton.contains(var1, var2)) {
                  this.saveButton.press();
                  this.saveAndExit();
               } else if (var6 != null && this.resetAllButton.contains(var1, var2)) {
                  this.resetAllButton.press();
                  var6.resetAll();
               } else if (var6 != null && this.resetLeftButton.contains(var1, var2)) {
                  this.resetLeftButton.press();
                  var6.resetLeft();
               } else if (var6 != null && this.resetRightButton.contains(var1, var2)) {
                  this.resetRightButton.press();
                  var6.resetRight();
               } else {
                  HumanoidArm var5 = this.findDragArm(var1, var2);
                  if (var5 != null) {
                     this.beginDrag(var5, var1, var2, var3);
                  }
               }

               return true;
            }
         } else if (var3 != 1) {
            return true;
         } else if (this.isOverControls(var1, var2)) {
            return true;
         } else {
            HumanoidArm var4 = this.findDragArm(var1, var2);
            if (var4 != null) {
               this.beginDrag(var4, var1, var2, var3);
            }

            return true;
         }
      } else {
         return true;
      }
   }

   @Override
   public boolean mouseDragged(float var1, float var2) {
      return this.active;
   }

   @Override
   public boolean mouseReleased(int var1) {
      if (!this.active) {
         return false;
      } else {
         if (var1 == 0) {
            this.swingPanel.releaseDrag();
            this.glassPanel.releaseDrag();
         }

         if (var1 == this.draggingButton) {
            this.draggingArm = null;
            this.draggingButton = -1;
         }

         return true;
      }
   }

   @Override
   public boolean mouseScrolled(float var1, float var2, double var3) {
      if (!this.active) {
         return false;
      } else if (this.glassPanel.handleScroll(var1, var2, var3) || this.swingPanel.handleScroll(var1, var2, var3)) {
         return true;
      } else if (this.autoSwingBounds.contains(var1, var2)) {
         return true;
      } else {
         HumanoidArm var5 = this.findHoveredArm(var1, var2);
         HandsModule var6 = HandsModule.get();
         if (var5 != null && var6 != null && var3 != 0.0) {
            FloatSetting var7 = var5 == HumanoidArm.RIGHT ? var6.rScale : var6.lScale;
            float var8 = var3 > 0.0 ? 1.0F : -1.0F;
            float var9 = var7.getValue();
            float var10 = this.clampAndRound(var9 + var8 * var7.increment, var7);
            if (Math.abs(var10 - var9) < 1.0E-4F) {
               return true;
            } else {
               Rect var11 = this.boundsFor(var5).freshRect();
               Rect var12 = var11 != null ? var11 : this.controlRect(var5);
               float var13 = var10 / var9;
               float var14 = (1.0F - var13) * (var1 - var12.centerX());
               float var15 = (1.0F - var13) * (var2 - var12.centerY());
               FloatSetting var16 = var5 == HumanoidArm.RIGHT ? var6.rx : var6.lx;
               FloatSetting var17 = var5 == HumanoidArm.RIGHT ? var6.ry : var6.ly;
               float var18 = this.dragPixelsPerUnit();
               var16.set(Mth.clamp(var16.getValue() + var14 / var18, var16.min, var16.max));
               var17.set(Mth.clamp(var17.getValue() - var15 / var18, var17.min, var17.max));
               var7.set(var10);
               return true;
            }
         } else {
            return true;
         }
      }
   }

   @Override
   public void rawMouseButton(float var1, float var2, int var3, boolean var4) {
      if (this.active) {
         if (var3 == 0 || var3 == 1) {
            if (!var4) {
               if (var3 == 0) {
                  this.swingPanel.releaseDrag();
                  this.glassPanel.releaseDrag();
               }

               if (var3 == this.draggingButton) {
                  this.draggingArm = null;
                  this.draggingButton = -1;
               }
            } else if (!this.isOverControls(var1, var2)) {
               HumanoidArm var5 = this.findDragArm(var1, var2);
               if (var5 != null) {
                  this.beginDrag(var5, var1, var2, var3);
               }
            }
         }
      }
   }

   @Override
   public void rawMouseMoved(float var1, float var2) {
      if (!this.glassPanel.rawMouseMoved(var1, var2)) {
         if (!this.swingPanel.rawMouseMoved(var1, var2)) {
            this.applyDrag(var1, var2);
         }
      }
   }

   private void beginDrag(HumanoidArm var1, float var2, float var3, int var4) {
      HandsModule var5 = HandsModule.get();
      if (var5 != null) {
         this.draggingArm = var1;
         this.draggingButton = var4;
         this.dragStartMouseX = var2;
         this.dragStartMouseY = var3;
         this.dragStartValueX = var1 == HumanoidArm.RIGHT ? var5.rx.getValue() : var5.lx.getValue();
         this.dragStartValueY = var1 == HumanoidArm.RIGHT ? var5.ry.getValue() : var5.ly.getValue();
      }
   }

   private void applyDrag(float var1, float var2) {
      if (this.active && this.draggingArm != null) {
         HandsModule var3 = HandsModule.get();
         if (var3 != null) {
            float var4 = 1.0F / this.dragPixelsPerUnit();
            float var5 = this.dragStartValueX + (var1 - this.dragStartMouseX) * var4;
            float var6 = this.dragStartValueY - (var2 - this.dragStartMouseY) * var4;
            FloatSetting var7 = this.draggingArm == HumanoidArm.RIGHT ? var3.rx : var3.lx;
            FloatSetting var8 = this.draggingArm == HumanoidArm.RIGHT ? var3.ry : var3.ly;
            var7.set(Mth.clamp(var5, var7.min, var7.max));
            var8.set(Mth.clamp(var6, var8.min, var8.max));
         }
      }
   }

   private HumanoidArm findDragArm(float var1, float var2) {
      HumanoidArm var3 = this.findHoveredArm(var1, var2);
      if (var3 == null && var2 >= this.screenHeight * 0.32F) {
         var3 = var1 < this.screenWidth / 2.0F ? HumanoidArm.LEFT : HumanoidArm.RIGHT;
      }

      return var3;
   }

   private float clampAndRound(float var1, FloatSetting var2) {
      return Mth.clamp(RenderMathUtils.round(var1, var2.increment), var2.min, var2.max);
   }

   public boolean isAutoSwingPreview() {
      return this.active && this.autoSwingPreview;
   }

   private void updateAutoSwingPreview() {
      if (this.autoSwingPreview) {
         Minecraft var1 = Minecraft.getInstance();
         if (var1 != null && var1.player != null && !var1.player.isSwinging()) {
            long var2 = System.currentTimeMillis();
            if (var2 >= this.nextAutoSwingAt) {
               InteractionHand var4 = var1.player.getMainArm() == HumanoidArm.RIGHT ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
               var1.player.swing(var4, SwingAnimation.DEFAULT, false);
               this.nextAutoSwingAt = var2 + 500L;
            }
         }
      }
   }

   private HumanoidArm findHoveredArm(float var1, float var2) {
      if (!this.isOverControls(var1, var2) && !(this.screenWidth <= 0.0F) && !(this.screenHeight <= 0.0F)) {
         Rect var3 = this.controlRect(HumanoidArm.LEFT);
         Rect var4 = this.controlRect(HumanoidArm.RIGHT);
         boolean var5 = var3.contains(var1, var2);
         boolean var6 = var4.contains(var1, var2);
         if (var5 && var6) {
            float var7 = var3.distanceSquaredToCenter(var1, var2);
            float var8 = var4.distanceSquaredToCenter(var1, var2);
            return var7 <= var8 ? HumanoidArm.LEFT : HumanoidArm.RIGHT;
         } else if (var5) {
            return HumanoidArm.LEFT;
         } else if (var6) {
            return HumanoidArm.RIGHT;
         } else if (var2 >= this.screenHeight * 0.32F) {
            return var1 < this.screenWidth / 2.0F ? HumanoidArm.LEFT : HumanoidArm.RIGHT;
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   private Rect controlRect(HumanoidArm var1) {
      HandsModule var2 = HandsModule.get();
      float var3 = 0.0F;
      float var4 = 0.0F;
      float var5 = 1.0F;
      if (var2 != null) {
         var3 = var1 == HumanoidArm.RIGHT ? var2.rx.getValue() : var2.lx.getValue();
         var4 = var1 == HumanoidArm.RIGHT ? var2.ry.getValue() : var2.ly.getValue();
         var5 = var1 == HumanoidArm.RIGHT ? var2.rScale.getValue() : var2.lScale.getValue();
      }

      float var6 = this.dragPixelsPerUnit();
      float var7 = this.screenWidth * (var1 == HumanoidArm.LEFT ? 0.16F : 0.84F);
      float var8 = this.screenHeight * 0.78F;
      float var9 = Mth.clamp(Math.min(this.screenWidth, this.screenHeight) * 0.38F, 150.0F, 240.0F);
      float var10 = Mth.clamp(var9 * (0.88F + var5 * 0.12F), 145.0F, 275.0F);
      float var11 = var7 + var3 * var6;
      float var12 = var8 - var4 * var6;
      var11 = Mth.clamp(var11, var10 / 2.0F + 8.0F, this.screenWidth - var10 / 2.0F - 8.0F);
      var12 = Mth.clamp(var12, var10 / 2.0F + 52.0F, this.screenHeight - var10 / 2.0F - 54.0F);
      return new Rect(var11 - var10 / 2.0F, var12 - var10 / 2.0F, var10, var10);
   }

   private float dragPixelsPerUnit() {
      return Math.max(1.0F, this.screenHeight / 1.05F);
   }

   private boolean isOverControls(float var1, float var2) {
      return this.saveButton.contains(var1, var2)
         || this.resetAllButton.contains(var1, var2)
         || this.resetLeftButton.contains(var1, var2)
         || this.resetRightButton.contains(var1, var2)
         || this.autoSwingBounds.contains(var1, var2)
         || this.swingPanel.bounds().contains(var1, var2)
         || this.glassPanel.bounds().contains(var1, var2);
   }

   private void updateHover(Animator var1, boolean var2) {
      var1.update();
      var1.run(var2 ? 1.0 : 0.0, 0.18F, EasingFunctions.QUAD_OUT, true);
   }

   public void updateHandBounds(HumanoidArm var1, PoseStack var2) {
      if (this.active && var2 != null) {
         Minecraft var3 = Minecraft.getInstance();
         if (var3 != null && var3.gameRenderer != null && var3.getWindow() != null) {
            Matrix4f var4 = new Matrix4f(var2.last().pose());
            Matrix4f var5 = new Matrix4f(RenderSystem.getModelViewMatrixCopy());
            Matrix4f var6 = ru.white.utils.math.ProjectionUtils.getProjectionMatrix(70.0F);
            float var7 = (float)var3.getWindow().getWidth() / 2.0F;
            float var8 = (float)var3.getWindow().getHeight() / 2.0F;
            float var9 = Float.POSITIVE_INFINITY;
            float var10 = Float.POSITIVE_INFINITY;
            float var11 = Float.NEGATIVE_INFINITY;
            float var12 = Float.NEGATIVE_INFINITY;
            int var13 = 0;
            Vector4f var14 = new Vector4f();

            for (float[] var18 : HAND_SAMPLE_POINTS) {
               var14.set(var18[0], var18[1], var18[2], 1.0F);
               var14.mul(var4);
               var14.mul(var5);
               var14.mul(var6);
               if (!(var14.w() <= 0.001F) && Float.isFinite(var14.w())) {
                  float var19 = var14.x() / var14.w();
                  float var20 = var14.y() / var14.w();
                  if (Float.isFinite(var19) && Float.isFinite(var20)) {
                     float var21 = (var19 * 0.5F + 0.5F) * var7;
                     float var22 = (0.5F - var20 * 0.5F) * var8;
                     var9 = Math.min(var9, var21);
                     var10 = Math.min(var10, var22);
                     var11 = Math.max(var11, var21);
                     var12 = Math.max(var12, var22);
                     var13++;
                  }
               }
            }

            if (var13 >= 2) {
               float var23 = (var9 + var11) / 2.0F;
               float var24 = (var10 + var12) / 2.0F;
               float var25 = Mth.clamp(var11 - var9 + 34.0F, 76.0F, 260.0F);
               float var26 = Mth.clamp(var12 - var10 + 42.0F, 90.0F, 280.0F);
               if (Float.isFinite(var23) && Float.isFinite(var24)) {
                  this.boundsFor(var1).set(var23, var24, var25, var26);
               }
            }
         }
      }
   }

   public void captureBeforeHands() {
      if (this.active) {
         GlassHandsRenderer var1 = GlassHandsRenderer.getInstance();
         var1.setKeepHandsResult(true);
         GlassHandsModule var2 = GlassHandsModule.getInstance();
         if (var2 != null && var2.isEnabled()) {
            var1.setEnabled(true);
            var2.applyRendererSettings();
         } else {
            this.configureEditorOutline(var1);
         }

         var1.captureSceneBeforeHands();
      }
   }

   public void captureAfterHands() {
      if (this.active) {
         GlassHandsRenderer var1 = GlassHandsRenderer.getInstance();
         var1.captureSceneAfterHands();
         var1.renderGlassEffect();
      }
   }

   private void configureEditorOutline(GlassHandsRenderer var1) {
      var1.setEnabled(true);
      var1.setBlurEnabled(false);
      var1.setSaturation(1.0F);
      var1.setReflect(false);
      var1.setTintColor(0);
      var1.setTintIntensity(0.0F);
      var1.setIceIntensity(0.0F);
      var1.setSmokeAmount(0.0F);
      var1.setOutlineEnabled(true);
      var1.setOutlineGlowStrength(this.hoveredArm == null ? 12.0F : 20.0F);
      var1.setOutlineWidth(1);
      var1.setOutlineGlowMode(2);
      var1.setOutlineFillColor(0);
      var1.setOutlineColor(ColorUtils.getClientColor1(1));
      var1.setShimmerEnabled(true);
      var1.setShimmerWidth(0.045F);
      var1.setShimmerPeriodSec(2.8F);
   }

   private void restoreGlassHandsRenderer() {
      GlassHandsRenderer var1 = GlassHandsRenderer.getInstance();
      var1.setKeepHandsResult(false);
      GlassHandsModule var2 = GlassHandsModule.getInstance();
      if (var2 != null && var2.isEnabled()) {
         var1.setEnabled(true);
         var2.applyRendererSettings();
      } else {
         var1.setEnabled(false);
      }
   }

   private HandEditorScreen.MoluchClient boundsFor(HumanoidArm var1) {
      return var1 == HumanoidArm.RIGHT ? this.rightBounds : this.leftBounds;
   }

   @Environment(EnvType.CLIENT)
   static final class MoluchClient {
      private float centerX;
      private float centerY;
      private float width;
      private float height;
      private long updatedAt;

      void set(float var1, float var2, float var3, float var4) {
         this.centerX = var1;
         this.centerY = var2;
         this.width = var3;
         this.height = var4;
         this.updatedAt = System.currentTimeMillis();
      }

      void invalidate() {
         this.updatedAt = 0L;
      }

      Rect freshRect() {
         boolean var1 = this.updatedAt > 0L && System.currentTimeMillis() - this.updatedAt <= 250L;
         return var1
            ? new Rect(this.centerX - this.width / 2.0F, this.centerY - this.height / 2.0F, this.width, this.height)
            : null;
      }
   }
}

