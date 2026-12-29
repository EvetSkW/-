package ru.white.module.impl.render;

import ru.white.MoluchClient;
import ru.white.manager.event_impl.ChatMessageEntry;
import ru.white.manager.event_impl.CooldownTickEvent;
import ru.white.manager.event_impl.EmptyBaseEvent;
import ru.white.manager.event_impl.RenderContextEvent;
import ru.white.manager.event_impl.WorldRenderEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.ModuleRegistry;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.FloatSetting;
import ru.white.module.api.settings.impl.ModeSetting;
import ru.white.utils.FloatingText;
import ru.white.utils.MinecraftAccessor;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.math.LyricsFetcher;
import ru.white.utils.math.MediaHub;
import ru.white.utils.math.TextLineSplitter;
import ru.white.utils.render.font.FontRegistry;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Camera;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.world.phys.Vec3;

@ModuleInfoAnnotation(
   name = "Kinetic Lyrics",
   desc = "Рендерит слова трека в 3D-пространстве со статичным размером и 3D-окклюзией",
   category = ModuleCategory.RENDER
)
@Environment(EnvType.CLIENT)
public class KineticLyrics extends Module implements MinecraftAccessor {
   public final ModeSetting animation = new ModeSetting(
      this, "Анимация", "LyricFlow", "Typewriter", "PopScale", "KineticSlide", "Fade"
   );
   public final ModeSetting colorMode = new ModeSetting(this, "Цвет", "Тема", "Градиент темы", "Белый");
   public final ModeSetting fontMode = new ModeSetting(this, "Шрифт", "Жирный", "Обычный");
   public final ModeSetting splitMode = new ModeSetting(this, "Разбивка", "Умная", "Полная строка");
   public final ModeSetting source = new ModeSetting(this, "Источник", "Плеер", "Ручной");
   public final FloatSetting maxLines = new FloatSetting(this, "Макс. строк", 3.0F, 1.0F, 6.0F, 1.0F);
   public final FloatSetting minDistance = new FloatSetting(
      this, "Мин. дистанция", 2.0F, 1.2F, 4.0F, 0.1F
   );
   public final FloatSetting maxDistance = new FloatSetting(
      this, "Макс. дистанция", 4.5F, 2.0F, 7.0F, 0.1F
   );
   public final FloatSetting arcSpread = new FloatSetting(this, "Разброс", 70.0F, 20.0F, 85.0F, 5.0F);
   public final FloatSetting floatHeight = new FloatSetting(
      this, "Высота полёта", 0.5F, 0.1F, 2.0F, 0.1F
   );
   public final FloatSetting timeOffset = new FloatSetting(
      this, "Смещение (мс)", 0.0F, -5000.0F, 5000.0F, 50.0F
   );
   public final BoolSetting debugMode = new BoolSetting(this, "Отладка", false);
   private final List<ChatMessageEntry> rawLyrics = new ArrayList<>();
   private final List<ChatMessageEntry> lyricsQueue = new ArrayList<>();
   private final List<FloatingText> activeParticles = new CopyOnWriteArrayList<>();
   private int currentLyricIndex = 0;
   private long internalAudioClockMs = 0L;
   private long lastUpdateRealTimeMs = 0L;
   private long lastReportedPosMs = 0L;
   private long lastEffectiveAudioTimeMs = 0L;
   private long trackStartTimeSys = 0L;
   private boolean isPlaying = false;
   private String lastTrackKey = "";
   private String currentTrackTitle = "";
   private String currentTrackArtist = "";
   private long lastFetchAttemptMs = 0L;

   public static KineticLyrics get() {
      return ModuleRegistry.get(KineticLyrics.class);
   }

   @Override
   protected void onEnable() {
      super.onEnable();
      MediaHub.ensure();
      this.resetPlaybackState();
   }

   @Override
   protected void onDisable() {
      super.onDisable();
      this.resetPlaybackState();
   }

   @PriorityAnnotation
   public void onWorldLoad(EmptyBaseEvent var1) {
      this.activeParticles.clear();
   }

   private void resetPlaybackState() {
      this.activeParticles.clear();
      this.rawLyrics.clear();
      this.lyricsQueue.clear();
      this.lastTrackKey = "";
      this.currentTrackTitle = "";
      this.currentTrackArtist = "";
      this.currentLyricIndex = 0;
      this.internalAudioClockMs = 0L;
      this.lastEffectiveAudioTimeMs = 0L;
      this.lastUpdateRealTimeMs = System.currentTimeMillis();
      this.trackStartTimeSys = System.currentTimeMillis();
      this.lastReportedPosMs = 0L;
      this.isPlaying = false;
   }

   public void playManualTrack(String var1, String var2) {
      if (this.source.is("Плеер")) {
         this.source.set("Ручной");
      }

      this.loadTrack(var1, var2);
   }

   public void resetManual() {
      if (this.source.is("Ручной")) {
         this.resetPlaybackState();
      }
   }

   private void loadTrack(String var1, String var2) {
      String var3 = ((var1 != null ? var1.trim() : "") + " - " + (var2 != null ? var2.trim() : "")).toLowerCase();
      boolean var4 = var3.equalsIgnoreCase(this.lastTrackKey);
      this.currentTrackTitle = var1 != null ? var1.trim() : "";
      this.currentTrackArtist = var2 != null ? var2.trim() : "";
      this.lastTrackKey = var3;
      this.lastFetchAttemptMs = System.currentTimeMillis();
      if (!var4) {
         this.activeParticles.clear();
         this.rawLyrics.clear();
         this.lyricsQueue.clear();
         this.currentLyricIndex = 0;
         this.internalAudioClockMs = 0L;
         this.lastEffectiveAudioTimeMs = 0L;
         this.trackStartTimeSys = System.currentTimeMillis();
         this.lastUpdateRealTimeMs = System.currentTimeMillis();
         this.lastReportedPosMs = 0L;
         this.isPlaying = false;
      }

      String var5 = this.lastTrackKey;
      LyricsFetcher.fetchLyricsAsync(this.currentTrackTitle, this.currentTrackArtist, this.debugMode.getValue())
         .thenAccept(var2x -> {
            if (this.lastTrackKey.equalsIgnoreCase(var5)) {
               Runnable var3x = () -> {
                  this.activeParticles.clear();
                  this.rawLyrics.clear();
                  this.lyricsQueue.clear();
                  this.rawLyrics.addAll(var2x);
                  this.rebuildLyricsQueue();
                  this.currentLyricIndex = 0;
                  this.isPlaying = !this.lyricsQueue.isEmpty();
               };
               if (mc != null && !mc.isSameThread()) {
                  mc.execute(var3x);
               } else {
                  var3x.run();
               }
            }
         });
   }

   private void rebuildLyricsQueue() {
      this.lyricsQueue.clear();
      if (this.splitMode.is("Умная")) {
         this.lyricsQueue.addAll(TextLineSplitter.splitLongLines(this.rawLyrics));
      } else {
         this.lyricsQueue.addAll(this.rawLyrics);
      }
   }

   @PriorityAnnotation
   public void onTick(CooldownTickEvent var1) {
      if (this.isEnabled()) {
         this.syncPlaybackTime();
      }
   }

   public void syncPlaybackTime() {
      if (this.isEnabled()) {
         long var1 = System.currentTimeMillis();
         long var3 = this.lastUpdateRealTimeMs > 0L ? var1 - this.lastUpdateRealTimeMs : 0L;
         this.lastUpdateRealTimeMs = var1;
         if (this.source.is("Плеер")) {
            MediaHub.MoluchClient var5 = MediaHub.current();
            if (var5 != null && var5.hasTrack()) {
               String var6 = (var5.title() + " - " + var5.artist()).toLowerCase();
               if (!var6.equalsIgnoreCase(this.lastTrackKey)) {
                  this.loadTrack(var5.title(), var5.artist());
                  return;
               }

               if (this.lyricsQueue.isEmpty() && var1 - this.lastFetchAttemptMs > 10000L) {
                  this.loadTrack(var5.title(), var5.artist());
                  return;
               }

               if (!this.isPlaying && !this.lyricsQueue.isEmpty()) {
                  this.isPlaying = true;
               }

               if (var1 - this.trackStartTimeSys > 1500L && var5.positionMs() > 0L && Math.abs(var5.positionMs() - this.lastReportedPosMs) > 1500L) {
                  this.lastReportedPosMs = var5.positionMs();
                  this.internalAudioClockMs = var5.positionMs();
               }

               if (var5.playing()) {
                  this.internalAudioClockMs += var3;
               }

               long var7 = Math.max(0L, this.internalAudioClockMs + this.timeOffset.getValue().longValue());
               if (Math.abs(var7 - this.lastEffectiveAudioTimeMs) > 1500L) {
                  this.resyncQueue(var7);
               }

               this.lastEffectiveAudioTimeMs = var7;
               this.update(var7);
            } else if (this.isPlaying) {
               this.isPlaying = false;
               this.activeParticles.clear();
            }
         } else if (this.source.is("Ручной") && !this.lastTrackKey.isEmpty()) {
            this.internalAudioClockMs += var3;
            long var9 = Math.max(0L, this.internalAudioClockMs + this.timeOffset.getValue().longValue());
            if (Math.abs(var9 - this.lastEffectiveAudioTimeMs) > 1500L) {
               this.resyncQueue(var9);
            }

            this.lastEffectiveAudioTimeMs = var9;
            this.update(var9);
         }
      }
   }

   private void resyncQueue(long var1) {
      this.activeParticles.clear();
      this.currentLyricIndex = 0;
      long var3 = System.currentTimeMillis();

      for (int var5 = 0; var5 < this.lyricsQueue.size(); var5++) {
         ChatMessageEntry var6 = this.lyricsQueue.get(var5);
         long var7 = var5 + 1 < this.lyricsQueue.size() ? this.lyricsQueue.get(var5 + 1).timestampMs() : var6.timestampMs() + 3500L;
         long var9 = Math.max(1200L, Math.min(5000L, var7 - var6.timestampMs()));
         if (var1 < var6.timestampMs()) {
            break;
         }

         long var11 = var1 - var6.timestampMs();
         if (var11 < var9) {
            this.spawnLyricParticle(var6.text(), var3 - var11, var9);
         }

         this.currentLyricIndex = var5 + 1;
      }
   }

   public void update(long var1) {
      if (this.isEnabled() && this.isPlaying && !this.lyricsQueue.isEmpty()) {
         long var3;
         for (var3 = System.currentTimeMillis(); this.currentLyricIndex < this.lyricsQueue.size(); this.currentLyricIndex++) {
            ChatMessageEntry var5 = this.lyricsQueue.get(this.currentLyricIndex);
            long var6 = this.currentLyricIndex + 1 < this.lyricsQueue.size()
               ? this.lyricsQueue.get(this.currentLyricIndex + 1).timestampMs()
               : var5.timestampMs() + 3500L;
            long var8 = Math.max(1400L, Math.min(5500L, var6 - var5.timestampMs()));
            if (var1 < var5.timestampMs()) {
               break;
            }

            long var10 = var1 - var5.timestampMs();
            if (var10 < var8) {
               this.spawnLyricParticle(var5.text(), var3 - var10, var8);
            }
         }

         this.activeParticles.removeIf(var2 -> var2.isDead(var3));
      }
   }

   private Vec3 findNonOverlappingSpawnPos(Vec3 var1, float var2) {
      double var3 = (double)this.arcSpread.getValue().floatValue();
      double var5 = (double)this.minDistance.getValue().floatValue();
      double var7 = Math.max(var5 + 0.5, (double)this.maxDistance.getValue().floatValue());
      Vec3 var9 = null;
      double var10 = -1.0;

      for (int var12 = 0; var12 < 16; var12++) {
         double var13 = ThreadLocalRandom.current().nextDouble(-var3, var3);
         double var15 = (double)var2 + var13;
         double var17 = ThreadLocalRandom.current().nextDouble(var5, var7);
         double var19 = ThreadLocalRandom.current().nextDouble(-0.25, 0.55);
         double var21 = Math.toRadians(var15);
         double var23 = -Math.sin(var21);
         double var25 = Math.cos(var21);
         double var27 = var1.x + var23 * var17;
         double var29 = var1.y + var19;
         double var31 = var1.z + var25 * var17;
         Vec3 var33 = new Vec3(var27, var29, var31);
         if (this.activeParticles.isEmpty()) {
            return var33;
         }

         double var34 = Double.MAX_VALUE;

         for (FloatingText var37 : this.activeParticles) {
            double var38 = var33.distanceTo(var37.getBasePosition());
            if (var38 < var34) {
               var34 = var38;
            }
         }

         if (var34 >= 1.35) {
            return var33;
         }

         if (var34 > var10) {
            var10 = var34;
            var9 = var33;
         }
      }

      return var9;
   }

   private void spawnLyricParticle(String var1, long var2, long var4) {
      if (mc.player != null && var1 != null && !var1.isBlank()) {
         Camera var6 = mc.gameRenderer.mainCamera();
         Vec3 var7 = mc.player.getEyePosition();
         float var8 = var6.yRot();
         int var9 = this.maxLines.getValue().intValue();

         while (this.activeParticles.size() >= var9) {
            this.activeParticles.remove(0);
         }

         Vec3 var10 = this.findNonOverlappingSpawnPos(var7, var8);
         if (var10 != null) {
            float var11 = this.floatHeight.getValue();
            this.activeParticles.add(new FloatingText(var1, var10, var2, var4, var11));
         }
      }
   }

   private int getActiveColorRgb() {
      if (this.colorMode.is("Тема")) {
         return ColorUtils.client() & 16777215;
      } else if (this.colorMode.is("Градиент темы")) {
         int var1 = ColorUtils.client();
         int var2 = ColorUtils.multBright(var1, 0.75F);
         return ColorUtils.fadeBetween(0.45F, 0, var1, var2) & 16777215;
      } else {
         return 16777215;
      }
   }

   @PriorityAnnotation
   public void onRender3D(WorldRenderEvent var1) {
      if (this.isEnabled() && mc.level != null && mc.player != null) {
         this.syncPlaybackTime();
         if (!this.activeParticles.isEmpty()) {
            Camera var2 = mc.gameRenderer.mainCamera();
            boolean var3 = this.fontMode.is("Жирный");
            String var4 = this.animation.getValue();
            int var5 = this.getActiveColorRgb();
            long var6 = System.currentTimeMillis();
            PoseStack var8 = var1.getMatrixStack();
            SubmitNodeStorage var9 = new SubmitNodeStorage();

            for (FloatingText var11 : this.activeParticles) {
               var11.render(var8, var2, var9, mc.font, var3, true, var4, var5, var6);
            }

            CommandEncoder var12 = RenderSystem.getDevice().createCommandEncoder();
            try (RenderPass var13 = var12.createRenderPass(
                       () -> "client:kinetic_lyrics",
                       mc.gameRenderer.mainRenderTarget().getColorTextureView(),
                       Optional.empty(),
                       mc.gameRenderer.mainRenderTarget().getDepthTextureView(),
                       OptionalDouble.empty()
                   );
                   FeatureRenderDispatcher.PreparedFrame var14 = mc.gameRenderer.featureRenderDispatcher().prepareFrame(var9)) {
               RenderSystem.bindDefaultUniforms(var13);
               FeatureRenderDispatcher.renderAllFeatures(var13, var14);
            }
         }
      }
   }

   @PriorityAnnotation
   public void onDisplay(RenderContextEvent var1) {
      if (this.isEnabled() && this.debugMode.getValue() && mc.player != null) {
         GuiGraphicsExtractor var2 = var1.getDrawContext();
         long var3 = Math.max(0L, this.internalAudioClockMs + this.timeOffset.getValue().longValue());
         String var5 = "Track: " + (this.currentTrackTitle.isEmpty() ? "None" : this.currentTrackTitle + " - " + this.currentTrackArtist);
         String var6 = String.format("Audio Time: %02d:%02d.%03d (%d ms)", var3 / 60000L, var3 % 60000L / 1000L, var3 % 1000L, var3);
         String var7 = String.format("Active 3D Particles: %d", this.activeParticles.size());
         String var8 = String.format("Queue: %d / %d lines", this.currentLyricIndex, this.lyricsQueue.size());
         float var9 = 10.0F;
         float var10 = 70.0F;
         FontRegistry.sf_bold
            .draw("[KineticLyrics Debug]", var9, var10, 7.5F, ColorUtils.getColor(255, 90, 90, 255));
         FontRegistry.sf_regular.draw(var5, var9, var10 + 12.0F, 7.0F, ColorUtils.getColor(220, 220, 220, 255));
         FontRegistry.sf_regular.draw(var6, var9, var10 + 24.0F, 7.0F, ColorUtils.getColor(255, 255, 255, 255));
         FontRegistry.sf_regular.draw(var7, var9, var10 + 36.0F, 7.0F, ColorUtils.getColor(120, 255, 120, 255));
         FontRegistry.sf_regular.draw(var8, var9, var10 + 48.0F, 7.0F, ColorUtils.getColor(180, 180, 255, 255));
      }
   }
}

