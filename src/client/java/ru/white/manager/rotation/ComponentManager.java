package ru.white.manager.rotation;

import ru.white.MoluchClient;
import ru.white.screen.HudLayoutEditor;
import ru.white.utils.EmptyHudScreenAccessor;
import ru.white.utils.FreeLookController;
import ru.white.utils.HudScreenAccessor;
import ru.white.utils.TargetESP;

import java.util.HashMap;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class ComponentManager extends HashMap<Class<? extends HudScreenAccessor>, HudScreenAccessor> {
   public void init() {
      this.add(
         new TargetESP(),
         new FreeLookController(),
         new HudLayoutEditor(),
         new EmptyHudScreenAccessor()
      );
      this.values().forEach(var0 -> MoluchClient.eventHandler().subscribe(var0));
   }

   public void add(HudScreenAccessor... var1) {
      for (HudScreenAccessor var5 : var1) {
         this.put((Class<? extends HudScreenAccessor>)var5.getClass(), var5);
      }
   }

   public void unregister(HudScreenAccessor... var1) {
      for (HudScreenAccessor var5 : var1) {
         MoluchClient.eventHandler().unsubscribe(var5);
         this.remove(var5.getClass());
      }
   }

   public <T extends HudScreenAccessor> T get(Class<T> var1) {
      return this.values().stream().filter(var1x -> var1x.getClass() == var1).map(var1::cast).findFirst().orElse(null);
   }
}

