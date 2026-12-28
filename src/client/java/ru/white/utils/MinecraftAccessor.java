package ru.white.utils;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;

@Environment(EnvType.CLIENT)
public interface MinecraftAccessor {
   MinecraftClient mc = MinecraftClient.getInstance();
}
