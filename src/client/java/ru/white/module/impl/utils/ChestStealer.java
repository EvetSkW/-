package ru.white.module.impl.utils;

import ru.white.manager.event_impl.CooldownTickEvent;
import ru.white.manager.event_impl.EmptyBaseEvent;
import ru.white.manager.event_impl.TickEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.manager.rotation.RotationState;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.impl.ModeSetting;
import ru.white.utils.TargetESP;
import ru.white.utils.math.RenderMathUtils;
import ru.white.utils.math.StopwatchTimer;

import java.util.HashSet;
import java.util.Set;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Blocks;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

@ModuleInfoAnnotation(
        name = "Chest Stealer",
        desc = "Берет и забирает все предметы из сундука",
        category = ModuleCategory.OTHER
)
@Environment(EnvType.CLIENT)
public class ChestStealer extends Module {
   public final ModeSetting mode = new ModeSetting(this, "Режим", "Normal", "Warden", "Danj");
   public final BoolSetting autoEc = new BoolSetting(this, "Авто /ec", false);
   public final BoolSetting closeEmpty = new BoolSetting(this, "Закрывать пустой", true);
   public final BoolSetting autoOpen = new BoolSetting(this, "AutoOpen", true);
   private final Set<BlockPos> openedChests = new HashSet<>();
   private final StopwatchTimer timer = new StopwatchTimer();
   private final StopwatchTimer openTimer = new StopwatchTimer();
   private final StopwatchTimer ecTimer = new StopwatchTimer();
   private final StopwatchTimer closeTimer = new StopwatchTimer();
   private long nextDelay = 0L;
   private BlockPos lastOpenedChest = null;
   private boolean waitingForLoot = false;
   private ChestStealer.MoluchClient ecState = ChestStealer.MoluchClient.IDLE;

   @Override
   public void onEnable() {
      super.onEnable();
      this.openedChests.clear();
      this.timer.reset();
      this.openTimer.reset();
      this.ecState = ChestStealer.MoluchClient.IDLE;
      this.closeTimer.reset();
      this.lastOpenedChest = null;
      this.waitingForLoot = false;
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.openedChests.clear();
      this.ecState = ChestStealer.MoluchClient.IDLE;
      this.lastOpenedChest = null;
      this.waitingForLoot = false;
   }

   @PriorityAnnotation
   public void onLoadWorld(EmptyBaseEvent var1) {
      this.openedChests.clear();
      this.openTimer.reset();
      this.timer.reset();
   }

   private String getContainerTitle() {
      return mc.currentScreen instanceof GenericContainerScreen var1 ? var1.getTitle().getString() : "";
   }

   private boolean isValidContainer() {
      String var1 = this.getContainerTitle();
      if (this.mode.is("Warden")) {
         return var1.contains("Сундук");
      } else {
         return this.mode.is("Danj") ? var1.contains("Бочка") : true;
      }
   }

   @PriorityAnnotation
   public void onTick(CooldownTickEvent var1) {
      if (mc.player != null && mc.world != null) {
         if ((this.mode.is("Warden") || this.mode.is("Danj"))
                 && !this.autoOpen.getValue()
                 && mc.currentScreen instanceof GenericContainerScreen var2
                 && this.closeTimer.hasTimePassed(500L)) {
            String var12 = var2.getTitle().getString();
            boolean var4 = var12.contains("0:00") || var12.contains("0.00");
            boolean var5 = this.isContainerEmpty(var2);
            if (var4 || var5 && this.waitingForLoot) {
               mc.player.closeHandledScreen();
               this.closeTimer.reset();
               this.waitingForLoot = true;
               return;
            }

            if (!var5) {
               this.waitingForLoot = false;
            }
         }

         if (this.ecState != ChestStealer.MoluchClient.IDLE) {
            this.handleEcState();
         } else {
            if (mc.currentScreen instanceof GenericContainerScreen var11) {
               if (this.mode.is("Warden") || this.mode.is("Danj")) {
                  double var15 = mc.player.getX();
                  double var6 = mc.player.getY();
                  double var8 = mc.player.getZ();
                  boolean var10 = Math.abs(Math.abs(var15) - 2000.0) <= 150.0 && Math.abs(Math.abs(var8) - 2000.0) <= 150.0;
                  if (!var10) {
                     return;
                  }

                  if (!this.isValidContainer()) {
                     return;
                  }

                  if (((GenericContainerScreenHandler)var11.getScreenHandler()).getRows() == 6) {
                     return;
                  }
               }

               if (!this.timer.hasTimePassed(this.nextDelay)) {
                  return;
               }

               this.processChest(var11);
               return;
            }

            this.nextDelay = 0L;
         }
      }
   }

   private void processChest(GenericContainerScreen var1) {
      int var2 = ((GenericContainerScreenHandler)var1.getScreenHandler()).getRows();
      int var3 = var2 * 9;
      boolean var4 = false;
      boolean var5 = true;

      for (int var6 = 0; var6 < var3; var6++) {
         Slot var7 = ((GenericContainerScreenHandler)var1.getScreenHandler()).getSlot(var6);
         if (var7.hasStack()) {
            var5 = false;
            boolean var8 = true;
            if (this.mode.is("Warden") || this.mode.is("Danj")) {
               var8 = this.isValuableItem(var7.getStack());
            }

            if (var8) {
               var4 = true;
               mc.interactionManager.clickSlot(((GenericContainerScreenHandler)var1.getScreenHandler()).syncId, var6, 0, SlotActionType.QUICK_MOVE, mc.player);
               this.timer.reset();
               this.nextDelay = 0L;
               return;
            }
         }
      }

      if (!var4 && (var5 || this.closeEmpty.getValue())) {
         mc.player.closeHandledScreen();
         if (this.autoEc.getValue()) {
            this.ecState = ChestStealer.MoluchClient.WAITING_EC;
            this.ecTimer.reset();
            mc.player.networkHandler.sendChatCommand("ec");
         }
      }
   }

   private void handleEcState() {
      switch (this.ecState) {
         case WAITING_EC:
            if (mc.currentScreen instanceof GenericContainerScreen) {
               this.ecState = ChestStealer.MoluchClient.MOVING_TO_EC;
               this.ecTimer.reset();
               this.nextDelay = (long)RenderMathUtils.random(120.0, 150.0);
            } else if (this.ecTimer.hasTimePassed(5000L)) {
               this.ecState = ChestStealer.MoluchClient.IDLE;
            }
            break;
         case MOVING_TO_EC:
            if (!(mc.currentScreen instanceof GenericContainerScreen var1)) {
               this.ecState = ChestStealer.MoluchClient.IDLE;
               return;
            }

            if (!this.ecTimer.hasTimePassed(this.nextDelay)) {
               return;
            }

            int var8 = ((GenericContainerScreenHandler)var1.getScreenHandler()).getRows();
            int var3 = var8 * 9;
            int var4 = ((GenericContainerScreenHandler)var1.getScreenHandler()).slots.size();
            boolean var5 = false;

            for (int var6 = var3; var6 < var4; var6++) {
               Slot var7 = ((GenericContainerScreenHandler)var1.getScreenHandler()).getSlot(var6);
               if (var7.hasStack() && this.isValuableItem(var7.getStack())) {
                  mc.interactionManager.clickSlot(((GenericContainerScreenHandler)var1.getScreenHandler()).syncId, var6, 0, SlotActionType.QUICK_MOVE, mc.player);
                  this.nextDelay = (long)RenderMathUtils.random(120.0, 150.0);
                  this.ecTimer.reset();
                  var5 = true;
                  return;
               }
            }

            if (!var5) {
               this.ecState = ChestStealer.MoluchClient.CLOSING_EC;
            }
            break;
         case CLOSING_EC:
            if (mc.currentScreen != null) {
               mc.player.closeHandledScreen();
            }

            this.ecState = ChestStealer.MoluchClient.IDLE;
      }
   }

   public boolean isValuableItem(ItemStack var1) {
      Item var2 = var1.getItem();
      String var3 = var1.getName().getString();
      if (var2 == Items.ARROW || var3.contains("Стрела")) {
         return false;
      } else if (var3.contains("Хлопушка")) {
         return false;
      } else {
         return var3.contains("★")
                 ? true
                 : var2 == Items.SPLASH_POTION
                 || var2 == Items.DRAGON_HEAD
                 || var2 == Items.VILLAGER_SPAWN_EGG
                 || var2 == Items.ZOMBIE_VILLAGER_SPAWN_EGG
                 || var2 == Items.DIAMOND
                 || var2 == Items.NETHERITE_SCRAP
                 || var2 == Items.NETHERITE_INGOT
                 || var2 == Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE
                 || var2 == Items.ENCHANTED_GOLDEN_APPLE
                 || var2 == Items.EMERALD_ORE
                 || var2 == Items.ENDER_EYE
                 || var2 == Items.TNT
                 || var2 == Items.NETHER_STAR
                 || var2 == Items.GOLDEN_APPLE
                 || var2 == Items.WITHER_SKELETON_SKULL
                 || var2 == Items.DIAMOND_BLOCK
                 || var2 == Items.NETHERITE_SWORD
                 || var2 == Items.NETHERITE_HELMET
                 || var2 == Items.NETHERITE_LEGGINGS
                 || var2 == Items.NETHERITE_CHESTPLATE
                 || var2 == Items.NETHERITE_BOOTS
                 || var2 == Items.TRIPWIRE_HOOK
                 || var2 == Items.BEACON
                 || var2 == Items.SNOWBALL
                 || var2 == Items.IRON_NUGGET
                 || var2 == Items.TOTEM_OF_UNDYING
                 || var2 == Items.ELYTRA
                 || var2 == Items.REINFORCED_DEEPSLATE;
      }
   }

   @PriorityAnnotation
   public void onUpdate(TickEvent var1) {
      if (mc.player != null && mc.world != null) {
         if (this.mode.is("Warden") || this.mode.is("Danj")) {
            if (this.autoOpen.getValue()) {
               if (!(mc.currentScreen instanceof GenericContainerScreen)) {
                  double var2 = mc.player.getX();
                  double var4 = mc.player.getZ();
                  boolean var6 = Math.abs(Math.abs(var2) - 2000.0) <= 150.0 && Math.abs(Math.abs(var4) - 2000.0) <= 150.0;
                  if (var6) {
                     BlockPos var7 = this.findNearestChest();
                     if (var7 != null) {
                        float[] var8 = this.getRotations(var7);
                        float var9 = this.smoothRotation(mc.player.getYaw(), var8[0], 15.0F);
                        float var10 = this.smoothRotation(mc.player.getPitch(), var8[1], 15.0F);
                        TargetESP.update(new RotationState(var9, var10), 400.0F, 400.0F, 1, 1);
                        if (this.openTimer.hasTimePassed(200L)) {
                           double var11 = 16.0;
                           if (mc.player.squaredDistanceTo(var7.toCenterPos()) < var11) {
                              BlockHitResult var13 = new BlockHitResult(var7.toCenterPos(), Direction.UP, var7, false);
                              mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, var13);
                              mc.player.swingHand(Hand.MAIN_HAND);
                              this.openedChests.add(var7);
                              this.openTimer.reset();
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private BlockPos findNearestChest() {
      BlockPos var1 = mc.player.getBlockPos();
      BlockPos var2 = null;
      double var3 = 36.0;

      for (int var5 = -6; var5 <= 6; var5++) {
         for (int var6 = -6; var6 <= 6; var6++) {
            for (int var7 = -6; var7 <= 6; var7++) {
               BlockPos var8 = var1.add(var5, var6, var7);
               boolean var9 = false;
               if (this.mode.is("Warden")) {
                  var9 = mc.world.getBlockState(var8).getBlock() == Blocks.CHEST
                          || mc.world.getBlockState(var8).getBlock() == Blocks.TRAPPED_CHEST;
               } else if (this.mode.is("Danj")) {
                  var9 = mc.world.getBlockState(var8).getBlock() == Blocks.BARREL;
               } else {
                  var9 = mc.world.getBlockState(var8).getBlock() == Blocks.CHEST
                          || mc.world.getBlockState(var8).getBlock() == Blocks.TRAPPED_CHEST
                          || mc.world.getBlockState(var8).getBlock() == Blocks.BARREL;
               }

               if (var9) {
                  double var10 = var8.toCenterPos().squaredDistanceTo(mc.player.getEntityPos());
                  if (!(var10 > 36.0) && !this.openedChests.contains(var8) && !this.hasTimerHologram(var8) && var10 < var3) {
                     var3 = var10;
                     var2 = var8;
                  }
               }
            }
         }
      }

      return var2;
   }

   private boolean isContainerEmpty(GenericContainerScreen var1) {
      int var2 = ((GenericContainerScreenHandler)var1.getScreenHandler()).getRows();
      int var3 = var2 * 9;

      for (int var4 = 0; var4 < var3; var4++) {
         if (((GenericContainerScreenHandler)var1.getScreenHandler()).getSlot(var4).hasStack()) {
            return false;
         }
      }

      return true;
   }

   private boolean hasTimerHologram(BlockPos var1) {
      Box var2 = new Box(var1).expand(0.0, 2.0, 0.0);

      for (ArmorStandEntity var5 : mc.world.getEntitiesByClass(ArmorStandEntity.class, var2, var0 -> true)) {
         if (var5.hasCustomName()) {
            String var6 = var5.getCustomName().getString();
            if (var6.matches(".*\\d.*") || var6.contains(":")) {
               return true;
            }
         }
      }

      return false;
   }

   private float[] getRotations(BlockPos var1) {
      Vec3d var2 = mc.player.getEyePos();
      Vec3d var3 = var1.toCenterPos();
      double var4 = var3.x - var2.x;
      double var6 = var3.y - var2.y;
      double var8 = var3.z - var2.z;
      double var10 = Math.sqrt(var4 * var4 + var8 * var8);
      float var12 = (float)(Math.atan2(var8, var4) * 180.0 / Math.PI) - 90.0F;
      float var13 = (float)(-(Math.atan2(var6, var10) * 180.0 / Math.PI));
      return new float[]{var12, var13};
   }

   private float smoothRotation(float var1, float var2, float var3) {
      float var4 = MathHelper.wrapDegrees(var2 - var1);
      if (var4 > var3) {
         var4 = var3;
      }

      if (var4 < -var3) {
         var4 = -var3;
      }

      return var1 + var4;
   }

   @Environment(EnvType.CLIENT)
   static enum MoluchClient {
      IDLE,
      WAITING_EC,
      MOVING_TO_EC,
      CLOSING_EC;
   }
}