package ru.white.module.impl.render;

import ru.white.manager.event_impl.ChatReplaceEvent;
import ru.white.manager.event_impl.KeyPressEvent;
import ru.white.manager.event_impl.MouseButtonEvent;
import ru.white.manager.event_impl.RenderContextEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.utils.render.GrayscaleRenderer;

import java.util.regex.Pattern;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;

@ModuleInfoAnnotation(
   name = "MoggEffect",
   desc = "Черно-белый эффект, молоток и замена цифр на 333",
   category = ModuleCategory.RENDER
)
@Environment(EnvType.CLIENT)
public class MoggEffectModule extends Module {
   private static MoggEffectModule instance;
   private final GrayscaleRenderer grayscalePipeline = new GrayscaleRenderer();
   private boolean mogged;
   private boolean restoreGlassHands;
   private boolean restoreSwingAnimation;
   private float effectProgress;
   private long lastFrameTime = System.currentTimeMillis();

   public MoggEffectModule() {
      instance = this;
   }

   public static MoggEffectModule getInstance() {
      return instance;
   }

   public boolean isMogged() {
      return this.isEnabled() && this.mogged;
   }

   public static String replaceDigits(String var0) {
      return transformText(var0, false);
   }

   public static String transformText(String var0, boolean var1) {
      MoggEffectModule var2 = instance;
      if (var2 != null && var2.isMogged() && var0 != null) {
         String var3 = var0.replaceAll("\\d+", "333");
         if (var1 && mc.world != null) {
            for (PlayerEntity var5 : mc.world.getPlayers()) {
               String var6 = var5.getName().getString();
               String var7 = (var5.getUuid().hashCode() & 1) == 0 ? "не могает" : "antimogger";
               var3 = var3.replaceAll("(?iu)" + Pattern.quote(var6), var7);
            }
         }

         return var3;
      } else {
         return var0;
      }
   }

   public void renderEffect() {
      long var1 = System.currentTimeMillis();
      float var3 = Math.min(0.05F, (float)(var1 - this.lastFrameTime) / 1000.0F);
      this.lastFrameTime = var1;
      float var4 = this.isMogged() ? 1.0F : 0.0F;
      this.effectProgress = this.effectProgress + (var4 - this.effectProgress) * Math.min(1.0F, var3 * 8.0F);
      if (this.effectProgress > 0.01F) {
         this.grayscalePipeline.draw(this.effectProgress);
      }
   }

   private void setMogged(boolean var1) {
      if (this.mogged != var1) {
         this.mogged = var1;
         GlassHandsModule var2 = GlassHandsModule.getInstance();
         SwingAnimationModule var3 = SwingAnimationModule.get();
         if (var1) {
            this.restoreGlassHands = var2 != null && var2.isEnabled();
            this.restoreSwingAnimation = var3 != null && var3.isEnabled();
            if (var2 != null && var2.isEnabled()) {
               var2.setEnabled(false, false);
            }

            if (var3 != null && var3.isEnabled()) {
               var3.setEnabled(false, false);
            }
         } else {
            if (this.restoreGlassHands && var2 != null && !var2.isEnabled()) {
               var2.setEnabled(true, false);
            }

            if (this.restoreSwingAnimation && var3 != null && !var3.isEnabled()) {
               var3.setEnabled(true, false);
            }

            this.restoreGlassHands = false;
            this.restoreSwingAnimation = false;
         }
      }
   }

   @PriorityAnnotation
   public void onKey(KeyPressEvent var1) {
      if (var1.getKey() == 344 && mc.currentScreen == null) {
         this.setMogged(!this.mogged);
      }
   }

   @PriorityAnnotation
   public void onMousePress(MouseButtonEvent var1) {
      if (var1.getAction() == 1 && var1.getButton() == 1 && var1.getScreen() == null) {
         this.setMogged(!this.mogged);
      }
   }

   @PriorityAnnotation
   public void onText(ChatReplaceEvent var1) {
      if (this.isMogged()) {
         var1.setText(transformText(var1.getText(), true));
      }
   }

   @PriorityAnnotation
   public void onDisplay(RenderContextEvent var1) {
      if (mc.currentScreen == null) {
         float var2 = this.isMogged() ? this.effectProgress : 1.0F - this.effectProgress;
         int var3 = (int)(255.0F * Math.max(0.0F, Math.min(1.0F, var2))) << 24 | 16777215;
         String var4 = this.isMogged()
            ? "нажми правую кнопку мыши еще раз, чтобы выйти из моггнутого эффекта"
            : "нажми правую кнопку мыши, чтобы стать моггнутым";
         int var5 = mc.getWindow().getScaledWidth() / 2;
         int var6 = (int)((float)(mc.getWindow().getScaledHeight() - 42) + (1.0F - var2) * 8.0F);
         int var7 = (int)(255.0F * Math.max(0.0F, Math.min(1.0F, var2))) << 24 | (this.isMogged() ? 16733559 : 7854591);
         var1.getDrawContext().drawCenteredTextWithShadow(mc.textRenderer, Text.literal("MoggEffect 333)"), var5, var6 - 10, var7);
         var1.getDrawContext().drawCenteredTextWithShadow(mc.textRenderer, Text.literal(var4), var5, var6, var3);
      }
   }

   @Override
   protected void onDisable() {
      this.setMogged(false);
      this.effectProgress = 0.0F;
      this.grayscalePipeline.close();
   }
}
