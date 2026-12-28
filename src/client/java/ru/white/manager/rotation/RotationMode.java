package ru.white.manager.rotation;

import ru.white.manager.event_impl.AttackAuraListener;
import ru.white.utils.NeuroRotationModel;
import ru.white.utils.SlothAimAssist;
import ru.white.utils.SmoothAimAssist;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public enum RotationMode {
   FUNTIME_NEW("FunTimeNew", new SmoothAimAssist()),
   FUNTIME_FOV("FunTime FOV", new AimHumanizer(true)),
   FUNTIME_TEST("FunTimeTest", new FunTimeRotation()),  // <-- ИЗМЕНЕНО
   SPOOKYTIME("SpookyTime", new CircleRotation()),
   REALLYWORLD("ReallyWorld", new SimpleRotation()),
   SNAP("Snap", new RotationSnap()),
   NEURO("Neuro", new NeuroRotationModel()),
   HVH("HvH", new AimAssistRotation()),
   SPOOKY("SpookyTime 1.21", new SmartRotation()),
   SLOTH("Sloth", new SlothAimAssist()),
   HOLY_WORLD("HolyWorld", new SmartRotation()),
   CAKE_WORLD("CakeWorld", new SmartRotation()),
   SHARD("Shard", new RotationSmoothing());

   private final String name;
   private final AttackAuraListener rotation;

   public String getName() {
      return this.name;
   }

   public AttackAuraListener getRotation() {
      return this.rotation;
   }

   private RotationMode(String name, AttackAuraListener rotation) {
      this.name = name;
      this.rotation = rotation;
   }
}