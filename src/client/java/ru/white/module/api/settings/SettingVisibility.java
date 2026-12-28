package ru.white.module.api.settings;

import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public interface SettingVisibility {
   Setting<?> setVisible(Supplier<Boolean> var1);
}
