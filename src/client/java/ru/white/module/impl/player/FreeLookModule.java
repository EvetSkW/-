package ru.white.module.impl.player;

import ru.white.manager.event_impl.CooldownTickEvent;
import ru.white.manager.event_impl.KeyPressEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.KeybindSetting;
import ru.white.module.api.settings.impl.ModeSetting;
import ru.white.module.impl.combat.AttackAura;
import ru.white.utils.FreeLookController;
import ru.white.utils.KeyCodeConverter;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.CameraType;
import com.mojang.blaze3d.platform.InputConstants;

@ModuleInfoAnnotation(
   name = "Free Look",
   desc = "Позволяет крутить свободно камерой.",
   category = ModuleCategory.PLAYER
)
@Environment(EnvType.CLIENT)
public class FreeLookModule extends Module {
   public ModeSetting type = new ModeSetting(this, "Режим", "Зажать", "Нажать");
   public KeybindSetting bind = new KeybindSetting(this, "Клавиша", -1);
   private boolean looking;

   @Override
   public void onDisable() {
      if (this.looking) {
         this.stopLook();
      }
   }

   @PriorityAnnotation
   public void onKey(KeyPressEvent var1) {
      int var2 = this.bind.get();
      if (var2 > 0 && var1.getKey() == var2) {
         if (this.type.is("Нажать")) {
            if (this.looking) {
               this.stopLook();
            } else {
               this.startLook();
            }
         } else if (!this.looking) {
            this.startLook();
         }
      }
   }

   @PriorityAnnotation
   public void onTick(CooldownTickEvent var1) {
      int var2 = this.bind.get();
      if (var2 <= 0) {
         if (this.looking) {
            this.stopLook();
         }
      } else {
         if (this.type.is("Зажать")) {
            int sdlKey = KeyCodeConverter.toSdl(var2);
            boolean var3 = mc.getWindow() != null && sdlKey >= 0 && InputConstants.isKeyDown(sdlKey);
            if (var3 && !this.looking) {
               this.startLook();
            } else if (!var3 && this.looking) {
               this.stopLook();
            }
         }

         if (this.looking) {
            FreeLookController.active = true;
         }
      }
   }

   private void startLook() {
      if (mc.player != null) {
         this.looking = true;
         FreeLookController.freeYaw = mc.player.getYRot();
         FreeLookController.freePitch = mc.player.getXRot();
         FreeLookController.forced = true;
         FreeLookController.active = true;
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
      }
   }

   private void stopLook() {
      this.looking = false;
      FreeLookController.forced = false;
      AttackAura var1 = AttackAura.get();
      if (var1 == null || !var1.isEnabled()) {
         FreeLookController.active = false;
      }

      if (mc.options != null) {
         mc.options.setCameraType(CameraType.FIRST_PERSON);
      }
   }
}
