package ru.white.utils;

import ru.white.MoluchClient;
import ru.white.manager.event_impl.AttackTargetEvent;
import ru.white.manager.event_impl.CooldownTickEvent;
import ru.white.manager.event_impl.RenderContextEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.manager.rotation.RotationState;
import ru.white.module.impl.utils.FakePlayerModule;
import ru.white.theme.ThemeColors;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.render.RenderUtils;
import ru.white.utils.render.font.FontRegistry;

import com.mojang.authlib.GameProfile;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
public class NeuroAimModelManager implements MinecraftAccessor {
   private static NeuroAimModelManager instance;
   private final Map<String, NeuroAimModel> models = new LinkedHashMap<>();
   private NeuroAimModel current;
   private boolean recording;
   private OtherClientPlayerEntity dummy;
   private Vec3d dummyCenter;
   private boolean spawnedDummy;
   private final List<double[]> recX = new ArrayList<>();
   private final List<double[]> recY = new ArrayList<>();
   private float lastYaw;
   private float lastPitch;
   private float prevAppliedYaw;
   private float prevAppliedPitch;
   private float lastHitX = 0.5F;
   private float lastHitY = 0.5F;
   private float lastHitZ = 0.5F;
   private long trainStart;
   private long lastTrainDuration;
   private float frameLastYaw;
   private float frameLastPitch;
   private boolean frameInit;
   private float framePath;
   private float framePeak;
   private int frameCount;
   private float prevSmoothness = 1.0F;
   private float prevPeak = 0.0F;
   private float emaYawSpeed;
   private float emaPitchSpeed;
   private final List<float[]> recStrokes = new ArrayList<>();
   private float emaSignedYaw;
   private float emaSignedPitch;
   private final List<float[]> recTraj = new ArrayList<>();
   private int attackTicksAgo = 999;
   private boolean trajGapPending;

   public static NeuroAimModelManager get() {
      if (instance == null) {
         instance = new NeuroAimModelManager();
         MoluchClient.eventHandler().subscribe(instance);
      }

      return instance;
   }

   private NeuroAimModelManager() {
      this.loadModels();
   }

   public boolean isRecording() {
      return this.recording;
   }

   public long getRecordingDurationMillis() {
      return this.recording ? Math.max(0L, System.currentTimeMillis() - this.trainStart) : this.lastTrainDuration;
   }

   public String getRecordingDuration() {
      long var1 = this.getRecordingDurationMillis() / 1000L;
      return String.format("%02d:%02d", var1 / 60L, var1 % 60L);
   }

   public NeuroAimModel getCurrent() {
      return this.current;
   }

   public Collection<NeuroAimModel> all() {
      return this.models.values();
   }

   public boolean create(String var1) {
      if (this.models.containsKey(var1.toLowerCase())) {
         return false;
      } else {
         NeuroAimModel var2 = new NeuroAimModel(var1);
         this.models.put(var1.toLowerCase(), var2);
         this.current = var2;
         var2.save();
         NeuroAimModel.saveCurrentName(var1);
         return true;
      }
   }

   public boolean select(String var1) {
      NeuroAimModel var2 = this.models.get(var1.toLowerCase());
      if (var2 == null) {
         var2 = NeuroAimModel.load(var1);
      }

      if (var2 == null) {
         return false;
      } else {
         this.models.put(var1.toLowerCase(), var2);
         this.current = var2;
         var2.resetReplay();
         NeuroAimModel.saveCurrentName(var2.name);
         return true;
      }
   }

   public boolean delete(String var1) {
      NeuroAimModel var2 = this.models.remove(var1.toLowerCase());

      try {
         Files.deleteIfExists(NeuroAimModel.DIR.resolve(var1 + ".neuro"));
      } catch (Exception var4) {
      }

      if (var2 != null && this.current == var2) {
         this.current = this.models.values().stream().max(Comparator.comparingInt(var0 -> var0.samples)).orElse(null);
         NeuroAimModel.saveCurrentName(this.current == null ? null : this.current.name);
      }

      return var2 != null;
   }

   private void loadModels() {
      try {
         if (!Files.isDirectory(NeuroAimModel.DIR)) {
            return;
         }

         try (Stream var1 = Files.list(NeuroAimModel.DIR)) {
            var1.filter(var0 -> ((java.nio.file.Path)var0).getFileName().toString().endsWith(".neuro")).forEach(var1x -> {
               String var2 = ((java.nio.file.Path)var1x).getFileName().toString();
               String var3 = var2.substring(0, var2.length() - ".neuro".length());
               NeuroAimModel var4 = NeuroAimModel.load(var3);
               if (var4 != null) {
                  this.models.put(var3.toLowerCase(), var4);
               }
            });
         }

         String var7 = NeuroAimModel.loadCurrentName();
         if (var7 != null) {
            this.current = this.models.get(var7.toLowerCase());
         }

         if (this.current == null) {
            this.current = this.models.values().stream().max(Comparator.comparingInt(var0 -> var0.samples)).orElse(null);
         }
      } catch (Exception var6) {
      }
   }

   public void startTrain() {
      if (this.current == null) {
         ChatMessageUtils.addChatMessage("§cСначала создай/выбери модель: §f.neuro create <имя>");
      } else if (mc.player != null && mc.world != null) {
         if (this.recording) {
            ChatMessageUtils.addChatMessage("§7Тренировка уже идет. §f.neuro stop §7чтобы закончить");
         } else {
            if (FakePlayerModule.fakePlayer != null && FakePlayerModule.fakePlayer.isAlive()) {
               this.dummy = FakePlayerModule.fakePlayer;
               this.dummyCenter = this.dummy.getEntityPos();
               this.spawnedDummy = false;
            } else {
               this.spawnDummy();
            }

            this.recX.clear();
            this.recY.clear();
            this.lastYaw = RotationState.cameraYaw();
            this.lastPitch = RotationState.cameraPitch();
            this.prevAppliedYaw = 0.0F;
            this.prevAppliedPitch = 0.0F;
            this.lastHitX = 0.5F;
            this.lastHitY = 0.5F;
            this.lastHitZ = 0.5F;
            this.frameInit = false;
            this.framePath = 0.0F;
            this.framePeak = 0.0F;
            this.frameCount = 0;
            this.prevSmoothness = 1.0F;
            this.prevPeak = 0.0F;
            this.emaYawSpeed = 0.0F;
            this.emaPitchSpeed = 0.0F;
            this.recStrokes.clear();
            this.emaSignedYaw = 0.0F;
            this.emaSignedPitch = 0.0F;
            this.recTraj.clear();
            this.attackTicksAgo = 999;
            this.trajGapPending = false;
            this.trainStart = System.currentTimeMillis();
            this.lastTrainDuration = 0L;
            this.recording = true;
            ChatMessageUtils.addChatMessage(
               "§a[Neuro] §7Тренировка модели §f" + this.current.name + "§7 началась: веди прицелом по хитбоксу. §f.neuro stop§7 для завершения"
            );
         }
      }
   }

   public void stopTrain() {
      if (!this.recording) {
         ChatMessageUtils.addChatMessage("§7Тренировка не запущена");
      } else {
         this.lastTrainDuration = Math.max(0L, System.currentTimeMillis() - this.trainStart);
         this.recording = false;
         this.removeDummy();
         int var1 = this.recX.size();
         if (this.current != null && var1 >= 10) {
            this.current.ensureModernShape();
            double[][] var2 = this.recX.toArray(new double[0][]);
            double[][] var3 = this.recY.toArray(new double[0][]);
            double var4 = this.current.net.train(var2, var3, 650, 0.18);
            this.current.remember(var2, var3);
            this.current.addStrokes(this.recStrokes);
            this.current.addTrajectory(this.recTraj);
            this.current.resetReplay();
            this.current.samples += var1;
            this.current.loss = var4;
            this.current.save();
            ChatMessageUtils.addChatMessage(
               String.format(
                  "§a[Neuro] §7Модель §f%s§7 обучена за §f%s§7: §f%d§7 образцов, §f%d§7 штрихов, §f%d§7 тиков траектории, ошибка §f%.4f",
                  this.current.name,
                  this.getRecordingDuration(),
                  var1,
                  this.current.strokeCount(),
                  this.current.trajCount(),
                  var4
               )
            );
         } else {
            ChatMessageUtils.addChatMessage("§cМало данных (" + var1 + "), модель не обучена. Поводи прицелом подольше");
         }
      }
   }

   private void spawnDummy() {
      double var1 = Math.toRadians((double)RotationState.cameraYaw());
      double var3 = -Math.sin(var1) * 3.5;
      double var5 = Math.cos(var1) * 3.5;
      this.dummyCenter = new Vec3d(mc.player.getX() + var3, mc.player.getY(), mc.player.getZ() + var5);
      this.spawnedDummy = true;
      GameProfile var7 = new GameProfile(UUID.fromString("32d0a964-137a-2c03-7cc9-df6700000001"), "NEURO_DUMMY");
      this.dummy = new OtherClientPlayerEntity(mc.world, var7);
      this.dummy.refreshPositionAndAngles(this.dummyCenter.x, this.dummyCenter.y, this.dummyCenter.z, 0.0F, 0.0F);
      this.dummy.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.NETHERITE_HELMET));
      this.dummy.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
      this.dummy.equipStack(EquipmentSlot.LEGS, new ItemStack(Items.NETHERITE_LEGGINGS));
      this.dummy.equipStack(EquipmentSlot.FEET, new ItemStack(Items.NETHERITE_BOOTS));
      this.dummy.setStackInHand(Hand.MAIN_HAND, new ItemStack(Items.NETHERITE_SWORD));
      this.dummy.setStackInHand(Hand.OFF_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
      this.dummy.setHealth(20.0F);
      this.dummy.setGlowing(true);
      mc.world.addEntity(this.dummy);
   }

   private void removeDummy() {
      if (this.dummy != null && this.spawnedDummy) {
         this.dummy.discard();
      }

      this.dummy = null;
      this.spawnedDummy = false;
   }

   @PriorityAnnotation
   public void onAttack(AttackTargetEvent var1) {
      if (this.recording) {
         this.attackTicksAgo = 0;
      }
   }

   @PriorityAnnotation
   public void onDisplay(RenderContextEvent var1) {
      if (this.recording && !mc.options.hudHidden) {
         String var2 = this.getRecordingDuration();
         float var3 = 6.0F;
         float var4 = 8.0F;
         float var5 = 5.0F;
         float var6 = FontRegistry.sf_bold.getWidth("REC", var3)
            + var5
            + FontRegistry.sf_medium.getWidth(var2, var4);
         float var7 = var6 + 18.0F;
         float var8 = 22.0F;
         float var9 = ((float)mc.getWindow().getScaledWidth() - var7) / 2.0F;
         float var10 = (float)mc.getWindow().getScaledHeight() - 72.0F;
         RenderUtils.glow(
            var9 + 2.0F, var10 + 2.0F, var7 - 4.0F, var8 - 4.0F, ColorUtils.getColor(0, 0.28F), 8.0F, 8.0F, 0.5F
         );
         RenderUtils.rect(var9, var10, var7, var8, ColorUtils.getColor(15, 17, 23, 210), 8.0F);
         RenderUtils.outline(var9, var10, var7, var8, 0.4F, ColorUtils.getColor(255, 255, 255, 35), 8.0F);
         float var11 = var9 + 9.0F;
         FontRegistry.sf_bold
            .draw(
               "REC",
               var11,
               var10 + (var8 - FontRegistry.sf_bold.getHeight(var3)) / 2.0F,
               var3,
               ColorUtils.getColor(255, 75, 90, 255)
            );
         FontRegistry.sf_medium
            .draw(
               var2,
               var11 + FontRegistry.sf_bold.getWidth("REC", var3) + var5,
               var10 + (var8 - FontRegistry.sf_medium.getHeight(var4)) / 2.0F,
               var4,
               ThemeColors.getTextColor()
            );
      }

      if (this.recording && mc.player != null) {
         float var12 = RotationState.cameraYaw();
         float var13 = RotationState.cameraPitch();
         if (!this.frameInit) {
            this.frameLastYaw = var12;
            this.frameLastPitch = var13;
            this.frameInit = true;
         } else {
            float var14 = MathHelper.wrapDegrees(var12 - this.frameLastYaw);
            float var15 = var13 - this.frameLastPitch;
            float var16 = (float)Math.hypot((double)var14, (double)var15);
            this.framePath += var16;
            this.framePeak = Math.max(this.framePeak, var16);
            this.frameCount++;
            this.frameLastYaw = var12;
            this.frameLastPitch = var13;
         }
      }
   }

   @PriorityAnnotation
   public void onTick(CooldownTickEvent var1) {
      if (this.recording && mc.player != null && mc.world != null && this.dummy != null && this.dummyCenter != null) {
         if (mc.currentScreen == null && mc.isWindowFocused()) {
            long var2 = System.currentTimeMillis() - this.trainStart;
            double var4 = (double)var2 / 650.0;
            double var6 = Math.cos(var4) * 1.8;
            double var8 = Math.sin(var4 * 0.8) * 1.4;
            double var10 = Math.sin((double)var2 / 500.0) * 0.7;
            if (this.spawnedDummy) {
               this.dummy.refreshPositionAndAngles(this.dummyCenter.x + var6, this.dummyCenter.y + var10, this.dummyCenter.z + var8, 0.0F, 0.0F);
            }

            this.dummy.setHealth(20.0F);
            float var12 = RotationState.cameraYaw();
            float var13 = RotationState.cameraPitch();
            Vec3d var14 = this.dummy.getBoundingBox().getCenter().subtract(mc.player.getEyePos());
            float var15 = yawTo(var14);
            float var16 = pitchTo(var14);
            Vec3d var17 = this.currentHitPoint(this.dummy, var12, var13);
            float[] var18 = normalizeHitPoint(this.dummy.getBoundingBox(), var17);
            this.lastHitX = var18[0];
            this.lastHitY = var18[1];
            this.lastHitZ = var18[2];
            Vec3d var19 = var17.subtract(mc.player.getEyePos());
            float var20 = yawTo(var19);
            float var21 = pitchTo(var19);
            float var22 = MathHelper.wrapDegrees(var15 - this.lastYaw);
            float var23 = var16 - this.lastPitch;
            float var24 = MathHelper.wrapDegrees(var20 - this.lastYaw);
            float var25 = var21 - this.lastPitch;
            float var26 = MathHelper.wrapDegrees(var12 - this.lastYaw);
            float var27 = var13 - this.lastPitch;
            float var28 = MathHelper.wrapDegrees(var12 - var20);
            float var29 = var13 - var21;
            float var30 = (float)mc.player.getEyePos().distanceTo(var17);
            this.emaYawSpeed = this.emaYawSpeed + (Math.abs(var26) - this.emaYawSpeed) * 0.45F;
            this.emaPitchSpeed = this.emaPitchSpeed + (Math.abs(var27) - this.emaPitchSpeed) * 0.45F;
            float var31 = var26 - this.emaSignedYaw;
            float var32 = var27 - this.emaSignedPitch;
            this.emaSignedYaw = this.emaSignedYaw + (var26 - this.emaSignedYaw) * 0.35F;
            this.emaSignedPitch = this.emaSignedPitch + (var27 - this.emaSignedPitch) * 0.35F;
            this.recStrokes.add(new float[]{var31, var32, (float)Math.hypot((double)this.emaSignedYaw, (double)this.emaSignedPitch)});
            this.attackTicksAgo = Math.min(this.attackTicksAgo + 1, 999);
            if (this.trajGapPending) {
               this.recTraj.add(new float[]{0.0F, 0.0F, 0.0F, 0.0F, -1.0F});
               this.trajGapPending = false;
            }

            this.recTraj.add(new float[]{var22, var23, var26, var27, (float)Math.min(this.attackTicksAgo, 60)});
            float var33 = (float)Math.hypot((double)var26, (double)var27);
            float var34 = this.framePath < 0.02F ? 1.0F : MathHelper.clamp(var33 / this.framePath, 0.0F, 1.0F);
            float var35 = this.frameCount <= 0 ? 0.0F : MathHelper.clamp(this.framePeak * (float)this.frameCount / 90.0F, 0.0F, 1.0F);
            this.framePath = 0.0F;
            this.framePeak = 0.0F;
            this.frameCount = 0;
            this.recX
               .add(
                  NeuroAimModel.features(
                     var22,
                     var23,
                     var26,
                     var27,
                     this.prevAppliedYaw,
                     this.prevAppliedPitch,
                     this.lastHitX,
                     this.lastHitY,
                     this.lastHitZ,
                     var30,
                     this.prevSmoothness,
                     this.prevPeak
                  )
               );
            this.recY
               .add(
                  new double[]{
                     (double)(MathHelper.clamp(this.emaYawSpeed, 0.0F, 180.0F) / 180.0F),
                     (double)(MathHelper.clamp(this.emaPitchSpeed, 0.0F, 120.0F) / 120.0F),
                     (double)this.lastHitX,
                     (double)this.lastHitY,
                     (double)this.lastHitZ,
                     NeuroAimModel.signedToUnit(var28, 8.0F),
                     NeuroAimModel.signedToUnit(var29, 5.0F),
                     NeuroAimModel.signedToUnit(var26, 35.0F),
                     NeuroAimModel.signedToUnit(var27, 22.0F),
                     NeuroAimModel.signedToUnit(var26 - this.prevAppliedYaw, 35.0F),
                     NeuroAimModel.signedToUnit(var27 - this.prevAppliedPitch, 22.0F),
                     (double)var34,
                     (double)var35
                  }
               );
            this.prevSmoothness = var34;
            this.prevPeak = var35;
            this.prevAppliedYaw = var26;
            this.prevAppliedPitch = var27;
            this.lastYaw = var12;
            this.lastPitch = var13;
         } else {
            this.lastYaw = RotationState.cameraYaw();
            this.lastPitch = RotationState.cameraPitch();
            this.prevAppliedYaw = 0.0F;
            this.prevAppliedPitch = 0.0F;
            this.framePath = 0.0F;
            this.framePeak = 0.0F;
            this.frameCount = 0;
            this.frameInit = false;
            this.emaSignedYaw = 0.0F;
            this.emaSignedPitch = 0.0F;
            this.trajGapPending = true;
         }
      }
   }

   private Vec3d currentHitPoint(OtherClientPlayerEntity var1, float var2, float var3) {
      Vec3d var4 = mc.player.getEyePos();
      Vec3d var5 = var4.add(rotationVector(var2, var3).multiply(8.0));
      Optional var6 = var1.getBoundingBox().raycast(var4, var5);
      if (var6.isPresent()) {
         return (Vec3d)var6.get();
      } else {
         Box var7 = var1.getBoundingBox();
         return new Vec3d(
            MathHelper.lerp((double)this.lastHitX, var7.minX, var7.maxX),
            MathHelper.lerp((double)this.lastHitY, var7.minY, var7.maxY),
            MathHelper.lerp((double)this.lastHitZ, var7.minZ, var7.maxZ)
         );
      }
   }

   private static float[] normalizeHitPoint(Box var0, Vec3d var1) {
      return new float[]{
         normalize((float)((var1.x - var0.minX) / Math.max(0.001, var0.maxX - var0.minX))),
         normalize((float)((var1.y - var0.minY) / Math.max(0.001, var0.maxY - var0.minY))),
         normalize((float)((var1.z - var0.minZ) / Math.max(0.001, var0.maxZ - var0.minZ)))
      };
   }

   private static float normalize(float var0) {
      return MathHelper.clamp(var0, 0.0F, 1.0F);
   }

   private static Vec3d rotationVector(float var0, float var1) {
      double var2 = Math.toRadians((double)var0);
      double var4 = Math.toRadians((double)var1);
      double var6 = Math.cos(var4);
      return new Vec3d(-Math.sin(var2) * var6, -Math.sin(var4), Math.cos(var2) * var6);
   }

   private static float usefulMovement(float var0, float var1) {
      if (!(Math.abs(var0) < 0.001F) && !(Math.abs(var1) < 0.001F)) {
         return Math.signum(var0) == Math.signum(var1) ? Math.abs(var0) : 0.0F;
      } else {
         return 0.0F;
      }
   }

   private static float yawTo(Vec3d var0) {
      return (float)Math.toDegrees(Math.atan2(-var0.x, var0.z));
   }

   private static float pitchTo(Vec3d var0) {
      return (float)MathHelper.clamp(-Math.toDegrees(Math.atan2(var0.y, Math.hypot(var0.x, var0.z))), -90.0, 90.0);
   }

   public float[] predict(float var1, float var2) {
      return this.current != null && this.current.samples > 0 ? this.current.predict(var1, var2) : new float[]{90.0F, 90.0F};
   }

   public NeuroAimModel.MoluchClient predictDetailed(float var1, float var2) {
      return this.current != null && this.current.samples > 0
         ? this.current.predictDetailed(var1, var2)
         : new NeuroAimModel.MoluchClient(90.0F, 90.0F, 0.5F, 0.5F, 0.5F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F, false);
   }

   public NeuroAimModel.MoluchClient predictDetailed(double[] var1) {
      return this.current != null && this.current.samples > 0
         ? this.current.predictDetailed(var1)
         : new NeuroAimModel.MoluchClient(90.0F, 90.0F, 0.5F, 0.5F, 0.5F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F, false);
   }

   public float[] nextMove(float var1, float var2, float var3) {
      return this.current == null ? null : this.current.nextMove(var1, var2, var3);
   }

   public float[] nextJitter(float var1) {
      return this.current == null ? new float[]{0.0F, 0.0F} : this.current.nextJitter(var1);
   }

   public boolean hasTrainedModel() {
      return this.current != null && this.current.samples > 0;
   }
}

