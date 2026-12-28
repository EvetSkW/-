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
import net.minecraft.block.BambooBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ChainBlock;
import net.minecraft.block.CraftingTableBlock;
import net.minecraft.block.FenceBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.LadderBlock;
import net.minecraft.block.LanternBlock;
import net.minecraft.block.ScaffoldingBlock;
import net.minecraft.block.TrapdoorBlock;
import net.minecraft.block.VineBlock;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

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
      if (mc.player != null && mc.world != null) {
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
         mc.player.jump();
         mc.player.fallDistance = 0.0;
         this.jumpTimer.reset();
         Vec3d var2 = mc.player.getVelocity();
         mc.player.setVelocity(var2.x * 0.98, var2.y, var2.z * 0.98);
      }
   }

   private boolean isClimbableWall() {
      if (mc.player != null && mc.world != null) {
         Direction var1 = mc.player.getHorizontalFacing();
         BlockPos var2 = BlockPos.ofFloored(mc.player.getEntityPos());
         BlockPos var3 = var2.offset(var1);
         BlockState var4 = mc.world.getBlockState(var3);
         Block var5 = var4.getBlock();
         boolean var6 = var5 instanceof LadderBlock
            || var5 instanceof VineBlock
            || var5 instanceof TrapdoorBlock
            || var5 instanceof ScaffoldingBlock
            || var5 instanceof ChainBlock
            || var5 instanceof FenceBlock
            || var4.isIn(BlockTags.WALLS)
            || var5 instanceof FenceGateBlock
            || var5 instanceof LanternBlock
            || var5 instanceof BambooBlock
            || var5 instanceof CraftingTableBlock
            || var5 instanceof TrapdoorBlock && Boolean.TRUE.equals(var4.get(Properties.OPEN));
         BlockPos var7 = var2.down();
         BlockState var8 = mc.world.getBlockState(var7);
         Block var9 = var8.getBlock();
         boolean var10 = var9 instanceof FenceBlock
            || var8.isIn(BlockTags.WALLS)
            || var9 instanceof FenceGateBlock
            || var9 instanceof LanternBlock
            || var9 instanceof BambooBlock
            || var9 instanceof CraftingTableBlock
            || var9 instanceof TrapdoorBlock && Boolean.TRUE.equals(var8.get(Properties.OPEN));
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
