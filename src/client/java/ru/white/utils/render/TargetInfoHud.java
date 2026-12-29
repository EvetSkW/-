package ru.white.utils.render;

import ru.white.MoluchClient;
import ru.white.alt.AccountData;
import ru.white.manager.event_impl.RenderContextEvent;
import ru.white.module.api.settings.HudElementSetting;
import ru.white.module.impl.combat.AimAssistModule;
import ru.white.module.impl.combat.AttackAura;
import ru.white.module.impl.combat.LegitAuraModule;
import ru.white.module.impl.combat.TriggerBot;
import ru.white.module.impl.render.HudSettingsModule;
import ru.white.module.impl.utils.NameProtectModule;
import ru.white.theme.ThemeColors;
import ru.white.utils.ItemRendererUtils;
import ru.white.utils.animation.AnimationEasing;
import ru.white.utils.animation.Animator;
import ru.white.utils.animation.EaseOutQuad;
import ru.white.utils.animation.EasingDirection;
import ru.white.utils.animation.EasingFunctions;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.math.PulseTimer;
import ru.white.utils.player.ServerInfoTracker;
import ru.white.utils.render.font.FontRegistry;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Locale;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.numbers.StyledFormat;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ReadOnlyScoreInfo;
import org.joml.Matrix3x2fStack;

@Environment(EnvType.CLIENT)
public class TargetInfoHud implements HudRenderer {
   private static float S = 1.0F;
   private static float ITEM_SIZE = 10.0F * S;
   private static float W_BASE = 112.0F * S;
   private static float H_BASE = 35.0F * S;
   private static float RADIUS = 8.0F * S;
   private static float ANIM_OFFSET = 7.0F * S;
   private static float PAD = 5.0F * S;
   private static float FACE_SIZE = 28.0F * S;
   private static float CONTENT_X = 38.0F * S;
   private static float NAME_SIZE = 7.0F * S;
   private static float META_SIZE = 5.5F * S;
   private static float BAR_HEIGHT = 6.0F * S;
   private final AnimationEasing openAnimation = new EaseOutQuad(200, 1.0);
   private final Animator settingsAnimation = new Animator();
   private final Animator animHP = new Animator();
   private final Animator animHpText = new Animator();
   private final PulseTimer time = new PulseTimer();
   private LivingEntity target;
   private boolean inWorld;
   private boolean empty = true;
   private boolean settingsOpen;
   private float lastX;
   private float lastY;
   private float lastW;
   private float lastH;
   private float popupX;
   private float popupY;
   private float popupW;
   private float popupH;
   private float hpColorX;
   private float hpColorY;
   private float hpColorW;
   private float hpColorH;
   private float view1X;
   private float view1Y;
   private float view1W;
   private float view1H;
   private float view2X;
   private float view2Y;
   private float view2W;
   private float view2H;

   @Override
   public void onRender(HudElementSetting var1, HudSettingsModule var2) {
   }

   @Override
   public boolean isEmpty() {
      return this.empty;
   }

   public void onRender(HudElementSetting var1, HudSettingsModule var2, RenderContextEvent var3) {
      S = var2.scaleFor(var1) * HudSettingsModule.getInstance().targetTextSize.getValue() * 0.9F;
      float var4 = HudSettingsModule.getInstance().targetIconSize.getValue();
      ITEM_SIZE = 10.0F * S;
      W_BASE = 112.0F * S;
      H_BASE = 35.0F * S;
      RADIUS = 8.0F * S;
      ANIM_OFFSET = 7.0F * S;
      PAD = 5.0F * S;
      FACE_SIZE = 28.0F * S * var4;
      CONTENT_X = 38.0F * S;
      NAME_SIZE = 7.0F * S;
      META_SIZE = 5.5F * S;
      BAR_HEIGHT = 6.0F * S;
      if (mc.player != null && mc.level != null) {
         LivingEntity var5 = this.getCombatTarget();
         if (var5 != null) {
            this.target = var5;
            this.time.reset();
         }

         if (var5 == null && mc.hitResult instanceof EntityHitResult var6 && var6.getEntity() instanceof LivingEntity var7) {
            this.target = var7;
            this.time.reset();
         }

         this.inWorld = this.target != null && mc.level != null && !this.target.isRemoved();
         boolean var39 = !this.inWorld || this.time.finished(400.0);
         this.empty = var39;
         this.openAnimation.setDirection(var39 ? EasingDirection.BACKWARDS : EasingDirection.FORWARDS);
         if (!((double)this.openAnimation.getOutput() <= 0.0) && this.target != null) {
            ItemStack var40 = this.getEatingOrDrinkingItem(this.target);
            boolean var42 = !var40.isEmpty();
            boolean var9 = var2.targetAbsorptionBar.getValue();
            float var10 = H_BASE + 2.0F * S + BAR_HEIGHT;
            var1.active = true;
            var1.size.set(var1.width(W_BASE), var1.height(var10));
            float var11 = var1.position.x;
            float var12 = var1.position.y;
            float var13 = var1.size.x;
            float var14 = var1.height(H_BASE);
            float var15 = this.openAnimation.getOutput();
            this.lastX = var11;
            this.lastY = var12;
            this.lastW = var13;
            this.lastH = var14;
            float var16 = -ANIM_OFFSET * (1.0F - var15);
            float var17 = ANIM_OFFSET * (1.0F - var15);
            HudPanelDrawer.draw(var11, var12, var13, var14, RADIUS, var15);
            float var18 = var11 + PAD + var16;
            float var19 = var12 + PAD - 1.5F * S;
            DrawUtils.Shape.rect(
               var18 - 1.0F * S,
               var19 - 1.0F * S,
               FACE_SIZE + 2.0F * S,
               FACE_SIZE + 2.0F * S,
               ColorUtils.replAlpha(ColorUtils.client(), var15 * 0.18F),
               7.0F * S
            );
            if (var42) {
               this.drawBlurredFace(this.target, var3.getPartialTicks(), var18, var19, var15);
               this.renderUseOverlay(var3, var40, var18, var19, FACE_SIZE, var15, this.target);
            } else {
               this.drawFace(this.target, var3.getPartialTicks(), var18, var19, var15);
            }

            this.animHpText.update();
            this.animHpText.run((double)this.getHealth(this.target), 0.15F, EasingFunctions.LINEAR);
            float var20 = var11 + CONTENT_X + var17;
            int var21 = this.getHealthColor(this.target);
            float var22 = this.animHpText.get();
            boolean var23 = !ServerInfoTracker.isCopyTime() && this.target.isInvisible();
            String var24 = var23 ? "null" : String.format("%.0f", var22);
            String var25 = this.formatHealth(this.target.getAbsorptionAmount());
            String var26 = this.target
               .getName()
               .getString()
               .replace(
                  mc.player.getName().getString(),
                  MoluchClient.get().moduleManager().get(NameProtectModule.class).isEnabled()
                     ? "SkuikDLC"
                     : mc.player.getName().getString()
               );
            float var27 = var13 - CONTENT_X - PAD;
            String var28 = var24 + " HP";
            float var29 = FontRegistry.sf_regular.getWidth(var28, META_SIZE);
            float var30 = var9 && this.target.getAbsorptionAmount() > 0.0F
               ? FontRegistry.sf_regular.getWidth("+" + var25, META_SIZE)
               : 0.0F;
            FontRegistry.sf_regular
               .drawFadingText(
                  var26, var20, var12 + 5.0F * S, Math.max(1.0F, var27 - var29 - var30 - 2.0F * S), ColorUtils.getColor(255, var15), NAME_SIZE
               );
            float var31 = var20 + var27 - var29 - (var30 > 0.0F ? var30 + 2.0F * S : 0.0F);
            FontRegistry.sf_regular
               .draw(var28, var31, var12 + 6.0F * S, META_SIZE, ColorUtils.replAlpha(ColorUtils.getColor(136, 136, 143), var15));
            if (var30 > 0.0F) {
               FontRegistry.sf_regular
                  .draw(
                     "+" + var25,
                     var20 + var27 - var30,
                     var12 + 6.0F * S,
                     META_SIZE,
                     ColorUtils.replAlpha(ColorUtils.getColor(255, 212, 92), var15)
                  );
            }

            this.renderEquipment(var3, this.target, var20, var12 + 21.0F * S, var15);
            float var32 = var12 + H_BASE + 2.0F * S;
            HudPanelDrawer.draw(var11, var32, var13, BAR_HEIGHT, RADIUS, var15);
            float var33 = var11 + 1.0F * S;
            float var34 = var32 + 1.0F * S;
            float var35 = var13 - 2.0F * S;
            float var36 = BAR_HEIGHT - 2.0F * S;
            HudPanelDrawer.drawTrack(var33, var34, var35, var36, 2.0F * S, var15);
            this.animHP.update();
            this.animHP
               .run(
                  var23
                     ? (double)var35
                     : (double)(var35 * Mth.clamp(this.target.getHealth() / Math.max(1.0F, this.target.getMaxHealth()), 0.0F, 1.0F)),
                  0.35F,
                  EasingFunctions.LINEAR
               );
            float var37 = Mth.clamp(this.animHP.get(), 0.0F, var35);
            if (var37 > 0.0F) {
               int var38 = var2.targetHealthColor.is("Здоровье") ? ColorUtils.replAlpha(var21, var15) : ThemeColors.getHudColor(var15);
               DrawUtils.Shape.rect(var33, var34, var37, var36, var38, 2.0F * S);
            }

            if (var9 && this.target.getAbsorptionAmount() > 0.0F) {
               float var43 = var35 * Mth.clamp(this.target.getAbsorptionAmount() / 20.0F, 0.0F, 1.0F);
               DrawUtils.Shape.rect(
                  var33 + var35 - var43, var34, var43, var36, ColorUtils.replAlpha(ColorUtils.getColor(255, 212, 92), var15), 2.0F * S
               );
            }
         } else {
            if (var39 && !var1.hideWhenEmpty) {
               if (mc.gui.screen() instanceof ChatScreen) {
                  var1.active = false;
                  return;
               }

               HudPanelDrawer.drawEmpty(
                  var1, HudSettingsModule.getInstance().targetHudDrag.getName(), var1.width(W_BASE), var1.height(H_BASE), RADIUS, S
               );
            } else {
               var1.active = false;
            }
         }
      }
   }

   private ItemStack getEatingOrDrinkingItem(LivingEntity var1) {
      if (var1 != null && var1.isUsingItem()) {
         ItemStack var2 = var1.getUseItem();
         if (var2.isEmpty()) {
            return ItemStack.EMPTY;
         } else {
            ItemUseAnimation var3 = var2.getUseAnimation();
            return var3 != ItemUseAnimation.EAT && var3 != ItemUseAnimation.DRINK ? ItemStack.EMPTY : var2;
         }
      } else {
         return ItemStack.EMPTY;
      }
   }

   private void renderUseOverlay(RenderContextEvent var1, ItemStack var2, float var3, float var4, float var5, float var6, LivingEntity var7) {
      float var8 = Math.min(14.0F * S, var5 * 0.52F);
      float var9 = var3 + (var5 - var8) / 2.0F;
      float var10 = var4 + 2.0F * S;
      Matrix3x2fStack var11 = var1.getDrawContext().pose();
      var11.pushMatrix();
      var11.translate(var9 + var8 / 2.0F, var10 + var8 / 2.0F);
      var11.scale(var8 / 16.0F, var8 / 16.0F);
      ItemRendererUtils.drawItemWithContext(var1.getDrawContext(), var2, -8.0F, -8.0F, var6, var6);
      var11.popMatrix();
      int var12 = Math.max(1, var2.getUseDuration(var7));
      float var13 = Math.max(0.0F, (float)var7.getUseItemRemainingTicks() / 20.0F);
      String var14 = String.format(Locale.ROOT, "%.1f сек", var13);
      float var15 = 4.2F * S;
      float var16 = FontRegistry.sf_regular.getWidth(var14, var15);
      FontRegistry.sf_regular
         .draw(
            var14,
            var3 + (var5 - var16) / 2.0F,
            var4 + var5 - 6.5F * S,
            var15,
            ColorUtils.getColor(255, var6 * Mth.clamp(var13 * 20.0F / (float)var12, 0.35F, 1.0F))
         );
   }

   private void drawBlurredFace(LivingEntity var1, float var2, float var3, float var4, float var5) {
      float var6 = Math.max(0.8F, 1.35F * S);
      DrawUtils.Shape.rect(var3, var4, FACE_SIZE, FACE_SIZE, ColorUtils.getColor(0, var5 * 0.62F), 7.0F * S);
      float[] var7 = new float[]{-var6, 0.0F, var6};

      for (float var11 : var7) {
         for (float var15 : var7) {
            float var16 = var11 == 0.0F && var15 == 0.0F ? 0.22F : 0.1F;
            this.drawFace(var1, var2, var3 + var11, var4 + var15, var5 * var16);
         }
      }
   }

   private LivingEntity getCombatTarget() {
      if (MoluchClient.get().moduleManager().get(AttackAura.class).isEnabled()
         && AttackAura.target != null) {
         return AttackAura.target;
      } else if (MoluchClient.get().moduleManager().get(TriggerBot.class).isEnabled()
         && TriggerBot.targets != null) {
         return TriggerBot.targets;
      } else {
         LegitAuraModule var1 = MoluchClient.get().moduleManager().get(LegitAuraModule.class);
         if (var1 != null && var1.isEnabled() && LegitAuraModule.target != null) {
            return LegitAuraModule.target;
         } else {
            return MoluchClient.get().moduleManager().get(AimAssistModule.class).isEnabled() ? AimAssistModule.target : null;
         }
      }
   }

   private void renderEquipment(RenderContextEvent var1, LivingEntity var2, float var3, float var4, float var5) {
      HudSettingsModule var6 = HudSettingsModule.getInstance();
      ArrayList var7 = new ArrayList();
      ArrayList var8 = new ArrayList();
      if (var6.targetShowMainHand.getValue()) {
         var7.add(var2.getMainHandItem());
         var8.add(false);
      }

      if (var6.targetShowOffHand.getValue()) {
         var7.add(var2.getOffhandItem());
         var8.add(false);
      }

      if (var6.targetShowArmor.getValue()) {
         for (EquipmentSlot var12 : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack var13 = var2.getItemBySlot(var12);
            if (!var13.isEmpty()) {
               var7.add(var13);
               var8.add(true);
            }
         }
      }

      if (!var7.isEmpty()) {
         boolean var19 = var6.targetArmorDurabilityBar.getValue();
         float var20 = ITEM_SIZE + 1.5F * S;

         for (int var21 = 0; var21 < var7.size(); var21++) {
            ItemStack var22 = (ItemStack)var7.get(var21);
            float var23 = var3 + (float)var21 * var20;
            HudPanelDrawer.drawChip(var23, var4, ITEM_SIZE, ITEM_SIZE, 3.0F * S, var5);
            if (!var22.isEmpty()) {
               Matrix3x2fStack var14 = var1.getDrawContext().pose();
               var14.pushMatrix();
               var14.translate(var23 + ITEM_SIZE / 2.0F, var4 + ITEM_SIZE / 2.0F);
               var14.scale(ITEM_SIZE / 16.0F, ITEM_SIZE / 16.0F);
               ItemRendererUtils.drawItemWithContext(var1.getDrawContext(), var22, -8.0F, -8.0F, var5, var5);
               var14.popMatrix();
            }

            if ((Boolean)var8.get(var21) && var19 && var22.isDamageableItem() && var22.getDamageValue() > 0) {
               float var24 = this.getItemDurability(var22);
               float var15 = ITEM_SIZE * 0.85F;
               float var16 = Math.max(1.0F, 1.25F * S);
               float var17 = var23 + (ITEM_SIZE - var15) / 2.0F;
               float var18 = var4 + ITEM_SIZE + 0.5F * S;
               DrawUtils.Shape.rect(var17, var18, var15, var16, ColorUtils.getColor(0, 0.35F * var5), var16 / 2.0F);
               DrawUtils.Shape.rect(
                  var17, var18, Math.max(var16, var15 * var24), var16, ColorUtils.replAlpha(this.getDurabilityColor(var24), var5), var16 / 2.0F
               );
            }
         }
      }
   }

   private String formatHealth(float var1) {
      return Math.abs(var1 - (float)Math.round(var1)) < 0.05F ? String.format(Locale.ROOT, "%.0f", var1) : String.format(Locale.ROOT, "%.1f", var1);
   }

   private float getItemDurability(ItemStack var1) {
      if (var1.isEmpty()) {
         return 1.0F;
      } else {
         int var2 = var1.getMaxDamage();
         if (var2 <= 0) {
            return 1.0F;
         } else {
            int var3 = var1.getDamageValue();
            return 1.0F - (float)var3 / (float)var2;
         }
      }
   }

   private int getDurabilityColor(float var1) {
      int var2 = ColorUtils.getColor(255, 75, 75);
      int var3 = ColorUtils.getColor(255, 205, 85);
      int var4 = ColorUtils.getColor(95, 220, 115);
      return var1 < 0.5F ? ColorUtils.overCol(var2, var3, var1 * 2.0F) : ColorUtils.overCol(var3, var4, (var1 - 0.5F) * 2.0F);
   }

   private int getHealthColor(LivingEntity var1) {
      float var2 = Mth.clamp(this.getHealth(var1) / Math.max(1.0F, var1.getMaxHealth()), 0.0F, 1.0F);
      int var3 = ColorUtils.getColor(255, 75, 75, 255);
      int var4 = ColorUtils.getColor(255, 205, 85, 255);
      int var5 = ColorUtils.getColor(95, 220, 115, 255);
      return var2 < 0.5F ? ColorUtils.overCol(var3, var4, var2 * 2.0F) : ColorUtils.overCol(var4, var5, (var2 - 0.5F) * 2.0F);
   }

   private float getHealth(LivingEntity var1) {
      float var2 = var1.getHealth();
      if (var1 instanceof Player var3 && mc.level != null) {
         Objective var4 = mc.level.getScoreboard().getDisplayObjective(DisplaySlot.BELOW_NAME);
         if (var4 != null) {
            var scoreInfo = mc.level.getScoreboard().getPlayerScoreInfo(var3, var4);
            MutableComponent var5 = scoreInfo == null
               ? net.minecraft.network.chat.Component.empty()
               : scoreInfo.formatValue(var4.numberFormatOrDefault(StyledFormat.NO_STYLE));

            try {
               var2 = Float.parseFloat(ColorUtils.removeFormatting(var5.getString()));
            } catch (Exception var7) {
            }
         }
      }

      return Mth.clamp(var2, 0.0F, var1.getMaxHealth());
   }

   private void drawFace(LivingEntity var1, float var2, float var3, float var4, float var5) {
      try {
         if (!(mc.getEntityRenderDispatcher().getRenderer(var1) instanceof LivingEntityRenderer var7)) {
            return;
         }

         LivingEntityRenderState var8 = (LivingEntityRenderState)var7.createRenderState(var1, var2);
         Identifier var9 = var7.getTextureLocation(var8);
         float var10 = var1.hurtTime > 0 ? (float)var1.hurtTime / 10.0F : 0.0F;
         short var11 = 255;
         int var12 = (int)(255.0F * (1.0F - var10));
         int var13 = (int)(255.0F * (1.0F - var10));
         int var14 = new Color(var11, var12, var13, (int)(255.0F * var5)).getRGB();
         DrawUtils.Texture.texture(
            var9, var3, var4, FACE_SIZE, FACE_SIZE, 0.125F, 0.125F, 0.25F, 0.25F, var14, 0.0F, 7.0F
         );
      } catch (Exception var15) {
      }
   }

   private boolean inRect(float var1, float var2, float var3, float var4, float var5, float var6) {
      return var1 >= var3 && var2 >= var4 && var1 <= var3 + var5 && var2 <= var4 + var6;
   }
}

