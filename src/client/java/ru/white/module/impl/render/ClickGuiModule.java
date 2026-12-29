package ru.white.module.impl.render;

import ru.white.MoluchClient;
import ru.white.manager.event_impl.KeyPressEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.FloatSetting;
import ru.white.module.api.settings.MultiBoolSetting;
import ru.white.module.api.settings.impl.ModeSetting;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@ModuleInfoAnnotation(
   name = "Click Gui",
   category = ModuleCategory.RENDER,
   key = 344,
   desc = "Позволяет настроить вид GUI клиента",
   autoEnabled = true,
   allowDisable = false
)
@Environment(EnvType.CLIENT)
public class ClickGuiModule extends Module {
   public ModeSetting hudEffect = new ModeSetting(this, "Эффект HUD", "Блюр", "Искажение");
   public MultiBoolSetting effect = new MultiBoolSetting(
      this,
      "Эффекты",
      new BoolSetting("Серый фон", false),
      new BoolSetting("Затемнять фон", true),
      new BoolSetting("Шейдер", false),
      new BoolSetting("Частицы", true),
      new BoolSetting("Скан линии", true),
      new BoolSetting("Свечение", true),
      new BoolSetting("Точки", true)
   );
   public FloatSetting size = new FloatSetting(this, "Размер", 1.0F, 0.5F, 1.5F, 0.1F);
   public BoolSetting fullPanels = new BoolSetting(this, "Панели на весь экран", true);

   @PriorityAnnotation
   public void onKey(KeyPressEvent var1) {
      if (var1.getKey() == this.getKey()) {
         mc.gui.setScreen(MoluchClient.get.clickGuiScreen());
      }
   }
}

