package ru.white.utils.render;

import ru.white.MoluchClient;
import ru.white.alt.AccountData;
import ru.white.manager.event_impl.MouseButtonEvent;
import ru.white.module.api.settings.HudElementSetting;
import ru.white.module.impl.render.HudSettingsModule;
import ru.white.theme.ThemeColors;
import ru.white.utils.animation.Animator;
import ru.white.utils.animation.EasingFunctions;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.math.MediaHub;
import ru.white.utils.math.PulseTimer;
import ru.white.utils.render.font.FontHelper;
import ru.white.utils.render.font.FontRegistry;

import dev.redstones.mediaplayerinfo.IMediaSession;
import java.awt.Color;
import java.lang.reflect.Method;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.util.math.MathHelper;

@Environment(EnvType.CLIENT)
public class MediaPlayerHud implements HudRenderer {
   private static float S = 1.0F;
   private final PulseTimer lastMedia = new PulseTimer();
   private final Animator openAnimation = new Animator();
   private volatile MediaHub.MoluchClient session;
   private volatile String title = "";
   private volatile String artist = "";
   private volatile long positionMs;
   private volatile long durationMs;
   private volatile long durationRaw;
   private volatile boolean playing;
   private float progressWidth;
   private float playX;
   private float playY;
   private float playW;
   private float playH;
   private float prevX;
   private float prevY;
   private float prevW;
   private float prevH;
   private float nextX;
   private float nextY;
   private float nextW;
   private float nextH;
   private float seekX;
   private float seekY;
   private float seekW;
   private float seekH;

   public void onTick() {
      if (mc.player != null && mc.world != null) {
         MediaHub.MoluchClient var1 = MediaHub.current();
         if (var1 != null && var1.hasTrack()) {
            this.session = var1;
            this.title = var1.title();
            this.artist = var1.artist().isEmpty() ? "—" : var1.artist();
            this.positionMs = var1.positionMs();
            this.durationMs = var1.durationMs();
            this.durationRaw = var1.durationRaw();
            this.playing = var1.playing();
            this.lastMedia.reset();
            ArtworkTextureManager.updateArtwork(var1.artworkPng());
         }
      }
   }

   public boolean onMouseClick(MouseButtonEvent var1) {
      if (var1.getAction() == 1 && var1.getButton() == 0) {
         if (this.openAnimation.get() <= 0.01F) {
            return false;
         } else {
            double var2 = var1.getMouseX();
            double var4 = var1.getMouseY();
            MediaHub.MoluchClient var6 = this.session;
            if (var6 == null) {
               return false;
            } else if (inRect(var2, var4, this.prevX, this.prevY, this.prevW, this.prevH)) {
               MediaHub.runAction(var6.session(), IMediaSession::previous);
               return true;
            } else if (inRect(var2, var4, this.playX, this.playY, this.playW, this.playH)) {
               MediaHub.runAction(var6.session(), IMediaSession::playPause);
               return true;
            } else if (inRect(var2, var4, this.nextX, this.nextY, this.nextW, this.nextH)) {
               MediaHub.runAction(var6.session(), IMediaSession::next);
               return true;
            } else if (inRect(var2, var4, this.seekX, this.seekY, this.seekW, this.seekH)) {
               long var7 = Math.max(1L, this.durationRaw);
               long var9 = Math.max(0L, Math.min(var7, (long)((var2 - (double)this.seekX) / (double)this.seekW * (double)var7)));
               MediaHub.runAction(var6.session(), var2x -> invokeMedia(var2x, "setPosition", var9));
               return true;
            } else {
               return false;
            }
         }
      } else {
         return false;
      }
   }

   @Override
   public void onRender(HudElementSetting var1, HudSettingsModule var2) {
      boolean var3 = !this.lastMedia.finished(2000.0);
      this.openAnimation.update();
      this.openAnimation.run(var3 ? 1.0 : 0.0, 0.12F, EasingFunctions.SINE_OUT, true);
      float var5 = this.openAnimation.get();
      if (!var3 && var5 <= 0.01F) {
         if (!var1.hideWhenEmpty) {
            if (mc.currentScreen instanceof ChatScreen) {
               var1.active = false;
               return;
            }

            float var46 = HudSettingsModule.getInstance().scaleFor(var1);
            HudPanelDrawer.drawEmpty(var1, var2.music.getName(), 108.0F * var46, 36.0F * var46, 8.0F * var46, var46);
         } else {
            var1.active = false;
         }
      } else {
         var1.active = true;
         S = HudSettingsModule.getInstance().scaleFor(var1);
         float var6 = HudSettingsModule.getInstance().musicTextSize.getValue();
         float var7 = HudSettingsModule.getInstance().musicIconSize.getValue();
         float var8 = 108.0F * S;
         float var9 = 36.0F * S;
         float var10 = 5.0F * S;
         float var11 = 8.0F * S;
         float var12 = 28.0F * S * var7;
         float var13 = 7.0F * S;
         MediaHub.MoluchClient var14 = this.session;
         String var15 = var14 != null && !this.title.isEmpty() ? this.title : "Нет трека";
         String var16 = this.artist.isEmpty() ? "—" : this.artist;
         float var17 = var1.position.x;
         float var18 = var1.position.y;
         var8 = var1.width(var8);
         var9 = var1.height(var9);
         HudPanelDrawer.draw(var17, var18, var8, var9, var11, var5);
         float var19 = var17 + var10;
         float var20 = var18 + var10;
         if (ArtworkTextureManager.hasArtwork()) {
            DrawUtils.Texture.texture(
               ArtworkTextureManager.ARTWORK_ID, var19, var20, var12, var12, 1.0F, var13, ColorUtils.getColor(255, var5)
            );
         } else {
            DrawUtils.Shape.rect(
               var19, var20, var12, var12, ColorUtils.multAlpha(new Color(30, 30, 36).getRGB(), var5), var13
            );
            FontRegistry.icon
               .drawCentered("M", var19 + var12 / 2.0F, var20 + var12 / 2.0F - 1.75F * S, 3.75F * S, ThemeColors.getHudColor(var5));
         }

         float var21 = var19 + var12 + 6.0F * S;
         float var22 = var17 + var8 - var10 - var21;
         FontHelper var23 = FontRegistry.sf_regular;
         FontHelper var24 = FontRegistry.sf_regular;
         GlScissorStack.enable(var21, var20, var22, 14.0F * S);
         var23.drawFadingText(var15, var21, var20, var22, ColorUtils.getColor(255, var5), 7.0F * S * var6);
         var24.drawFadingText(var16, var21, var20 + 8.0F * S, var22, ColorUtils.getColor(165, var5), 5.5F * S * var6);
         GlScissorStack.disable();
         long var25 = Math.max(1L, this.durationMs);
         long var27 = MathHelper.clamp(this.positionMs, 0L, var25);
         String var29 = formatDuration(var27);
         String var30 = formatDuration(var25);
         float var31 = 5.0F * S;
         float var34 = var18 + 20.0F * S;
         float var35 = 2.0F * S;
         this.seekX = var21;
         this.seekY = var34 - 4.0F * S;
         this.seekW = var22;
         this.seekH = 10.0F * S;
         float var36 = var22 * ((float)var27 / (float)var25);
         this.progressWidth = MathHelper.lerp(0.18F, this.progressWidth, MathHelper.clamp(var36, 0.0F, var22));
         int var37 = ColorUtils.multAlpha(new Color(0).getRGB(), var5 * 0.1F);
         DrawUtils.Shape.rect(var21, var34, var22, var35, var37, var35 / 2.0F);
         if (this.progressWidth > 0.5F) {
            int[] var38 = new int[]{
               ColorUtils.multAlpha(ColorUtils.getClientColor1(1), var5),
               ColorUtils.multAlpha(ColorUtils.getClientColor1(1), var5),
               ColorUtils.multAlpha(ColorUtils.getClientColor1(1), var5),
               ColorUtils.multAlpha(ColorUtils.getClientColor1(1), var5)
            };
            DrawUtils.Shape.gradientRect(var21, var34, this.progressWidth, var35, var38, var35 / 2.0F);
         }

         int var49 = ColorUtils.getColor(135, var5);
         var24.draw(var29 + " / " + var30, var21, var18 + 27.0F * S, var31, var49);
         float var39 = var18 + 26.0F * S;
         float var40 = var17 + var8 - var10;
         float var41 = 8.0F * S;
         int var42 = ThemeColors.getHudColor(var5);
         int var43 = ThemeColors.getHudColor(var5 * 0.6F);
         this.prevW = 7.0F * S;
         this.prevH = 7.0F * S;
         this.prevX = var40 - var41 * 2.0F - this.prevW;
         this.prevY = var39;
         this.playW = 7.0F * S;
         this.playH = 7.0F * S;
         this.playX = var40 - var41 - this.playW;
         this.playY = var39;
         this.nextW = 7.0F * S;
         this.nextH = 7.0F * S;
         this.nextX = var40 - this.nextW;
         this.nextY = var39;
         FontHelper var44 = FontRegistry.icon;
         float var45 = 4.5F * S;
         DrawUtils.Shape.rect(
            this.playX, this.playY, this.playW, this.playH, ColorUtils.replAlpha(ColorUtils.client(), var5 * 0.12F), 3.5F * S
         );
         var44.drawCentered("O", this.prevX + this.prevW / 2.0F, var39 + 1.5F * S, var45, var43);
         var44.drawCentered(this.playing ? "V" : "M", this.playX + this.playW / 2.0F, var39 + 1.5F * S, var45, var42);
         var44.drawCentered("N", this.nextX + this.nextW / 2.0F, var39 + 1.5F * S, var45, var43);
         var1.size.set(var8, var9);
      }
   }

   private static void invokeMedia(IMediaSession var0, String var1, Object var2) {
      try {
         for (Method var6 : var0.getClass().getMethods()) {
            if (var6.getName().equals(var1) && var6.getParameterCount() == 1) {
               Class var7 = var6.getParameterTypes()[0];
               if (var7 == long.class || var7 == Long.class) {
                  var6.invoke(var0, ((Number)var2).longValue());
                  return;
               }

               if (var7 == float.class || var7 == Float.class) {
                  var6.invoke(var0, ((Number)var2).floatValue());
                  return;
               }

               if (var7 == double.class || var7 == Double.class) {
                  var6.invoke(var0, ((Number)var2).doubleValue());
                  return;
               }
            }
         }
      } catch (Throwable var8) {
      }
   }

   public void shutdown() {
      ArtworkTextureManager.reset();
   }

   private static boolean inRect(double var0, double var2, float var4, float var5, float var6, float var7) {
      return var0 >= (double)var4 && var0 <= (double)(var4 + var6) && var2 >= (double)var5 && var2 <= (double)(var5 + var7);
   }

   private static String formatDuration(long var0) {
      long var2 = var0 / 1000L;
      long var4 = var2 / 60L;
      long var6 = var2 % 60L;
      return String.format("%d:%02d", var4, var6);
   }
}

