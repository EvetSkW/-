package ru.white.utils;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class TickCounter implements MinecraftAccessor {
   public static float tick = 1.0F;
}
