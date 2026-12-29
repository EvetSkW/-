package ru.white.module.impl.render;

import ru.white.MoluchClient;
import ru.white.manager.event_impl.ChatReplaceEvent;
import ru.white.manager.event_impl.CooldownTickEvent;
import ru.white.manager.event_impl.EmptyBaseEvent;
import ru.white.manager.event_impl.RenderContextEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.ModuleRegistry;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.FloatSetting;
import ru.white.module.api.settings.MultiBoolSetting;
import ru.white.module.impl.player.WorldUseTrackerModule;
import ru.white.module.impl.utils.NameProtectModule;
import ru.white.module.impl.utils.ReportHelperModule;
import ru.white.theme.ThemeColors;
import ru.white.utils.ItemRendererUtils;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.math.ProjectionUtils;
import ru.white.utils.math.TextFormatUtils;
import ru.white.utils.player.ServerInfoTracker;
import ru.white.utils.render.HudPanelDrawer;
import ru.white.utils.render.font.FontRegistry;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.chat.numbers.StyledFormat;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ReadOnlyScoreInfo;
import org.joml.Matrix3x2fStack;

@ModuleInfoAnnotation(
   name = "Name Tag",
   category = ModuleCategory.RENDER,
   desc = "Отображает ники, хп и броню сущностей"
)
@Environment(EnvType.CLIENT)
public class NameTagModule extends Module {
   public MultiBoolSetting targets = new MultiBoolSetting(
      this,
      "Кого показывать",
      new BoolSetting("Игроков", true),
      new BoolSetting("Голых игроков", true),
      new BoolSetting("Друзей", true),
      new BoolSetting("Невидимых", true),
      new BoolSetting("Мобов", true),
      new BoolSetting("Предметы", true)
   );
   public MultiBoolSetting display = new MultiBoolSetting(
      this,
      "Что показывать",
      new BoolSetting("Ник", true),
      new BoolSetting("Здоровье", true),
      new BoolSetting("Броню", true),
      new BoolSetting("Предметы в руках", false)
   );
   public FloatSetting size = new FloatSetting(this, "Размер", 1.0F, 0.6F, 1.6F, 0.05F);
   private final List<Entity> entities = new ArrayList<>();

   public static NameTagModule get() {
      return ModuleRegistry.get(NameTagModule.class);
   }

   @PriorityAnnotation
   public void onWorldLoad(EmptyBaseEvent var1) {
      this.entities.clear();
   }

   @PriorityAnnotation
   public void onTick(CooldownTickEvent var1) {
      this.entities.clear();
      if (mc.level != null) {
         for (Entity var3 : mc.level.entitiesForRendering()) {
            if (var3 instanceof Player) {
               Player var4 = (Player)var3;
               if (this.targets.getValue("Игроков")
                  && (var4.getCustomName() == null || !var4.getCustomName().getString().startsWith("Ghost_"))
                  && (this.targets.getValue("Невидимых") || !var4.isInvisible())
                  && (this.targets.getValue("Друзей") || !MoluchClient.get().friendManager().isFriend(var4.getName().getString()))
                  && (this.targets.getValue("Голых игроков") || hasArmor(var4))) {
                  this.entities.add(var3);
               }
            } else if (var3 instanceof LivingEntity) {
               if (this.targets.getValue("Мобов") && (this.targets.getValue("Невидимых") || !var3.isInvisible())) {
                  this.entities.add(var3);
               }
            } else if (var3 instanceof ItemEntity && this.targets.getValue("Предметы")) {
               this.entities.add(var3);
            }
         }
      }
   }

   @PriorityAnnotation(
      priority = 500
   )
   public void onTick(RenderContextEvent var1) {
      if (mc.gui.screen() != null) {
         return;
      }

      GuiGraphicsExtractor var2 = var1.getDrawContext();
      float var3 = var1.getPartialTicks();
      if (mc.level != null && mc.player != null) {
         for (Entity var5 : this.entities) {
            Vec3 var6 = var5.getPosition(var3);
            Vec3 var7 = var6.add(0.0, (double)var5.getBbHeight() + 0.28, 0.0);
            Vec3 var8 = ProjectionUtils.worldSpaceToScreenSpace(var7);
            if (Double.isFinite(var8.x) && Double.isFinite(var8.y) && !(var8.z < 0.0) && !(var8.z > 1.0)) {
               float var9 = (float)mc.gameRenderer.mainCamera().position().distanceTo(var7);
               if (!(var9 < 1.0F)) {
                  float var10 = (float)var8.x;
                  float var11 = (float)var8.y;
                  String var12 = "";
                  boolean var13 = false;
                  if (var5 instanceof Player var14) {
                     var13 = MoluchClient.get().friendManager().isFriend(var14.getName().getString())
                        || MoluchClient.get().friendManager().isFriend(var14.getScoreboardName());
                     String var17 = MoluchClient.get().moduleManager().get(NameProtectModule.class).isEnabled()
                           && MoluchClient.get().moduleManager().get(NameProtectModule.class).friends.getValue()
                           && MoluchClient.get().friendManager().isFriend(var14.getScoreboardName())
                        ? "Friend"
                        : toColoredString(var14.getDisplayName()).replace("⚡", "");
                     var12 = this.buildLivingLabel(var17.replace(mc.player.getName().getString(), "SkuikDLC"), var14);
                  } else if (var5 instanceof LivingEntity var15) {
                     var12 = this.buildLivingLabel(var15.getType().getDescription().getString(), var15);
                  } else if (var5 instanceof ItemEntity var16) {
                     ItemStack var21 = var16.getItem();
                     var12 = var21.getStyledHoverName().getString() + ChatFormatting.GRAY + " x" + ChatFormatting.WHITE + var16.getItem().getCount();
                  }

                  if (!var12.isBlank() || var5 instanceof LivingEntity && this.display.getValue("Броню")) {
                     this.renderTag(var2, var5, var12, var10, var11, var13, var3);
                     if (var5 instanceof Player) {
                        Player var18 = (Player)var5;
                        if (this.targets.getValue("Игроков") && this.display.getValue("Предметы в руках")) {
                           Vec3 var20 = ProjectionUtils.worldSpaceToScreenSpace(var6.add(0.0, -0.08, 0.0));
                           if (Double.isFinite(var20.x) && Double.isFinite(var20.y) && var20.z >= 0.0 && var20.z <= 1.0) {
                              this.renderHandItems(var2, var18, (float)var20.x, (float)var20.y);
                           }
                        }
                     }

                     if (var5 instanceof Player) {
                        Player var19 = (Player)var5;
                        if (this.targets.getValue("Игроков")) {
                           WorldUseTrackerModule.get().render(var2, var19, var10, var11 - 18.0F);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private String buildLivingLabel(String var1, LivingEntity var2) {
      StringBuilder var3 = new StringBuilder();
      if (this.display.getValue("Ник")) {
         var3.append(var1);
      }

      if (this.display.getValue("Здоровье")) {
         if (!var3.isEmpty()) {
            var3.append(" ");
         }

         float var4 = var2.isInvisible() ? 1000.0F : this.getHealth(var2);
         int var5 = ColorUtils.getHealthColor(var4, var2.getMaxHealth() + var2.getAbsorptionAmount());
         var3.append(TextFormatUtils.getColor(var5)).append(this.formatHealth(var4)).append(" HP");
      }

      return var3.toString();
   }

   private String formatHealth(float var1) {
      return Math.abs(var1 - (float)Math.round(var1)) < 0.05F ? Integer.toString(Math.round(var1)) : String.format(Locale.ROOT, "%.1f", var1);
   }

   private void renderHandItems(GuiGraphicsExtractor var1, Player var2, float var3, float var4) {
      ItemStack var5 = var2.getMainHandItem();
      ItemStack var6 = var2.getOffhandItem();
      if (!var5.isEmpty() || !var6.isEmpty()) {
         float var7 = this.size.getValue();
         float var8 = HudSettingsModule.getInstance().alphaHUD.getValue();
         float var9 = 11.0F * var7;
         float var10 = 2.0F * var7;
         float var11 = var9 * 2.0F + var10;
         float var12 = var3 - var11 / 2.0F;
         float var13 = var4 + 3.0F * var7;
         ItemStack var14 = var2.getMainArm() == HumanoidArm.RIGHT ? var6 : var5;
         ItemStack var15 = var2.getMainArm() == HumanoidArm.RIGHT ? var5 : var6;
         ItemStack[] var16 = new ItemStack[]{var14, var15};

         for (int var17 = 0; var17 < var16.length; var17++) {
            if (!var16[var17].isEmpty()) {
               float var18 = var12 + (float)var17 * (var9 + var10);
               HudPanelDrawer.drawChip(var18, var13, var9, var9, 4.0F * var7, var8);
               Matrix3x2fStack var19 = var1.pose();
               var19.pushMatrix();
               var19.translate(var18 + var9 / 2.0F, var13 + var9 / 2.0F);
               var19.scale(0.5F * var7, 0.5F * var7);
               ItemRendererUtils.drawItemWithContext(var1, var16[var17], -8.0F, -8.0F, 1.0F, 1.0F);
               var19.popMatrix();
            }
         }
      }
   }

   private void renderTag(GuiGraphicsExtractor var1, Entity var2, String var3, float var4, float var5, boolean var6, float var7) {
      ChatReplaceEvent var8 = new ChatReplaceEvent(var3);
      var8.hook();
      var3 = var8.getText();
      if (var6) {
         var3 = ColorUtils.removeFormatting(var3);
      }

      float var9 = this.size.getValue();
      float var10 = 6.2F * var9;
      float var11 = 5.0F * var9;
      float var12 = 3.0F * var9;
      ArrayList var13 = new ArrayList();
      if (this.display.getValue("Броню") && var2 instanceof LivingEntity var14) {
         EquipmentSlot[] var15 = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

         for (EquipmentSlot var19 : var15) {
            ItemStack var20 = var14.getItemBySlot(var19);
            if (!var20.isEmpty()) {
               var13.add(var20);
            }
         }
      }

      float var34 = var3.isBlank() ? 0.0F : FontRegistry.sf_medium.getWidth(var3, var10);
      float var35 = var3.isBlank() ? 0.0F : var34 + var11 * 2.0F;
      float var36 = 14.0F * var9;
      float var37 = var4 - var35 / 2.0F;
      float var38 = var5 - var36;
      int var39 = var6 ? ColorUtils.getColor(0, 255, 0) : ColorUtils.background();
      if (ReportHelperModule.isReported(var2)) {
         var39 = ReportHelperModule.getReportColor(var39);
      }

      float var21 = HudSettingsModule.getInstance().alphaHUD.getValue();
      boolean var22 = !var3.isBlank();
      if (var22) {
         this.drawNameTagBackground(var37, var38, var35, var36, var39, var21, var9, var6);
         float var23 = var37 + var11;
         float var24 = var38 + var36 / 2.0F - FontRegistry.sf_regular.getHeight(var10) / 2.0F - 0.1F;
         FontRegistry.sf_medium.draw(var3, var23, var24, var10, ThemeColors.getTextColor());
      }

      if (!var13.isEmpty()) {
         float var40 = 11.0F * var9;
         float var41 = 2.0F * var9;
         int var25 = var13.size();
         float var26 = (float)var25 * var40 + (float)(var25 - 1) * var41;
         float var27 = var38 - var40 - var41;
         float var28 = var4 - var26 / 2.0F;
         float var29 = 0.5F * var9;

         for (int var30 = 0; var30 < var25; var30++) {
            float var31 = var28 + (float)var30 * (var40 + var41);
            HudPanelDrawer.drawChip(var31, var27, var40, var40, 4.0F * var9, var21);
            Matrix3x2fStack var32 = var1.pose();
            var32.pushMatrix();
            var32.translate(var31 + var40 / 2.0F, var27 + var40 / 2.0F);
            var32.scale(var29, var29);
            ItemRendererUtils.drawItemWithContext(var1, (ItemStack)var13.get(var30), -8.0F, -8.0F, 1.0F, 1.0F);
            var32.popMatrix();
         }
      }
   }

   public static boolean hasArmor(Player var0) {
      return !var0.getItemBySlot(EquipmentSlot.HEAD).isEmpty()
         || !var0.getItemBySlot(EquipmentSlot.CHEST).isEmpty()
         || !var0.getItemBySlot(EquipmentSlot.LEGS).isEmpty()
         || !var0.getItemBySlot(EquipmentSlot.FEET).isEmpty();
   }

   private boolean shouldUseScreenEffects() {
      ClickGuiModule var1 = MoluchClient.get().moduleManager().get(ClickGuiModule.class);
      return var1 != null && (var1.hudEffect.is("Блюр") || var1.hudEffect.is("Искажение"));
   }

   private void drawNameTagBackground(float var1, float var2, float var3, float var4, int var5, float var6, float var7, boolean var8) {
      Integer var9 = var8 ? ColorUtils.getColor(55, 210, 90, 255) : null;
      HudPanelDrawer.draw(var1, var2, var3, var4, 5.0F * var7, var6, var9);
   }

   private float getHealth(LivingEntity var1) {
      float var2 = var1.getHealth() + var1.getAbsorptionAmount();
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

      return ServerInfoTracker.isCopyTime()
         ? var1.getHealth()
         : Mth.clamp(var2, 0.0F, var1.getMaxHealth() + var1.getAbsorptionAmount());
   }

   private static String toColoredString(Component var0) {
      StringBuilder var1 = new StringBuilder();
      var0.visit((var1x, var2) -> {
         TextColor var3 = var1x.getColor();
         if (var3 != null) {
            var1.append("§#").append(String.format("%06X", var3.getValue()));
         }

         var1.append(var2);
         return Optional.empty();
      }, Style.EMPTY);
      return var1.toString();
   }
}

