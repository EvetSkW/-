package ru.white.manager.event_impl;

import ru.white.module.impl.combat.AttackAura;
import ru.white.utils.MinecraftAccessor;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.world.entity.LivingEntity;

@Environment(EnvType.CLIENT)
public interface AttackAuraListener extends MinecraftAccessor {
   void onRotation(AttackAura var1, LivingEntity var2, float[] var3, boolean var4);
}
