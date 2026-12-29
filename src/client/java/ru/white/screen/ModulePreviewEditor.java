package ru.white.screen;

import ru.white.MoluchClient;
import ru.white.alt.AccountData;
import ru.white.lang.LanguageManager;
import ru.white.module.api.Module;
import ru.white.module.api.preview.ModulePreview;
import ru.white.module.api.preview.PreviewContext;
import ru.white.module.api.preview.PreviewSettings;
import ru.white.screen.editor.Rect;
import ru.white.utils.ClientEntityUtils;
import ru.white.utils.MinecraftAccessor;
import ru.white.utils.animation.Animator;
import ru.white.utils.animation.EasingFunctions;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.render.DrawUtils;
import ru.white.utils.render.font.FontRegistry;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

@Environment(EnvType.CLIENT)
public final class ModulePreviewEditor implements GuiEditor, MinecraftAccessor {
   private static final ModulePreviewEditor INSTANCE = new ModulePreviewEditor();
   private static final UUID DUMMY_UUID = UUID.fromString("32d0a964-137a-2c03-7cc9-df6700000101");
   private static final String DUMMY_NAME = "SKUIK_PREVIEW";
   private final UiWidgetState widgets = new UiWidgetState();
   private final ModuleSettingsPanel panel = new ModuleSettingsPanel();
   private final PreviewContext context = new PreviewContext();
   private final ClickButton saveButton = new ClickButton("Выйти и сохранить", true);
   private final ClickButton spawnButton = new ClickButton("Показать сейчас", false);
   private final Animator visibility = new Animator();
   private boolean active;
   private Module module;
   private ModulePreview preview;
   private boolean restoreEnabled;
   private RemotePlayer dummy;
   private long nextSpawnAt;
   private boolean freeCamera;
   private Rect freeCameraBounds = Rect.EMPTY;
   private boolean draggingCamera;
   private float lastCameraMouseX;
   private float lastCameraMouseY;
   private Vec3 frozenOrigin;
   private double frozenForwardX;
   private double frozenForwardZ;
   private float frozenFacingYaw;

   private ModulePreviewEditor() {
   }

   public static ModulePreviewEditor getInstance() {
      return INSTANCE;
   }

   @Override
   public boolean isActive() {
      return this.active;
   }

   public boolean isEditing(Module var1) {
      return this.active && this.module == var1;
   }

   public Module module() {
      return this.module;
   }

   public void open(Module var1) {
      if (var1 instanceof ModulePreview var2) {
         if (this.active) {
            this.deactivate();
         }

         this.active = true;
         this.module = var1;
         this.preview = var2;
         this.restoreEnabled = var1.isEnabled();
         if (!var1.isEnabled()) {
            var1.setEnabled(true, false);
         }

         this.context.reset();
         this.panel.reset();
         this.panel.unplace();
         this.setFreeCamera(false);
         this.updateAnchor();
         if (var2.previewNeedsDummy()) {
            this.spawnDummy();
         }

         this.context.setDummy(this.dummy);
         var2.previewStart(this.context);
         this.nextSpawnAt = System.currentTimeMillis() + 250L;
         this.visibility.set(0.0);
         this.visibility.run(1.0, 0.24F, EasingFunctions.EXPO_OUT);
      }
   }

   @Override
   public void saveAndExit() {
      if (this.active) {
         if (MoluchClient.get() != null && MoluchClient.get().configManager() != null) {
            MoluchClient.get().configManager().autoSave();
         }

         this.deactivate();
      }
   }

   @Override
   public void closeFromMenuRemoval() {
      this.saveAndExit();
   }

   private void deactivate() {
      if (this.preview != null) {
         this.preview.previewStop();
      }

      this.setFreeCamera(false);
      this.removeDummy();
      if (this.module != null && this.module.isEnabled() != this.restoreEnabled) {
         this.module.setEnabled(this.restoreEnabled, false);
      }

      this.panel.releaseDrag();
      this.panel.closePickers();
      this.active = false;
      this.module = null;
      this.preview = null;
      this.context.reset();
   }

   private void spawnDummy() {
      if (mc.level != null && mc.player != null) {
         this.removeDummy();
         RemotePlayer var1 = new RemotePlayer(mc.level, new GameProfile(DUMMY_UUID, "SKUIK_PREVIEW"));
         var1.setId(ClientEntityUtils.nextId(mc.level));
         Vec3 var2 = this.context.anchor();
         var1.snapTo(var2.x, var2.y, var2.z, this.facingYaw(), 0.0F);
         var1.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.NETHERITE_SWORD));
         var1.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
         var1.setHealth(20.0F);
         var1.setAbsorptionAmount(0.0F);
         mc.level.addEntity(var1);
         this.dummy = var1;
         this.context.setDummy(var1);
      }
   }

   private void removeDummy() {
      if (this.dummy != null) {
         this.dummy.discard();
         this.dummy = null;
      }

      this.context.setDummy(null);
   }

   private float facingYaw() {
      if (this.frozenOrigin != null) {
         return this.frozenFacingYaw;
      } else {
         return mc.player == null ? 0.0F : Mth.wrapDegrees(mc.player.getYRot() + 180.0F);
      }
   }

   private void updateAnchor() {
      if (this.module != null && this.preview != null && mc.player != null) {
         PreviewSettings var1 = this.preview.previewSettings();
         float var2 = var1.distance(4.0F);
         float var3 = var1.height(0.0F);
         Vec3 var4 = this.frozenOrigin != null ? this.frozenOrigin : mc.player.position();
         double var5;
         double var7;
         if (this.frozenOrigin != null) {
            var5 = this.frozenForwardX;
            var7 = this.frozenForwardZ;
         } else {
            double var9 = Math.toRadians((double)mc.player.getYRot());
            var5 = -Math.sin(var9);
            var7 = Math.cos(var9);
         }

         this.context.setDistance(var2);
         this.context.setHeight(var3);
         this.context.setAnchor(new Vec3(var4.x + var5 * (double)var2, var4.y + (double)var3, var4.z + var7 * (double)var2));
      }
   }

   private void setFreeCamera(boolean var1) {
      this.freeCamera = var1;
      this.draggingCamera = false;
      if (var1 && mc.player != null) {
         double var2 = Math.toRadians((double)mc.player.getYRot());
         this.frozenOrigin = mc.player.position();
         this.frozenForwardX = -Math.sin(var2);
         this.frozenForwardZ = Math.cos(var2);
         this.frozenFacingYaw = Mth.wrapDegrees(mc.player.getYRot() + 180.0F);
      } else {
         this.frozenOrigin = null;
      }
   }

   private void rotateCamera(float var1, float var2) {
      if (mc.player != null) {
         float var3 = (var1 - this.lastCameraMouseX) * 0.6F;
         float var4 = (var2 - this.lastCameraMouseY) * 0.6F;
         this.lastCameraMouseX = var1;
         this.lastCameraMouseY = var2;
         float var5 = mc.player.getYRot() + var3;
         float var6 = Mth.clamp(mc.player.getXRot() + var4, -90.0F, 90.0F);
         mc.player.setYRot(var5);
         mc.player.setXRot(var6);
         mc.player.yRotO = var5;
         mc.player.xRotO = var6;
         mc.player.setYHeadRot(var5);
      }
   }

   private void updatePreview() {
      if (this.active && this.preview != null) {
         if (mc.level != null && mc.player != null) {
            this.updateAnchor();
            if (this.preview.previewNeedsDummy()) {
               if (this.dummy == null || this.dummy.isRemoved()) {
                  this.spawnDummy();
               } else if (!this.preview.previewControlsDummy()) {
                  Vec3 var1 = this.context.anchor();
                  this.dummy.setPos(var1.x, var1.y, var1.z);
                  float var2 = this.facingYaw();
                  this.dummy.setYRot(var2);
                  this.dummy.setYBodyRot(var2);
                  this.dummy.setYHeadRot(var2);
                  this.dummy.setXRot(0.0F);
               }
            }

            this.preview.previewTick(this.context);
            if (this.preview.previewSettings().repeats()) {
               long var3 = System.currentTimeMillis();
               if (var3 >= this.nextSpawnAt) {
                  this.preview.previewSpawn(this.context);
                  this.context.nextPhase();
                  this.nextSpawnAt = var3 + Math.max(200L, this.preview.previewSettings().intervalMs());
               }
            }
         }
      }
   }

   @Override
   public void render(float var1, float var2, float var3, float var4, float var5) {
      if (this.active && this.module != null) {
         this.widgets.setMouse(var3, var4);
         this.updatePreview();
         this.panel.layout(this.module, this.module.getBigName(), var1 - 168.0F - 16.0F, 14.0F, var1, var2, this.widgets);
         boolean var6 = this.preview.previewSettings().repeats();
         this.layoutButtons(var1, var2, var6);
         this.saveButton.update(var3, var4);
         if (var6) {
            this.spawnButton.update(var3, var4);
         }

         this.visibility.update();
         float var7 = this.visibility.get() * var5;
         this.drawBand(0.0F, 0.0F, var1, 62.0F, var7, true);
         this.drawBand(0.0F, var2 - 62.0F, var1, 62.0F, var7, false);
         MoluchClient.get().render2D().flushAll();
         FontRegistry.sf_regular
            .drawCentered(
               LanguageManager.tr("Предпоказ") + " — " + this.module.getBigName(),
               var1 / 2.0F,
               16.0F,
               8.0F,
               ColorUtils.getColor(240, var7)
            );
         FontRegistry.sf_regular
            .drawCentered(
               LanguageManager.tr(
                  var6 ? "Эффект повторяется сам — крутите настройки справа" : "Эффект виден постоянно — крутите настройки справа"
               ),
               var1 / 2.0F,
               29.0F,
               6.0F,
               ColorUtils.getColor(255, var7 * 0.45F)
            );
         FontRegistry.sf_regular
            .drawCentered(
               LanguageManager.tr(
                     this.freeCamera ? "Тащите по пустому месту, чтобы осмотреться" : "Настройки предпоказа — в самом низу панели"
                  )
                  + "   •   "
                  + LanguageManager.tr("Esc — выйти"),
               var1 / 2.0F,
               39.0F,
               5.5F,
               ColorUtils.getColor(255, var7 * 0.3F)
            );
         this.widgets
            .drawToggleRow(
               this.freeCameraBounds, LanguageManager.tr("Свободная камера"), this.freeCamera, "preview:freecamera", var7
            );
         if (var6) {
            this.widgets.drawButton(this.spawnButton, var7);
         }

         this.widgets.drawButton(this.saveButton, var7);
         this.panel.draw(this.widgets, var7);
      }
   }

   private void drawBand(float var1, float var2, float var3, float var4, float var5, boolean var6) {
      int var7 = ColorUtils.getColor(0, 0.55F * var5);
      int var8 = ColorUtils.getColor(0, 0.0F);
      int var9 = var6 ? var7 : var8;
      int var10 = var6 ? var8 : var7;
      DrawUtils.Shape.gradientRect(var1, var2, var3, var4, new int[]{var9, var9, var10, var10}, 0.0F);
   }

   private void layoutButtons(float var1, float var2, boolean var3) {
      float var4 = 18.0F;
      float var5 = 120.0F;
      float var6 = 118.0F;
      float var7 = var2 - 30.0F;
      this.saveButton.set(var1 / 2.0F - var5 / 2.0F, var7, var5, var4);
      this.spawnButton.set(var1 / 2.0F - var6 / 2.0F, var7 - 24.0F, var6, var3 ? var4 : 0.0F);
      float var8 = var7 - 24.0F - (var3 ? 22.0F : 0.0F);
      this.freeCameraBounds = new Rect(var1 / 2.0F - 80.0F, var8, 160.0F, 13.0F);
   }

   @Override
   public boolean mouseClicked(float var1, float var2, int var3) {
      if (!this.active) {
         return false;
      } else if ((var3 == 0 || var3 == 1) && this.panel.handleClick(var1, var2, var3)) {
         return true;
      } else {
         if (var3 == 0) {
            if (this.freeCameraBounds.contains(var1, var2)) {
               this.setFreeCamera(!this.freeCamera);
            } else if (this.saveButton.contains(var1, var2)) {
               this.saveButton.press();
               this.saveAndExit();
            } else if (this.spawnButton.contains(var1, var2)) {
               this.spawnButton.press();
               this.spawnNow();
            }
         }

         return true;
      }
   }

   private boolean overControls(float var1, float var2) {
      return this.panel.bounds().contains(var1, var2)
         || this.freeCameraBounds.contains(var1, var2)
         || this.saveButton.contains(var1, var2)
         || this.spawnButton.contains(var1, var2);
   }

   private void spawnNow() {
      if (this.preview != null && mc.player != null) {
         if (this.preview.previewSettings().repeats()) {
            this.updateAnchor();
            this.preview.previewSpawn(this.context);
            this.context.nextPhase();
            this.nextSpawnAt = System.currentTimeMillis() + Math.max(200L, this.preview.previewSettings().intervalMs());
         }
      }
   }

   @Override
   public boolean mouseReleased(int var1) {
      if (!this.active) {
         return false;
      } else {
         if (var1 == 0) {
            this.panel.releaseDrag();
            this.draggingCamera = false;
         }

         return true;
      }
   }

   @Override
   public boolean mouseScrolled(float var1, float var2, double var3) {
      if (!this.active) {
         return false;
      } else {
         this.panel.handleScroll(var1, var2, var3);
         return true;
      }
   }

   @Override
   public void rawMouseButton(float var1, float var2, int var3, boolean var4) {
      if (this.active) {
         if (!var4) {
            if (var3 == 0) {
               this.panel.releaseDrag();
               this.draggingCamera = false;
            }
         } else {
            if (this.freeCamera && var3 == 0 && !this.overControls(var1, var2)) {
               this.draggingCamera = true;
               this.lastCameraMouseX = var1;
               this.lastCameraMouseY = var2;
            }
         }
      }
   }

   @Override
   public void rawMouseMoved(float var1, float var2) {
      if (this.active) {
         if (!this.panel.rawMouseMoved(var1, var2)) {
            if (this.draggingCamera) {
               this.rotateCamera(var1, var2);
            }
         }
      }
   }

   public Rect panelBounds() {
      return this.panel.bounds();
   }
}

