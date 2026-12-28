package ru.white.module.impl.combat;

import ru.white.manager.event_impl.TickEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.manager.rotation.RotationState;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.FloatSetting;
import ru.white.utils.TargetESP;
import ru.white.utils.math.RenderMathUtils;
import ru.white.utils.math.Timer;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

@ModuleInfoAnnotation(
   name = "Crystal Aura",
   desc = "Автоматическая аура под кристалы",
   category = ModuleCategory.COMBAT
)
@Environment(EnvType.CLIENT)
public class CrystalAura extends Module {
   private final FloatSetting range = new FloatSetting(this, "Дальность", 5.0F, 1.0F, 10.0F, 0.5F);
   private final FloatSetting placeDelay = new FloatSetting(
      this, "Задержка постановки (мс)", 200.0F, 50.0F, 1000.0F, 50.0F
   );
   private final FloatSetting breakDelay = new FloatSetting(
      this, "Задержка взрыва (мс)", 100.0F, 50.0F, 1000.0F, 50.0F
   );
   private final BoolSetting rotateToBlock = new BoolSetting(this, "Наведение на блок", true);
   private final BoolSetting onlyNearEnemy = new BoolSetting(this, "Только возле врага", true);
   private final FloatSetting enemyRange = new FloatSetting(
         this, "Дальность врага", 6.0F, 1.0F, 15.0F, 0.5F
      )
      .setVisible(() -> this.onlyNearEnemy.getValue());
   private final BoolSetting obsidianOnly = new BoolSetting(this, "Только обсидиан", false);
   private final Timer placeTimer = new Timer();
   private final Timer breakTimer = new Timer();
   private int prevSlot = -1;

   @PriorityAnnotation
   public void update(TickEvent var1) {
      if (mc.player != null && mc.world != null) {
         this.breakNearbyCrystals();
         BlockPos var2 = this.findNearestObsidian();
         if (var2 == null) {
            this.restoreSlot();
         } else {
            int var3 = this.findCrystalSlot();
            if (var3 == -1) {
               this.restoreSlot();
            } else {
               if (this.rotateToBlock.getValue()) {
                  this.aimAtBlock(var2);
               }

               if (this.placeTimer.isReached(this.placeDelay.getValue().longValue())) {
                  this.selectSlot(var3);
                  this.placeCrystal(var2);
                  this.placeTimer.reset();
               }
            }
         }
      }
   }

   private void breakNearbyCrystals() {
      if (this.breakTimer.isReached(this.breakDelay.getValue().longValue())) {
         EndCrystalEntity var1 = null;
         double var2 = Double.MAX_VALUE;

         for (Entity var5 : mc.world.getEntities()) {
            if (var5 instanceof EndCrystalEntity) {
               EndCrystalEntity var6 = (EndCrystalEntity)var5;
               double var7 = mc.player.getEntityPos().distanceTo(var6.getEntityPos());
               if (!(var7 > (double)this.range.getValue().floatValue()) && var7 < var2) {
                  var2 = var7;
                  var1 = var6;
               }
            }
         }

         if (var1 != null) {
            mc.interactionManager.attackEntity(mc.player, var1);
            mc.player.swingHand(Hand.MAIN_HAND);
            this.breakTimer.reset();
         }
      }
   }

   private BlockPos findNearestObsidian() {
      int var1 = this.range.getValue().intValue();
      BlockPos var2 = mc.player.getBlockPos();
      int var3 = var2.getY();
      BlockPos var4 = null;
      double var5 = Double.MAX_VALUE;

      for (int var7 = -var1; var7 <= var1; var7++) {
         for (int var8 = -var1; var8 <= var1; var8++) {
            for (int var9 = -var1; var9 <= var1; var9++) {
               BlockPos var10 = var2.add(var7, var8, var9);
               Block var11 = mc.world.getBlockState(var10).getBlock();
               boolean var12 = var11 == Blocks.OBSIDIAN;
               boolean var13 = !this.obsidianOnly.getValue() && var11 == Blocks.BEDROCK;
               if ((var12 || var13)
                  && mc.world.getBlockState(var10.up()).isAir()
                  && mc.world.getBlockState(var10.up(2)).isAir()
                  && (!this.onlyNearEnemy.getValue() || this.hasEnemyNear(var10))) {
                  double var14 = mc.player.getEntityPos().distanceTo(Vec3d.ofCenter(var10));
                  if (var14 < var5) {
                     var5 = var14;
                     var4 = var10;
                  }
               }
            }
         }
      }

      return var4;
   }

   private boolean hasEnemyNear(BlockPos var1) {
      Vec3d var2 = Vec3d.ofCenter(var1);
      float var3 = this.enemyRange.getValue();

      for (PlayerEntity var5 : mc.world.getPlayers()) {
         if (var5 != mc.player && var5.getEntityPos().distanceTo(var2) <= (double)var3) {
            return true;
         }
      }

      return false;
   }

   private int findCrystalSlot() {
      for (int var1 = 0; var1 < 9; var1++) {
         ItemStack var2 = mc.player.getInventory().getStack(var1);
         if (var2.getItem() == Items.END_CRYSTAL) {
            return var1;
         }
      }

      return -1;
   }

   private void selectSlot(int var1) {
      if (mc.player.getInventory().getSelectedSlot() != var1) {
         if (this.prevSlot == -1) {
            this.prevSlot = mc.player.getInventory().getSelectedSlot();
         }

         mc.player.getInventory().setSelectedSlot(var1);
         mc.interactionManager.syncSelectedSlot();
      }
   }

   private void restoreSlot() {
      if (this.prevSlot != -1) {
         mc.player.getInventory().setSelectedSlot(this.prevSlot);
         mc.interactionManager.syncSelectedSlot();
         this.prevSlot = -1;
      }
   }

   private void aimAtBlock(BlockPos var1) {
      double var2 = (double)var1.getX() + 0.5 - mc.player.getX();
      double var4 = (double)var1.getY() + 1.0 - (mc.player.getY() + (double)mc.player.getStandingEyeHeight());
      double var6 = (double)var1.getZ() + 0.5 - mc.player.getZ();
      double var8 = Math.sqrt(var2 * var2 + var6 * var6);
      float var10 = (float)(Math.toDegrees(Math.atan2(var6, var2)) - 90.0);
      float var11 = (float)(-Math.toDegrees(Math.atan2(var4, var8)));
      TargetESP.update(
         new RotationState(var10 + RenderMathUtils.random(-1.1248125F, 1.2148125F), var11 + RenderMathUtils.random(-1.1248125F, 1.2148125F)),
         140.0F,
         140.0F,
         1,
         1
      );
   }

   private void placeCrystal(BlockPos var1) {
      Vec3d var2 = new Vec3d((double)var1.getX() + 0.5, (double)var1.getY() + 1.0, (double)var1.getZ() + 0.5);
      BlockHitResult var3 = new BlockHitResult(var2, Direction.UP, var1, false);
      mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, var3);
      mc.player.swingHand(Hand.MAIN_HAND);
   }

   @Override
   protected void onDisable() {
      this.restoreSlot();
      this.placeTimer.reset();
      this.breakTimer.reset();
   }
}
