package ru.white.utils;

import com.mojang.blaze3d.platform.Window;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public interface WindowAccessor extends MinecraftAccessor {
   Window mw = mc.getWindow();
}
