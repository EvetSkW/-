package ru.white.module.impl.render;

import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.ModuleRegistry;
import ru.white.module.api.settings.FloatSetting;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;

@ModuleInfoAnnotation(
        name = "See Invisibles",
        desc = "Показывает невидимых игроков",
        category = ModuleCategory.RENDER
)
@Environment(EnvType.CLIENT)
public class SeeInvisibles extends Module {

    public final FloatSetting alpha = new FloatSetting(this, "Прозрачность", 75.0F, 1.0F, 100.0F, 1.0F);

    public static SeeInvisibles get() {
        return ModuleRegistry.get(SeeInvisibles.class);
    }

    public boolean shouldMakeVisible(LivingEntity entity) {
        if (!this.isEnabled() || entity == null || !entity.isInvisible()) {
            return false;
        }

        return entity instanceof PlayerEntity;
    }

    public boolean shouldMakeVisible(LivingEntityRenderState state) {
        if (!this.isEnabled() || state == null || !state.invisible) {
            return false;
        }

        return state.entityType == EntityType.PLAYER;
    }

    public int modifyColorAlpha(int color) {
        int a = Math.round(this.alpha.getValue() / 100.0F * 255.0F);
        a = Math.max(0, Math.min(255, a));
        return (color & 0x00FFFFFF) | (a << 24);
    }
}