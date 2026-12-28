package ru.white.module.api;

import ru.white.utils.animation.AnimationEasing;
import ru.white.utils.animation.Animator;
import ru.white.utils.animation.EaseOutQuad;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public enum ModuleCategory {
   COMBAT("Combat", "B"),
   MOVEMENT("Movement", "H"),
   PLAYER("Player", "N"),
   OTHER("Misc", "L"),
   RENDER("Render", "Q"),
   COSMETICS("Cosmetics", "C");

   private final String name;
   private final String icon;
   public AnimationEasing alphaS = new EaseOutQuad(300, 1.0);
   public AnimationEasing alphaS2 = new EaseOutQuad(300, 1.0);
   public Animator animation = new Animator();

      public String getName() {
      return this.name;
   }

      public String getIcon() {
      return this.icon;
   }

      public AnimationEasing getAlphaS() {
      return this.alphaS;
   }

      public AnimationEasing getAlphaS2() {
      return this.alphaS2;
   }

      public Animator getAnimation() {
      return this.animation;
   }

      private ModuleCategory(String var3, String var4) {
      this.name = var3;
      this.icon = var4;
   }
}
