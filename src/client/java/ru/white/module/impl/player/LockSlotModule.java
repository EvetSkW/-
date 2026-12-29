package ru.white.module.impl.player;

import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.ModuleRegistry;
import ru.white.module.api.settings.BoolSetting;
import ru.white.utils.player.ServerInfoTracker;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.ShulkerBoxBlock;

@ModuleInfoAnnotation(
   name = "Lock Slot",
   desc = "Блокирует смену слота хотбара и защищает предметы от выброса",
   category = ModuleCategory.PLAYER
)
@Environment(EnvType.CLIENT)
public class LockSlotModule extends Module {
   public final BoolSetting slot1 = new BoolSetting(this, "Слот 1", false);
   public final BoolSetting slot2 = new BoolSetting(this, "Слот 2", false);
   public final BoolSetting slot3 = new BoolSetting(this, "Слот 3", false);
   public final BoolSetting slot4 = new BoolSetting(this, "Слот 4", false);
   public final BoolSetting slot5 = new BoolSetting(this, "Слот 5", false);
   public final BoolSetting slot6 = new BoolSetting(this, "Слот 6", false);
   public final BoolSetting slot7 = new BoolSetting(this, "Слот 7", false);
   public final BoolSetting slot8 = new BoolSetting(this, "Слот 8", false);
   public final BoolSetting slot9 = new BoolSetting(this, "Слот 9", false);
   public final BoolSetting onlyPvp = new BoolSetting(this, "Только PvP", true);
   public final BoolSetting swords = new BoolSetting(this, "Мечи", false);
   public final BoolSetting mace = new BoolSetting(this, "Булава", false);
   public final BoolSetting shulkers = new BoolSetting(this, "Шалкеры", false);
   private final BoolSetting[] slots = new BoolSetting[]{
      this.slot1, this.slot2, this.slot3, this.slot4, this.slot5, this.slot6, this.slot7, this.slot8, this.slot9
   };

   public static LockSlotModule get() {
      return ModuleRegistry.get(LockSlotModule.class);
   }

   public boolean isSlotLocked(int var1) {
      return var1 >= 0 && var1 <= 8 ? this.slots[var1].getValue() : false;
   }

   public boolean isDropProtected(ItemStack var1, int var2) {
      if (!this.isEnabled() || var1 == null || var1.isEmpty()) {
         return false;
      } else if (this.onlyPvp.getValue() && !ServerInfoTracker.isPvp()) {
         return false;
      } else if (this.isShulker(var1)) {
         return this.shulkers.getValue();
      } else {
         return var2 >= 0 && var2 <= 8 ? this.swords.getValue() && this.isSword(var1) || this.mace.getValue() && var1.is(Items.MACE) : false;
      }
   }

   private boolean isShulker(ItemStack var1) {
      if (var1.getItem() instanceof BlockItem var2 && var2.getBlock() instanceof ShulkerBoxBlock) {
         return true;
      }

      return false;
   }

   private boolean isSword(ItemStack var1) {
      return BuiltInRegistries.ITEM.getKey(var1.getItem()).getPath().endsWith("_sword");
   }
}
