package ru.white.module.impl.combat;

import ru.white.MoluchClient;
import ru.white.manager.ToastManager;
import ru.white.manager.event_impl.AttackTargetEvent;
import ru.white.manager.event_impl.EmptyBaseEvent;
import ru.white.manager.event_impl.TickEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.ModuleRegistry;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.FloatSetting;
import ru.white.module.api.settings.MultiBoolSetting;
import ru.white.utils.PotionUsageTracker;

import java.util.UUID;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;

@ModuleInfoAnnotation(
   name = "Use Tracker",
   desc = "Кулдауны хилок цели и её баффы",
   category = ModuleCategory.COMBAT
)
@Environment(EnvType.CLIENT)
public class UseTrackerModule extends Module {
   public final MultiBoolSetting items = new MultiBoolSetting(
      this,
      "Предметы",
      new BoolSetting(PotionUsageTracker.iiliilliliilliliilliliillilliililliililiililli.NOTCH.label, true),
      new BoolSetting(PotionUsageTracker.iiliilliliilliliilliliillilliililliililiililli.GAPPLE.label, true),
      new BoolSetting(PotionUsageTracker.iiliilliliilliliilliliillilliililliililiililli.HEAL.label, true),
      new BoolSetting(PotionUsageTracker.iiliilliliilliliilliliillilliililliililiililli.NAUSEA.label, true),
      new BoolSetting(PotionUsageTracker.iiliilliliilliliilliliillilliililliililiililli.CHORUS.label, true),
      new BoolSetting(PotionUsageTracker.iiliilliliilliliilliliillilliililliililiililli.KELP.label, false),
      new BoolSetting(PotionUsageTracker.iiliilliliilliliilliliillilliililliililiililli.SCRAP.label, false)
   );
   public final MultiBoolSetting buffs = new MultiBoolSetting(
      this,
      "Баффы цели",
      new BoolSetting(PotionUsageTracker.MoluchClient.STRENGTH.label, true),
      new BoolSetting(PotionUsageTracker.MoluchClient.SPEED.label, true),
      new BoolSetting(PotionUsageTracker.MoluchClient.RESISTANCE.label, true),
      new BoolSetting(PotionUsageTracker.MoluchClient.REGENERATION.label, true),
      new BoolSetting(PotionUsageTracker.MoluchClient.FIRE_RESISTANCE.label, true),
      new BoolSetting(PotionUsageTracker.MoluchClient.ABSORPTION.label, true)
   );
   public final BoolSetting notifications = new BoolSetting(this, "Уведомления", true);
   public final FloatSetting forget = new FloatSetting(
      this, "Забывать цель, сек", 60.0F, 10.0F, 300.0F, 10.0F
   );
   private UUID target;
   private String targetName;
   private long lastAttack;
   private boolean wasNausea;

   public static UseTrackerModule getInstance() {
      return ModuleRegistry.get(UseTrackerModule.class);
   }

   public UseTrackerModule() {
      PotionUsageTracker.listen(this::onUse);
   }

   @Override
   protected void onDisable() {
      this.target = null;
      this.targetName = null;
      this.lastAttack = 0L;
      this.wasNausea = false;
   }

   @PriorityAnnotation
   public void onWorldLoad(EmptyBaseEvent var1) {
      this.onDisable();
      PotionUsageTracker.clear();
   }

   @PriorityAnnotation
   public void onAttack(AttackTargetEvent var1) {
      if (var1.getTarget() instanceof PlayerEntity var2 && var2 != mc.player) {
         this.target = var2.getUuid();
         this.targetName = var2.getName().getString();
         this.lastAttack = System.currentTimeMillis();
         return;
      }
   }

   @PriorityAnnotation
   public void onUpdate(TickEvent var1) {
      PotionUsageTracker.tick(var1);
      if (mc.player != null && mc.world != null) {
         boolean var2 = mc.player.hasStatusEffect(StatusEffects.NAUSEA);
         if (var2 && !this.wasNausea && this.hasTarget()) {
            PlayerEntity var3 = this.getTargetPlayer();
            if (var3 != null) {
               PotionUsageTracker.trigger(
                  var3, PotionUsageTracker.iiliilliliilliliilliliillilliililliililiililli.NAUSEA
               );
            }
         }

         this.wasNausea = var2;
      }
   }

   private void onUse(PlayerEntity var1, PotionUsageTracker.iiliilliliilliliilliliillilliililliililiililli var2) {
      if (this.isEnabled() && this.notifications.getValue()) {
         if (var1.getUuid().equals(this.target)) {
            if (this.items.getValue(var2.label)) {
               ToastManager.send(
                  var1.getName().getString() + " — " + var2.label,
                  ToastManager.iiliilliliilliliilliliillilliililliililiililli.INFO,
                  new ItemStack(var2.icon)
               );
            }
         }
      }
   }

   public boolean hasTarget() {
      return this.isEnabled() && this.target != null && System.currentTimeMillis() - this.lastAttack < (long)(this.forget.getValue() * 1000.0F);
   }

   public String getTargetName() {
      return this.targetName == null ? "" : this.targetName;
   }

   public UUID getTargetUuid() {
      return this.target;
   }

   public PlayerEntity getTargetPlayer() {
      return this.target != null && mc.world != null ? mc.world.getPlayerByUuid(this.target) : null;
   }

   public int remaining(PotionUsageTracker.iiliilliliilliliilliliillilliililliililiililli var1) {
      return !this.items.getValue(var1.label) ? 0 : PotionUsageTracker.remaining(this.target, var1);
   }
}

