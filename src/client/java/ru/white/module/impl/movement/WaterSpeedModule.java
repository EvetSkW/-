package ru.white.module.impl.movement;

import ru.white.manager.event_impl.CooldownTickEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.impl.ModeSetting;
import ru.white.utils.math.Timer;

import java.util.Locale;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

@ModuleInfoAnnotation(
   name = "Water Speed",
   desc = "Ускоряет движение в воде от потолка или стены",
   category = ModuleCategory.MOVEMENT
)
@Environment(EnvType.CLIENT)
public final class WaterSpeedModule extends Module {
   private static final float MULTIPLIER_DEPTH_HEAD = 1.048F;
   private static final float MULTIPLIER_DEPTH_ONLY = 1.05F;
   private static final float MULTIPLIER_NO_DEPTH = 1.054F;
   private static final float VERTICAL_DOWN = -0.03F;
   private static final float VERTICAL_UP = 0.019F;
   private static final long IDLE_TIMEOUT_MS = 300L;
   private static WaterSpeedModule instance;
   private final Timer timer = new Timer();
   public final ModeSetting mode = new ModeSetting(this, "Режим", "FunTime");

   public WaterSpeedModule() {
      instance = this;
   }

   public static WaterSpeedModule getInstance() {
      return instance;
   }

   @Override
   protected void onEnable() {
      this.timer.reset();
   }

   @Override
   protected void onDisable() {
   }

   @PriorityAnnotation
   public void onTick(CooldownTickEvent var1) {
      if (this.isPlayerValid() && mc.player.isInWater() && this.isTouchingSurface()) {
         this.processMovement();
         this.processIdleOscillation();
      }
   }

   private boolean isPlayerValid() {
      return mc.player != null && mc.level != null;
   }

   private boolean isTouchingCeiling() {
      Vec3 var1 = new Vec3(mc.player.getX(), mc.player.getY() + (double)mc.player.getBbHeight(), mc.player.getZ());
      BlockPos var2 = BlockPos.containing(var1.x, var1.y + 0.1, var1.z);
      BlockState var3 = mc.level.getBlockState(var2);
      return !var3.isAir() && !var3.is(Blocks.WATER);
   }

   private boolean isTouchingSurface() {
      return mc.player.horizontalCollision || this.isTouchingCeiling();
   }

   private void processMovement() {
      if (this.isMoving()) {
         this.timer.reset();
      }

      if (this.isMoving()) {
         this.applyHorizontalVelocity(this.calculateMultiplier());
      }
   }

   private float calculateMultiplier() {
      boolean var1 = this.hasDepthStriderOnBoots();
      boolean var2 = !mc.player.getOffhandItem().isEmpty() && mc.player.getOffhandItem().is(Items.PLAYER_HEAD);
      if (var1) {
         return var2 ? 1.048F : 1.05F;
      } else {
         return 1.054F;
      }
   }

   private boolean hasDepthStriderOnBoots() {
      ItemStack var1 = mc.player.getItemBySlot(EquipmentSlot.FEET);
      if (var1.isEmpty()) {
         return false;
      } else {
         String var2 = var1.toString().toLowerCase(Locale.ROOT);
         if (!var2.contains("depth_strider") && !var2.contains("depth strider") && !var2.contains("aqua_affinity") && !var2.contains("aqua affinity")) {
            String var3 = var1.getHoverName().getString().toLowerCase(Locale.ROOT);
            return var3.contains("depth") || var3.contains("aqua") || var3.contains("water");
         } else {
            return true;
         }
      }
   }

   private void applyHorizontalVelocity(float var1) {
      Vec3 var2 = mc.player.getDeltaMovement();
      mc.player.setDeltaMovement(var2.x * (double)var1, var2.y, var2.z * (double)var1);
   }

   private void processIdleOscillation() {
      if (!mc.player.horizontalCollision && !this.isMoving() && this.timer.finished(300L)) {
         float var1 = mc.player.tickCount % 3 == 0 ? -0.03F : 0.019F;
         Vec3 var2 = mc.player.getDeltaMovement();
         mc.player.setDeltaMovement(var2.x, var2.y + (double)var1, var2.z);
      }
   }

   private boolean isMoving() {
      return mc.options.keyUp.isDown()
         || mc.options.keyDown.isDown()
         || mc.options.keyLeft.isDown()
         || mc.options.keyRight.isDown();
   }
}
