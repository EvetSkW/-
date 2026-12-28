package ru.white.module.api.settings;

import ru.white.module.api.Module;
import ru.white.utils.animation.Animator;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.joml.Vector2f;

@Environment(EnvType.CLIENT)
public class HudElementSetting extends Setting<Vector2f> {
   public final Vector2f targetPosition = new Vector2f();
   public final Vector2f position = new Vector2f();
   public final Vector2f size = new Vector2f();
   public final Vector2f customSize = new Vector2f(-1.0F, -1.0F);
   public boolean active = true;
   public boolean structure = false;
   public boolean lockX = false;
   public float elementScale = 1.0F;
   public boolean hideWhenEmpty = true;
   public boolean locked = false;
   public Animator animationX = new Animator();
   public Animator animationY = new Animator();

   public HudElementSetting(Module var1, String var2) {
      super(var1, var2, new Vector2f());
   }

   public HudElementSetting(Module var1, String var2, Vector2f var3) {
      super(var1, var2, var3);
      this.position.set(var3);
      this.targetPosition.set(var3);
   }

   public HudElementSetting(Module var1, String var2, Vector2f var3, boolean var4) {
      super(var1, var2, var3);
      this.position.set(var3);
      this.targetPosition.set(var3);
      this.active = var4;
   }

   public HudElementSetting(Module var1, String var2, Vector2f var3, boolean var4, boolean var5) {
      super(var1, var2, var3);
      this.position.set(var3);
      this.targetPosition.set(var3);
      this.active = var4 && !var5;
      this.structure = var5;
   }

   public Setting<?> set(Vector2f var1) {
      this.position.set(var1);
      this.targetPosition.set(var1);
      return super.set(var1);
   }

   public Vector2f getValue() {
      return this.position;
   }

   public HudElementSetting onAction(Runnable var1) {
      return (HudElementSetting)super.onAction(var1);
   }

   public HudElementSetting onSetVisible(Runnable var1) {
      return (HudElementSetting)super.onSetVisible(var1);
   }

   public float width(float var1) {
      return this.customSize.x > 0.0F ? this.customSize.x : var1;
   }

   public float height(float var1) {
      return this.customSize.y > 0.0F ? this.customSize.y : var1;
   }

   @Override
   public void reset() {
      super.reset();
      this.customSize.set(-1.0F, -1.0F);
      this.size.set(0.0F, 0.0F);
      this.elementScale = 1.0F;
      this.hideWhenEmpty = true;
      this.locked = false;
      this.targetPosition.set(this.position);
   }
}
