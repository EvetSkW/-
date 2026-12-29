package ru.white.utils.render;

import ru.white.MoluchClient;
import ru.white.alt.AccountData;
import ru.white.manager.event_impl.RenderContextEvent;
import ru.white.module.api.settings.HudElementSetting;
import ru.white.module.impl.render.HudSettingsModule;
import ru.white.module.impl.render.ItemHud;
import ru.white.theme.ThemeColors;
import ru.white.utils.ItemRendererUtils;
import ru.white.utils.MinecraftAccessor;
import ru.white.utils.animation.AnimationState;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.math.TextFormatUtils;
import ru.white.utils.render.font.FontHelper;
import ru.white.utils.render.font.FontRegistry;

import java.awt.Color;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix3x2fStack;

@Environment(EnvType.CLIENT)
public final class HUDPreviewRenderer implements MinecraftAccessor {
   private final Set<String> fadingPreviews = new HashSet<>();

   public void render(HudSettingsModule var1, RenderContextEvent var2, boolean var3) {
      this.preview("chat-watermark", var3, var1.element.getValue("Water mark") && !var1.waterMark.active, () -> this.drawWatermark(var1.waterMark));
      this.preview(
         "chat-potions",
         var3,
         var1.element.getValue("Potions") && !var1.potion.active,
         () -> this.drawPotionsPreview(var1.potion, var2, var1.sizeHud.getValue() * var1.textScale() * var1.potion.elementScale)
      );
      this.preview(
         "chat-tracker",
         var3,
         var1.element.getValue("Use Tracker") && !var1.useTracker.active,
         () -> this.drawTrackerPreview(var1.useTracker, var1.useTracker.getName(), var1.sizeHud.getValue() * var1.textScale() * var1.useTracker.elementScale)
      );
      this.preview(
         "chat-notifications",
         var3,
         var1.element.getValue("Notifications") && !var1.notifications.active,
         () -> this.drawNotification(var1.notifications, var1.scaleFor(var1.notifications) * var1.textScale())
      );
      this.preview(
         "chat-music",
         var3,
         var1.element.getValue("Music Player") && !var1.music.active,
         () -> this.drawMusic(var1.music, var1.sizeHud.getValue() * var1.music.elementScale, var1.musicTextSize.getValue(), var1.musicIconSize.getValue())
      );
      this.preview(
         "chat-target",
         var3,
         var1.element.getValue("Target Hud") && !var1.targetHudDrag.active,
         () -> this.drawTargetPreview(
               var1.targetHudDrag,
               var2,
               var1.sizeHud.getValue() * var1.targetHudDrag.elementScale * var1.targetTextSize.getValue() * 0.9F,
               var1.targetIconSize.getValue()
            )
      );
      this.preview(
         "chat-cooldowns",
         var3,
         var1.element.getValue("Cooldowns") && !var1.cooldowns.active,
         () -> this.drawCooldownsPreview(var1.cooldowns, var1.cooldowns.getName(), var2, var1.sizeHud.getValue() * var1.cooldowns.elementScale)
      );
      this.preview(
         "chat-armor",
         var3,
         var1.element.getValue("Armor") && !var1.armor.active,
         () -> this.drawArmor(
               var1.armor,
               new ItemStack[]{
                  new ItemStack(Items.DIAMOND_BOOTS), new ItemStack(Items.DIAMOND_LEGGINGS), new ItemStack(Items.DIAMOND_CHESTPLATE), new ItemStack(Items.DIAMOND_HELMET)
               },
               new float[]{1.0F, 0.92F, 0.86F, 0.74F},
               var2,
               var1.sizeHud.getValue() * var1.armor.elementScale
            )
      );
      this.preview(
         "chat-inventory",
         var3,
         var1.element.getValue("Inventory") && !var1.inventory.active,
         () -> this.drawInventory(var1.inventory, var1.inventory.getName(), var2, var1.sizeHud.getValue() * var1.inventory.elementScale)
      );
      this.preview(
         "chat-item-hud",
         var3,
         var1.element.getValue("Item hud") && !var1.itemHud.active,
         () -> this.drawItemHud(var1.itemHud, var1.itemHud.getName(), var2, var1.sizeHud.getValue() * var1.itemHud.elementScale)
      );
      this.preview(
         "chat-totem-counter",
         var3,
         var1.element.getValue("Totem Counter") && !var1.totemCounter.active,
         () -> this.drawTotemCounterPreview(var1.totemCounter, var1, var2)
      );
   }

   private void preview(String var1, boolean var2, boolean var3, Runnable var4) {
      if (var2 && var3) {
         this.fadingPreviews.add(var1);
      }

      if (this.fadingPreviews.contains(var1)) {
         float var5 = AnimationState.progress(var1, var2 && var3);
         if (!(var5 <= 0.001F)) {
            AnimationState.begin(var5);

            try {
               var4.run();
            } finally {
               AnimationState.end();
            }
         } else {
            if (!var2 || !var3) {
               this.fadingPreviews.remove(var1);
            }
         }
      }
   }

   private void drawWatermark(HudElementSetting var1) {
      float var2 = HudSettingsModule.getInstance().scaleFor(var1) * 1.1F;
      FontHelper var3 = FontRegistry.sf_regular;
      float var4 = 6.0F * var2;
      float var5 = 7.0F * var2;
      float var6 = 6.0F * var2;
      float var7 = 7.0F * var2;
      int var8 = ThemeColors.getVisualColor();
      boolean var9 = HudSettingsModule.getInstance().watermarkIcons.getValue();
      String var10 = "SkuikDLC";
      String[][] var11 = new String[][]{
         {"nickname", "", "Fadee"}, {"fps", "FPS", "240"}, {"ping", "PING", "38"}, {"bps", "BPS", "4.2"}, {"tps", "TPS", "19.9"}, {"time", "", "21:35"}
      };
      float var12 = var4 * 2.0F + var3.getWidth(var10, var6);

      for (String[] var16 : var11) {
         var12 += var5 + (var9 ? var7 + 3.0F * var2 : 0.0F) + var3.getWidth(var16[2], var6);
         if (!var16[1].isEmpty()) {
            var12 += 3.0F * var2 + var3.getWidth(var16[1], var6);
         }
      }

      float var20 = 17.0F * var2;
      HudPanelDrawer.draw(var1.position.x, var1.position.y, var12, var20, 7.0F * var2, 1.0F);
      float var21 = var1.position.x + var4;
      float var25 = var1.position.y + 5.0F * var2;
      var3.drawGradient(var10, var21, var25, ThemeColors.getVisualColor(), ColorUtils.getColor(255), var6, 7);
      var21 += var3.getWidth(var10, var6) + var5;

      for (String[] var19 : var11) {
         if (var9) {
            DrawUtils.Texture.texture(
               Identifier.fromNamespaceAndPath("client", "textures/watermark/" + var19[0] + ".png"), var21, var1.position.y + (var20 - var7) * 0.5F, var7, var7, var8
            );
            var21 += var7 + 3.0F * var2;
         }

         var3.draw(var19[2], var21, var25, var6, ThemeColors.getTextColor());
         var21 += var3.getWidth(var19[2], var6);
         if (!var19[1].isEmpty()) {
            var21 += 3.0F * var2;
            var3.draw(var19[1], var21, var25, var6, ThemeColors.getDarkTextColor());
            var21 += var3.getWidth(var19[1], var6);
         }

         var21 += var5;
      }

      var1.active = true;
      var1.size.set(var12, var20);
   }

   private void drawPotionsPreview(HudElementSetting var1, RenderContextEvent var2, float var3) {
      String[][] var4 = new String[][]{
         {"Скорость", "II", "1:24", "mob_effect/speed"},
         {"Сила", "II", "0:48", "mob_effect/strength"},
         {"Огнестойкость", "", "4:12", "mob_effect/fire_resistance"}
      };
      float var5 = 6.5F * var3;
      float var6 = 7.0F * var3;
      float var7 = 4.0F * var3;
      float var8 = 76.0F * var3;

      for (String[] var12 : var4) {
         String var13 = var12[1].isEmpty()
            ? var12[0]
            : var12[0] + " " + TextFormatUtils.getColor(ColorUtils.getColor(150)) + var12[1];
         var8 = Math.max(
            var8,
            31.0F * var3
               + FontRegistry.sf_regular.getWidth(var13, var5)
               + FontRegistry.sf_regular.getWidth(var12[2], var5)
               + var6
         );
      }

      float var17 = Math.max(19.0F * var3, 22.0F * var3 + (float)var4.length * 13.0F * var3);
      this.panel(var1, var8, var17, var3);
      DrawUtils.Shape.rect(
         var1.position.x + 7.0F * var3,
         var1.position.y + 7.0F * var3,
         4.0F * var3,
         4.0F * var3,
         ColorUtils.replAlpha(ColorUtils.client(), 1.0F),
         4.0F * var3
      );
      FontRegistry.sf_regular
         .draw(
            "Effects",
            var1.position.x + 16.0F * var3,
            var1.position.y + 4.4F * var3,
            7.0F * var3,
            ColorUtils.multAlpha(ColorUtils.getColor(240), 1.0F)
         );

      for (int var18 = 0; var18 < var4.length; var18++) {
         float var19 = var1.position.y + 22.0F * var3 + (float)var18 * 13.0F * var3;
         String[] var20 = var4[var18];
         String var21 = var20[1].isEmpty()
            ? var20[0]
            : var20[0] + " " + TextFormatUtils.getColor(ColorUtils.getColor(150)) + var20[1];
         float var14 = FontRegistry.sf_regular.getWidth(var20[2], var5);
         float var15 = var1.position.x + var8 - 5.0F * var3 - var14 - var6 - var7;
         FontRegistry.sf_regular
            .drawFadingText(
               var21,
               var1.position.x + 5.0F * var3,
               var19,
               Math.max(1.0F, var8 - 10.0F * var3 - var14 - var6 - var7 - 5.0F * var3),
               ColorUtils.getColor(240),
               var5
            );
         DrawUtils.Shape.rect(
            var15 - 3.0F * var3, var19 - 1.5F * var3, var14 + 6.0F * var3, 9.5F * var3, ColorUtils.getColor(255, 0.045F), 4.75F * var3
         );
         FontRegistry.sf_regular.draw(var20[2], var15, var19 + 0.6F * var3, var5, ColorUtils.getColor(200));
         Matrix3x2fStack var16 = var2.getDrawContext().pose();
         var16.pushMatrix();
         var16.translate(var1.position.x + var8 - 5.0F * var3 - var6, var19);
         var16.scale(var6 / 12.0F, var6 / 12.0F);
         var2.getDrawContext().blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.withDefaultNamespace(var20[3]), 0, 0, 12, 12, ColorUtils.getColor(255));
         var16.popMatrix();
      }
   }

   private void drawTrackerPreview(HudElementSetting var1, String var2, float var3) {
      String var4 = "ExamplePlayer";
      String[][] var5 = new String[][]{{"Гепл", "0:23"}, {"Хорус", "0:08"}};
      float var6 = 6.5F * var3;
      float var7 = 78.0F * var3;
      var7 = Math.max(var7, 25.0F * var3 + FontRegistry.sf_regular.getWidth(var4, var6));

      for (String[] var11 : var5) {
         var7 = Math.max(
            var7,
            25.0F * var3
               + FontRegistry.sf_regular.getWidth(var11[0], var6)
               + FontRegistry.sf_regular.getWidth(var11[1], var6)
         );
      }

      float var15 = Math.max(24.0F * var3, 24.0F * var3 + 13.0F * var3 + (float)var5.length * 13.0F * var3);
      this.panel(var1, var7, var15, var3);
      FontRegistry.nightix_2
         .draw(
            "V", var1.position.x + 5.0F * var3, var1.position.y + 7.0F * var3, 5.0F * var3, ColorUtils.replAlpha(ColorUtils.client(), 1.0F)
         );
      FontRegistry.sf_regular
         .draw(
            var2,
            var1.position.x + 12.5F * var3,
            var1.position.y + 5.0F * var3,
            6.5F * var3,
            ColorUtils.multAlpha(ColorUtils.getColor(240), 1.0F)
         );
      float var16 = var1.position.y + 24.0F * var3;
      FontRegistry.category
         .draw("Q", var1.position.x + 7.0F * var3, var16 + 0.9F * var3, var6, ColorUtils.replAlpha(ColorUtils.client(), 1.0F));
      FontRegistry.sf_regular
         .drawFadingText(var4, var1.position.x + 15.0F * var3, var16, var7 - 15.0F * var3 - 7.0F * var3, ColorUtils.getColor(240), var6);
      var16 += 13.0F * var3;

      for (String[] var13 : var5) {
         DrawUtils.Shape.rect(
            var1.position.x + 7.0F * var3, var16 + 2.0F * var3, 2.0F * var3, 5.0F * var3, ColorUtils.getColor(240), 1.0F * var3
         );
         FontRegistry.sf_regular
            .draw(var13[0], var1.position.x + 12.0F * var3, var16, var6, ColorUtils.getColor(240));
         FontRegistry.sf_regular
            .draw(
               var13[1],
               var1.position.x + var7 - 7.0F * var3 - FontRegistry.sf_regular.getWidth(var13[1], var6),
               var16,
               var6,
               ColorUtils.getColor(200)
            );
         var16 += 13.0F * var3;
      }
   }

   private void drawNotification(HudElementSetting var1, float var2) {
      String var3 = "Attack Aura";
      String var4 = TextFormatUtils.getColor(ThemeColors.getHudColor())
         + var3
         + TextFormatUtils.reset()
         + " активирована";
      float var5 = 6.5F * var2;
      float var6 = 12.0F * var2 + FontRegistry.sf_regular.getWidth(var4, var5);
      float var7 = 16.0F * var2;
      float var8 = 2.0F;
      float var9 = (float)mc.getWindow().getGuiScale();
      float var10 = var8 / var9;
      int var11 = (int)((float)mc.getWindow().getGuiScaledWidth() / var10);
      float var12 = (float)var11 / 2.0F - var6 / 2.0F;
      var1.targetPosition.x = var12;
      var1.position.x = var12;
      HudPanelDrawer.draw(var12, var1.position.y, var6, var7, 7.0F * var2, 1.0F);
      FontRegistry.sf_regular
         .drawCentered(var4, var12 + var6 / 2.0F, var1.position.y + 3.6F * var2, var5, ColorUtils.getColor(255));
      var1.active = true;
      var1.size.set(var6, var7);
   }

   private void drawMusic(HudElementSetting var1, float var2, float var3, float var4) {
      float var5 = 108.0F * var2;
      float var6 = 36.0F * var2;
      float var7 = 5.0F * var2;
      float var8 = 28.0F * var2 * var4;
      this.panelRadius(var1, var5, var6, 8.0F * var2);
      float var9 = var1.position.x + var7;
      float var10 = var1.position.y + var7;
      DrawUtils.Shape.rect(
         var9, var10, var8, var8, ColorUtils.multAlpha(new Color(30, 30, 36).getRGB(), 1.0F), 7.0F * var2
      );
      FontRegistry.icon
         .drawCentered("M", var9 + var8 / 2.0F, var10 + var8 / 2.0F - 1.75F * var2, 3.75F * var2, ThemeColors.getHudColor());
      float var11 = var9 + var8 + 6.0F * var2;
      float var12 = var1.position.x + var5 - var7 - var11;
      FontRegistry.sf_regular
         .drawFadingText("the good music", var11, var10, var12, ColorUtils.getColor(255), 7.0F * var2 * var3);
      FontRegistry.sf_regular
         .drawFadingText("MusicHud", var11, var10 + 8.0F * var2, var12, ColorUtils.getColor(165), 5.5F * var2 * var3);
      float var13 = var1.position.y + 20.0F * var2;
      DrawUtils.Shape.rect(var11, var13, var12, 2.0F * var2, ColorUtils.getColor(0, 0.1F), 1.0F * var2);
      DrawUtils.Shape.rect(var11, var13, var12 * 0.58F, 2.0F * var2, ColorUtils.client(), 1.0F * var2);
      FontRegistry.sf_regular
         .draw("1:42 / 2:58", var11, var1.position.y + 27.0F * var2, 5.0F * var2, ColorUtils.getColor(135));
      float var14 = var1.position.x + var5 - var7;
      float var15 = var1.position.y + 26.0F * var2;
      float var16 = 8.0F * var2;
      float var17 = 7.0F * var2;
      float var18 = var14 - var16 * 2.0F - var17;
      float var19 = var14 - var16 - var17;
      float var20 = var14 - var17;
      DrawUtils.Shape.rect(
         var19, var15, var17, var17, ColorUtils.replAlpha(ColorUtils.client(), 0.12F), 3.5F * var2
      );
      FontRegistry.icon
         .drawCentered("O", var18 + var17 / 2.0F, var15 + 1.5F * var2, 4.5F * var2, ThemeColors.getHudColor(0.6F));
      FontRegistry.icon
         .drawCentered("V", var19 + var17 / 2.0F, var15 + 1.5F * var2, 4.5F * var2, ThemeColors.getHudColor());
      FontRegistry.icon
         .drawCentered("N", var20 + var17 / 2.0F, var15 + 1.5F * var2, 4.5F * var2, ThemeColors.getHudColor(0.6F));
   }

   private void drawTargetPreview(HudElementSetting var1, RenderContextEvent var2, float var3, float var4) {
      float var5 = 112.0F * var3;
      float var6 = 35.0F * var3;
      float var7 = 6.0F * var3;
      float var8 = 28.0F * var3 * var4;
      float var9 = var1.position.x + 38.0F * var3;
      float var10 = 7.0F * var3;
      float var11 = 5.5F * var3;
      float var12 = 10.0F * var3;
      this.panelRadius(var1, var5, var6, 8.0F * var3);
      float var13 = var1.position.x + var7;
      float var14 = var1.position.y + var7 - 2.5F * var3;
      DrawUtils.Shape.rect(
         var13 - 1.0F * var3,
         var14 - 1.0F * var3,
         var8 + 2.0F * var3,
         var8 + 2.0F * var3,
         ColorUtils.replAlpha(ColorUtils.client(), 0.18F),
         7.0F * var3
      );
      DrawUtils.Shape.rect(var13, var14, var8, var8, ColorUtils.getColor(0, 0.62F), 7.0F * var3);
      String var15 = "16 HP";
      float var16 = var5 - 38.0F * var3 - var7;
      float var17 = FontRegistry.sf_regular.getWidth(var15, var11);
      boolean var18 = HudSettingsModule.getInstance().targetAbsorptionBar.getValue();
      float var19 = var18 ? FontRegistry.sf_regular.getWidth("+3.9", var11) : 0.0F;
      FontRegistry.sf_regular
         .drawFadingText(
            "ExamplePlayer", var9, var1.position.y + 5.0F * var3, Math.max(1.0F, var16 - var17 - var19 - 2.0F * var3), ColorUtils.getColor(255), var10
         );
      FontRegistry.sf_regular
         .draw(
            var15,
            var9 + var16 - var17 - var19 - 2.0F * var3,
            var1.position.y + 6.0F * var3,
            var11,
            ColorUtils.replAlpha(ColorUtils.getColor(95, 220, 115), 1.0F)
         );
      if (var18) {
         FontRegistry.sf_regular
            .draw(
               "+3.9",
               var9 + var16 - var19,
               var1.position.y + 6.0F * var3,
               var11,
               ColorUtils.replAlpha(ColorUtils.getColor(255, 205, 85), 1.0F)
            );
      }

      float var20 = var1.position.y + var6 + 2.0F * var3;
      float var21 = 6.0F * var3;
      this.panelRadiusAt(var1.position.x, var20, var5, var21, 2.0F * var3);
      float var22 = var1.position.x + 1.0F * var3;
      float var23 = var20 + 1.0F * var3;
      float var24 = var5 - 2.0F * var3;
      float var25 = var21 - 2.0F * var3;
      HudPanelDrawer.drawTrack(var22, var23, var24, var25, 2.0F * var3, 1.0F);
      int var26 = HudSettingsModule.getInstance().targetHealthColor.is("Здоровье")
         ? ColorUtils.overCol(ColorUtils.getColor(255, 205, 85), ColorUtils.getColor(95, 220, 115), 0.6F)
         : ThemeColors.getHudColor();
      DrawUtils.Shape.rect(var22, var23, var24 * 0.75F, var25, var26, 2.0F * var3);
      if (var18) {
         float var27 = var24 * 0.19500001F;
         DrawUtils.Shape.rect(
            var22 + var24 - var27, var23, var27, var25, ColorUtils.getColor(255, 212, 92), 2.0F * var3
         );
      }

      HudSettingsModule var43 = HudSettingsModule.getInstance();
      ArrayList var28 = new ArrayList();
      ArrayList var29 = new ArrayList();
      if (var43.targetShowMainHand.getValue()) {
         var28.add(new ItemStack(Items.DIAMOND_SWORD));
         var29.add(false);
      }

      if (var43.targetShowOffHand.getValue()) {
         var28.add(new ItemStack(Items.TOTEM_OF_UNDYING));
         var29.add(false);
      }

      if (var43.targetShowArmor.getValue()) {
         var28.add(new ItemStack(Items.DIAMOND_HELMET));
         var28.add(new ItemStack(Items.DIAMOND_CHESTPLATE));
         var28.add(new ItemStack(Items.DIAMOND_LEGGINGS));
         var28.add(new ItemStack(Items.DIAMOND_BOOTS));

         for (int var30 = 0; var30 < 4; var30++) {
            var29.add(true);
         }
      }

      float var44 = var1.position.y + 21.0F * var3;
      float var31 = var12 + 1.5F * var3;
      boolean var32 = var43.targetArmorDurabilityBar.getValue();
      float[] var33 = new float[]{0.81F, 0.38F, 0.64F, 0.92F};
      int var34 = 0;
      Matrix3x2fStack var35 = var2.getDrawContext().pose();

      for (int var36 = 0; var36 < var28.size(); var36++) {
         float var37 = var9 + (float)var36 * var31;
         HudPanelDrawer.drawChip(var37, var44, var12, var12, 3.0F * var3, 1.0F);
         var35.pushMatrix();
         var35.translate(var37 + var12 / 2.0F, var44 + var12 / 2.0F);
         var35.scale(var12 / 16.0F, var12 / 16.0F);
         ItemRendererUtils.drawItemWithContext(var2.getDrawContext(), (ItemStack)var28.get(var36), -8.0F, -8.0F, 1.0F, 1.0F);
         var35.popMatrix();
         if ((Boolean)var29.get(var36) && var32) {
            float var38 = var33[var34++];
            float var39 = var12 * 0.85F;
            float var40 = Math.max(1.0F, 1.25F * var3);
            float var41 = var37 + (var12 - var39) / 2.0F;
            float var42 = var44 + var12 + 0.5F * var3;
            DrawUtils.Shape.rect(var41, var42, var39, var40, ColorUtils.getColor(0, 0.35F), var40 / 2.0F);
            DrawUtils.Shape.rect(var41, var42, Math.max(var40, var39 * var38), var40, durabilityColor(var38), var40 / 2.0F);
         }
      }

      var1.size.set(var5, var6 + 2.0F * var3 + var21);
   }

   private void panelRadiusAt(float var1, float var2, float var3, float var4, float var5) {
      HudPanelDrawer.draw(var1, var2, var3, var4, var5, 1.0F);
   }

   private void drawCooldownsPreview(HudElementSetting var1, String var2, RenderContextEvent var3, float var4) {
      ItemStack[] var5 = new ItemStack[]{new ItemStack(Items.CROSSBOW), new ItemStack(Items.ENDER_PEARL)};
      String[][] var6 = new String[][]{{"Example Cooldown", "9s"}, {"Ender Pearl", "4.2s"}};
      float[] var7 = new float[]{0.7F, 0.38F};
      float var8 = 6.0F * var4;
      float var9 = 15.0F * var4;
      float var10 = 14.5F * var4;
      float var11 = 7.0F * var4;
      float var12 = 88.0F * var4;

      for (String[] var16 : var6) {
         var12 = Math.max(
            var12,
            var8 * 2.0F
               + var11
               + 4.5F * var4
               + FontRegistry.sf_regular.getWidth(var16[0], 6.6F * var4)
               + FontRegistry.sf_regular.getWidth(var16[1], 6.0F * var4)
               + 32.0F * var4
         );
      }

      float var26 = var9 + (float)var6.length * var10;
      float var27 = var1.position.x;
      float var28 = var1.position.y;
      HudPanelDrawer.draw(var27, var28, var12, var26, 8.0F * var4, 1.0F);
      DrawUtils.Shape.rect(
         var27 + var8, var28 + 5.0F * var4, 4.0F * var4, 4.0F * var4, ThemeColors.getHudColor(), 4.0F * var4
      );
      FontRegistry.sf_regular
         .draw(var2, var27 + var8 + 8.0F * var4, var28 + 3.5F * var4, 6.8F * var4, ColorUtils.getColor(219));

      for (int var29 = 0; var29 < var6.length; var29++) {
         float var17 = var28 + var9 + (float)var29 * var10;
         float var18 = var17 + var10 / 2.0F;
         ItemRendererUtils.drawItemCenteredWithContext(var3.getDrawContext(), var5[var29], var27 + var8 + var11 / 2.0F, var18, var11 / 16.0F, 1.0F);
         float var19 = 6.6F * var4;
         FontRegistry.sf_regular
            .draw(
               var6[var29][0],
               var27 + var8 + var11 + 4.5F * var4,
               var18 - FontRegistry.sf_regular.getHeight(var19) / 2.0F - 0.2F * var4,
               var19,
               ColorUtils.getColor(219)
            );
         float var20 = 6.0F * var4;
         float var21 = FontRegistry.sf_regular.getWidth(var6[var29][1], var20);
         float var22 = 11.0F * var4;
         float var23 = var21 + 24.0F * var4;
         float var24 = var27 + var12 - var23 - var8;
         float var25 = var18 - var22 / 2.0F;
         RenderUtils.rect(var24, var25, var23, var22, ColorUtils.getColor(18, 18, 20, 210), var22 / 2.0F);
         RenderUtils.outline(var24, var25, var23, var22, 0.6F * var4, ColorUtils.getColor(255, 0.08F), var22 / 2.0F);
         FontRegistry.sf_regular
            .draw(
               var6[var29][1],
               var24 + 4.0F * var4,
               var18 - FontRegistry.sf_regular.getHeight(var20) / 2.0F,
               var20,
               ColorUtils.getColor(219)
            );
         DrawUtils.Shape.roundedCircleProgress(
            var3.getDrawContext(),
            var24 + var23 - 7.0F * var4,
            var18,
            2.6F * var4,
            0.9F * var4,
            var7[var29],
            ColorUtils.getColor(255, 0.1F),
            ThemeColors.getHudColor(),
            ThemeColors.getHudColor()
         );
      }

      var1.active = true;
      var1.size.set(var12, var26);
   }

   private static String cleanName(String var0) {
      String var1 = var0.replaceAll("[★☆✦✧✪✫✬✭✮✯✰]", "").replaceAll("[\\[\\]]", "").replaceAll("\\s+", " ").trim();
      return var1.isEmpty() ? var0.trim() : var1;
   }

   private static int durabilityColor(float var0) {
      int var1 = ColorUtils.getColor(255, 75, 75);
      int var2 = ColorUtils.getColor(255, 205, 85);
      int var3 = ColorUtils.getColor(95, 220, 115);
      return var0 < 0.5F ? ColorUtils.overCol(var1, var2, var0 * 2.0F) : ColorUtils.overCol(var2, var3, (var0 - 0.5F) * 2.0F);
   }

   private void drawArmor(HudElementSetting var1, ItemStack[] var2, float[] var3, RenderContextEvent var4, float var5) {
      float var6 = 18.0F * var5;
      float var7 = (4.0F + (float)var2.length * 18.0F) * var5;
      float var8 = 21.0F * var5;
      this.panelRadius(var1, var7, var8, 6.0F * var5);

      for (int var9 = 0; var9 < var2.length; var9++) {
         float var10 = var1.position.x + 3.0F * var5 + (float)var9 * var6;
         ItemRendererUtils.drawItemWithContext(var4.getDrawContext(), var2[var9], var10, var1.position.y + 1.0F * var5, var5, 1.0F);
         float var11 = 14.0F * var5;
         float var12 = 1.5F * var5;
         float var13 = var10 + 1.0F * var5;
         float var14 = var1.position.y + 18.0F * var5;
         DrawUtils.Shape.rect(var13, var14, var11, var12, ColorUtils.getColor(0, 0.35F), var12 / 2.0F);
         DrawUtils.Shape.rect(
            var13, var14, Math.max(var12, var11 * var3[var9]), var12, durabilityColor(var3[var9]), var12 / 2.0F
         );
      }
   }

   private void drawInventory(HudElementSetting var1, String var2, RenderContextEvent var3, float var4) {
      float var5 = 18.0F * var4;
      float var6 = 9.0F * var5 + 10.0F * var4;
      float var7 = 3.0F * var5 + 16.0F * var4;
      this.panel(var1, var6, var7, var4);
      DrawUtils.Shape.rect(
         var1.position.x + 7.0F * var4, var1.position.y + 7.0F * var4, 4.0F * var4, 4.0F * var4, ThemeColors.getHudColor(), 4.0F * var4
      );
      FontRegistry.sf_regular
         .draw(var2, var1.position.x + 16.0F * var4, var1.position.y + 4.0F * var4, 5.5F * var4, ThemeColors.getTextColor());
      ItemStack[] var8 = new ItemStack[]{
         new ItemStack(Items.ENDER_PEARL, 16),
         new ItemStack(Items.GOLDEN_APPLE, 8),
         new ItemStack(Items.TOTEM_OF_UNDYING),
         new ItemStack(Items.DIAMOND_SWORD),
         new ItemStack(Items.OBSIDIAN, 64),
         new ItemStack(Items.EXPERIENCE_BOTTLE, 32)
      };

      for (int var9 = 0; var9 < 27; var9++) {
         int var10 = var9 % 9;
         int var11 = 2 - var9 / 9;
         ItemStack var12 = var8[var9 % var8.length];
         ItemRendererUtils.drawItemWithContext(
            var3.getDrawContext(),
            var12,
            (float)((int)(var1.position.x + (5.0F + (float)var10 * 18.0F) * var4)),
            (float)((int)(var1.position.y + (10.0F + (float)var11 * 18.0F) * var4)),
            1.0F,
            1.0F
         );
      }
   }

   private void drawItemHud(HudElementSetting var1, String var2, RenderContextEvent var3, float var4) {
      ItemHud var5 = ItemHud.getInstance();
      Item[] var6 = var5.getPreviewItems();
      String[] var7 = var5.getPreviewBindNames();
      float var8 = 20.0F * var4;
      float var9 = 1.0F * var4;
      float var10 = 5.0F * var4;
      float var11 = FontRegistry.sf_regular.getHeight(var10);
      float var12 = var11 + 6.0F * var4;
      float[] var13 = new float[var6.length];
      float var14 = 0.0F;
      float var15 = 0.0F;

      for (int var16 = 0; var16 < var6.length; var16++) {
         if (var16 > 0) {
            float var17 = FontRegistry.sf_regular.getWidth(var7[var16 - 1], var10) + 8.0F * var4;
            float var18 = FontRegistry.sf_regular.getWidth(var7[var16], var10) + 8.0F * var4;
            var14 += Math.max(24.0F * var4, (var17 + var18) / 2.0F) + var9;
         }

         var13[var16] = var14;
         var15 = Math.max(var15, var14 + var8);
      }

      if (var6.length == 0) {
         if (var1.hideWhenEmpty) {
            var1.active = false;
            var1.size.set(var15, var8);
         } else {
            HudPanelDrawer.drawEmpty(var1, null, 24.0F * var4, var8, 5.0F * var4, var4);
         }
      } else {
         var1.active = var6.length > 0;
         var1.size.set(var15, var8);

         for (int var26 = 0; var26 < var6.length; var26++) {
            float var27 = var1.position.x + var13[var26];
            float var19 = var1.position.y;
            HudPanelDrawer.draw(var27, var19, var8, var8, 5.0F * var4, 1.0F);
            var3.getDrawContext().pose().pushMatrix();
            var3.getDrawContext().pose().translate(var27 + var8 / 2.0F, var19 + var8 / 2.0F - 1.0F * var4);
            var3.getDrawContext().pose().scale(0.5F * var4, 0.5F * var4);
            ItemRendererUtils.drawItemWithContext(var3.getDrawContext(), new ItemStack(var6[var26], 64), -8.0F, -9.0F, 1.0F, 1.0F);
            var3.getDrawContext().pose().popMatrix();
            String var20 = "x64";
            float var21 = 5.0F * var4;
            float var22 = FontRegistry.sf_regular.getWidth(var20, var21);
            FontRegistry.sf_regular
               .draw(var20, var27 + var8 - var22 - 3.0F * var4, var19 + var8 - 8.0F * var4, var21, ThemeColors.getTextColor());
            float var23 = FontRegistry.sf_regular.getWidth(var7[var26], var10) + 8.0F * var4;
            float var24 = var27 - var23 / 2.0F + var8 / 2.0F;
            float var25 = var19 - var12 / 2.0F - 9.0F * var4;
            HudPanelDrawer.drawChip(var24, var25, var23, var12, 4.0F * var4, 1.0F);
            FontRegistry.sf_regular
               .drawCentered(var7[var26], var27 + var8 / 2.0F, var19 - var11 / 2.0F - 9.0F * var4, var10, ThemeColors.getTextColor());
         }
      }
   }

   private void drawTotemCounterPreview(HudElementSetting var1, HudSettingsModule var2, RenderContextEvent var3) {
      float var4 = var2.scaleFor(var1);
      float var5 = var1.position.x;
      float var6 = var1.position.y;
      float var7 = 18.0F * var4;
      FontHelper var8 = FontRegistry.sf_bold;
      float var9 = 8.5F * var4;
      String var10 = "4";
      float var11 = var8.getWidth(var10, var9);
      float var12 = 4.5F * var4 + 14.0F * var4 + 4.5F * var4 + var11 + 4.5F * var4;
      var1.active = true;
      var1.size.set(var12, var7);
      HudPanelDrawer.draw(var5, var6, var12, var7, var7 / 2.0F, 1.0F);
      float var13 = var6 + var7 / 2.0F;
      float var14 = var5 + 4.5F * var4;
      float var15 = 14.0F * var4;
      DrawUtils.Shape.rect(
         var14, var13 - var15 / 2.0F, var15, var15, ColorUtils.replAlpha(ColorUtils.client(), 0.1F), var15 / 2.0F
      );
      DrawUtils.Shape.outline(
         var14, var13 - var15 / 2.0F, var15, var15, 0.3F, ColorUtils.replAlpha(ColorUtils.client(), 0.25F), var15 / 2.0F
      );
      ItemRendererUtils.drawItemCenteredWithContext(
         var3.getDrawContext(), Items.TOTEM_OF_UNDYING.getDefaultInstance(), var14 + var15 / 2.0F, var13, 11.0F * var4 / 16.0F, 1.0F
      );
      float var16 = var5 + var12 - 4.5F * var4 - var11 / 2.0F;
      var8.draw(var10, var16 - var11 / 2.0F, var13 - var8.getHeight(var9) / 2.0F, var9, ColorUtils.client());
   }

   private void panel(HudElementSetting var1, float var2, float var3, float var4) {
      this.panelRadius(var1, var2, var3, 7.0F * var4);
   }

   private void panelRadius(HudElementSetting var1, float var2, float var3, float var4) {
      HudPanelDrawer.draw(var1.position.x, var1.position.y, var2, var3, var4, 1.0F);
      var1.active = true;
      var1.size.set(var2, var3);
   }
}
