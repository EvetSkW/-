package ru.white.module.impl.player;

import ru.white.manager.event_impl.TickEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.ModuleRegistry;
import ru.white.module.api.settings.BoolSetting;

import java.lang.reflect.Field;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;

@ModuleInfoAnnotation(
   name = "No Delay",
   category = ModuleCategory.PLAYER,
   desc = "Убирает задержки"
)
@Environment(EnvType.CLIENT)
public class NoDelayModule extends Module {
   public BoolSetting jump = new BoolSetting(this, "Прыжок", true);
   public BoolSetting expBottle = new BoolSetting(this, "Пузырёк опыта", true);

   public static NoDelayModule get() {
      return ModuleRegistry.get(NoDelayModule.class);
   }

   @PriorityAnnotation
   private void onUpdate(TickEvent var1) {
      if (mc.player != null) {
         if (this.expBottle.getValue() && mc.player.getMainHandStack().getItem() == Items.EXPERIENCE_BOTTLE) {
            mc.player.getItemCooldownManager().remove(Registries.ITEM.getId(Items.EXPERIENCE_BOTTLE));
            this.resetCooldown();
         }
      }
   }

   private void resetCooldown() {
      try {
         Field var1 = MinecraftClient.class.getDeclaredField("itemUseCooldown");
         var1.setAccessible(true);
         var1.setInt(mc, 0);
      } catch (Exception var4) {
         try {
            Field var2 = MinecraftClient.class.getDeclaredField("itemUseCooldown");
            var2.setAccessible(true);
            var2.setInt(mc, 0);
         } catch (Exception var3) {
         }
      }
   }
}
