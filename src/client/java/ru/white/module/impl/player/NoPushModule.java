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
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.BubbleColumnBlock;
import net.minecraft.util.math.BlockPos;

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
      if (mc.player != null && mc.world != null && mc.player.isSubmergedInWater() && this.xyiOblamova.getValue()) {
         BlockPos var2 = mc.player.getBlockPos();
         BlockState var3 = mc.world.getBlockState(var2);
         boolean var4 = var3.getBlock() == Blocks.BUBBLE_COLUMN && !(Boolean)var3.get(BubbleColumnBlock.DRAG);
         if (var4) {
            mc.player.setVelocity(mc.player.getVelocity().x, 0.0, mc.player.getVelocity().z);
            boolean var5 = mc.options.sneakKey.isPressed();
            boolean var6 = mc.options.jumpKey.isPressed();
            float var7 = 0.6F;
            if (var5) {
               mc.player.setVelocity(mc.player.getVelocity().x, (double)(-var7), mc.player.getVelocity().z);
            } else if (var6) {
               mc.player.setVelocity(mc.player.getVelocity().x, (double)var7, mc.player.getVelocity().z);
            }
         }
      }
   }
}
