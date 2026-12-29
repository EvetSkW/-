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
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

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
      if (mc.player != null && mc.level != null) {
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
         EndCrystal var1 = null;
         double var2 = Double.MAX_VALUE;

         for (Entity var5 : mc.level.entitiesForRendering()) {
            if (var5 instanceof EndCrystal) {
               EndCrystal var6 = (EndCrystal)var5;
               double var7 = mc.player.position().distanceTo(var6.position());
               if (!(var7 > (double)this.range.getValue().floatValue()) && var7 < var2) {
                  var2 = var7;
                  var1 = var6;
               }
            }
         }

         if (var1 != null) {
            mc.gameMode.attack(mc.player, var1);
            mc.player.swingAndResetAttackStrength(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
            this.breakTimer.reset();
         }
      }
   }

   private BlockPos findNearestObsidian() {
      int var1 = this.range.getValue().intValue();
      BlockPos var2 = mc.player.blockPosition();
      int var3 = var2.getY();
      BlockPos var4 = null;
      double var5 = Double.MAX_VALUE;

      for (int var7 = -var1; var7 <= var1; var7++) {
         for (int var8 = -var1; var8 <= var1; var8++) {
            for (int var9 = -var1; var9 <= var1; var9++) {
               BlockPos var10 = var2.offset(var7, var8, var9);
               Block var11 = mc.level.getBlockState(var10).getBlock();
               boolean var12 = var11 == Blocks.OBSIDIAN;
               boolean var13 = !this.obsidianOnly.getValue() && var11 == Blocks.BEDROCK;
               if ((var12 || var13)
                  && mc.level.getBlockState(var10.above()).isAir()
                  && mc.level.getBlockState(var10.above(2)).isAir()
                  && (!this.onlyNearEnemy.getValue() || this.hasEnemyNear(var10))) {
                  double var14 = mc.player.position().distanceTo(Vec3.atCenterOf(var10));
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
      Vec3 var2 = Vec3.atCenterOf(var1);
      float var3 = this.enemyRange.getValue();

      for (Player var5 : mc.level.players()) {
         if (var5 != mc.player && var5.position().distanceTo(var2) <= (double)var3) {
            return true;
         }
      }

      return false;
   }

   private int findCrystalSlot() {
      for (int var1 = 0; var1 < 9; var1++) {
         ItemStack var2 = mc.player.getInventory().getItem(var1);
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
         mc.gameMode.ensureHasSentCarriedItem();
      }
   }

   private void restoreSlot() {
      if (this.prevSlot != -1) {
         mc.player.getInventory().setSelectedSlot(this.prevSlot);
         mc.gameMode.ensureHasSentCarriedItem();
         this.prevSlot = -1;
      }
   }

   private void aimAtBlock(BlockPos var1) {
      double var2 = (double)var1.getX() + 0.5 - mc.player.getX();
      double var4 = (double)var1.getY() + 1.0 - (mc.player.getY() + (double)mc.player.getEyeHeight());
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
      Vec3 var2 = new Vec3((double)var1.getX() + 0.5, (double)var1.getY() + 1.0, (double)var1.getZ() + 0.5);
      BlockHitResult var3 = new BlockHitResult(var2, Direction.UP, var1, false);
      mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, var3);
      mc.player.swingAndResetAttackStrength(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
   }

   @Override
   protected void onDisable() {
      this.restoreSlot();
      this.placeTimer.reset();
      this.breakTimer.reset();
   }
}
