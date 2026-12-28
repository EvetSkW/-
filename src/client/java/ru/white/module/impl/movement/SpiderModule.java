package ru.white.module.impl.movement;

import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.manager.rotation.PositionRotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.impl.ModeSetting;
import ru.white.utils.math.Timer;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.CraftingTableBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.ScaffoldingBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

@ModuleInfoAnnotation(
   name = "Spider",
   desc = "Позволяет лазить по стенам",
   category = ModuleCategory.MOVEMENT
)
@Environment(EnvType.CLIENT)
public class SpiderModule extends Module {
   public ModeSetting modeSpider = new ModeSetting(this, "Режим", "Matrix");
   private final Timer jumpTimer = new Timer();

   @PriorityAnnotation
   public void onMotion(PositionRotation var1) {
      if (mc.player != null && mc.level != null) {
         boolean var2 = this.isClimbableWall();
         if (var2) {
            if (this.modeSpider.is("Matrix")) {
               this.handleMatrix(var1);
            }
         }
      }
   }

   private void handleMatrix(PositionRotation var1) {
      if (this.jumpTimer.finished(80L) && mc.player.horizontalCollision) {
         mc.player.jumpFromGround();
         mc.player.fallDistance = 0.0;
         this.jumpTimer.reset();
         Vec3 var2 = mc.player.getDeltaMovement();
         mc.player.setDeltaMovement(var2.x * 0.98, var2.y, var2.z * 0.98);
      }
   }

   private boolean isClimbableWall() {
      if (mc.player != null && mc.level != null) {
         Direction var1 = mc.player.getDirection();
         BlockPos var2 = BlockPos.containing(mc.player.position());
         BlockPos var3 = var2.relative(var1);
         BlockState var4 = mc.level.getBlockState(var3);
         Block var5 = var4.getBlock();
         boolean var6 = var5 instanceof LadderBlock
            || var5 instanceof VineBlock
            || var5 instanceof TrapDoorBlock
            || var5 instanceof ScaffoldingBlock
            || var5 instanceof ChainBlock
            || var5 instanceof FenceBlock
            || var4.is(BlockTags.WALLS)
            || var5 instanceof FenceGateBlock
            || var5 instanceof LanternBlock
            || var5 instanceof BambooStalkBlock
            || var5 instanceof CraftingTableBlock
            || var5 instanceof TrapDoorBlock && Boolean.TRUE.equals(var4.getValue(BlockStateProperties.OPEN));
         BlockPos var7 = var2.below();
         BlockState var8 = mc.level.getBlockState(var7);
         Block var9 = var8.getBlock();
         boolean var10 = var9 instanceof FenceBlock
            || var8.is(BlockTags.WALLS)
            || var9 instanceof FenceGateBlock
            || var9 instanceof LanternBlock
            || var9 instanceof BambooStalkBlock
            || var9 instanceof CraftingTableBlock
            || var9 instanceof TrapDoorBlock && Boolean.TRUE.equals(var8.getValue(BlockStateProperties.OPEN));
         return var6 || var10;
      } else {
         return false;
      }
   }

   public boolean hozColl() {
      return mc.player != null && mc.player.horizontalCollision;
   }

   @Override
   public void onDisable() {
      if (mc.player != null) {
         this.jumpTimer.reset();
      }

      super.onDisable();
   }
}
