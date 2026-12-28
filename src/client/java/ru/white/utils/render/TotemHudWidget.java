package ru.white.utils.render;

import ru.white.alt.AccountData;
import ru.white.manager.event_impl.RenderContextEvent;
import ru.white.module.api.settings.HudElementSetting;
import ru.white.module.impl.render.HudSettingsModule;
import ru.white.utils.ItemRendererUtils;
import ru.white.utils.animation.Animator;
import ru.white.utils.animation.EasingFunctions;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.render.font.FontHelper;
import ru.white.utils.render.font.FontRegistry;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

@Environment(EnvType.CLIENT)
public final class TotemHudWidget implements HudRenderer {
   static final float HEIGHT = 18.0F;
   static final float PAD = 4.5F;
   static final float ICON_AREA = 14.0F;
   static final float ICON_SIZE = 11.0F;
   static final float GAP = 4.5F;
   static final float COUNT_SIZE = 8.5F;
   private final Animator visibility = new Animator();
   private final Animator countAnim = new Animator();
   private final Animator pop = new Animator();
   private final Animator flash = new Animator();
   private float widthAnim;
   private int lastCount;
   private ItemStack iconStack;
   private int count;

   public TotemHudWidget() {
      this.pop.set(1.0);
      this.widthAnim = 0.0F;
      this.lastCount = -1;
      this.iconStack = Items.TOTEM_OF_UNDYING.getDefaultInstance();
   }

   public void onRender(HudElementSetting var1, HudSettingsModule var2, RenderContextEvent var3) {
      if (mc.player != null) {
         boolean var4 = var2.totemFilter.is("Все");
         this.count = this.countTotems(var4, false);
         int var5 = var4 ? 0 : this.countTotems(true, true);
         this.iconStack = this.pickIconStack(var4, var5);
         boolean var6 = mc.gui.screen() instanceof ChatScreen;
         boolean var7 = this.count <= 0;
         boolean var8 = !var7 || !var1.hideWhenEmpty || var6;
         this.visibility.update();
         this.visibility.run(var8 ? 1.0 : 0.0, 0.1F, EasingFunctions.LINEAR, true);
         float var9 = this.visibility.get();
         if (var9 <= 0.01F) {
            var1.active = false;
         } else {
            if (this.count != this.lastCount) {
               if (this.lastCount != -1) {
                  this.pop.set(0.0);
                  this.pop.run(1.0, 0.4F, EasingFunctions.BACK_OUT_SMOOTH);
                  this.flash.set(1.0);
                  this.flash.run(0.0, 0.5, EasingFunctions.QUINT_OUT);
               }

               this.lastCount = this.count;
               this.countAnim.run((double)this.count, 0.3F, EasingFunctions.QUINT_OUT);
            }

            this.countAnim.update();
            this.pop.update();
            this.flash.update();
            int var10 = Math.round(this.countAnim.get());
            float var11 = var2.scaleFor(var1);
            float var12 = var1.position.x;
            float var13 = var1.position.y;
            float var14 = 18.0F * var11;
            FontHelper var15 = FontRegistry.sf_bold;
            float var16 = 8.5F * var11;
            String var17 = String.valueOf(Math.max(0, var10));
            float var18 = var15.getWidth(var17, var16);
            float var19 = 4.5F * var11
               + 14.0F * var11
               + 4.5F * var11
               + Math.max(var18, var15.getWidth(String.valueOf(Math.max(0, this.count)), var16))
               + 4.5F * var11;
            this.widthAnim = this.widthAnim + (var19 - this.widthAnim) * 0.25F;
            this.widthAnim = Math.max(this.widthAnim, 12.0F * var11);
            var1.active = true;
            var1.size.set(this.widthAnim, var14);
            HudPanelDrawer.draw(var12, var13, this.widthAnim, var14, var14 / 2.0F, var9);
            float var20 = var13 + var14 / 2.0F;
            float var21 = var12 + 4.5F * var11;
            float var22 = 14.0F * var11;
            float var23 = var21 + var22 / 2.0F;
            DrawUtils.Shape.rect(
               var21, var20 - var22 / 2.0F, var22, var22, ColorUtils.replAlpha(ColorUtils.client(), 0.1F * var9), var22 / 2.0F
            );
            DrawUtils.Shape.outline(
               var21, var20 - var22 / 2.0F, var22, var22, 0.3F, ColorUtils.replAlpha(ColorUtils.client(), 0.25F * var9), var22 / 2.0F
            );
            ItemRendererUtils.drawItemCenteredWithContext(var3.getDrawContext(), this.iconStack, var23, var20, 11.0F * var11 / 16.0F, var9);
            float var24 = 0.75F + 0.25F * this.pop.get();
            float var25 = var16 * var24;
            float var26 = var12 + this.widthAnim - 4.5F * var11 - var18 / 2.0F;
            float var27 = var15.getWidth(var17, var25);
            var15.draw(
               var17,
               var26 - var27 / 2.0F,
               var20 - var15.getHeight(var25) / 2.0F,
               var25,
               ColorUtils.replAlpha(this.countColor(this.count, this.flash.get()), var9)
            );
         }
      }
   }

   @Override
   public void onRender(HudElementSetting var1, HudSettingsModule var2) {
   }

   @Override
   public boolean isEmpty() {
      return mc.player == null
         ? true
         : this.countTotems(
               HudSettingsModule.getInstance() != null && HudSettingsModule.getInstance().totemFilter.is("Все"), false
            )
            <= 0;
   }

   private int countTotems(boolean var1, boolean var2) {
      int var3 = 0;

      for (int var4 = 0; var4 < 36; var4++) {
         var3 += this.totemsIn(mc.player.getInventory().getItem(var4), var1, var2);
      }

      return var3 + this.totemsIn(mc.player.getOffhandItem(), var1, var2);
   }

   private int totemsIn(ItemStack var1, boolean var2, boolean var3) {
      if (var1.getItem() != Items.TOTEM_OF_UNDYING) {
         return 0;
      } else {
         boolean var4 = var1.hasFoil();
         if (var3) {
            return var4 ? var1.getCount() : 0;
         } else {
            return var4 && !var2 ? 0 : var1.getCount();
         }
      }
   }

   private ItemStack pickIconStack(boolean var1, int var2) {
      for (int var3 = 0; var3 < 36; var3++) {
         ItemStack var4 = mc.player.getInventory().getItem(var3);
         if (var4.getItem() == Items.TOTEM_OF_UNDYING && (!var4.hasFoil() || var1)) {
            return var4;
         }
      }

      ItemStack var6 = mc.player.getOffhandItem();
      if (var6.getItem() != Items.TOTEM_OF_UNDYING || var6.hasFoil() && !var1) {
         if (!var1 && var2 > 0) {
            for (int var7 = 0; var7 < 36; var7++) {
               ItemStack var5 = mc.player.getInventory().getItem(var7);
               if (var5.getItem() == Items.TOTEM_OF_UNDYING) {
                  return var5;
               }
            }

            if (var6.getItem() == Items.TOTEM_OF_UNDYING) {
               return var6;
            }
         }

         return Items.TOTEM_OF_UNDYING.getDefaultInstance();
      } else {
         return var6;
      }
   }

   private int countColor(int var1, float var2) {
      int var3;
      if (var1 <= 0) {
         var3 = ColorUtils.getColor(255, 92, 92);
      } else if (var1 <= 2) {
         var3 = ColorUtils.getColor(255, 205, 85);
      } else {
         var3 = ColorUtils.client();
      }

      if (var2 > 0.01F) {
         var3 = ColorUtils.overCol(ColorUtils.getColor(255), var3, var2);
      }

      return var3;
   }
}
