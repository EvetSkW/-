package ru.white.module.impl.combat;

import ru.white.manager.event_impl.CooldownTickEvent;
import ru.white.manager.event_impl.KeyPressEvent;
import ru.white.manager.event_impl.TickEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.KeybindSetting;
import ru.white.utils.ChatMessageUtils;
import ru.white.utils.InventoryUtils;
import ru.white.utils.aura.GcdHelper;
import ru.white.utils.player.MaceUtils;
import ru.white.utils.player.MovementStrafe;

import java.lang.reflect.Field;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

@ModuleInfoAnnotation(
        name = "Mace Helper",
        desc = "Заряд ветра под себя + булава в руку, и авто-подмена булавы при падении",
        category = ModuleCategory.COMBAT
)
@Environment(EnvType.CLIENT)
public class MaceHelper extends Module {

   // ==================== СТАРЫЕ НАСТРОЙКИ ====================

   public final BoolSetting damageBoost = new BoolSetting(this, "Усиление урона", true);
   public final BoolSetting autoSwitch = new BoolSetting(this, "Авто-переключение булавы", false);

   // ==================== КОМБО (порт из prince.dev) ====================

   public final KeybindSetting maceBind = new KeybindSetting(this, "Заряд + булава", -1);
   public final KeybindSetting windBind = new KeybindSetting(this, "Только заряд ветра", -1);
   public final BoolSetting lockMovement = new BoolSetting(this, "Блокировать движение", true);
   public final BoolSetting keepAttackCharge = new BoolSetting(this, "Сохранять заряд атаки", true);

   private static final float LOOK_DOWN_PITCH = 90.0F;
   private static final float PITCH_STEP = 180.0F;

   private static final int PHASE_IDLE = 0;
   private static final int PHASE_ROTATE = 1;
   private static final int PHASE_JUMP = 2;
   private static final int PHASE_FINISH = 3;
   private static final int PHASE_CHARGE = 4;
   private static final int PHASE_USE = 5;

   private static final long CHARGE_COOLDOWN_WINDOW_MS = 900L;
   private static final long PRESS_DEDUPE_MS = 120L;
   private static final long GROUND_WAIT_MS = 600L;
   private static final int MAX_SEQUENCE_TICKS = 40;

   private int phase = PHASE_IDLE;
   private int waitTicks = 1;
   private int sequenceTicks;
   private boolean jumpInput;
   private boolean jumpKeyHeld;
   private boolean jumpKeyWasPressed;
   private boolean usePending;
   private boolean queued;
   private boolean queuedMace;
   private long queuedUntil;
   private long lastPressAt;
   private boolean withMace;
   private long groundWaitMs;
   private float savedAttackProgress;
   private boolean carriedCharge;
   private int savedSlot = -1;
   private InteractionHand useHand = InteractionHand.MAIN_HAND;

   private static Field attackTicksField;
   private static boolean attackFieldResolved;

   // --- старое состояние ---
   private int restoreSlot = -1;
   private int maceInventorySlot = -1;
   private boolean swappedFromInventory;

   @Override
   public void onEnable() {
      super.onEnable();
      this.queued = false;
      this.resetState();
   }

   @Override
   public void onDisable() {
      this.queued = false;
      this.resetState();
      this.restoreMace();
      super.onDisable();
   }

   // ==================== БИНДЫ ====================

   @PriorityAnnotation
   public void onKey(KeyPressEvent var1) {
      if (mc.player == null || mc.level == null || mc.gui.screen() != null) {
         return;
      }

      int key = var1.getKey();
      if (key < 0) {
         return;
      }

      boolean mace;
      if (key == this.maceBind.getValue()) {
         mace = true;
      } else if (key == this.windBind.getValue()) {
         mace = false;
      } else {
         return;
      }

      long now = System.currentTimeMillis();
      if (now - this.lastPressAt < PRESS_DEDUPE_MS) {
         return;
      }
      this.lastPressAt = now;

      if (!this.hasWindCharge()) {
         if (this.phase == PHASE_IDLE) {
            this.msg("§c[Mace] Нет заряда ветра");
         }
         return;
      }

      if (this.phase == PHASE_IDLE && this.windChargeReady()) {
         this.begin(mace);
      } else {
         this.queued = true;
         this.queuedMace = mace;
         this.queuedUntil = now + CHARGE_COOLDOWN_WINDOW_MS;
      }
   }

   // ==================== ТИК: СТАРАЯ ЛОГИКА ====================

   @PriorityAnnotation
   public void onTick(CooldownTickEvent var1) {
      if (mc.player == null || mc.level == null) {
         return;
      }

      // пока идёт комбо — старая логика не вмешивается
      if (this.phase != PHASE_IDLE) {
         return;
      }

      if (mc.player.onGround() || mc.player.isInWater() || mc.player.tickCount < 5) {
         this.restoreMace();
      }

      if (this.damageBoost.getValue() && this.shouldUseMace()) {
         if (!MaceUtils.holdingMace() && this.autoSwitch.getValue()) {
            this.switchToMace();
         }
      }
   }

   // ==================== ТИК: КОМБО ====================

   @PriorityAnnotation
   public void onUpdate(TickEvent var1) {
      // прыжок держится ровно один тик
      this.releaseJumpKey();

      if (this.phase == PHASE_IDLE && !this.queued) {
         return;
      }

      if (mc.player == null || mc.level == null || mc.gameMode == null || mc.gui.screen() != null) {
         this.abort();
         return;
      }

      if (this.queued) {
         if (System.currentTimeMillis() > this.queuedUntil) {
            this.queued = false;
         } else if (this.phase == PHASE_IDLE && this.windChargeReady()) {
            boolean mace = this.queuedMace;
            this.queued = false;
            this.begin(mace);
            return;
         }
      }

      if (this.phase == PHASE_IDLE) {
         return;
      }

      if (++this.sequenceTicks > MAX_SEQUENCE_TICKS) {
         this.abort();
         return;
      }

      // ждём тик ввода, чтобы юзнуть заряд вместе с прыжком
      if (this.usePending) {
         return;
      }

      if (this.waitTicks > 0) {
         this.waitTicks--;
         if (this.waitTicks > 0) {
            return;
         }
      }

      switch (this.phase) {
         case PHASE_ROTATE:
            this.rotateStage();
            break;
         case PHASE_JUMP:
            this.jumpStage();
            break;
         case PHASE_FINISH:
            this.finishStage();
            break;
         case PHASE_CHARGE:
            this.chargeStage();
            break;
         case PHASE_USE:
            this.useStage();
            break;
         default:
            break;
      }
   }

   // ==================== ВВОД ДВИЖЕНИЯ ====================

   @PriorityAnnotation
   public void onMoveInput(MovementStrafe var1) {
      if (this.phase == PHASE_IDLE || this.phase == PHASE_CHARGE || mc.player == null) {
         return;
      }

      if (this.lockMovement.getValue()) {
         var1.setForward(0.0F);
         var1.setStrafe(0.0F);
         var1.setInput(new Input(false, false, false, false, this.jumpInput, false, false));
      }

      if (this.usePending) {
         this.usePending = false;
         this.rotateDown();
         this.useStage();
      }
   }

   // ==================== СТАДИИ ====================

   private void begin(boolean mace) {
      this.savedSlot = mc.player.getInventory().getSelectedSlot();
      this.savedAttackProgress = mc.player.getAttackStrengthScale(1.5F);
      this.withMace = mace;
      this.groundWaitMs = 0L;
      this.sequenceTicks = 0;
      mc.player.setSprinting(false);

      if (!this.selectWindCharge()) {
         this.msg("§c[Mace] Нет заряда ветра");
         this.abort();
         return;
      }

      this.phase = PHASE_ROTATE;
      this.waitTicks = 0;
   }

   private void rotateStage() {
      mc.player.setSprinting(false);
      this.rotateDown();
      this.phase = PHASE_JUMP;
      this.waitTicks = 0;
   }

   private boolean rotateDown() {
      float pitch = mc.player.getXRot();
      float delta = LOOK_DOWN_PITCH - pitch;
      if (delta <= 0.75F) {
         return true;
      }

      float step = Math.min(delta, PITCH_STEP);
      float snapped = this.fixToMouseGrid(step);
      if (snapped <= 0.0F) {
         snapped = step;
      }

      mc.player.setXRot(Math.min(LOOK_DOWN_PITCH, pitch + snapped));
      return false;
   }

   private float fixToMouseGrid(float var1) {
      float gcd = GcdHelper.getGCDValue();
      return gcd <= 0.0F ? var1 : Math.round(var1 / gcd) * gcd;
   }

   private void jumpStage() {
      if (!this.windChargeReady()) {
         this.waitTicks = 0;
         return;
      }

      if (!mc.player.onGround()) {
         if (this.groundWaitMs == 0L) {
            this.groundWaitMs = System.currentTimeMillis();
         }

         if (System.currentTimeMillis() - this.groundWaitMs > GROUND_WAIT_MS) {
            this.abort();
         } else {
            this.waitTicks = 0;
         }
         return;
      }

      this.groundWaitMs = 0L;
      mc.player.setSprinting(false);
      this.jumpInput = true;
      this.pressJumpKey();
      this.phase = PHASE_USE;
      this.waitTicks = 0;
      this.usePending = true;
   }

   private void useStage() {
      if (!this.windChargeReady()) {
         this.waitTicks = 0;
         return;
      }

      if (!mc.player.getItemInHand(this.useHand).is(Items.WIND_CHARGE) && !this.selectWindCharge()) {
         this.phase = PHASE_FINISH;
         this.waitTicks = 1;
         return;
      }

      if (mc.player.getItemInHand(this.useHand).is(Items.WIND_CHARGE)) {
         mc.gameMode.useItem(mc.player, this.useHand);
         mc.player.swingAndResetAttackStrength(this.useHand, SwingAnimation.DEFAULT, true);
      }

      this.phase = PHASE_FINISH;
      this.waitTicks = 1;
   }

   private void finishStage() {
      if (this.withMace && this.equipMace()) {
         this.carriedCharge = true;
      } else {
         if (this.withMace) {
            this.msg("§c[Mace] Булава не найдена в хотбаре");
         }

         if (this.savedSlot >= 0 && this.savedSlot < 9) {
            mc.player.getInventory().setSelectedSlot(this.savedSlot);
            this.carriedCharge = true;
         }
      }

      this.phase = PHASE_CHARGE;
      this.waitTicks = 1;
   }

   private void chargeStage() {
      if (this.carriedCharge) {
         this.carriedCharge = false;
         this.restoreAttackCharge();
      }

      this.resetState();

      if (this.queued && this.windChargeReady()) {
         boolean mace = this.queuedMace;
         this.queued = false;
         this.begin(mace);
      }
   }

   private void abort() {
      if (mc.player != null && this.savedSlot >= 0 && this.savedSlot < 9) {
         mc.player.getInventory().setSelectedSlot(this.savedSlot);
      }

      this.queued = false;
      this.resetState();
   }

   private void resetState() {
      this.jumpInput = false;
      this.releaseJumpKey();
      this.phase = PHASE_IDLE;
      this.waitTicks = 1;
      this.sequenceTicks = 0;
      this.usePending = false;
      this.withMace = false;
      this.groundWaitMs = 0L;
      this.savedAttackProgress = 0.0F;
      this.carriedCharge = false;
      this.savedSlot = -1;
      this.useHand = InteractionHand.MAIN_HAND;
   }

   // ==================== ПРЫЖОК ====================

   private void pressJumpKey() {
      if (!this.jumpKeyHeld && mc.options != null) {
         this.jumpKeyWasPressed = mc.options.keyJump.isDown();
         mc.options.keyJump.setDown(true);
         this.jumpKeyHeld = true;
      }
   }

   private void releaseJumpKey() {
      if (this.jumpKeyHeld) {
         this.jumpKeyHeld = false;
         if (mc.options != null) {
            mc.options.keyJump.setDown(this.jumpKeyWasPressed);
         }
         this.jumpKeyWasPressed = false;
      }
   }

   // ==================== ПРЕДМЕТЫ ====================

   private boolean selectWindCharge() {
      if (mc.player.getOffhandItem().is(Items.WIND_CHARGE)) {
         this.useHand = InteractionHand.OFF_HAND;
         return true;
      }

      int slot = this.findInHotbar(Items.WIND_CHARGE);
      if (slot < 0) {
         return false;
      }

      this.useHand = InteractionHand.MAIN_HAND;
      mc.player.getInventory().setSelectedSlot(slot);
      return true;
   }

   private boolean equipMace() {
      int slot = this.findInHotbar(Items.MACE);
      if (slot < 0) {
         return false;
      }

      mc.player.getInventory().setSelectedSlot(slot);
      return true;
   }

   private int findInHotbar(Item item) {
      for (int i = 0; i < 9; i++) {
         if (mc.player.getInventory().getItem(i).is(item)) {
            return i;
         }
      }
      return -1;
   }

   private ItemStack findWindCharge() {
      if (mc.player == null) {
         return ItemStack.EMPTY;
      }

      if (mc.player.getOffhandItem().is(Items.WIND_CHARGE)) {
         return mc.player.getOffhandItem();
      }

      for (int i = 0; i < 9; i++) {
         ItemStack stack = mc.player.getInventory().getItem(i);
         if (stack.is(Items.WIND_CHARGE)) {
            return stack;
         }
      }

      return ItemStack.EMPTY;
   }

   private boolean hasWindCharge() {
      return !this.findWindCharge().isEmpty();
   }

   private boolean windChargeReady() {
      ItemStack stack = this.findWindCharge();
      return !stack.isEmpty() && !mc.player.getCooldowns().isOnCooldown(stack);
   }

   // ==================== ЗАРЯД АТАКИ ====================

   private void restoreAttackCharge() {
      if (!this.keepAttackCharge.getValue() || mc.player == null || this.savedAttackProgress <= 0.0F) {
         return;
      }

      if (mc.player.getMainHandItem().isEmpty()) {
         return;
      }

      try {
         Field field = resolveAttackTicksField();
         if (field == null) {
            return;
         }

         int ticks = field.getInt(mc.player);
         float current = mc.player.getAttackStrengthScale(1.5F);
         if (current <= 0.01F || current >= 0.999F) {
            return;
         }

         float perTick = (ticks + 1.5F) / current;
         if (perTick <= 1.0F) {
            return;
         }

         int want = Math.round(this.savedAttackProgress * perTick - 1.5F);
         field.setInt(mc.player, Math.max(0, Math.min(100, want)));
      } catch (Throwable ignored) {
      }
   }

   private static Field resolveAttackTicksField() {
      if (attackFieldResolved) {
         return attackTicksField;
      }
      attackFieldResolved = true;

      String[] names = new String[]{"lastAttackedTicks", "field_6273"};
      Class<?> clazz = mc.player.getClass();

      while (clazz != null && clazz != Object.class) {
         for (String name : names) {
            try {
               Field field = clazz.getDeclaredField(name);
               if (field.getType() == int.class) {
                  field.setAccessible(true);
                  attackTicksField = field;
                  return field;
               }
            } catch (Throwable ignored) {
            }
         }
         clazz = clazz.getSuperclass();
      }

      return null;
   }

   // ==================== СТАРАЯ ЛОГИКА (без изменений) ====================

   private boolean shouldUseMace() {
      if (!mc.player.onGround()
              && !(mc.player.fallDistance <= 0.0)
              && !MaceUtils.findLanding(mc.player, mc.level).isEmpty()) {
         LivingEntity target = AttackAura.target != null ? AttackAura.target : TriggerBot.targets;
         return target != null && target.isAlive() && !target.isBlocking()
                 ? mc.player.distanceTo(target) <= 6.0F
                 && target.getY() < mc.player.getY() - 3.5
                 && !mc.player.getCooldowns().isOnCooldown(Items.MACE.getDefaultInstance())
                 : false;
      } else {
         return false;
      }
   }

   private boolean switchToMace() {
      int index = InventoryUtils.getItemIndex(Items.MACE);
      if (index < 0) {
         return false;
      }

      this.restoreSlot = mc.player.getInventory().getSelectedSlot();
      this.maceInventorySlot = index;

      if (index < 9) {
         mc.player.getInventory().setSelectedSlot(index);
         this.swappedFromInventory = false;
         return true;
      }

      if (mc.gameMode == null) {
         return false;
      }

      mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, index, this.restoreSlot, ContainerInput.SWAP, mc.player);
      this.swappedFromInventory = true;
      return mc.player.getMainHandItem().is(Items.MACE);
   }

   private void restoreMace() {
      if (this.restoreSlot >= 0 && mc.gameMode != null) {
         if (this.swappedFromInventory) {
            mc.gameMode.handleContainerInput(
                    mc.player.containerMenu.containerId, this.maceInventorySlot, this.restoreSlot, ContainerInput.SWAP, mc.player
            );
         }

         mc.player.getInventory().setSelectedSlot(this.restoreSlot);
         this.restoreSlot = -1;
         this.maceInventorySlot = -1;
         this.swappedFromInventory = false;
      }
   }

   private void msg(String text) {
      ChatMessageUtils.addChatMessage(text);
   }
}