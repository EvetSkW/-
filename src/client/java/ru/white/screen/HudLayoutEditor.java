package ru.white.screen;

import ru.white.MoluchClient;
import ru.white.alt.AccountData;
import ru.white.manager.event_impl.MouseButtonEvent;
import ru.white.manager.event_impl.MouseClickedEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.settings.HudElementSetting;
import ru.white.module.api.settings.Setting;
import ru.white.utils.HudScreenAccessor;
import ru.white.utils.HudSettingsPopup;
import ru.white.utils.MinecraftAccessor;
import ru.white.utils.animation.Animator;
import ru.white.utils.animation.EasingFunctions;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.render.DrawUtils;
import ru.white.utils.render.font.FontRegistry;
import ru.white.utils.taskript.ScriptSequencer;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screens.ChatScreen;
import org.joml.Matrix3x2f;
import org.joml.Vector2f;

@Environment(EnvType.CLIENT)
public class HudLayoutEditor extends HudScreenAccessor implements MinecraftAccessor {
   private HudElementSetting selected;
   private boolean resizing;
   private final Vector2f resizeStartMouse = new Vector2f();
   private final Vector2f resizeStartSize = new Vector2f();
   private final Vector2f offset = new Vector2f();
   private final List<Module> modules = new CopyOnWriteArrayList<>();
   public static List<HudLayoutEditor.iiliilliliilliliilliliillilliililliililiililli> lines = new CopyOnWriteArrayList<>();
   private final ScriptSequencer script = new ScriptSequencer();
   private static final float GRID = 8.0F;
   private static final float SNAP = 5.0F;
   private final List<Float> guidesV = new CopyOnWriteArrayList<>();
   private final List<Float> guidesH = new CopyOnWriteArrayList<>();
   private final Animator gridAnim = new Animator();
   private final Animator guideVAlpha = new Animator();
   private final Animator guideHAlpha = new Animator();
   private final Animator guideVPos = new Animator();
   private final Animator guideHPos = new Animator();

   public void post(Matrix3x2f var1) {
      this.script.update();
      Window var2 = mc.getWindow();
      float var3 = 2.0F;
      float var4 = (float)mc.getWindow().getGuiScale();
      float var5 = var3 / var4;
      int var6 = (int)((float)mc.getWindow().getGuiScaledWidth() / var5);
      int var7 = (int)((float)mc.getWindow().getGuiScaledHeight() / var5);
      boolean var8 = mc.gui.screen() instanceof ChatScreen;
      if (!var8) {
         this.selected = null;
      }

      this.initModules();
      this.handleAnimation();
      boolean var9 = var8 && this.selected != null && this.selected.active;
      this.gridAnim.update();
      this.gridAnim.run(var9 ? 1.0 : 0.0, 0.25, EasingFunctions.SINE_OUT, true);
      if (this.gridAnim.get() > 0.01F) {
         this.drawGrid(var6, var7, this.gridAnim.get());
      }

      this.guidesV.clear();
      this.guidesH.clear();
      boolean var10 = InputConstants.isKeyDown(InputConstants.KEY_LALT) || InputConstants.isKeyDown(InputConstants.KEY_RALT);
      if (this.selected != null && this.selected.active) {
         float var11 = (float)(mc.mouseHandler.xpos() / 2.0);
         float var12 = (float)(mc.mouseHandler.ypos() / 2.0);
         if (this.resizing) {
            this.selected.size.x = Math.max(24.0F, this.resizeStartSize.x + var11 - this.resizeStartMouse.x);
            this.selected.size.y = Math.max(14.0F, this.resizeStartSize.y + var12 - this.resizeStartMouse.y);
            this.selected.customSize.set(this.selected.size);
            this.selected.targetPosition.set(this.selected.position);
            return;
         }

         float var13 = var11 + this.offset.x;
         float var14 = var12 + this.offset.y;
         if (!this.selected.lockX) {
            this.selected.targetPosition.x = var13;
         }

         this.selected.targetPosition.y = var14;
         lines.clear();
         if (!var10) {
            this.applySnapping();
         }

         this.handleDrags(var6, var7);
      }

      if (this.gridAnim.get() > 0.01F) {
         String var15 = "ALT - свободное перемещение";
         FontRegistry.sf_bold
            .draw(
               var15,
               (float)var6 / 2.0F - FontRegistry.sf_bold.getWidth(var15, 15.0F) / 2.0F,
               (float)var7 / 2.0F + 120.0F,
               15.0F,
               ColorUtils.getColor(255, 0.3F * this.gridAnim.get())
            );
      }

      this.updateGuideAnimations();
      this.drawGuides(var6, var7, this.gridAnim.get());
      if (this.selected != null && this.selected.active) {
         float var16 = this.selected.position.x + this.selected.size.x - 5.0F;
         float var17 = this.selected.position.y + this.selected.size.y - 5.0F;
         DrawUtils.Shape.rect(
            var16, var17, 6.0F, 6.0F, ColorUtils.getColor(255, 120, 200, (int)(210.0F * this.gridAnim.get())), 2.0F
         );
      }
   }

   private void updateGuideAnimations() {
      boolean var1 = !this.guidesV.isEmpty();
      boolean var2 = !this.guidesH.isEmpty();
      this.guideVAlpha.update();
      this.guideHAlpha.update();
      this.guideVPos.update();
      this.guideHPos.update();
      if (var1) {
         float var3 = this.guidesV.get(0);
         if (this.guideVAlpha.get() <= 0.01F) {
            this.guideVPos.set((double)var3);
         } else {
            this.guideVPos.run((double)var3, 0.15, EasingFunctions.BACK_OUT, true);
         }
      }

      if (var2) {
         float var4 = this.guidesH.get(0);
         if (this.guideHAlpha.get() <= 0.01F) {
            this.guideHPos.set((double)var4);
         } else {
            this.guideHPos.run((double)var4, 0.15, EasingFunctions.BACK_OUT, true);
         }
      }

      this.guideVAlpha.run(var1 ? 1.0 : 0.0, 0.2, EasingFunctions.SINE_OUT, true);
      this.guideHAlpha.run(var2 ? 1.0 : 0.0, 0.2, EasingFunctions.SINE_OUT, true);
   }

   private void drawGrid(int var1, int var2, float var3) {
      int var4 = ColorUtils.getColor(255, 255, 255, (int)(16.0F * var3));
      int var5 = ColorUtils.getColor(255, 255, 255, (int)(34.0F * var3));
      int var6 = 0;

      for (float var7 = 0.0F; var7 <= (float)var1; var6++) {
         DrawUtils.Shape.rect(var7, 0.0F, 0.5F, (float)var2, var6 % 5 == 0 ? var5 : var4);
         var7 += 8.0F;
      }

      var6 = 0;

      for (float var9 = 0.0F; var9 <= (float)var2; var6++) {
         DrawUtils.Shape.rect(0.0F, var9, (float)var1, 0.5F, var6 % 5 == 0 ? var5 : var4);
         var9 += 8.0F;
      }

      int var10 = ColorUtils.getColor(255, 120, 170, (int)(70.0F * var3));
      DrawUtils.Shape.rect((float)var1 / 2.0F, 0.0F, 0.6F, (float)var2, var10);
      DrawUtils.Shape.rect(0.0F, (float)var2 / 2.0F, (float)var1, 0.6F, var10);
   }

   private void drawGuides(int var1, int var2, float var3) {
      if (!(var3 <= 0.01F)) {
         float var4 = this.guideVAlpha.get() * var3;
         float var5 = this.guideHAlpha.get() * var3;
         if (var4 > 0.01F) {
            int var6 = ColorUtils.getColor(255, 120, 200, (int)(200.0F * var4));
            DrawUtils.Shape.rect(this.guideVPos.get() - 0.3F, 0.0F, 0.6F, (float)var2, var6);
         }

         if (var5 > 0.01F) {
            int var7 = ColorUtils.getColor(255, 120, 200, (int)(200.0F * var5));
            DrawUtils.Shape.rect(0.0F, this.guideHPos.get() - 0.3F, (float)var1, 0.6F, var7);
         }
      }
   }

   private void applySnapping() {
      float var1 = this.selected.targetPosition.x;
      float var2 = this.selected.targetPosition.y;
      float var3 = this.selected.size.x;
      float var4 = this.selected.size.y;
      float[] var5 = new float[]{var1, var1 + var3 / 2.0F, var1 + var3};
      float[] var6 = new float[]{var2, var2 + var4 / 2.0F, var2 + var4};
      Float var7 = null;
      float var8 = 5.0F;
      float var9 = 0.0F;
      Float var10 = null;
      float var11 = 5.0F;
      float var12 = 0.0F;

      for (Module var14 : this.modules) {
         for (Setting var16 : var14.getSettings()) {
            if (var16 instanceof HudElementSetting var17 && var17 != this.selected && var17.active) {
               float[] var18 = new float[]{var17.position.x, var17.position.x + var17.size.x / 2.0F, var17.position.x + var17.size.x};
               float[] var19 = new float[]{var17.position.y, var17.position.y + var17.size.y / 2.0F, var17.position.y + var17.size.y};

               for (float var23 : var18) {
                  for (float var27 : var5) {
                     float var28 = Math.abs(var27 - var23);
                     if (var28 < var8) {
                        var8 = var28;
                        var7 = var1 + (var23 - var27);
                        var9 = var23;
                     }
                  }
               }

               for (float var32 : var19) {
                  for (float var36 : var6) {
                     float var37 = Math.abs(var36 - var32);
                     if (var37 < var11) {
                        var11 = var37;
                        var10 = var2 + (var32 - var36);
                        var12 = var32;
                     }
                  }
               }
            }
         }
      }

      if (!this.selected.lockX) {
         if (var7 != null) {
            this.selected.targetPosition.x = var7;
            this.guidesV.add(var9);
         } else {
            this.selected.targetPosition.x = (float)Math.round(var1 / 8.0F) * 8.0F;
         }
      }

      if (var10 != null) {
         this.selected.targetPosition.y = var10;
         this.guidesH.add(var12);
      } else {
         this.selected.targetPosition.y = (float)Math.round(var2 / 8.0F) * 8.0F;
      }
   }

   private void handleDrags(int var1, int var2) {
      for (Module var4 : this.modules) {
         for (Setting var6 : var4.getSettings()) {
            if (var6 instanceof HudElementSetting) {
               HudElementSetting var7 = (HudElementSetting)var6;
               if (var7.active) {
                  var7.position.x = (float)var7.animationX.getValue();
                  var7.position.y = (float)var7.animationY.getValue();
                  var7.position.x = Math.max(0.0F, Math.min((float)var1 - var7.size.x, var7.position.x));
                  var7.position.y = Math.max(0.0F, Math.min((float)var2 - var7.size.y, var7.position.y));
                  var7.targetPosition.x = Math.max(0.0F, Math.min((float)var1 - var7.size.x, var7.targetPosition.x));
                  var7.targetPosition.y = Math.max(0.0F, Math.min((float)var2 - var7.size.y, var7.targetPosition.y));
               }
            }
         }
      }
   }

   private void handleSnaps(PoseStack var1, int var2) {
      for (HudLayoutEditor.iiliilliliilliliilliliillilliililliililiililli var6 : lines) {
         switch (var6.direction) {
            case VERTICAL:
               double var10 = Double.MAX_VALUE;
               float var11 = -this.selected.size.y;

               for (; var11 <= 0.0F; var11 += this.selected.size.y / 2.0F) {
                  if ((var11 != -this.selected.size.y / 2.0F || var6.center) && (var11 != -this.selected.size.y || var6.left) && (var11 != 0.0F || var6.right)) {
                     double var12 = (double)Math.abs(this.selected.targetPosition.y - (var6.position + var11));
                     if (var12 < (double)var6.distance && var12 < var10) {
                        var10 = var12;
                        this.selected.targetPosition.y = var6.position + var11;
                     }
                  }
               }
               break;
            case HORIZONTAL:
               double var3 = Double.MAX_VALUE;

               for (float var7 = -this.selected.size.x; var7 <= 0.0F; var7 += this.selected.size.x / 2.0F) {
                  if ((var7 != -this.selected.size.x / 2.0F || var6.center) && (var7 != -this.selected.size.x || var6.left) && (var7 != 0.0F || var6.right)) {
                     float var8 = Math.abs(this.selected.targetPosition.x - (var6.position + var7));
                     if (var8 < var6.distance && (double)var8 < var3) {
                        var3 = (double)var8;
                        this.selected.targetPosition.x = var6.position + var7;
                     }
                  }
               }
         }
      }
   }

   private void handleAnimation() {
      this.modules.forEach(var1 -> var1.getSettings().forEach(var1x -> {
            if (var1x instanceof HudElementSetting var2) {
               var2.animationX.update();
               var2.animationY.update();
               if (this.script.isFinished()) {
                  var2.animationX.run((double)var2.targetPosition.x, 0.06, true);
                  var2.animationY.run((double)var2.targetPosition.y, 0.06, true);
               }
            }
         }));
   }

   private void initModules() {
      this.modules.clear();
      ru.white.MoluchClient.get()
         .moduleManager()
         .values()
         .stream()
         .filter(var0 -> var0.isEnabled() && var0.getSettings().stream().anyMatch(var0x -> var0x instanceof HudElementSetting))
         .forEach(this.modules::add);
   }

   @PriorityAnnotation
   public void onEvent(MouseButtonEvent var1) {
      if (var1.getKey() == 0) {
         if (var1.getScreen() instanceof ChatScreen) {
            for (Module var3 : this.modules) {
               for (Setting var5 : var3.getSettings()) {
                  if (var5 instanceof HudElementSetting) {
                     HudElementSetting var6 = (HudElementSetting)var5;
                     if (var6.active) {
                        Vector2f var7 = var6.position;
                        Vector2f var8 = var6.size;
                        Vector2f var9 = this.getMouse((double)((float)var1.getMouseX()), (double)((float)var1.getMouseY()));
                        double var10 = (double)var9.x;
                        double var12 = (double)var9.y;
                        if (!var6.active) {
                           return;
                        }

                        if (HudSettingsPopup.blocksDrag((float)var10, (float)var12)) {
                           return;
                        }

                        boolean var14 = var10 >= (double)(var7.x + var8.x - 9.0F)
                           && var10 <= (double)(var7.x + var8.x + 4.0F)
                           && var12 >= (double)(var7.y + var8.y - 9.0F)
                           && var12 <= (double)(var7.y + var8.y + 4.0F);
                        if (!var6.structure && var14) {
                           this.selected = var6;
                           this.resizing = true;
                           this.resizeStartMouse.set((float)var10, (float)var12);
                           this.resizeStartSize.set(var8);
                           return;
                        }

                        if (!var6.structure && !var6.locked && isHover(var10, var12, (double)var7.x, (double)var7.y, (double)var8.x, (double)var8.y)) {
                           this.selected = var6;
                           this.resizing = false;
                           this.offset.set((double)var7.x - var10, (double)var7.y - var12);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   @PriorityAnnotation
   public void onEvent(MouseClickedEvent var1) {
      if (this.selected != null) {
         this.script.cleanup().addTickStep(0, () -> {
            this.selected.targetPosition.set(this.selected.position);
            this.selected = null;
            this.resizing = false;
         }, () -> this.selected != null && this.selected.animationX.isFinished() && this.selected.animationY.isFinished());
      }
   }

   public static boolean isHover(double var0, double var2, double var4, double var6, double var8, double var10) {
      return var0 >= var4 && var0 <= var4 + var8 && var2 >= var6 && var2 <= var6 + var10;
   }

   public Vector2f getMouse(double var1, double var3) {
      return new Vector2f((float)(var1 * (double)mc.getWindow().getGuiScale() / 2.0), (float)(var3 * (double)mc.getWindow().getGuiScale() / 2.0));
   }

      public HudElementSetting getSelected() {
      return this.selected;
   }

      public boolean isResizing() {
      return this.resizing;
   }

      public Vector2f getResizeStartMouse() {
      return this.resizeStartMouse;
   }

      public Vector2f getResizeStartSize() {
      return this.resizeStartSize;
   }

      public Vector2f getOffset() {
      return this.offset;
   }

      public List<Module> getModules() {
      return this.modules;
   }

      public ScriptSequencer getScript() {
      return this.script;
   }

      public List<Float> getGuidesV() {
      return this.guidesV;
   }

      public List<Float> getGuidesH() {
      return this.guidesH;
   }

      public Animator getGridAnim() {
      return this.gridAnim;
   }

      public Animator getGuideVAlpha() {
      return this.guideVAlpha;
   }

      public Animator getGuideHAlpha() {
      return this.guideHAlpha;
   }

      public Animator getGuideVPos() {
      return this.guideVPos;
   }

      public Animator getGuideHPos() {
      return this.guideHPos;
   }

   @Environment(EnvType.CLIENT)
   public static class iiliilliliilliliilliliillilliililliililiililli {
      public float position;
      public float distance;
      public HudLayoutEditor.MoluchClient direction;
      public boolean center;
      public boolean right;
      public boolean left;

            public iiliilliliilliliilliliillilliililliililiililli(
         float var1, float var2, HudLayoutEditor.MoluchClient var3, boolean var4, boolean var5, boolean var6
      ) {
         this.position = var1;
         this.distance = var2;
         this.direction = var3;
         this.center = var4;
         this.right = var5;
         this.left = var6;
      }
   }

   @Environment(EnvType.CLIENT)
   public static enum MoluchClient {
      VERTICAL,
      HORIZONTAL;
   }
}

