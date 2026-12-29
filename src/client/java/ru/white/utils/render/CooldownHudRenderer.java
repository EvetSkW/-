package ru.white.utils.render;

import ru.white.MoluchClient;
import ru.white.alt.AccountData;
import ru.white.manager.event_impl.RenderContextEvent;
import ru.white.module.api.settings.HudElementSetting;
import ru.white.module.impl.render.HudSettingsModule;
import ru.white.theme.ThemeColors;
import ru.white.utils.ItemRendererUtils;
import ru.white.utils.animation.Animator;
import ru.white.utils.animation.EasingFunctions;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.render.font.FontHelper;
import ru.white.utils.render.font.FontRegistry;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

@Environment(EnvType.CLIENT)
public final class CooldownHudRenderer implements HudRenderer {
   private static final Item[] FALLBACK_ITEMS = new Item[]{
      Items.ENDER_PEARL, Items.CHORUS_FRUIT, Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE, Items.WIND_CHARGE, Items.SHIELD
   };
   private final Animator visibility = new Animator();
   private final List<CooldownHudRenderer.MoluchClient> rows = new ArrayList<>();

   public void onRender(HudElementSetting var1, HudSettingsModule var2, RenderContextEvent var3) {
      if (mc.player != null) {
         float var4 = var2.scaleFor(var1);
         this.rows.clear();
         this.collectRows(var3.getPartialTicks());
         boolean var5 = mc.gui.screen() instanceof ChatScreen;
         boolean var6 = this.rows.isEmpty();
         boolean var7 = !var6 || !var1.hideWhenEmpty || var5;
         this.visibility.update();
         this.visibility.run(var7 ? 1.0 : 0.0, 0.1F, EasingFunctions.LINEAR, true);
         float var8 = this.visibility.get();
         if (var8 <= 0.01F) {
            var1.active = false;
         } else {
            if (var6 && var5) {
               this.rows
                  .add(
                     new CooldownHudRenderer.MoluchClient(
                        Items.CROSSBOW.getDefaultInstance(), "Example Cooldown", "9s", 0.7F
                     )
                  );
            }

            FontHelper var9 = FontRegistry.sf_regular;
            float var10 = 6.0F * var4;
            float var11 = 15.0F * var4;
            float var12 = 14.5F * var4;
            float var13 = 7.0F * var4;
            float var14 = 88.0F * var4;

            for (CooldownHudRenderer.MoluchClient var16 : this.rows) {
               var14 = Math.max(
                  var14, var10 * 2.0F + var13 + 4.5F * var4 + var9.getWidth(var16.name, 6.6F * var4) + var9.getWidth(var16.time, 6.0F * var4) + 32.0F * var4
               );
            }

            float var21 = var11 + (float)this.rows.size() * var12;
            float var22 = var1.position.x;
            float var17 = var1.position.y;
            var1.active = true;
            var1.size.set(var14, var21);
            HudPanelDrawer.draw(var22, var17, var14, var21, 8.0F * var4, var8);
            DrawUtils.Shape.rect(
               var22 + var10,
               var17 + 5.0F * var4,
               4.0F * var4,
               4.0F * var4,
               ColorUtils.replAlpha(ThemeColors.getHudColor(), var8),
               4.0F * var4
            );
            var9.draw(
                    var2.cooldowns.getName(),
               var22 + var10 + 8.0F * var4,
               var17 + 3.5F * var4,
               6.8F * var4,
               ColorUtils.replAlpha(ColorUtils.getColor(219), var8)
            );
            float var18 = var17 + var11;

            for (CooldownHudRenderer.MoluchClient var20 : this.rows) {
               this.drawRow(var3, var20, var22, var18, var14, var10, var12, var13, var4, var8);
               var18 += var12;
            }
         }
      }
   }

   private void collectRows(float var1) {
      ItemCooldowns var2 = mc.player.getCooldowns();

      for (int var3 = 0; var3 < 36 && this.rows.size() < 6; var3++) {
         ItemStack var4 = mc.player.getInventory().getItem(var3);
         if (!var4.isEmpty() && var2.isOnCooldown(var4)) {
            float var5 = var2.getCooldownPercent(var4, var1);
            float var6 = Math.max(0.0F, var5 * 15.0F);
            this.rows
               .add(
                  new CooldownHudRenderer.MoluchClient(
                     var4, cleanName(var4.getHoverName().getString()), formatTime(var6), var5
                  )
               );
         }
      }

      if (this.rows.isEmpty()) {
         for (Item var12 : FALLBACK_ITEMS) {
            if (this.rows.size() >= 6) {
               break;
            }

            ItemStack var7 = var12.getDefaultInstance();
            if (var2.isOnCooldown(var7)) {
               float var8 = var2.getCooldownPercent(var7, var1);
               this.rows
                  .add(
                     new CooldownHudRenderer.MoluchClient(
                        var7, cleanName(var7.getHoverName().getString()), formatTime(var8 * 15.0F), var8
                     )
                  );
            }
         }
      }
   }

   private void drawRow(
      RenderContextEvent var1,
      CooldownHudRenderer.MoluchClient var2,
      float var3,
      float var4,
      float var5,
      float var6,
      float var7,
      float var8,
      float var9,
      float var10
   ) {
      FontHelper var11 = FontRegistry.sf_regular;
      float var12 = var4 + var7 / 2.0F;
      this.drawItemIcon(var1, var2.stack, var3 + var6, var12 - var8 / 2.0F, var8, var10);
      float var13 = var3 + var6 + var8 + 4.5F * var9;
      float var14 = 6.6F * var9;
      var11.draw(
         var2.name, var13, var12 - var11.getHeight(var14) / 2.0F - 0.2F * var9, var14, ColorUtils.replAlpha(ColorUtils.getColor(219), var10)
      );
      float var15 = 6.0F * var9;
      float var16 = var11.getWidth(var2.time, var15);
      float var17 = 11.0F * var9;
      float var18 = var16 + 24.0F * var9;
      float var19 = var3 + var5 - var18 - var6;
      float var20 = var12 - var17 / 2.0F;
      RenderUtils.glass(
         var19,
         var20,
         var18,
         var17,
         var10,
         var17 / 2.0F,
         var17 / 2.0F,
         var17 / 2.0F,
         var17 / 2.0F,
         ColorUtils.replAlpha(ColorUtils.background(), var10 * 0.34F),
         190.0F,
         18.0F,
         0.7F,
         0.5F
      );
      var11.draw(
         var2.time, var19 + 4.0F * var9, var12 - var11.getHeight(var15) / 2.0F, var15, ColorUtils.replAlpha(ColorUtils.getColor(219), var10)
      );
      float var21 = var19 + var18 - 7.0F * var9;
      float var22 = 3.8F * var9;
      RenderUtils.glass(
         var21 - var22,
         var12 - var22,
         var22 * 2.0F,
         var22 * 2.0F,
         var10,
         var22,
         var22,
         var22,
         var22,
         ColorUtils.replAlpha(ColorUtils.background(), var10 * 0.3F),
         190.0F,
         14.0F,
         0.7F,
         0.5F
      );
      DrawUtils.Shape.roundedCircleProgress(
         var1.getDrawContext(),
         var21,
         var12,
         2.6F * var9,
         0.9F * var9,
         var2.progress,
         ColorUtils.replAlpha(ColorUtils.getColor(255), var10 * 0.08F),
         ColorUtils.replAlpha(ThemeColors.getHudColor(), var10),
         ColorUtils.replAlpha(ThemeColors.getHudColor(), var10)
      );
   }

   private void drawItemIcon(RenderContextEvent var1, ItemStack var2, float var3, float var4, float var5, float var6) {
      ItemRendererUtils.drawItemCenteredWithContext(var1.getDrawContext(), var2, var3 + var5 / 2.0F, var4 + var5 / 2.0F, var5 / 16.0F, var6);
   }

   private static String cleanName(String var0) {
      return var0.replaceAll("[★☆✦✧✪✫✬✭✮✯✰]", "").replaceAll("[\\[\\]]", "").replaceAll("\\s+", " ").trim();
   }

   private static String formatTime(float var0) {
      return var0 < 10.0F ? String.format(Locale.US, "%.1fs", var0) : String.format(Locale.US, "%.0fs", var0);
   }

   @Override
   public void onRender(HudElementSetting var1, HudSettingsModule var2) {
   }

   @Environment(EnvType.CLIENT)
public final class MoluchClient  {
      final ItemStack stack;
      final String name;
      final String time;
      final float progress;

      MoluchClient(ItemStack var1, String var2, String var3, float var4) {
         this.stack = var1;
         this.name = var2;
         this.time = var3;
         this.progress = var4;
      }
   }
}

