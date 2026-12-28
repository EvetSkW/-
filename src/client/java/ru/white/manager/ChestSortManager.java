package ru.white.manager;

import ru.white.MoluchClient;
import ru.white.alt.AccountData;
import ru.white.alt.AltManager;
import ru.white.manager.event_impl.CooldownTickEvent;
import ru.white.manager.event_impl.EmptyBaseEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.utils.ChatMessageUtils;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Map.Entry;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.client.gui.screen.ingame.ShulkerBoxScreen;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.item.BlockItem;
import net.minecraft.item.BowItem;
import net.minecraft.item.CrossbowItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.TridentItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;

@Environment(EnvType.CLIENT)
public final class ChestSortManager {
   private final MinecraftClient mc = MinecraftClient.getInstance();
   private final ArrayDeque<ru.white.manager.ChestSortManager.AltManager> steps = new ArrayDeque<>();
   private final Random random = new Random();
   private boolean sorting;
   private int sortSyncId = -1;
   private long nextClickAt;
   private boolean hovered;
   private int plannedSwaps;
   private ru.white.manager.ChestSortManager.MoluchClient bulkAction;
   private final ArrayDeque<Integer> bulkSlots = new ArrayDeque<>();
   private int bulkSyncId = -1;
   private int bulkStacks;
   private int bulkItems;
   private int pendingSlot = -1;
   private int pendingCount;

   public void init() {
      ru.white.MoluchClient.eventHandler().subscribe(this);
   }

   public boolean isSorting() {
      return this.sorting || this.bulkAction != null;
   }

   public boolean isHovered() {
      return this.hovered;
   }

   public void setHovered(boolean var1) {
      this.hovered = var1;
   }

   public boolean supportsCurrentScreen() {
      return this.mc.currentScreen instanceof GenericContainerScreen || this.mc.currentScreen instanceof ShulkerBoxScreen;
   }

   public boolean isButtonActive(ru.white.manager.ChestSortManager.MoluchClient var1) {
      return this.sorting && var1 == ru.white.manager.ChestSortManager.MoluchClient.SORT
         ? true
         : this.bulkAction == var1;
   }

   public String buttonLabel(ru.white.manager.ChestSortManager.MoluchClient var1) {
      return this.isButtonActive(var1) ? "Остановить" : var1.label;
   }

   public void click(ru.white.manager.ChestSortManager.MoluchClient var1) {
      if (this.isButtonActive(var1)) {
         this.cancel(true);
      } else {
         this.stopAll(false);
         switch (var1) {
            case TAKE:
               this.startBulk(ru.white.manager.ChestSortManager.MoluchClient.TAKE);
               break;
            case STASH:
               this.startBulk(ru.white.manager.ChestSortManager.MoluchClient.STASH);
               break;
            case DROP:
               this.startBulk(ru.white.manager.ChestSortManager.MoluchClient.DROP);
               break;
            case SORT:
               this.startSort();
         }
      }
   }

   public boolean toggle() {
      return this.sorting ? this.cancel(true) : this.startSort();
   }

   public boolean startSort() {
      if (this.mc.player != null && this.mc.interactionManager != null && this.supportsCurrentScreen()) {
         ScreenHandler var1 = this.mc.player.currentScreenHandler;
         if (!var1.getCursorStack().isEmpty()) {
            ChatMessageUtils.addChatMessage("Сначала положите предмет с курсора в слот");
            return false;
         } else {
            int var2 = this.containerSize(var1);
             ArrayList<Integer> var3 = new ArrayList<>();
             ArrayList<ru.white.manager.ChestSortManager.sortSnapshot> var4 = new ArrayList<>();

            for (int var5 = 0; var5 < var2; var5++) {
               ItemStack var6 = var1.getSlot(var5).getStack();
               if (!var6.isEmpty()) {
                  var3.add(var5);
                  var4.add(
                     new ru.white.manager.ChestSortManager.sortSnapshot(
                        ru.white.manager.ChestSortManager.iiliilliliilliliilliliillilliililliililiililli.of(var6),
                        ru.white.manager.ChestSortManager.AccountData.of(var6)
                     )
                  );
               }
            }

            if (var4.size() < 2) {
               ChatMessageUtils.addChatMessage("В сундуке нечего сортировать: меньше 2 стеков");
               return false;
            } else {
                LinkedHashMap<ru.white.manager.ChestSortManager.AccountData, ArrayList<ru.white.manager.ChestSortManager.sortSnapshot>> var13 = new LinkedHashMap<>();

               for (ru.white.manager.ChestSortManager.sortSnapshot var7 : var4) {
                  var13.computeIfAbsent(var7.key(), var0 -> new ArrayList<>()).add(var7);
               }

               ArrayList<ru.white.manager.ChestSortManager.sortSnapshot> var15 = new ArrayList<>(var4.size());
                var13.entrySet().stream().sorted(Entry.comparingByKey()).forEachOrdered(var1x -> var15.addAll(var1x.getValue()));
               ru.white.manager.ChestSortManager.sortSnapshot[] var16 = new ru.white.manager.ChestSortManager.sortSnapshot[var2];

               for (int var8 = 0; var8 < var3.size(); var8++) {
                  var16[var3.get(var8)] = (ru.white.manager.ChestSortManager.sortSnapshot)var4.get(var8);
               }

               this.steps.clear();
               this.plannedSwaps = 0;

               for (int var17 = 0; var17 < var3.size(); var17++) {
                  int var9 = (Integer)var3.get(var17);

                  for (ru.white.manager.ChestSortManager.AccountData var10 = ((ru.white.manager.ChestSortManager.sortSnapshot)var15.get(
                           var17
                        ))
                        .key();
                     !var16[var9].key().equals(var10);
                     this.plannedSwaps++
                  ) {
                     int var11 = this.findKeyPosFrom(var16, var3, var17 + 1, var10);
                     if (var11 < 0) {
                        this.steps.clear();
                        ChatMessageUtils.addChatMessage("Не удалось построить план сортировки");
                        return false;
                     }

                     this.queueSwapSteps(var16, var9, var11);
                     ru.white.manager.ChestSortManager.sortSnapshot var12 = var16[var9];
                     var16[var9] = var16[var11];
                     var16[var11] = var12;
                  }
               }

               if (this.steps.isEmpty()) {
                  ChatMessageUtils.addChatMessage("Сундук уже отсортирован (" + var4.size() + " стеков)");
                  return false;
               } else {
                  this.sorting = true;
                  this.sortSyncId = var1.syncId;
                  this.nextClickAt = 0L;
                  ChatMessageUtils.addChatMessage(
                     "Сортировка сундука: " + var4.size() + " стеков, перестановок: " + this.plannedSwaps
                  );
                  return true;
               }
            }
         }
      } else {
         return false;
      }
   }

   public boolean startBulk(ru.white.manager.ChestSortManager.MoluchClient var1) {
      if (var1 != ru.white.manager.ChestSortManager.MoluchClient.SORT
         && this.mc.player != null
         && this.mc.interactionManager != null
         && this.supportsCurrentScreen()) {
         ScreenHandler var2 = this.mc.player.currentScreenHandler;
         if (!var2.getCursorStack().isEmpty()) {
            ChatMessageUtils.addChatMessage("Сначала положите предмет с курсора в слот");
            return false;
         } else {
            int var3 = this.containerSize(var2);
            ArrayDeque var4 = new ArrayDeque();
            switch (var1) {
               case TAKE:
               case DROP:
                  for (int var7 = 0; var7 < var3; var7++) {
                     if (var2.getSlot(var7).hasStack()) {
                        var4.add(var7);
                     }
                  }
                  break;
               case STASH:
                  for (int var5 = var3; var5 < var2.slots.size(); var5++) {
                     Slot var6 = var2.getSlot(var5);
                     if (var6.hasStack() && var6.inventory == this.mc.player.getInventory()) {
                        var4.add(var5);
                     }
                  }
                  break;
               default:
                  return false;
            }

            if (var4.isEmpty()) {
               ChatMessageUtils.addChatMessage(
                  var1 == ru.white.manager.ChestSortManager.MoluchClient.STASH
                     ? "Инвентарь пуст — нечего складывать"
                     : "Сундук пуст — нечего забирать"
               );
               return false;
            } else {
               this.stopAll(false);
               this.bulkAction = var1;
               this.bulkSlots.addAll(var4);
               this.bulkSyncId = var2.syncId;
               this.bulkStacks = 0;
               this.bulkItems = 0;
               this.pendingSlot = -1;
               this.pendingCount = 0;
               this.nextClickAt = 0L;
               String var8 = var1 == ru.white.manager.ChestSortManager.MoluchClient.TAKE
                  ? "Забираю из сундука"
                  : (
                     var1 == ru.white.manager.ChestSortManager.MoluchClient.STASH
                        ? "Раскладываю в сундук"
                        : "Выбрасываю из сундука"
                  );
               ChatMessageUtils.addChatMessage(var8 + ": " + var4.size() + " стеков");
               return true;
            }
         }
      } else {
         return false;
      }
   }

   public boolean cancel(boolean var1) {
      boolean var2 = this.sorting;
      ru.white.manager.ChestSortManager.MoluchClient var3 = this.bulkAction;
      boolean var4 = var2 || var3 != null;
      this.stopAll(false);
      if (var1 && var4) {
         if (var2) {
            ChatMessageUtils.addChatMessage("Сортировка сундука остановлена");
         } else {
            ChatMessageUtils.addChatMessage(switch (var3) {
               case TAKE -> "Забор из сундука остановлен";
               case STASH -> "Раскладывание в сундук остановлено";
               default -> "Выбрасывание из сундука остановлено";
            });
         }
      }

      return var4;
   }

   @PriorityAnnotation
   public void onTick(CooldownTickEvent var1) {
      if (this.sorting) {
         this.tickSort();
      } else if (this.bulkAction != null) {
         this.tickBulk();
      }
   }

   @PriorityAnnotation
   public void onWorldLoad(EmptyBaseEvent var1) {
      this.cancel(false);
   }

   private void stopAll(boolean var1) {
      if (this.sorting) {
         this.sorting = false;
         this.steps.clear();
         if (var1 && this.mc.player != null && this.mc.interactionManager != null && this.mc.player.currentScreenHandler.syncId == this.sortSyncId) {
            this.recoverCursorNow(this.mc.player.currentScreenHandler);
         }
      }

      this.sortSyncId = -1;
      this.plannedSwaps = 0;
      this.bulkAction = null;
      this.bulkSyncId = -1;
      this.bulkSlots.clear();
      this.pendingSlot = -1;
      this.pendingCount = 0;
      this.nextClickAt = 0L;
   }

   private void tickSort() {
      if (this.mc.player != null
         && this.mc.interactionManager != null
         && this.supportsCurrentScreen()
         && this.mc.player.currentScreenHandler.syncId == this.sortSyncId) {
         if (System.currentTimeMillis() >= this.nextClickAt) {
            ScreenHandler var1 = this.mc.player.currentScreenHandler;
            if (!this.steps.isEmpty()) {
               ru.white.manager.ChestSortManager.AltManager var3 = this.steps.peekFirst();
               if (var3.slot() < 0 || var3.slot() >= var1.slots.size()) {
                  this.abort("Сортировка прервана");
               } else if (!var3.matches(var1.getCursorStack(), var1.getSlot(var3.slot()).getStack())) {
                  this.abort("Сортировка прервана: состояние слотов не совпало");
               } else {
                  this.steps.pollFirst();
                  this.mc.interactionManager.clickSlot(this.sortSyncId, var3.slot(), 0, SlotActionType.PICKUP, this.mc.player);
                  this.nextClickAt = System.currentTimeMillis() + 55L + (long)this.random.nextInt(35);
               }
            } else if (!var1.getCursorStack().isEmpty()) {
               if (!this.queueCursorRecovery(var1)) {
                  this.nextClickAt = System.currentTimeMillis() + 150L;
               }
            } else {
               int var2 = this.plannedSwaps;
               this.stopAll(false);
               ChatMessageUtils.addChatMessage("Сундук отсортирован (перестановок: " + var2 + ")");
            }
         }
      } else {
         this.cancel(false);
      }
   }

   private void abort(String var1) {
      this.stopAll(true);
      ChatMessageUtils.addChatMessage(var1);
   }

   private void tickBulk() {
      if (this.mc.player != null
         && this.mc.interactionManager != null
         && this.supportsCurrentScreen()
         && this.mc.player.currentScreenHandler.syncId == this.bulkSyncId) {
         ScreenHandler var1 = this.mc.player.currentScreenHandler;
         if (this.pendingSlot >= 0) {
            ItemStack var2 = var1.getSlot(this.pendingSlot).getStack();
            int var3 = this.pendingCount - (var2.isEmpty() ? 0 : var2.getCount());
            if (var3 > 0) {
               this.bulkStacks++;
               this.bulkItems += var3;
            }

            this.pendingSlot = -1;
         }

         if (System.currentTimeMillis() >= this.nextClickAt) {
            if (this.bulkSlots.isEmpty()) {
               this.finishBulk();
            } else {
               int var6 = this.bulkSlots.pollFirst();
               Slot var7 = var1.getSlot(var6);
               if (var7 != null && var7.hasStack()) {
                  this.pendingSlot = var6;
                  this.pendingCount = var7.getStack().getCount();
                  switch (this.bulkAction) {
                     case TAKE:
                     case STASH:
                        this.mc.interactionManager.clickSlot(this.bulkSyncId, var6, 0, SlotActionType.QUICK_MOVE, this.mc.player);
                        break;
                     default:
                        this.mc.interactionManager.clickSlot(this.bulkSyncId, var6, 1, SlotActionType.THROW, this.mc.player);
                  }

                  if (this.bulkAction == ru.white.manager.ChestSortManager.MoluchClient.DROP) {
                     long var4 = 175L + (long)this.random.nextInt(126);
                     if (this.random.nextInt(6) == 0) {
                        var4 += 120L + (long)this.random.nextInt(121);
                     }

                     this.nextClickAt = System.currentTimeMillis() + var4;
                  } else {
                     this.nextClickAt = System.currentTimeMillis() + 90L + (long)this.random.nextInt(50);
                  }
               }
            }
         }
      } else {
         this.cancel(false);
      }
   }

   private void finishBulk() {
      ru.white.manager.ChestSortManager.MoluchClient var1 = this.bulkAction;
      this.stopAll(false);

      String var2 = switch (var1) {
         case TAKE -> "Забрано из сундука: стеков " + this.bulkStacks + ", предметов " + this.bulkItems;
         case STASH -> "Переложено в сундук: стеков " + this.bulkStacks + ", предметов " + this.bulkItems;
         default -> "Выброшено из сундука: стеков " + this.bulkStacks + ", предметов " + this.bulkItems;
      };
      ChatMessageUtils.addChatMessage(var2);
   }

   private void recoverCursorNow(ScreenHandler var1) {
      ItemStack var2 = var1.getCursorStack();
      if (!var2.isEmpty() && this.mc.interactionManager != null) {
         int var3 = this.containerSize(var1);
         int var4 = this.findFreeSlot(var1, var2, 0, var3);
         if (var4 < 0) {
            var4 = this.findFreeSlot(var1, var2, var3, var1.slots.size());
         }

         if (var4 >= 0) {
            this.mc.interactionManager.clickSlot(var1.syncId, var4, 0, SlotActionType.PICKUP, this.mc.player);
         }
      }
   }

   private void queueSwapSteps(ru.white.manager.ChestSortManager.sortSnapshot[] var1, int var2, int var3) {
      ru.white.manager.ChestSortManager.iiliilliliilliliilliliillilliililliililiililli var4 = var1[var2].snapshot();
      ru.white.manager.ChestSortManager.iiliilliliilliliilliliillilliililliililiililli var5 = var1[var3].snapshot();
      this.steps
         .add(
            new ru.white.manager.ChestSortManager.AltManager(
               var2, ru.white.manager.ChestSortManager.iiliilliliilliliilliliillilliililliililiililli.EMPTY, var4
            )
         );
      this.steps.add(new ru.white.manager.ChestSortManager.AltManager(var3, var4, var5));
      this.steps
         .add(
            new ru.white.manager.ChestSortManager.AltManager(
               var2, var5, ru.white.manager.ChestSortManager.iiliilliliilliliilliliillilliililliililiililli.EMPTY
            )
         );
   }

   private int findKeyPosFrom(
      ru.white.manager.ChestSortManager.sortSnapshot[] var1,
      List<Integer> var2,
      int var3,
      ru.white.manager.ChestSortManager.AccountData var4
   ) {
      for (int var5 = var3; var5 < var2.size(); var5++) {
         int var6 = (Integer)var2.get(var5);
         if (var1[var6] != null && var1[var6].key().equals(var4)) {
            return var6;
         }
      }

      return -1;
   }

   private boolean queueCursorRecovery(ScreenHandler var1) {
      ItemStack var2 = var1.getCursorStack();
      if (var2.isEmpty()) {
         return true;
      } else {
         int var3 = this.containerSize(var1);
         int var4 = this.findFreeSlot(var1, var2, 0, var3);
         if (var4 < 0) {
            var4 = this.findFreeSlot(var1, var2, var3, var1.slots.size());
         }

         if (var4 < 0) {
            return false;
         } else {
            this.steps
               .add(
                  new ru.white.manager.ChestSortManager.AltManager(
                     var4,
                     ru.white.manager.ChestSortManager.iiliilliliilliliilliliillilliililliililiililli.of(var2),
                     ru.white.manager.ChestSortManager.iiliilliliilliliilliliillilliililliililiililli.of(var1.getSlot(var4).getStack())
                  )
               );
            return true;
         }
      }
   }

   private int findFreeSlot(ScreenHandler var1, ItemStack var2, int var3, int var4) {
      for (int var5 = var3; var5 < var4; var5++) {
         Slot var6 = var1.getSlot(var5);
         if (var6.canInsert(var2)) {
            ItemStack var7 = var6.getStack();
            if (var7.isEmpty()) {
               return var5;
            }

            if (ru.white.manager.ChestSortManager.iiliilliliilliliilliliillilliililliililiililli.of(var7).matches(var2)
               && var7.getCount() + var2.getCount() <= var7.getMaxCount()) {
               return var5;
            }
         }
      }

      return -1;
   }

   private int containerSize(ScreenHandler var1) {
      int var2 = 0;

      for (int var3 = 0; var3 < var1.slots.size() && var1.getSlot(var3).inventory != this.mc.player.getInventory(); var3++) {
         var2++;
      }

      return var2;
   }

   @Environment(EnvType.CLIENT)
   static record iiliilliliilliliilliliillilliililliililiililli(String itemId, int count, String components) {
      static final ru.white.manager.ChestSortManager.iiliilliliilliliilliliillilliililliililiililli EMPTY = new ru.white.manager.ChestSortManager.iiliilliliilliliilliliillilliililliililiililli(
         "", 0, ""
      );

      static ru.white.manager.ChestSortManager.iiliilliliilliliilliliillilliililliililiililli of(ItemStack var0) {
         return var0 != null && !var0.isEmpty()
            ? new ru.white.manager.ChestSortManager.iiliilliliilliliilliliillilliililliililiililli(
               Registries.ITEM.getId(var0.getItem()).toString(), var0.getCount(), var0.getComponents().toString()
            )
            : EMPTY;
      }

      private boolean isEmpty() {
         return this == EMPTY || this.itemId.isEmpty();
      }

      boolean matches(ItemStack var1) {
         if (this.isEmpty()) {
            return var1 == null || var1.isEmpty();
         } else {
            return var1 != null && !var1.isEmpty() && var1.getCount() == this.count
               ? this.itemId.equals(Registries.ITEM.getId(var1.getItem()).toString())
                  && this.components.equals(var1.getComponents().toString())
               : false;
         }
      }
   }

   @Environment(EnvType.CLIENT)
   static record AccountData(int category, String itemId, int enchPower, int enchCount, String enchIds, int durabilityLeft) implements Comparable<ru.white.manager.ChestSortManager.AccountData> {

      static ru.white.manager.ChestSortManager.AccountData of(ItemStack var0) {
         Integer var1 = (Integer)var0.get(DataComponentTypes.DAMAGE);
         Integer var2 = (Integer)var0.get(DataComponentTypes.MAX_DAMAGE);
         int var3 = var1 != null && var2 != null && var2 != 0 ? var2 - var1 : -1;
         return new ru.white.manager.ChestSortManager.AccountData(
            categoryOf(var0),
            Registries.ITEM.getId(var0.getItem()).toString(),
            enchantPower(var0),
            enchantCount(var0),
            enchantIds(var0),
            var3
         );
      }

      public int compareTo(ru.white.manager.ChestSortManager.AccountData var1) {
         if (this.category != var1.category) {
            return Integer.compare(this.category, var1.category);
         } else {
            int var2 = this.itemId.compareTo(var1.itemId);
            if (var2 != 0) {
               return var2;
            } else if (this.durabilityLeft >= 0 && var1.durabilityLeft >= 0 && this.durabilityLeft != var1.durabilityLeft) {
               return Integer.compare(var1.durabilityLeft, this.durabilityLeft);
            } else if (this.enchPower != var1.enchPower) {
               return Integer.compare(var1.enchPower, this.enchPower);
            } else if (this.enchCount != var1.enchCount) {
               return Integer.compare(var1.enchCount, this.enchCount);
            } else {
               return !this.enchIds.equals(var1.enchIds) ? this.enchIds.compareTo(var1.enchIds) : 0;
            }
         }
      }

      private static int categoryOf(ItemStack var0) {
         if (var0.getItem() instanceof BlockItem var1 && var1.getBlock() instanceof ShulkerBoxBlock) {
            return 0;
         }

         String var3 = plainName(var0);
         if (var3.contains("сфер")) {
            return 5;
         } else if (var3.contains("талисман") || var3.contains("амулет")) {
            return 6;
         } else if (isArmor(var0)) {
            return 1;
         } else if (isWeapon(var0)) {
            return 3;
         } else if (isTool(var0)) {
            return 2;
         } else if (var0.isOf(Items.TOTEM_OF_UNDYING)) {
            return 4;
         } else if (var0.getItem() instanceof BlockItem) {
            return 7;
         } else {
            return isPotion(var0) ? 8 : 9;
         }
      }

      private static boolean isArmor(ItemStack var0) {
         return var0.contains(DataComponentTypes.EQUIPPABLE) && !(var0.getItem() instanceof BlockItem);
      }

      private static boolean isWeapon(ItemStack var0) {
         return var0.contains(DataComponentTypes.WEAPON)
            ? true
            : var0.getItem() instanceof BowItem || var0.getItem() instanceof CrossbowItem || var0.getItem() instanceof TridentItem;
      }

      private static boolean isTool(ItemStack var0) {
         return var0.contains(DataComponentTypes.TOOL) && !var0.contains(DataComponentTypes.WEAPON);
      }

      private static boolean isPotion(ItemStack var0) {
         PotionContentsComponent var1 = (PotionContentsComponent)var0.get(DataComponentTypes.POTION_CONTENTS);
         return var1 == null || !var1.potion().isPresent() && !var1.getEffects().iterator().hasNext() ? plainName(var0).contains("зелье") : true;
      }

      private static String plainName(ItemStack var0) {
         String var1 = var0.getName().getString();
         return var1 == null ? "" : var1.replaceAll("(?i)§[0-9A-FK-OR]", "").toLowerCase(Locale.ROOT);
      }

      private static int enchantPower(ItemStack var0) {
         int var1 = 0;
         ItemEnchantmentsComponent var2 = (ItemEnchantmentsComponent)var0.get(DataComponentTypes.ENCHANTMENTS);
         if (var2 != null) {
            for (RegistryEntry var4 : var2.getEnchantments()) {
               var1 += var2.getLevel(var4);
            }
         }

         if (var0.isOf(Items.ENCHANTED_BOOK)) {
            ItemEnchantmentsComponent var6 = (ItemEnchantmentsComponent)var0.get(DataComponentTypes.STORED_ENCHANTMENTS);
            if (var6 != null) {
               for (RegistryEntry var5 : var6.getEnchantments()) {
                  var1 += var6.getLevel(var5);
               }
            }
         }

         return var1;
      }

      private static int enchantCount(ItemStack var0) {
         int var1 = 0;
         ItemEnchantmentsComponent var2 = (ItemEnchantmentsComponent)var0.get(DataComponentTypes.ENCHANTMENTS);
         if (var2 != null) {
            var1 += var2.getEnchantments().size();
         }

         if (var0.isOf(Items.ENCHANTED_BOOK)) {
            ItemEnchantmentsComponent var3 = (ItemEnchantmentsComponent)var0.get(DataComponentTypes.STORED_ENCHANTMENTS);
            if (var3 != null) {
               var1 += var3.getEnchantments().size();
            }
         }

         return var1;
      }

      private static String enchantIds(ItemStack var0) {
         ArrayList<String> var1 = new ArrayList<>();
         ItemEnchantmentsComponent var2 = (ItemEnchantmentsComponent)var0.get(DataComponentTypes.ENCHANTMENTS);
         if (var2 != null) {
            for (RegistryEntry var4 : var2.getEnchantments()) {
               var1.add(var4.getIdAsString());
            }
         }

         if (var0.isOf(Items.ENCHANTED_BOOK)) {
            ItemEnchantmentsComponent var6 = (ItemEnchantmentsComponent)var0.get(DataComponentTypes.STORED_ENCHANTMENTS);
            if (var6 != null) {
               for (RegistryEntry var5 : var6.getEnchantments()) {
                  var1.add(var5.getIdAsString());
               }
            }
         }

         var1.sort(String::compareTo);
         return String.join(",", var1);
      }
   }

   @Environment(EnvType.CLIENT)
   static record AltManager(
      int slot,
      ru.white.manager.ChestSortManager.iiliilliliilliliilliliillilliililliililiililli expectedCursor,
      ru.white.manager.ChestSortManager.iiliilliliilliliilliliillilliililliililiililli expectedSlot
   ) {
      boolean matches(ItemStack var1, ItemStack var2) {
         return this.expectedCursor.matches(var1) && this.expectedSlot.matches(var2);
      }
   }

   @Environment(EnvType.CLIENT)
   public static enum MoluchClient {
      TAKE("Забрать всё"),
      STASH("Сложить всё"),
      DROP("Выкинуть всё"),
      SORT("Сортировать");

      public final String label;

      private MoluchClient(String var3) {
         this.label = var3;
      }
   }

   @Environment(EnvType.CLIENT)
   static record sortSnapshot(
      ru.white.manager.ChestSortManager.iiliilliliilliliilliliillilliililliililiililli snapshot,
      ru.white.manager.ChestSortManager.AccountData key
   ) {
   }
}

