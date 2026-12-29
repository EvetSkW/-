package ru.white.module.impl.render;

import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.ModuleRegistry;
import ru.white.module.api.settings.FloatSetting;
import ru.white.module.api.settings.impl.ButtonSetting;
import ru.white.module.api.settings.impl.StringSetting;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.world.entity.HumanoidArm;

@ModuleInfoAnnotation(
   name = "Hands",
   desc = "Положение и размер рук от первого лица",
   category = ModuleCategory.RENDER
)
@Environment(EnvType.CLIENT)
public class HandsModule extends Module {
   private boolean editorActive;
   private boolean restoreSwingAnimation;
   private boolean restoreGlassHands;
   public ButtonSetting openEditor = new ButtonSetting(this, "Редактор рук", () -> {
      if (mc.gui.screen() instanceof ClickGuiScreen var0) {
         var0.openHandsEditor();
      }
   });
   public StringSetting rightTitle = new StringSetting(this, "Правая рука");
   public FloatSetting rx = new FloatSetting(this, "Правая X", 0.0F, -2.0F, 2.0F, 0.05F);
   public FloatSetting ry = new FloatSetting(this, "Правая Y", 0.0F, -2.0F, 2.0F, 0.05F);
   public FloatSetting rz = new FloatSetting(this, "Правая Z", 0.0F, -2.0F, 2.0F, 0.05F);
   public FloatSetting rScale = new FloatSetting(this, "Правая размер", 1.0F, 0.1F, 3.0F, 0.05F);
   public ButtonSetting resetRightButton = new ButtonSetting(
      this, "Сбросить правую", this::resetRight
   );
   public StringSetting leftTitle = new StringSetting(this, "Левая рука");
   public FloatSetting lx = new FloatSetting(this, "Левая X", 0.0F, -2.0F, 2.0F, 0.05F);
   public FloatSetting ly = new FloatSetting(this, "Левая Y", 0.0F, -2.0F, 2.0F, 0.05F);
   public FloatSetting lz = new FloatSetting(this, "Левая Z", 0.0F, -2.0F, 2.0F, 0.05F);
   public FloatSetting lScale = new FloatSetting(this, "Левая размер", 1.0F, 0.1F, 3.0F, 0.05F);
   public ButtonSetting resetLeftButton = new ButtonSetting(
      this, "Сбросить левую", this::resetLeft
   );
   public ButtonSetting resetAllButton = new ButtonSetting(
      this, "Сбросить всё", this::resetAll
   );

   public static HandsModule get() {
      return ModuleRegistry.get(HandsModule.class);
   }

   @Override
   protected void onEnable() {
      SwingAnimationModule var1 = SwingAnimationModule.get();
      if (this.restoreSwingAnimation && var1 != null && !var1.isEnabled()) {
         var1.setEnabled(true, false);
      }

      GlassHandsModule var2 = GlassHandsModule.getInstance();
      if (this.restoreGlassHands && var2 != null && !var2.isEnabled()) {
         var2.setEnabled(true, false);
      }
   }

   @Override
   protected void onDisable() {
      SwingAnimationModule var1 = SwingAnimationModule.get();
      this.restoreSwingAnimation = var1 != null && var1.isEnabled();
      if (var1 != null && var1.isEnabled()) {
         var1.setEnabled(false, false);
      }

      GlassHandsModule var2 = GlassHandsModule.getInstance();
      this.restoreGlassHands = var2 != null && var2.isEnabled();
      if (var2 != null && var2.isEnabled()) {
         var2.setEnabled(false, false);
      }
   }

   public void applyHandTranslation(PoseStack var1, HumanoidArm var2) {
      if (this.shouldApplyTransforms()) {
         float var3 = var2 == HumanoidArm.RIGHT ? this.rx.getValue() : this.lx.getValue();
         float var4 = var2 == HumanoidArm.RIGHT ? this.ry.getValue() : this.ly.getValue();
         float var5 = var2 == HumanoidArm.RIGHT ? this.rz.getValue() : this.lz.getValue();
         var1.translate(var3, var4, var5);
      }
   }

   public void applyHandScale(PoseStack var1, HumanoidArm var2) {
      if (this.shouldApplyTransforms()) {
         float var3 = var2 == HumanoidArm.RIGHT ? this.rScale.getValue() : this.lScale.getValue();
         var1.scale(var3, var3, var3);
      }
   }

   public void applyEmptyHandAlignment(PoseStack var1, HumanoidArm var2) {
      if (this.shouldApplyTransforms()) {
         var1.translate(var2 == HumanoidArm.RIGHT ? -0.08F : 0.08F, 0.08F, 0.0F);
      }
   }

   public boolean shouldApplyTransforms() {
      return this.isEnabled() || this.editorActive;
   }

   public boolean isEditorActive() {
      return this.editorActive;
   }

   public void setEditorActive(boolean var1) {
      this.editorActive = var1;
   }

   public void resetRight() {
      this.rx.set(0.0F);
      this.ry.set(0.0F);
      this.rz.set(0.0F);
      this.rScale.set(1.0F);
   }

   public void resetLeft() {
      this.lx.set(0.0F);
      this.ly.set(0.0F);
      this.lz.set(0.0F);
      this.lScale.set(1.0F);
   }

   public void resetAll() {
      this.resetRight();
      this.resetLeft();
   }
}
