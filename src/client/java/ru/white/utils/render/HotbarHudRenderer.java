package ru.white.utils.render;

import ru.white.manager.event_impl.RenderContextEvent;
import ru.white.module.api.settings.HudElementSetting;
import ru.white.module.impl.render.HudSettingsModule;
import ru.white.utils.ItemRendererUtils;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.render.font.FontRegistry;

import java.util.Objects;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix3x2fStack;

@Environment(EnvType.CLIENT)
public final class HotbarHudRenderer implements HudRenderer {
   private static final int SLOTS = 9;
   private static final float CELL = 20.0F;
   private static final float PAD = 1.0F;
   private static final int OFFHAND_INDEX = 9;
   private static final int OFFHAND_SLOT = 40;
   private static final float OFFHAND_GAP = 7.0F;
   private static final float ICON_SCALE = 1.0F;
   private static final long SWITCH_MS = 340L;
   private static final float STAGGER_MS = 16.0F;
   private final int[] signatures = new int[10];
   private final long[] changedAt = new long[10];
   private boolean tracked;
   private float highlightX;
   private boolean highlightInit;
   private long lastFrameMs;
   private float offhandAnim;

   public void onRender(HudElementSetting var1, HudSettingsModule var2, RenderContextEvent var3) {
      if (mc.player != null && mc.world != null && !mc.options.hudHidden) {
         float var4 = var1.width(182.0F);
         float var5 = var1.height(22.0F);
         float var6 = ((float)MinecraftClient.getInstance().getWindow().getScaledWidth() - var4) / 2.0F;
         float var7 = (float)MinecraftClient.getInstance().getWindow().getScaledHeight() - 22.0F;
         var1.position.set(var6, var7);
         var1.targetPosition.set(var6, var7);
         long var8 = System.currentTimeMillis();
         float var10 = this.lastFrameMs == 0L ? 0.05F : Math.min(0.1F, (float)(var8 - this.lastFrameMs) / 1000.0F);
         this.lastFrameMs = var8;
         HudPanelDrawer.draw(var6, var7, var4, var5, 4.0F, 0.78F);
         PlayerInventory var11 = mc.player.getInventory();
         int var12 = var11.getSelectedSlot();
         ItemStack[] var13 = new ItemStack[10];

         for (int var14 = 0; var14 < 9; var14++) {
            var13[var14] = var11.getStack(var14);
         }

         var13[9] = var11.getStack(40);
         if (!this.tracked) {
            this.tracked = true;

            for (int var22 = 0; var22 < var13.length; var22++) {
               this.signatures[var22] = signature(var13[var22]);
               this.changedAt[var22] = var8;
            }
         } else {
            for (int var23 = 0; var23 < var13.length; var23++) {
               int var15 = signature(var13[var23]);
               if (var15 != this.signatures[var23]) {
                  this.signatures[var23] = var15;
                  this.changedAt[var23] = var8;
               }
            }
         }

         this.drawHighlight(var6, var7, var12, var10);

         for (int var24 = 0; var24 < 9; var24++) {
            this.drawStackCell(var3, var13[var24], var6 + 1.0F + (float)var24 * 20.0F, var7, var24, var8);
         }

         boolean var25 = mc.options.getMainArm().getValue() != Arm.LEFT;
         ItemStack var26 = var13[9];
         float var16 = var26.isEmpty() ? 0.0F : 1.0F;
         float var17 = 1.0F - (float)Math.exp((double)(-var10 * 11.0F));
         this.offhandAnim = this.offhandAnim + (var16 - this.offhandAnim) * var17;
         if (Math.abs(this.offhandAnim - var16) < 0.004F) {
            this.offhandAnim = var16;
         }

         if (this.offhandAnim > 0.01F) {
            float var18 = easeOutCubic(this.offhandAnim);
            float var19 = (1.0F - var18) * 8.0F;
            float var20 = var25 ? var6 - 7.0F - 20.0F + var19 : var6 + var4 + 7.0F - var19;
            HudPanelDrawer.draw(var20, var7, 22.0F, var5, 4.0F, 0.78F * var18);
            if (!var26.isEmpty()) {
               boolean var21 = mc.player.getItemCooldownManager().isCoolingDown(var26);
               this.drawCellItem(var3, var26, var20 + 1.0F, var7, 9, var8, var21, var18);
               this.drawDurability(var26, var20 + 1.0F, var7, var26.getCount() > 1, var18);
               this.drawCount(var26, var20 + 1.0F, var7, var8, 9, var18);
            }
         }

         var1.size.set(var4, var5);
         var1.active = true;
      } else {
         var1.active = false;
      }
   }

   private void drawStackCell(RenderContextEvent var1, ItemStack var2, float var3, float var4, int var5, long var6) {
      if (!var2.isEmpty()) {
         boolean var8 = mc.player.getItemCooldownManager().isCoolingDown(var2);
         this.drawCellItem(var1, var2, var3, var4, var5, var6, var8, 1.0F);
         this.drawDurability(var2, var3, var4, var2.getCount() > 1, 1.0F);
         this.drawCount(var2, var3, var4, var6, var5, 1.0F);
      }
   }

   private void drawHighlight(float var1, float var2, int var3, float var4) {
      float var5 = var1 + 1.0F + (float)var3 * 20.0F;
      if (!this.highlightInit) {
         this.highlightInit = true;
         this.highlightX = var5;
      } else {
         float var6 = 1.0F - (float)Math.exp((double)(-var4 * 16.0F));
         this.highlightX = this.highlightX + (var5 - this.highlightX) * var6;
      }

      float var9 = this.highlightX + 1.0F;
      float var7 = 18.0F;
      int var8 = ColorUtils.client();
      RenderUtils.glow(var9, var2 + 2.0F, var7, var7, ColorUtils.replAlpha(var8, 0.58F), 4.0F, 8.0F, 0.3F, 0.9F);
      RenderUtils.glass(
         var9, var2 + 2.0F, var7, var7, 0.78F, 4.0F, 4.0F, 4.0F, 4.0F, ColorUtils.replAlpha(var8, 0.38F), 155.0F, 24.0F, 0.85F, 0.65F
      );
      RenderUtils.outline(var9, var2 + 2.0F, var7, var7, 0.65F, ColorUtils.replAlpha(var8, 0.82F), 4.0F);
   }

   private void drawCellItem(RenderContextEvent var1, ItemStack var2, float var3, float var4, int var5, long var6, boolean var8, float var9) {
      float var10 = MathHelper.clamp((float)(var6 - this.changedAt[var5] - (long)((float)var5 * 16.0F)) / 340.0F, 0.0F, 1.0F);
      float var11 = easeOutBack(var10);
      float var12 = 1.0F - var11;
      boolean var13 = var2.getCount() > 1;
      float var14 = var13 ? 0.9F : 1.0F;
      float var15 = var3 + 10.0F - (var13 ? 1.25F : 0.0F);
      float var16 = var4 + 1.0F + 10.0F;
      float var17 = (float)Math.sin((double)var10 * Math.PI * 1.5 + (double)((float)var5 * 0.85F)) * 2.4F * (1.0F - var10);
      float var18 = MathHelper.clamp(var10 * 2.2F, 0.0F, 1.0F) * var9;
      if (!(var18 <= 0.01F)) {
         Matrix3x2fStack var19 = var1.getDrawContext().getMatrices();
         var19.pushMatrix();
         var19.translate(var15 + var17, var16);
         var19.rotate(var12 * 0.38F);
         var19.scale(0.6F + 0.4F * var11, 0.6F + 0.4F * var11);
         var19.translate(-var15, -var16);
         ItemRendererUtils.drawItemWithContext(var1.getDrawContext(), var2, var15 - 8.0F * var14, var16 - 8.0F * var14, var14, var18);
         if (var8) {
            this.drawCooldownOverlay(var1, var2, var15 - 8.0F * var14, var16 - 8.0F * var14, 16.0F * var14);
         }

         var19.popMatrix();
      }
   }

   private void drawCooldownOverlay(RenderContextEvent var1, ItemStack var2, float var3, float var4, float var5) {
      float var6 = mc.player.getItemCooldownManager().getCooldownProgress(var2, var1.getPartialTicks());
      if (!(var6 <= 0.0F)) {
         float var7 = MathHelper.clamp(1.0F - var6, 0.0F, 1.0F) * var5;
         RenderUtils.rect(var3, var4 + var7, var5, var5 - var7, Integer.MAX_VALUE);
      }
   }

   private void drawCount(ItemStack var1, float var2, float var3, long var4, int var6, float var7) {
      if (var1.getCount() > 1) {
         float var8 = MathHelper.clamp((float)(var4 - this.changedAt[var6] - (long)((float)var6 * 16.0F)) / 340.0F, 0.0F, 1.0F);
         String var9 = String.valueOf(var1.getCount());
         float var10 = 5.0F;
         float var11 = FontRegistry.sf_regular.getWidth(var9, var10);
         FontRegistry.sf_regular
            .draw(
               var9,
               var2 + 20.0F - var11 - 1.0F,
               var3 + 1.0F + 20.0F - 6.5F,
               var10,
               ColorUtils.getColor(255, MathHelper.clamp(var8 * 1.5F, 0.0F, 1.0F) * var7)
            );
      }
   }

   private void drawDurability(ItemStack var1, float var2, float var3, boolean var4, float var5) {
      Integer var6 = (Integer)var1.get(DataComponentTypes.DAMAGE);
      Integer var7 = (Integer)var1.get(DataComponentTypes.MAX_DAMAGE);
      if (var6 != null && var7 != null && var7 > 0 && var6 > 0) {
         if (!(var5 <= 0.01F)) {
            float var8 = MathHelper.clamp(1.0F - (float)var6.intValue() / (float)var7.intValue(), 0.0F, 1.0F);
            int var9 = var8 > 0.5F ? -12400277 : (var8 > 0.25F ? -1787569 : -2073503);
            float var10 = var3 + 1.0F + 20.0F - 2.2F;
            float var11 = var4 ? 8.0F : 16.0F;
            RenderUtils.rect(var2 + 2.0F, var10, var11, 1.3F, ColorUtils.replAlpha(1509949440, var5), 1.0F);
            RenderUtils.rect(var2 + 2.0F, var10, var11 * var8, 1.3F, ColorUtils.replAlpha(var9, var5), 1.0F);
         }
      }
   }

   private static int signature(ItemStack var0) {
      return var0.isEmpty() ? 0 : Objects.hash(var0.getItem(), var0.getCount());
   }

   private static float easeOutBack(float var0) {
      float var1 = 1.70158F;
      float var2 = var1 + 1.0F;
      float var3 = var0 - 1.0F;
      return 1.0F + var2 * var3 * var3 * var3 + var1 * var3 * var3;
   }

   private static float easeOutCubic(float var0) {
      float var1 = var0 - 1.0F;
      return 1.0F + var1 * var1 * var1;
   }

   @Override
   public void onRender(HudElementSetting var1, HudSettingsModule var2) {
   }
}
