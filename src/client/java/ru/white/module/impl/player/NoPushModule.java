package ru.white.module.impl.player;

import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.manager.rotation.PositionRotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.ModuleRegistry;
import ru.white.module.api.settings.BoolSetting;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BubbleColumnBlock;
import net.minecraft.world.level.block.state.BlockState;

@ModuleInfoAnnotation(
   name = "No Push",
   desc = "Не даёт другим игрокам и воде толкать вас",
   category = ModuleCategory.PLAYER
)
@Environment(EnvType.CLIENT)
public class NoPushModule extends Module {
   public BoolSetting block = new BoolSetting(this, "Блоки", true);
   public BoolSetting entity = new BoolSetting(this, "Сущности", true);
   public BoolSetting xyiOblamova = new BoolSetting(this, "Вода [пузырьки]", false);

   public static NoPushModule get() {
      return ModuleRegistry.get(NoPushModule.class);
   }

   @PriorityAnnotation
   public void onEvent(PositionRotation var1) {
      if (mc.player != null && mc.level != null && mc.player.isUnderWater() && this.xyiOblamova.getValue()) {
         BlockPos var2 = mc.player.blockPosition();
         BlockState var3 = mc.level.getBlockState(var2);
         boolean var4 = var3.getBlock() == Blocks.BUBBLE_COLUMN && !(Boolean)var3.getValue(BubbleColumnBlock.DRAG_DOWN);
         if (var4) {
            mc.player.setDeltaMovement(mc.player.getDeltaMovement().x, 0.0, mc.player.getDeltaMovement().z);
            boolean var5 = mc.options.keyShift.isDown();
            boolean var6 = mc.options.keyJump.isDown();
            float var7 = 0.6F;
            if (var5) {
               mc.player.setDeltaMovement(mc.player.getDeltaMovement().x, (double)(-var7), mc.player.getDeltaMovement().z);
            } else if (var6) {
               mc.player.setDeltaMovement(mc.player.getDeltaMovement().x, (double)var7, mc.player.getDeltaMovement().z);
            }
         }
      }
   }
}
