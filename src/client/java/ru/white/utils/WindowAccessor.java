package ru.white.utils;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.util.Window;

@Environment(EnvType.CLIENT)
public interface WindowAccessor extends MinecraftAccessor {
   Window mw = mc.getWindow();
}
