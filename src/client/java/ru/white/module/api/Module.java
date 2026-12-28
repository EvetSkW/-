package ru.white.module.api;

import ru.white.MoluchClient;
import ru.white.module.api.settings.Setting;
import ru.white.module.impl.render.HudSettingsModule;
import ru.white.utils.MinecraftAccessor;
import ru.white.utils.animation.AnimationEasing;
import ru.white.utils.animation.Animator;
import ru.white.utils.animation.EaseOutCubic;
import ru.white.utils.animation.EaseOutQuad;
import ru.white.utils.math.EncodingRepairer;
import ru.white.utils.math.SoundPlayer;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.apache.commons.lang3.NotImplementedException;

@Environment(EnvType.CLIENT)
public abstract class Module implements MinecraftAccessor {
   private final List<Setting<?>> settings = new ObjectArrayList();
   private ModuleInfoAnnotation moduleInfo;
   private String name;
   private String bigName;
   private String desc;
   private ModuleCategory category;
   private boolean enabled;
   private boolean autoEnabled;
   private boolean allowDisable;
   private boolean hidden;
   private int key;
   private final int defaultKey;
   public final Animator animation_new = new Animator();
   public final Animator animation_new_1 = new Animator();
   public final Animator toggleAnimation = new Animator();
   public final Animator hoverModule = new Animator();
   public final Animator expandedAnimation = new Animator();
   public final Animator animtoP7 = new Animator();
   public final Animator animtoP8 = new Animator();
   public AnimationEasing animation = new EaseOutQuad(300, 1.0);
   public AnimationEasing animation1 = new EaseOutQuad(300, 1.0);
   public AnimationEasing animation2 = new EaseOutQuad(300, 1.0);
   public AnimationEasing animation3 = new EaseOutQuad(300, 1.0);
   public AnimationEasing animation12 = new EaseOutQuad(300, 1.0);
   public AnimationEasing animation14 = new EaseOutCubic(300, 1.0);
   public AnimationEasing animation15 = new EaseOutQuad(300, 1.0);
   public AnimationEasing animation16 = new EaseOutQuad(300, 1.0);
   private boolean expanded;

   public Module() {
       Class<? extends Module> var1 = this.getClass();
       ModuleInfoAnnotation var2 = var1.getAnnotation(ModuleInfoAnnotation.class);
      if (var2 == null) {
         throw new NotImplementedException("@ModuleInfo annotation not found on " + var1.getSimpleName());
      } else {
         this.moduleInfo = var2;
         this.name = var2.name().trim().replaceAll(" ", "");
         this.bigName = var2.name();
         this.desc = EncodingRepairer.repair(var2.desc());
         this.category = var2.category();
         this.autoEnabled = var2.autoEnabled();
         this.allowDisable = var2.allowDisable();
         this.hidden = var2.hidden();
         this.key = var2.key();
         this.defaultKey = this.key;
         this.setup();
      }
   }

   public void toggle() {
      this.setEnabled(!this.enabled);
   }

   public void setEnabled(boolean var1) {
      this.setEnabled(var1, true);
   }

   public void setEnabled(boolean var1, boolean var2) {
      if (this.enabled != var1 && (this.allowDisable || var1)) {
         this.enabled = var1;
         if (var1) {
            this.superEnable();
            if (mc.player != null && var2) {
               String var3 = "tone_enable";
               if (HudSettingsModule.getInstance().typeNotify.is("Второй")) {
                  var3 = "notify_enable";
               } else if (HudSettingsModule.getInstance().typeNotify.is("Третий")) {
                  var3 = "akrien_enable";
               } else if (HudSettingsModule.getInstance().typeNotify.is("Четвертый")) {
                  var3 = "enable3";
               } else if (HudSettingsModule.getInstance().typeNotify.is("Пятый")) {
                  var3 = "enable4";
               }

               SoundPlayer.playSound_wav(var3, HudSettingsModule.getInstance().volume.getValue());
            }
         } else {
            this.superDisable();
            if (mc.player != null && var2) {
               String var4 = "tone_disable";
               if (HudSettingsModule.getInstance().typeNotify.is("Второй")) {
                  var4 = "notify_disable";
               } else if (HudSettingsModule.getInstance().typeNotify.is("Третий")) {
                  var4 = "akrien_disable";
               } else if (HudSettingsModule.getInstance().typeNotify.is("Четвертый")) {
                  var4 = "disable3";
               } else if (HudSettingsModule.getInstance().typeNotify.is("Пятый")) {
                  var4 = "disable4";
               }

               SoundPlayer.playSound_wav(var4, HudSettingsModule.getInstance().volume.getValue());
            }
         }
      }
   }

   private void eventEnable() {
      MoluchClient.eventHandler().subscribe(this);
   }

   private void eventDisable() {
      MoluchClient.eventHandler().unsubscribe(this);
   }

   private void superEnable() {
      if (mc.player != null) {
         this.onEnable();
      }

      this.eventEnable();
   }

   public boolean isExpanded() {
      return this.expanded;
   }

   public void setExpanded(boolean var1) {
      this.expanded = var1;
   }

   public void resetKey() {
      this.key = this.defaultKey;
   }

   private void superDisable() {
      if (mc.player != null) {
         this.onDisable();
      }

      this.eventDisable();
   }

   public void setup() {
   }

   protected void onEnable() {
   }

   protected void onDisable() {
   }

      public List<Setting<?>> getSettings() {
      return this.settings;
   }

      public ModuleInfoAnnotation getModuleInfo() {
      return this.moduleInfo;
   }

      public String getName() {
      return this.name;
   }

      public String getBigName() {
      return this.bigName;
   }

      public String getDesc() {
      return this.desc;
   }

      public ModuleCategory getCategory() {
      return this.category;
   }

      public boolean isEnabled() {
      return this.enabled;
   }

      public boolean isAutoEnabled() {
      return this.autoEnabled;
   }

      public boolean isAllowDisable() {
      return this.allowDisable;
   }

      public boolean isHidden() {
      return this.hidden;
   }

      public int getKey() {
      return this.key;
   }

      public int getDefaultKey() {
      return this.defaultKey;
   }

      public Animator getAnimation_new() {
      return this.animation_new;
   }

      public Animator getAnimation_new_1() {
      return this.animation_new_1;
   }

      public Animator getToggleAnimation() {
      return this.toggleAnimation;
   }

      public Animator getHoverModule() {
      return this.hoverModule;
   }

      public Animator getExpandedAnimation() {
      return this.expandedAnimation;
   }

      public Animator getAnimtoP7() {
      return this.animtoP7;
   }

      public Animator getAnimtoP8() {
      return this.animtoP8;
   }

      public AnimationEasing getAnimation() {
      return this.animation;
   }

      public AnimationEasing getAnimation1() {
      return this.animation1;
   }

      public AnimationEasing getAnimation2() {
      return this.animation2;
   }

      public AnimationEasing getAnimation3() {
      return this.animation3;
   }

      public AnimationEasing getAnimation12() {
      return this.animation12;
   }

      public AnimationEasing getAnimation14() {
      return this.animation14;
   }

      public AnimationEasing getAnimation15() {
      return this.animation15;
   }

      public AnimationEasing getAnimation16() {
      return this.animation16;
   }

      public void setModuleInfo(ModuleInfoAnnotation var1) {
      this.moduleInfo = var1;
   }

      public void setName(String var1) {
      this.name = var1;
   }

      public void setBigName(String var1) {
      this.bigName = var1;
   }

      public void setDesc(String var1) {
      this.desc = var1;
   }

      public void setCategory(ModuleCategory var1) {
      this.category = var1;
   }

      public void setAutoEnabled(boolean var1) {
      this.autoEnabled = var1;
   }

      public void setAllowDisable(boolean var1) {
      this.allowDisable = var1;
   }

      public void setHidden(boolean var1) {
      this.hidden = var1;
   }

      public void setKey(int var1) {
      this.key = var1;
   }

      public void setAnimation(AnimationEasing var1) {
      this.animation = var1;
   }

      public void setAnimation1(AnimationEasing var1) {
      this.animation1 = var1;
   }

      public void setAnimation2(AnimationEasing var1) {
      this.animation2 = var1;
   }

      public void setAnimation3(AnimationEasing var1) {
      this.animation3 = var1;
   }

      public void setAnimation12(AnimationEasing var1) {
      this.animation12 = var1;
   }

      public void setAnimation14(AnimationEasing var1) {
      this.animation14 = var1;
   }

      public void setAnimation15(AnimationEasing var1) {
      this.animation15 = var1;
   }

      public void setAnimation16(AnimationEasing var1) {
      this.animation16 = var1;
   }

      @Override
   public boolean equals(Object var1) {
      if (var1 == this) {
         return true;
      } else if (!(var1 instanceof Module var2)) {
         return false;
      } else if (!var2.canEqual(this)) {
         return false;
      } else if (this.isEnabled() != var2.isEnabled()) {
         return false;
      } else if (this.isAutoEnabled() != var2.isAutoEnabled()) {
         return false;
      } else if (this.isAllowDisable() != var2.isAllowDisable()) {
         return false;
      } else if (this.isHidden() != var2.isHidden()) {
         return false;
      } else if (this.getKey() != var2.getKey()) {
         return false;
      } else if (this.getDefaultKey() != var2.getDefaultKey()) {
         return false;
      } else if (this.isExpanded() != var2.isExpanded()) {
         return false;
      } else {
         List var3 = this.getSettings();
         List var4 = var2.getSettings();
         if (var3 == null ? var4 == null : var3.equals(var4)) {
            ModuleInfoAnnotation var5 = this.getModuleInfo();
            ModuleInfoAnnotation var6 = var2.getModuleInfo();
            if (var5 == null ? var6 == null : var5.equals(var6)) {
               String var7 = this.getName();
               String var8 = var2.getName();
               if (var7 == null ? var8 == null : var7.equals(var8)) {
                  String var9 = this.getBigName();
                  String var10 = var2.getBigName();
                  if (var9 == null ? var10 == null : var9.equals(var10)) {
                     String var11 = this.getDesc();
                     String var12 = var2.getDesc();
                     if (var11 == null ? var12 == null : var11.equals(var12)) {
                        ModuleCategory var13 = this.getCategory();
                        ModuleCategory var14 = var2.getCategory();
                        if (var13 == null ? var14 == null : var13.equals(var14)) {
                           Animator var15 = this.getAnimation_new();
                           Animator var16 = var2.getAnimation_new();
                           if (var15 == null ? var16 == null : var15.equals(var16)) {
                              Animator var17 = this.getAnimation_new_1();
                              Animator var18 = var2.getAnimation_new_1();
                              if (var17 == null ? var18 == null : var17.equals(var18)) {
                                 Animator var19 = this.getToggleAnimation();
                                 Animator var20 = var2.getToggleAnimation();
                                 if (var19 == null ? var20 == null : var19.equals(var20)) {
                                    Animator var21 = this.getHoverModule();
                                    Animator var22 = var2.getHoverModule();
                                    if (var21 == null ? var22 == null : var21.equals(var22)) {
                                       Animator var23 = this.getExpandedAnimation();
                                       Animator var24 = var2.getExpandedAnimation();
                                       if (var23 == null ? var24 == null : var23.equals(var24)) {
                                          Animator var25 = this.getAnimtoP7();
                                          Animator var26 = var2.getAnimtoP7();
                                          if (var25 == null ? var26 == null : var25.equals(var26)) {
                                             Animator var27 = this.getAnimtoP8();
                                             Animator var28 = var2.getAnimtoP8();
                                             if (var27 == null ? var28 == null : var27.equals(var28)) {
                                                AnimationEasing var29 = this.getAnimation();
                                                AnimationEasing var30 = var2.getAnimation();
                                                if (var29 == null ? var30 == null : var29.equals(var30)) {
                                                   AnimationEasing var31 = this.getAnimation1();
                                                   AnimationEasing var32 = var2.getAnimation1();
                                                   if (var31 == null ? var32 == null : var31.equals(var32)) {
                                                      AnimationEasing var33 = this.getAnimation2();
                                                      AnimationEasing var34 = var2.getAnimation2();
                                                      if (var33 == null ? var34 == null : var33.equals(var34)) {
                                                         AnimationEasing var35 = this.getAnimation3();
                                                         AnimationEasing var36 = var2.getAnimation3();
                                                         if (var35 == null ? var36 == null : var35.equals(var36)) {
                                                            AnimationEasing var37 = this.getAnimation12();
                                                            AnimationEasing var38 = var2.getAnimation12();
                                                            if (var37 == null ? var38 == null : var37.equals(var38)) {
                                                               AnimationEasing var39 = this.getAnimation14();
                                                               AnimationEasing var40 = var2.getAnimation14();
                                                               if (var39 == null ? var40 == null : var39.equals(var40)) {
                                                                  AnimationEasing var41 = this.getAnimation15();
                                                                  AnimationEasing var42 = var2.getAnimation15();
                                                                  if (var41 == null ? var42 == null : var41.equals(var42)) {
                                                                     AnimationEasing var43 = this.getAnimation16();
                                                                     AnimationEasing var44 = var2.getAnimation16();
                                                                     return var43 == null ? var44 == null : var43.equals(var44);
                                                                  } else {
                                                                     return false;
                                                                  }
                                                               } else {
                                                                  return false;
                                                               }
                                                            } else {
                                                               return false;
                                                            }
                                                         } else {
                                                            return false;
                                                         }
                                                      } else {
                                                         return false;
                                                      }
                                                   } else {
                                                      return false;
                                                   }
                                                } else {
                                                   return false;
                                                }
                                             } else {
                                                return false;
                                             }
                                          } else {
                                             return false;
                                          }
                                       } else {
                                          return false;
                                       }
                                    } else {
                                       return false;
                                    }
                                 } else {
                                    return false;
                                 }
                              } else {
                                 return false;
                              }
                           } else {
                              return false;
                           }
                        } else {
                           return false;
                        }
                     } else {
                        return false;
                     }
                  } else {
                     return false;
                  }
               } else {
                  return false;
               }
            } else {
               return false;
            }
         } else {
            return false;
         }
      }
   }

      protected boolean canEqual(Object var1) {
      return var1 instanceof Module;
   }

      @Override
   public int hashCode() {
      byte var1 = 59;
      int var2 = 1;
      var2 = var2 * 59 + (this.isEnabled() ? 79 : 97);
      var2 = var2 * 59 + (this.isAutoEnabled() ? 79 : 97);
      var2 = var2 * 59 + (this.isAllowDisable() ? 79 : 97);
      var2 = var2 * 59 + (this.isHidden() ? 79 : 97);
      var2 = var2 * 59 + this.getKey();
      var2 = var2 * 59 + this.getDefaultKey();
      var2 = var2 * 59 + (this.isExpanded() ? 79 : 97);
      List var3 = this.getSettings();
      var2 = var2 * 59 + (var3 == null ? 43 : var3.hashCode());
      ModuleInfoAnnotation var4 = this.getModuleInfo();
      var2 = var2 * 59 + (var4 == null ? 43 : var4.hashCode());
      String var5 = this.getName();
      var2 = var2 * 59 + (var5 == null ? 43 : var5.hashCode());
      String var6 = this.getBigName();
      var2 = var2 * 59 + (var6 == null ? 43 : var6.hashCode());
      String var7 = this.getDesc();
      var2 = var2 * 59 + (var7 == null ? 43 : var7.hashCode());
      ModuleCategory var8 = this.getCategory();
      var2 = var2 * 59 + (var8 == null ? 43 : var8.hashCode());
      Animator var9 = this.getAnimation_new();
      var2 = var2 * 59 + (var9 == null ? 43 : var9.hashCode());
      Animator var10 = this.getAnimation_new_1();
      var2 = var2 * 59 + (var10 == null ? 43 : var10.hashCode());
      Animator var11 = this.getToggleAnimation();
      var2 = var2 * 59 + (var11 == null ? 43 : var11.hashCode());
      Animator var12 = this.getHoverModule();
      var2 = var2 * 59 + (var12 == null ? 43 : var12.hashCode());
      Animator var13 = this.getExpandedAnimation();
      var2 = var2 * 59 + (var13 == null ? 43 : var13.hashCode());
      Animator var14 = this.getAnimtoP7();
      var2 = var2 * 59 + (var14 == null ? 43 : var14.hashCode());
      Animator var15 = this.getAnimtoP8();
      var2 = var2 * 59 + (var15 == null ? 43 : var15.hashCode());
      AnimationEasing var16 = this.getAnimation();
      var2 = var2 * 59 + (var16 == null ? 43 : var16.hashCode());
      AnimationEasing var17 = this.getAnimation1();
      var2 = var2 * 59 + (var17 == null ? 43 : var17.hashCode());
      AnimationEasing var18 = this.getAnimation2();
      var2 = var2 * 59 + (var18 == null ? 43 : var18.hashCode());
      AnimationEasing var19 = this.getAnimation3();
      var2 = var2 * 59 + (var19 == null ? 43 : var19.hashCode());
      AnimationEasing var20 = this.getAnimation12();
      var2 = var2 * 59 + (var20 == null ? 43 : var20.hashCode());
      AnimationEasing var21 = this.getAnimation14();
      var2 = var2 * 59 + (var21 == null ? 43 : var21.hashCode());
      AnimationEasing var22 = this.getAnimation15();
      var2 = var2 * 59 + (var22 == null ? 43 : var22.hashCode());
      AnimationEasing var23 = this.getAnimation16();
      return var2 * 59 + (var23 == null ? 43 : var23.hashCode());
   }

      @Override
   public String toString() {
      return "Module(settings="
         + this.getSettings()
         + ", moduleInfo="
         + this.getModuleInfo()
         + ", name="
         + this.getName()
         + ", bigName="
         + this.getBigName()
         + ", desc="
         + this.getDesc()
         + ", category="
         + this.getCategory()
         + ", enabled="
         + this.isEnabled()
         + ", autoEnabled="
         + this.isAutoEnabled()
         + ", allowDisable="
         + this.isAllowDisable()
         + ", hidden="
         + this.isHidden()
         + ", key="
         + this.getKey()
         + ", defaultKey="
         + this.getDefaultKey()
         + ", animation_new="
         + this.getAnimation_new()
         + ", animation_new_1="
         + this.getAnimation_new_1()
         + ", toggleAnimation="
         + this.getToggleAnimation()
         + ", hoverModule="
         + this.getHoverModule()
         + ", expandedAnimation="
         + this.getExpandedAnimation()
         + ", animtoP7="
         + this.getAnimtoP7()
         + ", animtoP8="
         + this.getAnimtoP8()
         + ", animation="
         + this.getAnimation()
         + ", animation1="
         + this.getAnimation1()
         + ", animation2="
         + this.getAnimation2()
         + ", animation3="
         + this.getAnimation3()
         + ", animation12="
         + this.getAnimation12()
         + ", animation14="
         + this.getAnimation14()
         + ", animation15="
         + this.getAnimation15()
         + ", animation16="
         + this.getAnimation16()
         + ", expanded="
         + this.isExpanded()
         + ")";
   }
}

