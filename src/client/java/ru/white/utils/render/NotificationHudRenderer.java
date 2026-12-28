package ru.white.utils.render;

import ru.white.MoluchClient;
import ru.white.alt.AccountData;
import ru.white.manager.ToastManager;
import ru.white.manager.event_impl.RenderContextEvent;
import ru.white.module.api.Module;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.HudElementSetting;
import ru.white.module.impl.render.HudSettingsModule;
import ru.white.theme.ThemeColors;
import ru.white.utils.ItemRendererUtils;
import ru.white.utils.animation.Animator;
import ru.white.utils.animation.EasingFunctions;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.math.TextFormatUtils;
import ru.white.utils.render.font.FontRegistry;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix3x2fStack;

@Environment(EnvType.CLIENT)
public class NotificationHudRenderer implements HudRenderer {
   private final Animator notifyGhostAnim = new Animator();
   private final Set<String> notifiedEffectExpiry = new HashSet<>();
   private final Map<String, Boolean> prevModuleStates = new HashMap<>();
   private boolean moduleStatesInitialized = false;
   private final Set<EquipmentSlot> armorNotified = new HashSet<>();
   private static float S = 1.0F;
   private static float FONT_GHOST = 5.5F * S;
   private static float FONT_MAIN = 6.5F * S;
   private static float RADIUS = 7.0F * S;
   private static float ITEM_H = 16.0F * S;
   private static float GLOW_H = 15.5F * S;
   private static float STEP_Y = 19.0F * S;
   private static float GHOST_W = 80.0F * S;
   private static float GHOST_H = 14.0F * S;
   private static float STACK_BASE_W = 24.0F * S;
   private static float ITEM_BASE_W = 12.0F * S;

   public boolean hasVisibleNotifications() {
      synchronized (ToastManager.entries()) {
         return ToastManager.entries().stream().anyMatch(var0 -> !var0.removing && !var0.isExpired());
      }
   }

   public void onTick(BoolSetting var1, BoolSetting var2, BoolSetting var3) {
      if (mc.player != null && mc.world != null) {
         Collection<Module> var4 = MoluchClient.get().moduleManager().values();
         if (!this.moduleStatesInitialized) {
            for (Module var6 : var4) {
               this.prevModuleStates.put(var6.getName(), var6.isEnabled());
            }

            this.moduleStatesInitialized = true;
         } else if (var1.getValue()) {
            for (Module var17 : var4) {
               boolean var7 = this.prevModuleStates.getOrDefault(var17.getName(), false);
               boolean var8 = var17.isEnabled();
               if (var7 != var8) {
                  switch (var17.getCategory()) {
                     case COMBAT:
                        String var30 = "e";
                        break;
                     case MOVEMENT:
                        String var29 = "i";
                        break;
                     case PLAYER:
                        String var28 = "n";
                        break;
                     case OTHER:
                        String var27 = "l";
                        break;
                     case RENDER:
                        String var26 = "u";
                        break;
                     case COSMETICS:
                        String var10000 = "c";
                        break;
                     default:
                        throw new MatchException(null, null);
                  }

                  ToastManager.send(
                     "Функция " + var17.getBigName() + (var8 ? " активирована" : " деактивирована"),
                     ToastManager.iiliilliliilliliilliliillilliililliililiililli.MODULE,
                     var17.getBigName()
                  );
               }

               this.prevModuleStates.put(var17.getName(), var8);
            }
         } else {
            for (Module var18 : var4) {
               this.prevModuleStates.put(var18.getName(), var18.isEnabled());
            }
         }

         if (var2.getValue()) {
            EquipmentSlot[] var15 = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

            for (EquipmentSlot var9 : var15) {
               ItemStack var10 = mc.player.getEquippedStack(var9);
               if (!var10.isEmpty() && var10.getMaxDamage() != 0) {
                  float var11 = 1.0F - (float)var10.getDamage() / (float)var10.getMaxDamage();
                  if (var11 < 0.1F && !this.armorNotified.contains(var9)) {
                     this.armorNotified.add(var9);

                     String var12 = switch (var9) {
                        case HEAD -> "Шлем";
                        case CHEST -> "Нагрудник";
                        case LEGS -> "Поножи";
                        case FEET -> "Ботинки";
                        default -> var9.getName();
                     };
                     ToastManager.send(
                        var12 + " почти сломан!", ToastManager.iiliilliliilliliilliliillilliililliililiililli.WARNING, 5000L
                     );
                  } else if (var11 >= 0.1F) {
                     this.armorNotified.remove(var9);
                  }
               } else {
                  this.armorNotified.remove(var9);
               }
            }
         }

         if (var3.getValue()) {
            for (StatusEffectInstance var20 : mc.player.getStatusEffects()) {
               String var22 = ((StatusEffect)var20.getEffectType().value()).getName().getString();
               int var24 = var20.getDuration();
               if (var24 > 0) {
                  if (var24 > 200) {
                     this.notifiedEffectExpiry.remove(var22);
                  } else if (!this.notifiedEffectExpiry.contains(var22)) {
                     this.notifiedEffectExpiry.add(var22);
                     Identifier var25 = getEffectTexture(var20.getEffectType());
                     ToastManager.send(
                        var22 + " заканчивается!", ToastManager.iiliilliliilliliilliliillilliililliililiililli.EFFECT, var25, 4000L
                     );
                  }
               }
            }
         }
      }
   }

   public void onRender(HudElementSetting var1, HudSettingsModule var2, RenderContextEvent var3) {
      S = HudSettingsModule.getInstance().scaleFor(var1) * var2.textScale();
      FONT_GHOST = 5.5F * S;
      FONT_MAIN = 6.5F * S;
      RADIUS = 7.0F * S;
      ITEM_H = 16.0F * S;
      GLOW_H = 15.5F * S;
      STEP_Y = 19.0F * S;
      GHOST_W = 80.0F * S;
      GHOST_H = 14.0F * S;
      STACK_BASE_W = 24.0F * S;
      ITEM_BASE_W = 12.0F * S;
      float var4 = 2.0F;
      float var5 = (float)mc.getWindow().getScaleFactor();
      float var6 = var4 / var5;
      int var7 = (int)((float)mc.getWindow().getScaledWidth() / var6);
      float var8 = getAlpha();
      synchronized (ToastManager.entries()) {
         List<ToastManager.MoluchClient> var10 = ToastManager.entries();
         var10.removeIf(var0 -> var0.removing && var0.anim.get() <= 0.01F);

         for (ToastManager.MoluchClient var12 : var10) {
            var12.anim.update();
            if (var12.isExpired()) {
               var12.removing = true;
            }

            var12.anim.run(var12.removing ? 0.0 : 1.0, 0.15F, EasingFunctions.SINE_OUT);
         }

         float var27 = GHOST_W;
         float var28 = 0.0F;

         for (ToastManager.MoluchClient var14 : var10) {
            float var15 = var14.anim.get();
            if (!(var15 <= 0.01F)) {
               float var16 = FontRegistry.sf_regular.getWidth(var14.text, FONT_GHOST);
               var27 = Math.max(var27, STACK_BASE_W + var16);
               var28 += (ITEM_H + 2.0F * S) * var15;
            }
         }

         if (var28 <= 0.0F) {
            var28 = ITEM_H;
         }

         var1.size.set(var27, var28);
         var1.targetPosition.x = (float)var7 / 2.0F - var27 / 2.0F;
         var1.position.x = (float)var7 / 2.0F - var27 / 2.0F;
         float var29 = var1.position.y;
         boolean var30 = var10.stream().anyMatch(var0 -> var0.anim.get() > 0.01F);
         boolean var31 = !var30 && !var1.hideWhenEmpty;
         if (var31 && mc.currentScreen instanceof ChatScreen) {
            var1.active = false;
         } else {
            var1.active = var30 || var31;
            this.notifyGhostAnim.update();
            this.notifyGhostAnim.run(var31 ? 1.0 : 0.0, 0.2, EasingFunctions.BACK_OUT, true);
            float var32 = MathHelper.clamp(this.notifyGhostAnim.get(), 0.0F, 1.0F);
            if (var32 > 0.01F) {
               float var17 = GHOST_W * (0.6F + 0.4F * this.notifyGhostAnim.get());
               float var18 = GHOST_H * (0.6F + 0.4F * this.notifyGhostAnim.get());
               float var19 = (float)var7 / 2.0F - var17 / 2.0F;
               float var20 = var29 + (GHOST_H - var18) / 2.0F;
               HudPanelDrawer.draw(var19, var20, var17, var18, RADIUS, var32);
               DrawUtils.Shape.rect(
                  (float)var7 / 2.0F - FontRegistry.sf_regular.getWidth("Уведомления", FONT_GHOST) / 2.0F - 11.0F * S,
                  var29 + 7.0F * S,
                  4.0F * S,
                  4.0F * S,
                  ThemeColors.getHudColor(var32),
                  4.0F * S
               );
               FontRegistry.sf_regular
                  .draw(
                     "Уведомления",
                     (float)var7 / 2.0F - FontRegistry.sf_regular.getWidth("Уведомления", FONT_GHOST) / 2.0F,
                     var29 + 4.5F * S,
                     FONT_GHOST,
                     ColorUtils.getColor(175, 0.6F * var32)
                  );
            }

            for (ToastManager.MoluchClient var34 : var10) {
               float var35 = var34.anim.get();
               if (!(var35 <= 0.01F)) {
                  float var36 = FontRegistry.sf_regular.getWidth(var34.text, FONT_MAIN);
                  float var21 = ITEM_BASE_W + var36;
                  float var22 = (float)var7 / 2.0F - var21 / 2.0F;
                  HudPanelDrawer.draw(var22, var29, var21, ITEM_H, RADIUS, var35);
                  float var24 = var22 + var21 / 2.0F;
                  MoluchClient.get().render2D().flushAll();
                  FontRegistry.sf_regular
                     .drawCentered(formatText(var34, var35, var35), var24, var29 + 3.6F * S, FONT_MAIN, ColorUtils.getColor(255, var35));
                  var29 += STEP_Y * var35;
               }
            }
         }
      }
   }

   private void drawIcon(
      RenderContextEvent var1,
      ToastManager.MoluchClient var2,
      float var3,
      float var4,
      float var5,
      float var6
   ) {
      if (var2.itemStack != null) {
         Matrix3x2fStack var7 = var1.getDrawContext().getMatrices();
         var7.pushMatrix();
         var7.translate((var3 + 8.5F * S) * var6, (var4 + 7.0F * S) * var6);
         var7.scale(0.6F * S, 0.6F * S);
         ItemRendererUtils.drawItemWithContext(var1.getDrawContext(), var2.itemStack, -8.0F, -8.0F, var5, var5);
         var7.popMatrix();
      } else if (var2.effectTexture != null) {
         Matrix3x2fStack var8 = var1.getDrawContext().getMatrices();
         var8.pushMatrix();
         var8.translate((var3 + 5.0F * S) * var6, (var4 + 2.25F * S) * var6);
         var1.getDrawContext()
            .drawGuiTexture(
               RenderPipelines.GUI_TEXTURED, var2.effectTexture, 0, 0, (int)(8.0F * S * var6), (int)(8.0F * S * var6), ColorUtils.getColor(255, var5)
            );
         var8.popMatrix();
      } else {
         float var9 = 6.0F * S;
         if (var2.text.contains("почти")) {
            FontRegistry.icon.draw("r", var3 + 6.0F * S, var4 + 3.8F * S, var9, ColorUtils.getColorRectMain(var5));
         }

         if (var2.text.contains("активирована") && !var2.text.contains("деактивирована")) {
            FontRegistry.icon.draw("2", var3 + 6.0F * S, var4 + 3.6F * S, var9, ColorUtils.getColorRectMain(var5));
         } else if (var2.text.contains("деактивирована")) {
            FontRegistry.icon.draw("1", var3 + 6.0F * S, var4 + 3.6F * S, var9, ColorUtils.getColorRectMain(var5));
         }
      }
   }

   private static String formatText(ToastManager.MoluchClient var0, float var1, float var2) {
      return var0.iconGlyph != null && !var0.iconGlyph.isEmpty() && var0.text.contains(var0.iconGlyph)
         ? var0.text
            .replace(
               var0.iconGlyph,
               TextFormatUtils.getColor(ThemeColors.getHudColor(var1 * var2))
                  + var0.iconGlyph
                  + TextFormatUtils.reset()
            )
         : var0.text;
   }

   private static float getAlpha() {
      return ThemeColors.getOpacity() < 0.98F ? ThemeColors.getOpacity() : 0.98F;
   }

   private static Identifier getEffectTexture(RegistryEntry<StatusEffect> var0) {
      return var0.getKey()
         .<Identifier>map(RegistryKey::getValue)
         .map(var0x -> var0x.withPrefixedPath("mob_effect/"))
         .orElse(Identifier.ofVanilla("mob_effect/speed"));
   }

   @Override
   public void onRender(HudElementSetting var1, HudSettingsModule var2) {
   }
}

