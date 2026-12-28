package ru.white.manager;

import ru.white.theme.Theme;
import ru.white.theme.ThemeManager;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class GuiManager {
   public void init() {
      ThemeManager.get();
   }

   public void setGuiTheme(Theme var1) {
      ThemeManager.get().setActive(var1);
   }

   public Theme getCurrentTheme() {
      return ThemeManager.get().getActive();
   }
}
