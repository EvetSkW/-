package ru.white.screen;

import ru.white.module.impl.combat.AutoSwapModule;
import ru.white.utils.ItemRendererUtils;
import ru.white.utils.MinecraftAccessor;
import ru.white.utils.MouseButtonConverter;
import ru.white.utils.animation.AnimationEasing;
import ru.white.utils.animation.Animator;
import ru.white.utils.animation.EaseOutQuad;
import ru.white.utils.animation.EasingDirection;
import ru.white.utils.animation.EasingFunctions;
import ru.white.utils.render.Render2D;
import ru.white.utils.render.font.FontRegistry;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2fStack;

@Environment(EnvType.CLIENT)
public class AutoSwapRadialMenu extends Screen {
   private final AutoSwapModule module;
   public float OUTER_R = 100.0F;
   public float INNER_R = 60.0F;
   public float MID_R = (this.OUTER_R + this.INNER_R) / 2.0F;
   public double GAP = Math.toRadians(1.0);
   public double STEP = Math.toRadians(0.5);
   private static final double[] CENTERS = new double[]{-Math.PI / 2, Math.PI / 6, Math.PI * 5.0 / 6.0};
   public static AnimationEasing alpha = new EaseOutQuad(250, 1.0);
   private float scaleFix = 1.0F;
   private boolean exit = false;
   private int hoveredSlot = -1;
   private long openTime;
   private boolean selectionAnimating;
   private boolean closingAfterSelection;
   private int selectionSlot = -1;
   private Runnable selectionAction;
   private Runnable closeAction;
   private final Animator selectionAnimation = new Animator();
   private final float[] hoverProgress = new float[3];
   private final float[] pressProgress = new float[3];

   public AutoSwapRadialMenu(AutoSwapModule var1) {
      super(Component.literal("Auto Swap"));
      this.module = var1;
   }

   protected void init() {
      this.exit = false;
      this.openTime = System.currentTimeMillis();
      this.selectionAnimating = false;
      this.closingAfterSelection = false;
      this.selectionSlot = -1;
      this.selectionAction = null;
      this.closeAction = null;
      this.selectionAnimation.set(0.0);

      for (int var1 = 0; var1 < 3; var1++) {
         this.hoverProgress[var1] = 0.0F;
         this.pressProgress[var1] = 0.0F;
      }

      alpha.setDuration(300);
      alpha.reset();
      alpha.setDirection(EasingDirection.FORWARDS);
   }

   private float cx() {
      return (float)this.width / 2.0F;
   }

   private float cy() {
      return (float)this.height / 2.0F;
   }

   public int getHoveredSlot() {
      return this.hoveredSlot;
   }

   public boolean isSelectionAnimating() {
      return this.selectionAnimating || this.closingAfterSelection || this.exit;
   }

   public void startSelectionAnimation(int var1, Runnable var2) {
      if (!this.selectionAnimating && !this.closingAfterSelection && !this.exit) {
         this.selectionAnimating = true;
         this.selectionSlot = var1;
         this.selectionAction = var2;
         this.closeAction = var2;
         this.selectionAnimation.set(0.0);
         this.selectionAnimation.run(1.0, 0.55, EasingFunctions.SINE_OUT);
      }
   }

   public void startCloseAnimation(Runnable var1) {
      if (!this.closingAfterSelection && !this.exit) {
         this.closeAction = var1;
         this.closingAfterSelection = true;
         alpha.setDuration(700);
         alpha.setDirection(EasingDirection.BACKWARDS);
      }
   }

   private int sectorForAngle(double var1) {
      double var3 = (Math.PI / 3) - this.GAP;

      for (int var5 = 0; var5 < 3; var5++) {
         double var6 = var1 - CENTERS[var5];

         while (var6 > Math.PI) {
            var6 -= Math.PI * 2;
         }

         while (var6 < -Math.PI) {
            var6 += Math.PI * 2;
         }

         if (Math.abs(var6) <= var3) {
            return var5;
         }
      }

      return -1;
   }

   private int computeHoveredSlot(double var1, double var3) {
      double var5 = var1 - (double)this.cx();
      double var7 = var3 - (double)this.cy();
      return Math.hypot(var5, var7) < (double)(12.0F * this.scaleFix) ? -1 : this.sectorForAngle(Math.atan2(var7, var5));
   }

   private boolean isInHand(int var1) {
      if (MinecraftAccessor.mc.player == null) {
         return false;
      } else {
         ItemStack var2 = this.module.tripleSlotItems[var1];
         if (var2 != null && !var2.isEmpty()) {
            ItemStack var3 = MinecraftAccessor.mc.player.getOffhandItem();
            return !var3.isEmpty() && var3.getItem() == var2.getItem();
         } else {
            return false;
         }
      }
   }

   private static int argb(int var0, int var1, int var2, float var3) {
      return Math.round(clamp(var3, 0.0F, 1.0F) * 255.0F) << 24 | var0 << 16 | var1 << 8 | var2;
   }

   private static float clamp(float var0, float var1, float var2) {
      return Math.max(var1, Math.min(var2, var0));
   }

   private static float smoothOut(float var0) {
      var0 = clamp(var0, 0.0F, 1.0F);
      return 1.0F - (float)Math.pow((double)(1.0F - var0), 3.0);
   }

   private float openProgress(int var1) {
      if (!this.module.isTripleAnimationsEnabled()) {
         return 1.0F;
      } else {
         float var2 = (float)(System.currentTimeMillis() - this.openTime - (long)var1 * 85L) / 520.0F;
         return smoothOut(var2);
      }
   }

   private static float approach(float var0, float var1, float var2) {
      return Math.abs(var0 - var1) < 0.001F ? var1 : var0 + (var1 - var0) * var2;
   }

   private void drawSector(GuiGraphicsExtractor var1, float var2, float var3, float var4, float var5, double var6, double var8, int var10) {
      Matrix3x2fStack var11 = var1.pose();
      double var12 = var8 - var6;
      int var14 = Math.max(1, (int)Math.ceil(var12 / this.STEP));
      double var15 = var12 / (double)var14;
      int var17 = Math.max(1, (int)((double)var5 * Math.sin(var15 / 2.0) + 1.5));

      for (int var18 = 0; var18 < var14; var18++) {
         double var19 = var6 + ((double)var18 + 0.5) * var15;
         var11.pushMatrix();
         var11.translate(var2, var3);
         var11.rotate((float)var19);
         var1.fill((int)var4, -var17, (int)var5 + 1, var17 + 1, var10);
         var11.popMatrix();
      }
   }

   public void extractRenderState(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      this.scaleFix = 2.0F / (float)MinecraftAccessor.mc.getWindow().getGuiScale();
      this.hoveredSlot = this.computeHoveredSlot((double)var2, (double)var3);
      super.extractRenderState(var1, var2, var3, var4);
   }

   public void renderOverlay(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      this.scaleFix = 2.0F / (float)MinecraftAccessor.mc.getWindow().getGuiScale();
      this.hoveredSlot = this.computeHoveredSlot((double)var2, (double)var3);
      if ((this.exit || this.closingAfterSelection) && alpha.isDone()) {
         Runnable var53 = this.closeAction;
         this.closeAction = null;
         this.exit = false;
         this.closingAfterSelection = false;
         MinecraftAccessor.mc.gui.setScreen(null);
         if (var53 != null) {
            var53.run();
         }
      } else {
         Render2D.beginOverlay();
         float var5 = alpha.getOutput();
         float var6 = this.cx();
         float var7 = this.cy();
         boolean var8 = this.module.isTripleAnimationsEnabled();
         if (this.selectionAnimating) {
            this.selectionAnimation.update();
            if (this.selectionAnimation.isFinished()) {
               this.selectionAnimating = false;
               this.selectionAction = null;
               this.closingAfterSelection = true;
               alpha.setDuration(700);
               alpha.setDirection(EasingDirection.BACKWARDS);
            }
         }

         float var9 = !this.selectionAnimating && !this.closingAfterSelection ? 0.0F : Mth.clamp(this.selectionAnimation.get(), 0.0F, 1.0F);

         for (int var10 = 0; var10 < 3; var10++) {
            boolean var11 = this.hoveredSlot == var10 && !this.closingAfterSelection && !this.exit;
            boolean var12 = (this.selectionAnimating || this.closingAfterSelection) && this.selectionSlot == var10;
            this.hoverProgress[var10] = approach(this.hoverProgress[var10], var11 ? 1.0F : 0.0F, 0.08F);
            this.pressProgress[var10] = approach(this.pressProgress[var10], var12 ? 1.0F : 0.0F, 0.08F);
         }

         for (int var54 = 0; var54 < 3; var54++) {
            int var56 = var54;
            if (this.hoveredSlot >= 0) {
               if (var54 == 2) {
                  var56 = this.hoveredSlot;
               } else {
                  int var58 = 0;

                  for (int var13 = 0; var13 < 3; var13++) {
                     if (var13 != this.hoveredSlot) {
                        if (var58 == var54) {
                           var56 = var13;
                           break;
                        }

                        var58++;
                     }
                  }
               }
            }

            double var59 = (Math.PI / 3) - this.GAP;
            double var14 = CENTERS[var56] - var59;
            double var16 = CENTERS[var56] + var59;
            boolean var18 = this.isInHand(var56);
            boolean var19 = (this.selectionAnimating || this.closingAfterSelection) && this.selectionSlot != var56;
            float var20 = this.openProgress(var56);
            float var21 = var8 ? this.hoverProgress[var56] : (this.hoveredSlot == var56 ? 1.0F : 0.0F);
            float var22 = var8 ? this.pressProgress[var56] : 0.0F;
            float var23 = var19 ? 1.0F - 0.82F * var9 : 1.0F;
            float var24 = var5 * var20 * var23;
            float var25 = var8 ? 0.42F + var20 * 0.58F : 1.0F;
            float var26 = (this.INNER_R * var25 - var21 * 3.0F - var22 * 5.0F) * this.scaleFix;
            float var27 = (this.OUTER_R * var25 + var21 * 5.0F + var22 * 8.0F) * this.scaleFix;
            float var28 = (var26 + var27) / 2.0F;
            float var29 = ((var8 ? (1.0F - var20) * -16.0F : 0.0F) + var21 * 3.0F + var22 * 5.0F) * this.scaleFix;
            float var30 = var6 + (float)(Math.cos(CENTERS[var56]) * (double)var29);
            float var31 = var7 + (float)(Math.sin(CENTERS[var56]) * (double)var29);
            float var32 = var18 ? 210.0F : 150.0F;
            float var33 = var18 ? 50.0F : 150.0F;
            float var34 = var18 ? 40.0F : 150.0F;
            float var35 = var18 ? 0.55F : 0.2F;
            float var36 = 210.0F;
            float var37 = 195.0F;
            float var38 = 125.0F;
            float var39 = 0.38F;
            float var40 = 238.0F;
            float var41 = 210.0F;
            float var42 = 85.0F;
            float var43 = 0.48F;
            float var44 = var32 + (var36 - var32) * var21;
            float var45 = var33 + (var37 - var33) * var21;
            float var46 = var34 + (var38 - var34) * var21;
            float var47 = var35 + (var39 - var35) * var21;
            var44 += (var40 - var44) * var22;
            var45 += (var41 - var45) * var22;
            var46 += (var42 - var46) * var22;
            var47 += (var43 - var47) * var22;
            int var48 = argb(Math.round(var44), Math.round(var45), Math.round(var46), var47 * var24);
            this.drawSector(var1, var30, var31, var26, var27, var14, var16, var48);
            ItemStack var49 = this.module.tripleSlotItems[var56];
            if (var49 != null && !var49.isEmpty()) {
               float var50 = var30 + (float)((double)var28 * Math.cos(CENTERS[var56]));
               float var51 = var31 + (float)((double)var28 * Math.sin(CENTERS[var56]));
               float var52 = (0.95F + var21 * 0.15F + var22 * 0.25F) * var20;
               ItemRendererUtils.drawItemCenteredWithContext(var1, var49, var50, var51, var52, var24);
            }
         }

         String var55;
         if (this.hoveredSlot >= 0) {
            ItemStack var57 = this.module.tripleSlotItems[this.hoveredSlot];
            if (var57 != null && !var57.isEmpty()) {
               var55 = var57.getHoverName().getString() + "  —  отпусти для свапа  |  ПКМ — изменить";
            } else {
               var55 = "Пусто  —  ПКМ чтобы назначить предмет";
            }
         } else {
            var55 = "Двигай мышку в нужную сторону  |  ПКМ — назначить";
         }

         FontRegistry.sf_regular
            .drawCentered(var55, var6 / this.scaleFix, var7 / this.scaleFix + this.OUTER_R + 16.0F, 8.5F, argb(255, 255, 255, 0.55F * var5));
         Render2D.endOverlay();
         super.extractRenderState(var1, var2, var3, var4);
      }
   }

   public void extractBackground(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
   }

   public boolean mouseClicked(MouseButtonEvent var1, boolean var2) {
      if (MouseButtonConverter.fromSdl(var1.button()) == 1) {
         int var3 = this.computeHoveredSlot(var1.x(), var1.y());
         if (var3 >= 0) {
            MinecraftAccessor.mc.gui.setScreen(new AutoSwapItemScreen(this.module, var3, this));
            return true;
         }
      }

      return super.mouseClicked(var1, var2);
   }

   public boolean shouldCloseOnEsc() {
      if (!this.exit) {
         alpha.setDuration(700);
         alpha.setDirection(EasingDirection.BACKWARDS);
         this.exit = true;
      }

      return false;
   }

   public boolean isPauseScreen() {
      return false;
   }
}
