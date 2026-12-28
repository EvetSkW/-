package ru.white.module.impl.movement;

import ru.white.manager.event_impl.EmptyBaseEvent;
import ru.white.manager.event_impl.TickEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.ModuleRegistry;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.impl.combat.AttackAura;
import ru.white.module.impl.combat.TriggerBot;
import ru.white.utils.aura.CombatAuraHelper;
import ru.white.utils.aura.CombatUtils;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@ModuleInfoAnnotation(
        name = "Sprint",
        desc = "Автоматический спринт",
        category = ModuleCategory.MOVEMENT
)
@Environment(EnvType.CLIENT)
public class SprintModule extends Module {
    public final BoolSetting keepSprint = new BoolSetting(this, "Сохранять спринт", true);
    public int tick;

    public static SprintModule get() {
        return ModuleRegistry.get(SprintModule.class);
    }

    @PriorityAnnotation
    public void onEvent(EmptyBaseEvent var1) {
        this.tick += 4;
    }

    @PriorityAnnotation
    public void onEvent(TickEvent var1) {
        if (mc.player == null || mc.world == null) {
            return;
        }

        if (!mc.player.isAlive()) {
            this.tick += 2;
        }

        if (this.tick != 0) {
            mc.player.setSprinting(false);
            mc.options.sprintKey.setPressed(false);
            this.tick--;
            return;
        }

        // ==== крит-окно: всегда гасим спринт, иначе удар не критует ====
        AttackAura var2 = AttackAura.get();
        TriggerBot var3 = ModuleRegistry.get(TriggerBot.class);
        boolean var4 = var2 != null
                && var2.isEnabled()
                && CombatUtils.resetSprintTick(AttackAura.target, var2.getRanges());
        boolean var5 = var3 != null
                && var3.isEnabled()
                && CombatAuraHelper.resetSprintTick(TriggerBot.targets, var3.getRanges());
        if (var4 || var5) {
            mc.player.setSprinting(false);
            mc.options.sprintKey.setPressed(false);
            return;
        }

        // ==== автоспринт (strange.visuals.AutoSprint) ====
        boolean var6 = mc.player.getHungerManager().getFoodLevel() > 6
                && !mc.player.horizontalCollision
                && mc.player.forwardSpeed > 0.0F
                && !mc.player.isSneaking()
                && !mc.player.isUsingItem();

        if (var6) {
            mc.player.setSprinting(true);
        } else if (!this.keepSprint.getValue()) {
            mc.player.setSprinting(false);
        }
    }

    @Override
    public void onDisable() {
        super.onDisable();
        if (mc.player != null) {
            mc.player.setSprinting(false);
        }
    }
}