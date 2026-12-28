package ru.white.utils;

import ru.white.MoluchClient;
import ru.white.alt.AccountData;
import ru.white.manager.ToastManager;
import ru.white.manager.event_impl.TickEvent;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.entry.RegistryEntry;

@Environment(EnvType.CLIENT)
public final class PotionUsageTracker implements MinecraftAccessor {
   private static final int USE_TOLERANCE = 8;
   public static boolean debug;
   private static final PotionUsageTracker INSTANCE = new PotionUsageTracker();
   private static final Map<UUID, Map<PotionUsageTracker.iiliilliliilliliilliliillilliililliililiililli, Long>> COOLDOWNS = new HashMap<>();
   private static final Map<UUID, PotionUsageTracker.AccountData> USING = new HashMap<>();
   private static final List<BiConsumer<PlayerEntity, PotionUsageTracker.iiliilliliilliliilliliillilliililliililiililli>> LISTENERS = new ArrayList<>();
   private static TickEvent lastTick;

   private PotionUsageTracker() {
   }

   public static void listen(BiConsumer<PlayerEntity, PotionUsageTracker.iiliilliliilliliilliliillilliililliililiililli> var0) {
      LISTENERS.add(var0);
   }

   public static void tick(TickEvent var0) {
      if (var0 != lastTick) {
         lastTick = var0;
         if (mc.player != null && mc.world != null) {
            HashSet<UUID> var1 = new HashSet<>();

            for (PlayerEntity var3 : mc.world.getPlayers()) {
               if (var3 != mc.player) {
                  var1.add(var3.getUuid());
                  PotionUsageTracker.AccountData var4 = USING.computeIfAbsent(
                          var3.getUuid(), var0x -> new PotionUsageTracker.AccountData()
                  );
                  boolean var5 = var3.isUsingItem();
                  if (var5 && !var4.active) {
                     ItemStack var6 = var3.getActiveItem();
                     if (var6.isEmpty()) {
                        var6 = var3.getMainHandStack();
                     }

                     if (var6.isEmpty()) {
                        var6 = var3.getOffHandStack();
                     }

                     var4.stack = var6.copy();
                     var4.ticks = 0;
                  }

                  if (var5) {
                     var4.ticks++;
                  }

                  if (!var5 && var4.active) {
                     int var7 = var4.stack.isEmpty() ? 0 : var4.stack.getMaxUseTime(var3);
                     if (debug && var7 > 0) {
                        ToastManager.send(
                                var3.getName().getString() + ": " + var4.stack.getItem().getName().getString() + " " + var4.ticks + "/" + var7,
                                ToastManager.iiliilliliilliliilliliillilliililliililiililli.INFO
                        );
                     }

                     if (var7 > 0 && var4.ticks >= var7 - 8) {
                        consumed(var3, var4.stack);
                     }

                     var4.stack = ItemStack.EMPTY;
                     var4.ticks = 0;
                  }

                  var4.active = var5;
               }
            }

            USING.keySet().retainAll(var1);
            cleanup();
         }
      }
   }

   private static void consumed(PlayerEntity var0, ItemStack var1) {
      if (var1.isOf(Items.ENCHANTED_GOLDEN_APPLE)) {
         trigger(var0, PotionUsageTracker.iiliilliliilliliilliliillilliililliililiililli.NOTCH);
      } else if (var1.isOf(Items.GOLDEN_APPLE)) {
         trigger(var0, PotionUsageTracker.iiliilliliilliliilliliillilliililliililiililli.GAPPLE);
      } else if (var1.isOf(Items.CHORUS_FRUIT)) {
         trigger(var0, PotionUsageTracker.iiliilliliilliliilliliillilliililliililiililli.CHORUS);
      } else if (var1.isOf(Items.DRIED_KELP) || matchesName(var1, "пласт")) {
         trigger(var0, PotionUsageTracker.iiliilliliilliliilliliillilliililliililiililli.KELP);
      } else if (var1.isOf(Items.NETHERITE_SCRAP) || matchesName(var1, "трапк")) {
         trigger(var0, PotionUsageTracker.iiliilliliilliliilliliillilliililliililiililli.SCRAP);
      } else if (var1.isOf(Items.POTION)) {
         PotionContentsComponent var2 = (PotionContentsComponent)var1.get(DataComponentTypes.POTION_CONTENTS);
         if (var2 == null) {
            return;
         }

         for (StatusEffectInstance var4 : var2.getEffects()) {
            if (var4.getEffectType().value() == StatusEffects.INSTANT_HEALTH.value()) {
               trigger(var0, PotionUsageTracker.iiliilliliilliliilliliillilliililliililiililli.HEAL);
            }

            if (var4.getEffectType().value() == StatusEffects.NAUSEA.value()) {
               trigger(var0, PotionUsageTracker.iiliilliliilliliilliliillilliililliililiililli.NAUSEA);
            }
         }
      }
   }

   // Проверка по названию предмета (без цветовых кодов)
   private static boolean matchesName(ItemStack stack, String keyword) {
      if (stack.isEmpty()) {
         return false;
      }
      String name = stack.getName().getString();
      // Убираем цветовые коды § и приводим к нижнему регистру
      String clean = name.replaceAll("§[0-9a-fk-or]", "").toLowerCase();
      return clean.contains(keyword);
   }

   public static void trigger(PlayerEntity var0, PotionUsageTracker.iiliilliliilliliilliliillilliililliililiililli var1) {
      COOLDOWNS.computeIfAbsent(
                      var0.getUuid(), var0x -> new EnumMap<>(PotionUsageTracker.iiliilliliilliliilliliillilliililliililiililli.class)
              )
              .put(var1, System.currentTimeMillis() + (long)var1.seconds * 1000L);

      for (BiConsumer var3 : LISTENERS) {
         var3.accept(var0, var1);
      }
   }

   public static int remaining(UUID var0, PotionUsageTracker.iiliilliliilliliilliliillilliililliililiililli var1) {
      if (var0 == null) {
         return 0;
      } else {
         Map var2 = COOLDOWNS.get(var0);
         if (var2 == null) {
            return 0;
         } else {
            Long var3 = (Long)var2.get(var1);
            return var3 == null ? 0 : (int)Math.max(0.0, Math.ceil((double)(var3 - System.currentTimeMillis()) / 1000.0));
         }
      }
   }

   public static Map<PotionUsageTracker.iiliilliliilliliilliliillilliililliililiililli, Long> of(UUID var0) {
      Map var1 = var0 == null ? null : COOLDOWNS.get(var0);
      return var1 == null ? Map.of() : var1;
   }

   public static int players() {
      return COOLDOWNS.size();
   }

   public static String format(int var0) {
      return String.format("%d:%02d", var0 / 60, var0 % 60);
   }

   private static void cleanup() {
      long var0 = System.currentTimeMillis();
      COOLDOWNS.values().forEach(var2 -> var2.values().removeIf(var2x -> var2x <= var0));
      COOLDOWNS.entrySet().removeIf(var0x -> var0x.getValue().isEmpty());
   }

   public static void clear() {
      COOLDOWNS.clear();
      USING.clear();
   }

   @Environment(EnvType.CLIENT)
   public static enum iiliilliliilliliilliliillilliililliililiililli {
      NOTCH("Чарка", 150, Items.ENCHANTED_GOLDEN_APPLE),
      GAPPLE("Гепл", 30, Items.GOLDEN_APPLE),
      HEAL("Хилка", 20, Items.POTION),
      NAUSEA("Тошнотка", 60, Items.POTION),
      CHORUS("Хорус", 20, Items.CHORUS_FRUIT),
      KELP("Пласт", 20, Items.DRIED_KELP),
      SCRAP("Трапка", 15, Items.NETHERITE_SCRAP);

      public final String label;
      public final int seconds;
      public final Item icon;

      private iiliilliliilliliilliliillilliililliililiililli(String var3, int var4, Item var5) {
         this.label = var3;
         this.seconds = var4;
         this.icon = var5;
      }
   }

   @Environment(EnvType.CLIENT)
   static class AccountData {
      boolean active;
      ItemStack stack = ItemStack.EMPTY;
      int ticks;
   }

   @Environment(EnvType.CLIENT)
   public static enum MoluchClient {
      STRENGTH("Сила", StatusEffects.STRENGTH, -43691),
      SPEED("Скорость", StatusEffects.SPEED, -11141121),
      RESISTANCE("Резист", StatusEffects.RESISTANCE, -7829249),
      REGENERATION("Регена", StatusEffects.REGENERATION, -43521),
      FIRE_RESISTANCE("Огнеупор", StatusEffects.FIRE_RESISTANCE, -22016),
      ABSORPTION("Абсорб", StatusEffects.ABSORPTION, -171);

      public final String label;
      public final RegistryEntry<StatusEffect> effect;
      public final int color;

      private MoluchClient(String var3, RegistryEntry<StatusEffect> var4, int var5) {
         this.label = var3;
         this.effect = var4;
         this.color = var5;
      }
   }
}