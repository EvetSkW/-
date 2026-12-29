package ru.white.module.impl.combat;

import ru.white.utils.render.StagedImmediateRenderer;
import ru.white.MoluchClient;
import ru.white.alt.AccountData;
import ru.white.alt.AltManager;
import ru.white.manager.event_impl.CooldownTickEvent;
import ru.white.manager.event_impl.EmptyBaseEvent;
import ru.white.manager.event_impl.RenderContextEvent;
import ru.white.manager.event_impl.TickEvent;
import ru.white.manager.event_impl.WorldRenderEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.manager.rotation.RotationData;
import ru.white.manager.rotation.RotationMode;
import ru.white.manager.rotation.RotationState;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.ModuleRegistry;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.FloatSetting;
import ru.white.module.api.settings.MultiBoolSetting;
import ru.white.module.api.settings.impl.ButtonSetting;
import ru.white.module.api.settings.impl.ModeSetting;
import ru.white.module.impl.render.ClickGuiScreen;
import ru.white.module.impl.utils.FakePlayerModule;
import ru.white.utils.ChatMessageUtils;
import ru.white.utils.NeuroAimModel;
import ru.white.utils.NeuroAimModelManager;
import ru.white.utils.TargetESP;
import ru.white.utils.animation.Animator;
import ru.white.utils.animation.EasingFunctions;
import ru.white.utils.aura.CombatUtils;
import ru.white.utils.aura.OffhandSwapHelper;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.math.RenderMathUtils;
import ru.white.utils.math.Timer;
import ru.white.utils.player.MovementStrafe;
import ru.white.utils.player.MovementUtils;
import ru.white.utils.player.PlayerState;
import ru.white.utils.player.PlayerUtil;
import ru.white.utils.player.ServerInfoTracker;
import ru.white.utils.render.DrawUtils;

import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPipeline.Snippet;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Camera;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.entity.animal.dolphin.Dolphin;
import net.minecraft.world.entity.animal.fish.AbstractFish;
import net.minecraft.world.entity.animal.fish.AbstractSchoolingFish;
import net.minecraft.world.entity.animal.fish.Cod;
import net.minecraft.world.entity.animal.fish.Pufferfish;
import net.minecraft.world.entity.animal.fish.Salmon;
import net.minecraft.world.entity.animal.fish.TropicalFish;
import net.minecraft.world.entity.animal.squid.GlowSquid;
import net.minecraft.world.entity.animal.squid.Squid;
import net.minecraft.world.entity.animal.turtle.Turtle;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@ModuleInfoAnnotation(
   name = "Attack Aura",
   desc = "Автоматически аттакует цель",
   category = ModuleCategory.COMBAT,
   key = 82
)
@Environment(EnvType.CLIENT)
public class AttackAura extends Module {
   public FloatSetting attackRange = new FloatSetting(this, "Дистанция атаки", 3.0F, 2.5F, 6.0F, 0.1F);
   public FloatSetting preRange = new FloatSetting(this, "Дистанция наводки", 1.0F, 0.0F, 3.0F, 0.1F);
   public MultiBoolSetting targets = new MultiBoolSetting(
      this,
      "Кого атаковать",
      new BoolSetting("Игроков", true),
      new BoolSetting("Голых игроков", true),
      new BoolSetting("Мобов", false),
      new BoolSetting("Друзей", false),
      new BoolSetting("Невидимых", true)
   );
   public ModeSetting targetPriority = new ModeSetting(this, "Приоритет цели", "Дистанция", "Здоровье", "Прицел", "Броня");
   public ModeSetting typeRotation = new ModeSetting(
      this,
      "Тип наведения",
      "FunTimeNew",
      "FunTime FOV",
      "FunTimeTest",
      "SpookyTime",
      "ReallyWorld",
      "Snap",
      "HvH",
      "Sloth",
      "HolyWorld",
      "CakeWorld",
      "Neuro",
      "Shard"
   );
   public ModeSetting typeSnap = new ModeSetting(this, "Режим снапа", "360", "Fov").setVisible(() -> this.typeRotation.is("Snap"));
   public FloatSetting fov = new FloatSetting(this, "Fov", 50.0F, 25.0F, 90.0F, 1.0F)
      .setVisible(() -> this.typeRotation.is("Snap") && this.typeSnap.is("Fov"));
   public FloatSetting ftSnapFov = new FloatSetting(this, "FOV снапа", 180.0F, 0.0F, 300.0F, 1.0F)
      .setVisible(() -> this.typeRotation.is("FunTimeTest"));
   public ButtonSetting neuroStart = new ButtonSetting(
         this, "Записать Neuro", () -> NeuroAimModelManager.get().startTrain()
      )
      .setVisible(() -> this.typeRotation.is("Neuro"));
   public ButtonSetting neuroStop = new ButtonSetting(
         this, "Остановить запись Neuro", () -> NeuroAimModelManager.get().stopTrain()
      )
      .setVisible(() -> this.typeRotation.is("Neuro"));
   public ButtonSetting neuroInfo = new ButtonSetting(
         this,
         "Статус Neuro",
         () -> {
            NeuroAimModel var0 = NeuroAimModelManager.get().getCurrent();
            String var1 = var0 == null ? "модель не выбрана" : var0.name + ", образцов: " + var0.samples;
            ChatMessageUtils.addChatMessage(
               "§7[Neuro] §f"
                  + var1
                  + (
                     NeuroAimModelManager.get().isRecording()
                        ? " §a(запись " + NeuroAimModelManager.get().getRecordingDuration() + ")"
                        : " §7(последняя запись " + NeuroAimModelManager.get().getRecordingDuration() + ")"
                  )
            );
         }
      )
      .setVisible(() -> this.typeRotation.is("Neuro"));
   public BoolSetting fovRender = new BoolSetting(this, "Отображать Fov", false)
      .setVisible(() -> this.typeRotation.is("Snap") && this.typeSnap.is("Fov"));
   public ModeSetting typeSprint = new ModeSetting(this, "Тип спринта", "Packet", "Silent", "Legit");
   public ModeSetting typeMove = new ModeSetting(this, "Коррекция движения", "Фокусированная", "Свободная");
   public ModeSetting typeiiliilliliiliil = new ModeSetting(
      this,
      "Отображение таргета",
      "Картинка",
      "Духи",
      "Кольцо",
      "Кубики",
      "Куб",
      "Бублик",
      "Молнии",
      "Скан модели",
      "ДНК",
      "Руны",
      "Кристалл",
      "Пульсар",
      "Нимб",
      "Не отображать"
   );
   public FloatSetting cubeSize = new FloatSetting(this, "Размер куба", 1.15F, 0.6F, 2.5F, 0.05F)
      .setVisible(() -> this.typeiiliilliliiliil.is("Куб"));
   public FloatSetting cubeRotateSpeed = new FloatSetting(
         this, "Скорость вращения куба", 1.2F, 0.2F, 4.0F, 0.05F
      )
      .setVisible(() -> this.typeiiliilliliiliil.is("Куб"));
   public FloatSetting cubeThickness = new FloatSetting(this, "Толщина куба", 2.2F, 0.6F, 5.0F, 0.1F)
      .setVisible(() -> this.typeiiliilliliiliil.is("Куб"));
   public BoolSetting cubeColorOnHit = new BoolSetting(this, "Цвет куба при ударе", true)
      .setVisible(() -> this.typeiiliilliliiliil.is("Куб"));
   public BoolSetting cubeGlow = new BoolSetting(this, "Свечение куба", true)
      .setVisible(() -> this.typeiiliilliliiliil.is("Куб"));
   public ModeSetting typeGhost = new ModeSetting(this, "Тип духов", "Обычный", "Новый", "Старый", "Орбита", "Спираль")
      .setVisible(() -> this.typeiiliilliliiliil.is("Духи"));
   public FloatSetting ghostSpeed = new FloatSetting(
         this, "Скорость духов", 900.0F, 400.0F, 1500.0F, 50.0F
      )
      .setVisible(() -> this.typeiiliilliliiliil.is("Духи"));
   public FloatSetting ghostGlowSize = new FloatSetting(
         this, "Сила свечения", 0.35F, 0.1F, 0.75F, 0.05F
      )
      .setVisible(() -> this.typeiiliilliliiliil.is("Духи"));
   public FloatSetting ghostGlowOff = new FloatSetting(
         this, "Размер свечения", 0.7F, 0.1F, 2.0F, 0.05F
      )
      .setVisible(() -> this.typeiiliilliliiliil.is("Духи"));
   public ModeSetting typeImages = new ModeSetting(this, "Тип картинки", "1", "2", "3", "4")
      .setVisible(() -> this.typeiiliilliliiliil.is("Картинка"));
   public FloatSetting imageSpeed = new FloatSetting(
         this, "Скорость картинки", 1000.0F, 500.0F, 3000.0F, 100.0F
      )
      .setVisible(() -> this.typeiiliilliliiliil.is("Картинка"));
   public FloatSetting imageSize = new FloatSetting(this, "Размер картинки", 1.0F, 0.25F, 3.0F, 0.05F)
      .setVisible(() -> this.typeiiliilliliiliil.is("Картинка"));
   public FloatSetting ringSpeed = new FloatSetting(
         this, "Скорость кольца", 1800.0F, 600.0F, 4000.0F, 100.0F
      )
      .setVisible(() -> this.typeiiliilliliiliil.is("Кольцо") || this.typeiiliilliliiliil.is("Молнии"));
   public FloatSetting scanSpeed = new FloatSetting(
         this, "Скорость сканирования", 1.2F, 0.3F, 3.0F, 0.1F
      )
      .setVisible(() -> this.typeiiliilliliiliil.is("Скан модели"));
   public FloatSetting scanGlow = new FloatSetting(
         this, "Свечение сканирования", 0.75F, 0.2F, 1.0F, 0.05F
      )
      .setVisible(() -> this.typeiiliilliliiliil.is("Скан модели"));
   public FloatSetting bublikSpeed = new FloatSetting(
         this, "Скорость бублика", 1400.0F, 600.0F, 4000.0F, 100.0F
      )
      .setVisible(() -> this.typeiiliilliliiliil.is("Бублик"));
   public FloatSetting bublikSize = new FloatSetting(this, "Размер бублика", 1.0F, 0.5F, 2.5F, 0.05F)
      .setVisible(() -> this.typeiiliilliliiliil.is("Бублик"));
   public FloatSetting energySpeed = new FloatSetting(
         this, "Скорость эффекта", 1.0F, 0.25F, 3.0F, 0.05F
      )
      .setVisible(() -> this.isEnergyTargetMode());
   public FloatSetting energySize = new FloatSetting(this, "Размер эффекта", 1.0F, 0.6F, 1.8F, 0.05F)
      .setVisible(() -> this.isEnergyTargetMode());
   public MultiBoolSetting others = new MultiBoolSetting(
      this,
      "Доп. проверки",
      new BoolSetting("Умные криты", false),
      new BoolSetting("Бить через блоки", false)
   );
   public MultiBoolSetting noattackto = new MultiBoolSetting(
      this,
      "Не бить если",
      new BoolSetting("Используешь еду", false),
      new BoolSetting("Открыт контейнер", false)
   );
   public BoolSetting maxDamage = new BoolSetting(this, "MaxDamage - test", false);
   public BoolSetting maxDamageDelay = new BoolSetting(this, "Задержка MaxDamage - test", true)
      .setVisible(() -> this.maxDamage.getValue());
   public ModeSetting maxDamageMode = new ModeSetting(this, "Режим MaxDamage", "Обычный", "Legit")
      .setVisible(() -> this.maxDamage.getValue());
   public ModeSetting maxDamagePrimary = new ModeSetting(
         this,
         "Основной предмет",
         "Авто",
         "Сфера Титана",
         "Сфера Сатира",
         "Сфера Икара",
         "Ареса",
         "Сфера Афины",
         "Сфера Бестии",
         "Талисман Демона",
         "Талисман Карателя",
         "Талисман Крушителя",
         "Сфера Гидры",
         "Сфера Хаоса",
         "Сфера Эрида",
         "Талисман Вихря",
         "Талисман Мрака",
         "Талисман Раздора",
         "Талисман Тирана",
         "Талисман Ярости"
      )
      .setVisible(() -> this.maxDamage.getValue());
   public ModeSetting maxDamageWeapon = new ModeSetting(
         this,
         "Предмет на урон",
         "Авто",
         "Сфера Титана",
         "Сфера Сатира",
         "Сфера Икара",
         "Ареса",
         "Сфера Афины",
         "Сфера Бестии",
         "Талисман Демона",
         "Талисман Карателя",
         "Талисман Крушителя",
         "Сфера Гидры",
         "Сфера Хаоса",
         "Сфера Эрида",
         "Талисман Вихря",
         "Талисман Мрака",
         "Талисман Раздора",
         "Талисман Тирана",
         "Талисман Ярости"
      )
      .setVisible(() -> this.maxDamage.getValue());
   public FloatSetting maxDamageLegitReturn = new FloatSetting(
         this, "Возврат на урон (мс)", 1000.0F, 0.0F, 3000.0F, 50.0F
      )
      .setVisible(() -> this.maxDamage.getValue() && this.maxDamageMode.is("Legit"));
   private final OffhandSwapHelper maxDamageManager = new OffhandSwapHelper();
   public static LivingEntity target = null;
   public static int stoptick = 0;
   public static long lastLookUpTime = 0L;
   public static long nextLookUpDelay = ThreadLocalRandom.current().nextLong(90000L, 180000L);
   public static boolean isLookingUp = false;
   public static long lookUpStartTime = 0L;
   public static int lookUpDuration = 0;
   public static long lastAttackTime = 0L;
   public float tick = 0.0F;
   public static float lastYaw;
   public static float lastPitch;
   public Vec3 targetPoint;
   public Vec3 currentPoint;
   private int count;
   public boolean justAttacked = false;
   public long attackFlickAt = 0L;
   private int hitCount = 0;
   private int pitchFlickThreshold = ThreadLocalRandom.current().nextInt(14, 19);
   public boolean pitchFlickActive = false;
   public long pitchFlickEndTime = 0L;
   public Timer timeSped1 = new Timer();
   public Timer timeSped2 = new Timer();
   private static final RenderPipeline CUBE_PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.DEBUG_FILLED_SNIPPET})
         .withLocation(Identifier.fromNamespaceAndPath("client", "pipeline/aura_target_cube"))
         .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, PrimitiveTopology.QUADS)
         .withCull(false)
         .withDepthTestFunction(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withBlend(BlendFunction.TRANSLUCENT)
         .build()
   );
   private static final RenderType CUBE_LAYER = RenderType.create(
      "aura_target_cube", RenderSetup.builder(CUBE_PIPELINE).sortOnUpload().createRenderSetup()
   );
   private float cubeRotationY;
   private float cubeRotationX;
   private float cubeTargetY;
   private float cubeTargetX;
   private float cubeHitFlash;
   private int cubePrevHurtTime;
   private long cubeLastUpdate = System.currentTimeMillis();
   private LivingEntity cubeTrackedTarget;
   private Vec3 cubeLastCenter;
   private float cubeLastHalf = 0.6F;
   private double cubeLastFeetY;
   private boolean cubeShattered;
   private final List<AttackAura.MoluchClient> cubeFragments = new ArrayList<>();
   private final Random cubeRandom = new Random();
   private Matrix4f cubeMatrix;
   public static final RenderPipeline ROMB_ESP_PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.MATRICES_PROJECTION_SNIPPET})
         .withLocation("pipeline/wtex")
         .withVertexShader("core/position_tex_color")
         .withFragmentShader("core/position_tex_color")
         .withSampler("Sampler0")
         .withBlend(BlendFunction.LIGHTNING)
         .withDepthTestFunction(CompareOp.ALWAYS_PASS)
         .withCull(false)
         .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, PrimitiveTopology.QUADS)
         .build()
   );
   public static final Function<Identifier, RenderType> ROMB_ESP = Util.memoize(var0 -> {
      RenderSetup var1 = RenderSetup.builder(ROMB_ESP_PIPELINE).withTexture("Sampler0", var0).sortOnUpload().createRenderSetup();
      return RenderType.create("wtex", var1);
   });
   private static final RenderPipeline RING_FILL_PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.DEBUG_FILLED_SNIPPET})
         .withLocation(Identifier.fromNamespaceAndPath("client", "ring_esp_fill"))
         .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, PrimitiveTopology.QUADS)
         .withCull(false)
         .withDepthTestFunction(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withBlend(BlendFunction.LIGHTNING)
         .build()
   );
   private static final RenderPipeline RING_LINE_PIPELINE = RenderPipelines.register(
      ru.white.utils.render.RenderPipelineFactory.builder(new Snippet[]{ru.white.utils.render.RenderPipelineFactory.DEBUG_FILLED_SNIPPET})
         .withLocation(Identifier.fromNamespaceAndPath("client", "ring_esp_line"))
         .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, PrimitiveTopology.DEBUG_LINES)
         .withCull(false)
         .withDepthTestFunction(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withBlend(BlendFunction.LIGHTNING)
         .build()
   );
   private static final RenderType RING_FILL_LAYER = RenderType.create(
      "ring_esp_fill", RenderSetup.builder(RING_FILL_PIPELINE).createRenderSetup()
   );
   private static final RenderType RING_LINE_LAYER = RenderType.create(
      "ring_esp_line", RenderSetup.builder(RING_LINE_PIPELINE).createRenderSetup()
   );
   private float animationNurik = 0.0F;
   private long currentTimeSpirits = 0L;
   public Animator alpha = new Animator();
   public Animator alpha_2 = new Animator();
   private final StagedImmediateRenderer targetRenderAllocator = new StagedImmediateRenderer(262144);
   private static final int MAX_LIGHTNING_BOLTS = 16;
   private static final long LIGHTNING_SPAWN_INTERVAL = 42L;
   private final Random lightningRandom = new Random();
   private final List<AttackAura.iiliilliliilliliilliliillilliililliililiililli> lightningBolts = new ArrayList<>();
   private long lastLightningSpawn;

   public static AttackAura get() {
      return ModuleRegistry.get(AttackAura.class);
   }

   public OffhandSwapHelper getMaxDamageManager() {
      return this.maxDamageManager;
   }

   private boolean isEnergyTargetMode() {
      return this.typeiiliilliliiliil.is("ДНК")
         || this.typeiiliilliliiliil.is("Руны")
         || this.typeiiliilliliiliil.is("Кристалл")
         || this.typeiiliilliliiliil.is("Пульсар")
         || this.typeiiliilliliiliil.is("Нимб");
   }

   public float[] getRanges() {
      return new float[]{this.attackRange.getValue(), this.preRange.getValue()};
   }

   @PriorityAnnotation
   public void onEvent(TickEvent var1) {
      LivingEntity var2 = target;
      if (target == null || !this.isValidTarget(target)) {
         this.updateTarget();
      }

      if (stoptick != 0) {
         stoptick--;
      }

      this.maxDamageManager
         .tickLegit(
            this.maxDamage.getValue() && this.maxDamageMode.is("Legit"),
            target != null && this.isValidTarget(target),
            this.maxDamagePrimary.getValue(),
            this.maxDamageWeapon.getValue(),
            (long)this.maxDamageLegitReturn.getValue().floatValue()
         );
      if (!this.checkToAttack() && target != null) {
         this.attackEntity();
      }
   }

   private boolean checkToAttack() {
      boolean var1 = mc.player.isUsingItem() && this.noattackto.getValue("Используешь еду");
      boolean var2 = this.noattackto.getValue("Открыт контейнер")
         && mc.gui.screen() != null
         && !(mc.gui.screen() instanceof ClickGuiScreen);
      return var1 || var2;
   }

   public void attackEntity() {
      if (!(PlayerUtil.getStrictDistance(target) >= (double)this.attackRange.getValue().floatValue())) {
         float[] var1 = this.getRanges();
         var1 = new float[]{var1[0], var1[1], var1[0] + var1[1]};
         if (target != null) {
            CombatUtils.antiMissesHittingUpdate(target, false, true, false);
            boolean var2 = this.others.getValue("Бить через блоки");
            boolean var3 = !var2 && !this.typeRotation.is("HvH");
            boolean var4 = this.typeRotation.is("Neuro")
               ? CombatUtils.shouldAttackNeuro(target, var3, true, true, 0L, var1)
               : CombatUtils.shouldAttack(target, var3, true, true, 0L, var1);
            if (var4) {
               Runnable[] var5 = CombatUtils.hitShieldBreakTaskForUse(target, true);
               Runnable[] var6 = CombatUtils.resetShieldSilentTaskForUse(true);
               Runnable[] var7 = CombatUtils.skipSilentSprintingTaskForUse(this.typeSprint.is("Packet") || this.typeSprint.is("Silent"));
               Runnable var8 = () -> {
                  var7[0].run();
                  var6[0].run();
                  var5[0].run();
               };
               Runnable var9 = () -> {
                  var5[1].run();
                  var6[1].run();
                  var7[1].run();
               };
               boolean var10 = this.maxDamage.getValue() && this.maxDamageMode.is("Обычный");
               this.maxDamageManager.beforeAttack(var10, this.maxDamageDelay.getValue(), this.maxDamagePrimary.getValue(), this.maxDamageWeapon.getValue());

               try {
                  CombatUtils.useEntity(target, var8, var9, InteractionHand.MAIN_HAND, false);
               } finally {
                  this.maxDamageManager.afterAttack(var10, this.maxDamageDelay.getValue());
               }

               this.justAttacked = true;
               this.attackFlickAt = System.currentTimeMillis() + 250L;
               this.count = (this.count + 1) % 2;
               this.hitCount++;
               if (this.hitCount >= this.pitchFlickThreshold) {
                  this.hitCount = 0;
                  this.pitchFlickThreshold = ThreadLocalRandom.current().nextInt(15, 19);
                  this.pitchFlickActive = true;
                  this.pitchFlickEndTime = System.currentTimeMillis() + (long)ThreadLocalRandom.current().nextInt(50, 70);
               }
            }
         }
      }
   }

   @PriorityAnnotation
   private void setCorrection(MovementStrafe var1) {
      if (target != null
         && mc.player != null
         && mc.level != null
         && CombatUtils.resetSprintTick(target, this.getRanges())
         && target != null
         && !PlayerState.hasMovementRestrictions()
         && this.typeSprint.is("Legit")) {
         var1.setForward(0.0F);
         var1.setStrafe(0.0F);
      }

      if (target != null && mc.player != null && mc.level != null && this.typeMove.is("Свободная")) {
         MovementUtils.fixMovement(var1, mc.player.getYRot(), mc.gameRenderer.mainCamera().yRot());
      }

      if (target != null
         && mc.player != null
         && mc.level != null
         && this.typeMove.is("Фокусированная")
         && ServerInfoTracker.isFunTime()
         && !mc.player.isUnderWater()) {
         if (ServerInfoTracker.isCopyTime()) {
            Vec3 var2 = PlayerUtil.getVector2(target);
            float var3 = (float)Math.toDegrees(Math.atan2(-var2.x, var2.z));
            MovementUtils.fixMovement(var1, mc.player.getYRot(), var3);
         } else {
            Vec3 var4 = target.position().subtract(mc.player.getEyePosition()).normalize();
            float var7 = (float)Math.toDegrees(Math.atan2(-var4.x, var4.z));
            MovementUtils.fixMovement(var1, mc.player.getYRot(), var7);
         }
      }

      if (target != null
         && mc.player != null
         && mc.level != null
         && this.typeMove.is("Фокусированная")
         && !ServerInfoTracker.isFunTime()) {
         if (ServerInfoTracker.isCopyTime()) {
            Vec3 var5 = PlayerUtil.getVector2(target);
            float var8 = (float)Math.toDegrees(Math.atan2(-var5.x, var5.z));
            MovementUtils.fixMovement(var1, mc.player.getYRot(), var8);
         } else {
            Vec3 var6 = target.position().subtract(mc.player.getEyePosition()).normalize();
            float var9 = (float)Math.toDegrees(Math.atan2(-var6.x, var6.z));
            MovementUtils.fixMovement(var1, mc.player.getYRot(), var9);
         }
      }
   }

   @PriorityAnnotation
   public void onRotate(CooldownTickEvent var1) {
      this.maxDamageManager.tick();
      if (target != null && mc.player != null && mc.level != null) {
         float[] var2 = this.getRanges();
         var2 = new float[]{var2[0], var2[1], var2[0] + var2[1]};
         boolean var3 = CombatUtils.shouldAttack(target, false, true, true, -350L, var2);

         for (RotationMode var7 : RotationMode.values()) {
            if (this.typeRotation.is(var7.getName())) {
               var7.getRotation().onRotation(this, target, var2, var3);
               break;
            }
         }
      }
   }

   @PriorityAnnotation
   private void onResetOnWorld(EmptyBaseEvent var1) {
      if (mc.player != null && mc.gameRenderer.mainCamera() != null && mc.level != null) {
         lastPitch = mc.gameRenderer.mainCamera().xRot();
         lastYaw = mc.gameRenderer.mainCamera().yRot();
      }

      target = null;
      this.targetPoint = null;
      this.currentPoint = null;
      this.hitCount = 0;
      this.pitchFlickActive = false;
      this.resetCubeState();
      this.lightningBolts.clear();
   }

   @Override
   public void onDisable() {
      super.onDisable();
      if (mc.player != null && mc.gameRenderer.mainCamera() != null && mc.level != null) {
         lastPitch = mc.gameRenderer.mainCamera().xRot();
         lastYaw = mc.gameRenderer.mainCamera().yRot();
      }

      target = null;
      this.targetPoint = null;
      this.currentPoint = null;
      this.hitCount = 0;
      this.pitchFlickActive = false;
      this.resetCubeState();
      this.lightningBolts.clear();
      this.maxDamageManager.reset();
   }

   private void updateTarget() {
      if (FakePlayerModule.fakePlayer != null
         && FakePlayerModule.fakePlayer.isAlive()
         && mc.player.distanceTo(FakePlayerModule.fakePlayer) <= this.auraDist()) {
         target = FakePlayerModule.fakePlayer;
      } else {
         LivingEntity var1 = null;
         double var2 = Double.MAX_VALUE;
         Vec3 var4 = mc.player.getEyePosition();
         Vec3 var5 = mc.player.getViewVector(1.0F).normalize();

         for (Entity var7 : mc.level.entitiesForRendering()) {
            if (var7 instanceof LivingEntity) {
               LivingEntity var8 = (LivingEntity)var7;
               if (this.isValidTarget(var8)) {
                  double var9 = this.getTargetPriorityScore(var8, var4, var5);
                  if (var9 < var2) {
                     var2 = var9;
                     var1 = var8;
                  }
               }
            }
         }

         target = var1;
      }
   }

   private double getTargetPriorityScore(LivingEntity var1, Vec3 var2, Vec3 var3) {
      if (this.targetPriority.is("Дистанция")) {
         return (double)mc.player.distanceTo(var1);
      } else if (this.targetPriority.is("Здоровье")) {
         return (double)(var1.getHealth() + var1.getAbsorptionAmount());
      } else if (this.targetPriority.is("Броня")) {
         return var1 instanceof Player var10 ? (double)var10.getArmorValue() : 0.0;
      } else {
         Vec3 var4 = var1.position().add(0.0, (double)var1.getBbHeight() * 0.5, 0.0);
         Vec3 var5 = var4.subtract(var2).normalize();
         double var6 = Math.acos(Mth.clamp(var3.dot(var5), -1.0, 1.0));
         double var8 = (double)mc.player.distanceTo(var1);
         return var6 / Math.PI + var8 / (double)Math.max(this.auraDist(), 0.1F);
      }
   }

   private float auraDist() {
      return this.attackRange.getValue() + this.preRange.getValue();
   }

   public double getTargetFov(LivingEntity var1) {
      Vec3 var2 = var1.position().add(0.0, (double)var1.getBbHeight() * 0.5, 0.0);
      Vec3 var3 = var2.subtract(mc.player.getEyePosition());
      float var4 = (float)Math.toDegrees(Math.atan2(-var3.x, var3.z));
      float var5 = (float)Mth.clamp(-Math.toDegrees(Math.atan2(var3.y, Math.hypot(var3.x, var3.z))), -90.0, 90.0);
      float var6 = Mth.wrapDegrees(var4 - RotationState.cameraYaw());
      float var7 = var5 - RotationState.cameraPitch();
      return Math.hypot((double)var6, (double)var7);
   }

   private boolean isValidTarget(LivingEntity var1) {
      if (var1 instanceof LocalPlayer) {
         return false;
      } else if (var1.isInvisible() && !this.targets.getValue("Невидимых")) {
         return false;
      } else if (mc.player.distanceTo(var1) > this.auraDist()) {
         return false;
      } else if (!this.others.getValue("Бить через блоки") && !mc.player.hasLineOfSight(var1)) {
         return false;
      } else {
         if (var1 instanceof Player var2) {
            if (AntiBotModule.getInstance().isBot(var2)) {
               return false;
            }

            if (ru.white.MoluchClient.get().friendManager().isFriend(var2.getName().getString()) && !this.targets.getValue("Друзей")) {
               return false;
            }
         }

         if (var1 instanceof Player && !this.targets.getValue("Игроков")) {
            return false;
         } else if (var1 instanceof Player && var1.getArmorCoverPercentage() <= 0.0F && !this.targets.getValue("Голых игроков")) {
            return false;
         } else if (var1 instanceof Player && ((Player)var1).isCreative()) {
            return false;
         } else {
            return (
                     var1 instanceof Enemy
                        || var1 instanceof Slime
                        || var1 instanceof Villager
                        || var1 instanceof Animal
                        || var1 instanceof AbstractFish
                        || var1 instanceof AbstractSchoolingFish
                        || var1 instanceof Cod
                        || var1 instanceof Salmon
                        || var1 instanceof TropicalFish
                        || var1 instanceof Pufferfish
                        || var1 instanceof Squid
                        || var1 instanceof GlowSquid
                        || var1 instanceof Dolphin
                        || var1 instanceof Turtle
                        || var1 instanceof Axolotl
                  )
                  && !this.targets.getValue("Мобов")
               ? false
               : !var1.isInvulnerable() && var1.isAlive() && !(var1 instanceof ArmorStand);
         }
      }
   }

   @PriorityAnnotation
   public void onDisplay(RotationData var1) {
   }

   @PriorityAnnotation
   public void onDisplay(RenderContextEvent var1) {
      if (mc.player != null && mc.level != null && target != null) {
         if (!this.typeRotation.is("Snap") || !this.typeSnap.is("Fov") || !this.fovRender.getValue() || mc.player == null || mc.level == null) {
            return;
         }

         float var2 = 2.0F;
         float var3 = (float)mc.getWindow().getGuiScale();
         float var4 = var2 / var3;
         int var5 = (int)((float)mc.getWindow().getGuiScaledWidth() / var4);
         int var6 = (int)((float)mc.getWindow().getGuiScaledHeight() / var4);
         float var7 = (float)var5;
         float var8 = (float)var6;
         float var9 = var7 / 2.0F;
         float var10 = var8 / 2.0F;
         float var11 = DrawUtils.Matrix.lastProjMat.m00();
         int var12 = target.hurtTime;
         float var13 = (float)Math.sin((double)var12 * (Math.PI / 10));
         int var14 = ColorUtils.getColor(255, 100, 100, 255);
         float var15 = (float)(Math.tan(Math.toRadians((double)(this.fov.getValue() - 15.0F))) * (double)(var7 / 2.0F) * (double)var11);
         float var16 = var15 * 2.0F;
         float var17 = var9 - var15;
         float var18 = var10 - var15;
         boolean var19 = target != null;
         short var20 = 255;
         int var21 = ColorUtils.overCol(ColorUtils.multAlpha(ColorUtils.getColor(255), 255.0F), var14, var13);
         DrawUtils.Shape.outline(var17, var18, var16, var16, 1.0F, ColorUtils.replAlpha(var21, 0.1F), var15);
      }
   }

   @PriorityAnnotation
   public void onCubeTick(CooldownTickEvent var1) {
      if (this.typeiiliilliliiliil.is("Куб")) {
         this.updateCubeFragments();
         LivingEntity var2 = this.cubeTrackedTarget;
         if (var2 != null) {
            boolean var3 = var2.isRemoved() || var2.getHealth() <= 0.0F || var2.isDeadOrDying();
            if (var3) {
               if (!this.cubeShattered && this.cubeLastCenter != null) {
                  this.shatterCube();
               }

               this.cubeShattered = true;
               this.cubeTrackedTarget = null;
               this.cubePrevHurtTime = 0;
            } else {
               int var4 = var2.hurtTime;
               if (var4 > this.cubePrevHurtTime) {
                  int var5 = 1 + this.cubeRandom.nextInt(3);
                  int var6 = this.cubeRandom.nextInt(2);
                  float var7 = this.cubeRandom.nextBoolean() ? 1.0F : -1.0F;
                  float var8 = this.cubeRandom.nextBoolean() ? 1.0F : -1.0F;
                  this.cubeTargetY += var7 * 90.0F * (float)var5;
                  this.cubeTargetX += var8 * 90.0F * (float)var6;
                  this.cubeHitFlash = 1.0F;
               }

               this.cubePrevHurtTime = var4;
            }
         }
      }
   }

   public void resetCubeState() {
      this.cubeRotationY = 0.0F;
      this.cubeRotationX = 0.0F;
      this.cubeTargetY = 0.0F;
      this.cubeTargetX = 0.0F;
      this.cubeHitFlash = 0.0F;
      this.cubePrevHurtTime = 0;
      this.cubeLastUpdate = System.currentTimeMillis();
      this.cubeTrackedTarget = null;
      this.cubeLastCenter = null;
      this.cubeLastHalf = 0.6F;
      this.cubeLastFeetY = 0.0;
      this.cubeShattered = false;
      this.cubeFragments.clear();
      this.cubeMatrix = null;
   }

   private float[][] buildCubeArms(float var1) {
      float var2 = var1 * 0.46F;
      float var3 = var1 - var2;
      float[][] var4 = new float[24][];
      int var5 = 0;

      for (byte var6 = -1; var6 <= 1; var6 += 2) {
         for (byte var7 = -1; var7 <= 1; var7 += 2) {
            for (byte var8 = -1; var8 <= 1; var8 += 2) {
               float var9 = (float)var6 * var1;
               float var10 = (float)var7 * var1;
               float var11 = (float)var8 * var1;
               var4[var5++] = new float[]{var9, var10, var11, (float)var6 * var3, var10, var11};
               var4[var5++] = new float[]{var9, var10, var11, var9, (float)var7 * var3, var11};
               var4[var5++] = new float[]{var9, var10, var11, var9, var10, (float)var8 * var3};
            }
         }
      }

      return var4;
   }

   public void renderTargetCube(WorldRenderEvent var1, LivingEntity var2, float var3, StagedImmediateRenderer var4) {
      Vec3 var5 = mc.gameRenderer.mainCamera().position();
      Vec3 var6 = var2.getPosition(var1.getTickDelta());
      float var7 = var2.getBbHeight();
      float var8 = var2.getBbWidth();
      if (var2.isAlive()) {
         if (this.cubeTrackedTarget != var2) {
            this.cubePrevHurtTime = var2.hurtTime;
         }

         this.cubeTrackedTarget = var2;
         this.cubeShattered = false;
      }

      float var9 = (float)EasingFunctions.SINE_IN_OUT.ease((double)Mth.clamp(var3, 0.0F, 1.0F));
      if (!(var9 <= 0.001F)) {
         float var10 = (var8 * 0.5F + 0.08F) * this.cubeSize.getValue() * (0.55F + 0.45F * var9);
         Vec3 var11 = var6.add(0.0, (double)var7 * 0.5, 0.0);
         this.cubeLastCenter = var11;
         this.cubeLastHalf = var10;
         this.cubeLastFeetY = var6.y;
         long var12 = System.currentTimeMillis();
         float var14 = Mth.clamp((float)(var12 - this.cubeLastUpdate) / 1000.0F, 0.0F, 0.1F);
         this.cubeLastUpdate = var12;
         float var15 = 1.0F - (float)Math.exp((double)(-(6.0F + this.cubeRotateSpeed.getValue() * 3.0F) * var14));
         this.cubeRotationY = this.cubeRotationY + (this.cubeTargetY - this.cubeRotationY) * var15;
         this.cubeRotationX = this.cubeRotationX + (this.cubeTargetX - this.cubeRotationX) * var15;
         if (Math.abs(this.cubeTargetY - this.cubeRotationY) < 0.05F) {
            this.cubeRotationY = this.cubeTargetY;
         }

         if (Math.abs(this.cubeTargetX - this.cubeRotationX) < 0.05F) {
            this.cubeRotationX = this.cubeTargetX;
         }

         this.cubeHitFlash = Math.max(0.0F, this.cubeHitFlash - var14 * 2.2F);
         int var16 = this.getCubeEspColor();
         int var17 = var16;
         if (this.cubeColorOnHit.getValue() && this.cubeHitFlash > 0.0F) {
            var17 = this.blendCubeColor(var16, ColorUtils.getColor(255, 25, 25, 255), this.cubeHitFlash);
         }

         var17 = this.multiplyCubeAlpha(this.replaceCubeAlpha(var17, 190), var9);
         Quaternionf var18 = new Quaternionf()
            .rotateY((float)Math.toRadians((double)this.cubeRotationY))
            .rotateX((float)Math.toRadians((double)this.cubeRotationX));
         float var19 = this.getCubeDistanceScale(var5, var11.x, var11.y, var11.z) * this.cubeThickness.getValue() * 0.5F;
         VertexConsumer var20 = var4.getBuffer(CUBE_LAYER);
         double var21 = var11.x - var5.x;
         double var23 = var11.y - var5.y;
         double var25 = var11.z - var5.z;
         this.cubeMatrix = var1.getMatrixStack().last().pose();

         for (float[] var30 : this.buildCubeArms(var10)) {
            this.drawCubeEdgeBar(var20, var18, var21, var23, var25, var30, var19, var17);
         }

         for (byte var32 = -1; var32 <= 1; var32 += 2) {
            for (byte var33 = -1; var33 <= 1; var33 += 2) {
               for (byte var34 = -1; var34 <= 1; var34 += 2) {
                  this.drawCornerCube(var20, var18, var21, var23, var25, (float)var32 * var10, (float)var33 * var10, (float)var34 * var10, var19, var17);
               }
            }
         }

         var4.endBatch(CUBE_LAYER);
         if (this.cubeGlow.getValue()) {
            this.renderCubeGlow(var1, var18, var21, var23, var25, var10, var19, var16, var9, var4);
         }
      }
   }

   private void renderCubeGlow(
      WorldRenderEvent var1,
      Quaternionf var2,
      double var3,
      double var5,
      double var7,
      float var9,
      float var10,
      int var11,
      float var12,
      StagedImmediateRenderer var13
   ) {
      RenderType var14 = TargetESP.ROMB_ESP.apply(Identifier.fromNamespaceAndPath("client", "textures/visuals/particles_2.png"));
      VertexConsumer var15 = var13.getBuffer(var14);
      PoseStack var16 = var1.getMatrixStack();
      Quaternionf var17 = mc.gameRenderer.mainCamera().rotation();
      int var18 = this.multiplyCubeAlpha(this.replaceCubeAlpha(var11, 55), 0.45F * var12);
      float var19 = var10 * 5.0F;

      for (float[] var23 : this.buildCubeArms(var9)) {
         for (int var24 = 0; var24 <= 2; var24++) {
            float var25 = (float)var24 * 0.5F;
            float var26 = var23[0] + (var23[3] - var23[0]) * var25;
            float var27 = var23[1] + (var23[4] - var23[1]) * var25;
            float var28 = var23[2] + (var23[5] - var23[2]) * var25;
            Vector3f var29 = var2.transform(new Vector3f(var26, var27, var28));
            this.drawCubeGlowSprite(var15, var16, var17, var3 + (double)var29.x, var5 + (double)var29.y, var7 + (double)var29.z, var19, var18);
         }
      }

      for (byte var30 = -1; var30 <= 1; var30 += 2) {
         for (byte var31 = -1; var31 <= 1; var31 += 2) {
            for (byte var32 = -1; var32 <= 1; var32 += 2) {
               Vector3f var33 = var2.transform(new Vector3f((float)var30 * var9, (float)var31 * var9, (float)var32 * var9));
               this.drawCubeGlowSprite(var15, var16, var17, var3 + (double)var33.x, var5 + (double)var33.y, var7 + (double)var33.z, var19 * 1.2F, var18);
            }
         }
      }

      var13.endBatch(var14);
   }

   private void drawCubeGlowSprite(VertexConsumer var1, PoseStack var2, Quaternionf var3, double var4, double var6, double var8, float var10, int var11) {
      if ((var11 >> 24 & 0xFF) > 0) {
         var2.pushPose();
         var2.translate(var4, var6, var8);
         var2.rotate(var3);
         Matrix4f var12 = var2.last().pose();
         this.cubeGlowVertex(var1, var12, -var10, -var10, 0.0F, 0.0F, 1.0F, var11);
         this.cubeGlowVertex(var1, var12, var10, -var10, 0.0F, 1.0F, 1.0F, var11);
         this.cubeGlowVertex(var1, var12, var10, var10, 0.0F, 1.0F, 0.0F, var11);
         this.cubeGlowVertex(var1, var12, -var10, var10, 0.0F, 0.0F, 0.0F, var11);
         var2.popPose();
      }
   }

   private void cubeGlowVertex(VertexConsumer var1, Matrix4f var2, float var3, float var4, float var5, float var6, float var7, int var8) {
      var1.addVertex(var2, var3, var4, var5)
         .setColor(var8)
         .setUv(var6, var7)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(15728880)
         .setNormal(0.0F, 0.0F, 1.0F);
   }

   private void drawCornerCube(
      VertexConsumer var1, Quaternionf var2, double var3, double var5, double var7, float var9, float var10, float var11, float var12, int var13
   ) {
      if ((var13 >> 24 & 0xFF) > 0) {
         Vector3f var14 = this.cubeLocalToRelative(var2, var3, var5, var7, new Vector3f(var9 - var12, var10 - var12, var11 - var12));
         Vector3f var15 = this.cubeLocalToRelative(var2, var3, var5, var7, new Vector3f(var9 + var12, var10 - var12, var11 - var12));
         Vector3f var16 = this.cubeLocalToRelative(var2, var3, var5, var7, new Vector3f(var9 + var12, var10 + var12, var11 - var12));
         Vector3f var17 = this.cubeLocalToRelative(var2, var3, var5, var7, new Vector3f(var9 - var12, var10 + var12, var11 - var12));
         Vector3f var18 = this.cubeLocalToRelative(var2, var3, var5, var7, new Vector3f(var9 - var12, var10 - var12, var11 + var12));
         Vector3f var19 = this.cubeLocalToRelative(var2, var3, var5, var7, new Vector3f(var9 + var12, var10 - var12, var11 + var12));
         Vector3f var20 = this.cubeLocalToRelative(var2, var3, var5, var7, new Vector3f(var9 + var12, var10 + var12, var11 + var12));
         Vector3f var21 = this.cubeLocalToRelative(var2, var3, var5, var7, new Vector3f(var9 - var12, var10 + var12, var11 + var12));
         this.faceCubeQuad(var1, this.cubeMatrix, var14, var15, var16, var17, var13);
         this.faceCubeQuad(var1, this.cubeMatrix, var18, var21, var20, var19, var13);
         this.faceCubeQuad(var1, this.cubeMatrix, var14, var18, var19, var15, var13);
         this.faceCubeQuad(var1, this.cubeMatrix, var17, var16, var20, var21, var13);
         this.faceCubeQuad(var1, this.cubeMatrix, var14, var17, var21, var18, var13);
         this.faceCubeQuad(var1, this.cubeMatrix, var15, var19, var20, var16, var13);
      }
   }

   private void drawCubeEdgeBar(VertexConsumer var1, Quaternionf var2, double var3, double var5, double var7, float[] var9, float var10, int var11) {
      if ((var11 >> 24 & 0xFF) > 0) {
         Vector3f var12 = new Vector3f(var9[0], var9[1], var9[2]);
         Vector3f var13 = new Vector3f(var9[3], var9[4], var9[5]);
         Vector3f var14 = new Vector3f(var13).sub(var12);
         Vector3f var15;
         Vector3f var16;
         if (Math.abs(var14.x) > 1.0E-5F) {
            var15 = new Vector3f(0.0F, var10, 0.0F);
            var16 = new Vector3f(0.0F, 0.0F, var10);
         } else if (Math.abs(var14.y) > 1.0E-5F) {
            var15 = new Vector3f(var10, 0.0F, 0.0F);
            var16 = new Vector3f(0.0F, 0.0F, var10);
         } else {
            var15 = new Vector3f(var10, 0.0F, 0.0F);
            var16 = new Vector3f(0.0F, var10, 0.0F);
         }

         Vector3f var17 = this.cubeLocalToRelative(var2, var3, var5, var7, new Vector3f(var12).sub(var15).sub(var16));
         Vector3f var18 = this.cubeLocalToRelative(var2, var3, var5, var7, new Vector3f(var12).add(var15).sub(var16));
         Vector3f var19 = this.cubeLocalToRelative(var2, var3, var5, var7, new Vector3f(var12).add(var15).add(var16));
         Vector3f var20 = this.cubeLocalToRelative(var2, var3, var5, var7, new Vector3f(var12).sub(var15).add(var16));
         Vector3f var21 = this.cubeLocalToRelative(var2, var3, var5, var7, new Vector3f(var13).sub(var15).sub(var16));
         Vector3f var22 = this.cubeLocalToRelative(var2, var3, var5, var7, new Vector3f(var13).add(var15).sub(var16));
         Vector3f var23 = this.cubeLocalToRelative(var2, var3, var5, var7, new Vector3f(var13).add(var15).add(var16));
         Vector3f var24 = this.cubeLocalToRelative(var2, var3, var5, var7, new Vector3f(var13).sub(var15).add(var16));
         this.emitCubeBox(var1, var17, var18, var19, var20, var21, var22, var23, var24, var11);
      }
   }

   private Vector3f cubeLocalToRelative(Quaternionf var1, double var2, double var4, double var6, Vector3f var8) {
      var1.transform(var8);
      var8.add((float)var2, (float)var4, (float)var6);
      return var8;
   }

   private void emitCubeBox(
      VertexConsumer var1, Vector3f var2, Vector3f var3, Vector3f var4, Vector3f var5, Vector3f var6, Vector3f var7, Vector3f var8, Vector3f var9, int var10
   ) {
      this.faceCubeQuad(var1, this.cubeMatrix, var2, var6, var7, var3, var10);
      this.faceCubeQuad(var1, this.cubeMatrix, var3, var7, var8, var4, var10);
      this.faceCubeQuad(var1, this.cubeMatrix, var4, var8, var9, var5, var10);
      this.faceCubeQuad(var1, this.cubeMatrix, var5, var9, var6, var2, var10);
   }

   private void faceCubeQuad(VertexConsumer var1, Matrix4f var2, Vector3f var3, Vector3f var4, Vector3f var5, Vector3f var6, int var7) {
      var1.addVertex(var2, var3.x, var3.y, var3.z).setColor(var7);
      var1.addVertex(var2, var4.x, var4.y, var4.z).setColor(var7);
      var1.addVertex(var2, var5.x, var5.y, var5.z).setColor(var7);
      var1.addVertex(var2, var6.x, var6.y, var6.z).setColor(var7);
   }

   private void shatterCube() {
      float var1 = this.cubeLastHalf;
      Vec3 var2 = this.cubeLastCenter;
      Quaternionf var3 = new Quaternionf()
         .rotateY((float)Math.toRadians((double)this.cubeRotationY))
         .rotateX((float)Math.toRadians((double)this.cubeRotationX));
      double var4 = this.cubeLastFeetY + 0.05;

      for (float[] var9 : this.buildCubeArms(var1)) {
         Vector3f var10 = var3.transform(new Vector3f(var9[0], var9[1], var9[2]));
         Vector3f var11 = var3.transform(new Vector3f(var9[3], var9[4], var9[5]));
         Vec3 var12 = var2.add((double)var10.x, (double)var10.y, (double)var10.z);
         Vec3 var13 = var2.add((double)var11.x, (double)var11.y, (double)var11.z);
         Vec3 var14 = var12.add(var13).scale(0.5);
         Vector3f var15 = new Vector3f(
            (float)(var13.x - var14.x), (float)(var13.y - var14.y), (float)(var13.z - var14.z)
         );
         Vec3 var16 = var14.subtract(var2);
         if (var16.lengthSqr() < 1.0E-6) {
            var16 = new Vec3(this.cubeRandom.nextDouble() - 0.5, 0.0, this.cubeRandom.nextDouble() - 0.5);
         }

         var16 = var16.normalize();
         double var17 = 0.12 + this.cubeRandom.nextDouble() * 0.14;
         Vec3 var19 = var16.scale(var17)
            .add((this.cubeRandom.nextDouble() - 0.5) * 0.06, 0.08 + this.cubeRandom.nextDouble() * 0.16, (this.cubeRandom.nextDouble() - 0.5) * 0.06);
         Vector3f var20 = new Vector3f(this.cubeRandom.nextFloat() - 0.5F, this.cubeRandom.nextFloat() - 0.5F, this.cubeRandom.nextFloat() - 0.5F);
         if (var20.lengthSquared() < 1.0E-6F) {
            var20.set(0.0F, 1.0F, 0.0F);
         }

         var20.normalize();
         float var21 = 0.12F + this.cubeRandom.nextFloat() * 0.28F;
         int var22 = 50 + this.cubeRandom.nextInt(30);
         this.cubeFragments
            .add(new AttackAura.MoluchClient(var14, var15, var19, var20, var21, var4, var22));
      }
   }

   private void updateCubeFragments() {
      Iterator var1 = this.cubeFragments.iterator();

      while (var1.hasNext()) {
         AttackAura.MoluchClient var2 = (AttackAura.MoluchClient)var1.next();
         var2.previousCenter = var2.center;
         var2.previousOffset = new Vector3f(var2.offset);
         var2.center = var2.center.add(var2.velocity);
         var2.velocity = new Vec3(var2.velocity.x * 0.98, var2.velocity.y - 0.028, var2.velocity.z * 0.98);
         if (var2.center.y <= var2.groundY && var2.velocity.y < 0.0) {
            var2.center = new Vec3(var2.center.x, var2.groundY, var2.center.z);
            var2.velocity = new Vec3(var2.velocity.x * 0.55, -var2.velocity.y * 0.38, var2.velocity.z * 0.55);
            var2.angularSpeed *= 0.6F;
         }

         Quaternionf var3 = new Quaternionf().fromAxisAngleRad(var2.axis.x, var2.axis.y, var2.axis.z, var2.angularSpeed);
         var2.offset = var3.transform(new Vector3f(var2.offset));
         var2.age++;
         if (var2.age >= var2.maxAge) {
            var1.remove();
         }
      }
   }

   public void renderTargetCubeFragments(WorldRenderEvent var1, StagedImmediateRenderer var2) {
      if (!this.cubeFragments.isEmpty()) {
         Vec3 var3 = mc.gameRenderer.mainCamera().position();
         int var4 = this.getCubeEspColor();
         VertexConsumer var5 = var2.getBuffer(CUBE_LAYER);
         this.cubeMatrix = var1.getMatrixStack().last().pose();
         float var6 = var1.getTickDelta();

         for (AttackAura.MoluchClient var8 : this.cubeFragments) {
            float var9 = 1.0F - (float)var8.age / (float)Math.max(1, var8.maxAge);
            float var10 = var9 > 0.3F ? 1.0F : Math.max(0.0F, var9 / 0.3F);
            if (!(var10 <= 0.0F)) {
               Vec3 var11 = new Vec3(
                  Mth.lerp((double)var6, var8.previousCenter.x, var8.center.x),
                  Mth.lerp((double)var6, var8.previousCenter.y, var8.center.y),
                  Mth.lerp((double)var6, var8.previousCenter.z, var8.center.z)
               );
               Vector3f var12 = new Vector3f(var8.previousOffset).lerp(var8.offset, var6);
               double var13 = var11.x - var3.x;
               double var15 = var11.y - var3.y;
               double var17 = var11.z - var3.z;
               float var19 = this.getCubeDistanceScale(var3, var11.x, var11.y, var11.z) * this.cubeThickness.getValue() * 0.5F;
               int var20 = this.multiplyCubeAlpha(this.replaceCubeAlpha(var4, 255), var10);
               this.drawCubeFragmentBar(
                  var5,
                  (float)(var13 - (double)var12.x),
                  (float)(var15 - (double)var12.y),
                  (float)(var17 - (double)var12.z),
                  (float)(var13 + (double)var12.x),
                  (float)(var15 + (double)var12.y),
                  (float)(var17 + (double)var12.z),
                  var19,
                  var20
               );
            }
         }

         var2.endBatch(CUBE_LAYER);
      }
   }

   private void drawCubeFragmentBar(VertexConsumer var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, int var9) {
      if ((var9 >> 24 & 0xFF) > 0) {
         Vector3f var10 = new Vector3f(var2, var3, var4);
         Vector3f var11 = new Vector3f(var5, var6, var7);
         Vector3f var12 = new Vector3f(var11).sub(var10);
         if (!(var12.lengthSquared() < 1.0E-10F)) {
            var12.normalize();
            Vector3f var13 = Math.abs(var12.y) < 0.99F ? new Vector3f(0.0F, 1.0F, 0.0F) : new Vector3f(1.0F, 0.0F, 0.0F);
            Vector3f var14 = new Vector3f();
            var12.cross(var13, var14).normalize().mul(var8);
            Vector3f var15 = new Vector3f();
            var12.cross(var14, var15).normalize().mul(var8);
            Vector3f var16 = new Vector3f(var10).sub(var14).sub(var15);
            Vector3f var17 = new Vector3f(var10).add(var14).sub(var15);
            Vector3f var18 = new Vector3f(var10).add(var14).add(var15);
            Vector3f var19 = new Vector3f(var10).sub(var14).add(var15);
            Vector3f var20 = new Vector3f(var11).sub(var14).sub(var15);
            Vector3f var21 = new Vector3f(var11).add(var14).sub(var15);
            Vector3f var22 = new Vector3f(var11).add(var14).add(var15);
            Vector3f var23 = new Vector3f(var11).sub(var14).add(var15);
            this.emitCubeBox(var1, var16, var17, var18, var19, var20, var21, var22, var23, var9);
         }
      }
   }

   private float getCubeDistanceScale(Vec3 var1, double var2, double var4, double var6) {
      double var8 = var2 - var1.x;
      double var10 = var4 - var1.y;
      double var12 = var6 - var1.z;
      double var14 = Math.sqrt(var8 * var8 + var10 * var10 + var12 * var12);
      return (float)Math.max(0.1, var14 * 0.007);
   }

   private int getCubeEspColor() {
      int var1 = ColorUtils.getClientColor1(1);
      if ((var1 >> 24 & 0xFF) == 0) {
         var1 |= -16777216;
      }

      return var1;
   }

   private int multiplyCubeAlpha(int var1, float var2) {
      int var3 = Mth.clamp((int)((float)(var1 >> 24 & 0xFF) * var2), 0, 255);
      return var3 << 24 | var1 & 16777215;
   }

   private int replaceCubeAlpha(int var1, int var2) {
      return Mth.clamp(var2, 0, 255) << 24 | var1 & 16777215;
   }

   private int blendCubeColor(int var1, int var2, float var3) {
      float var4 = Mth.clamp(var3, 0.0F, 1.0F);
      int var5 = var1 >> 16 & 0xFF;
      int var6 = var1 >> 8 & 0xFF;
      int var7 = var1 & 0xFF;
      int var8 = var1 >> 24 & 0xFF;
      int var9 = var2 >> 16 & 0xFF;
      int var10 = var2 >> 8 & 0xFF;
      int var11 = var2 & 0xFF;
      int var12 = var2 >> 24 & 0xFF;
      int var13 = (int)((float)var5 + (float)(var9 - var5) * var4);
      int var14 = (int)((float)var6 + (float)(var10 - var6) * var4);
      int var15 = (int)((float)var7 + (float)(var11 - var7) * var4);
      int var16 = (int)((float)var8 + (float)(var12 - var8) * var4);
      return var16 << 24 | var13 << 16 | var14 << 8 | var15;
   }

   private static void drawGradientQuad(VertexConsumer var0, Matrix4f var1, int var2, int var3, int var4, int var5, int var6) {
      var0.addVertex(var1, -0.5F, -0.5F, 0.0F)
         .setColor(ColorUtils.replAlpha(var2, var6))
         .setUv(0.0F, 1.0F)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(15728880)
         .setNormal(0.0F, 0.0F, 1.0F);
      var0.addVertex(var1, 0.5F, -0.5F, 0.0F)
         .setColor(ColorUtils.replAlpha(var3, var6))
         .setUv(1.0F, 1.0F)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(15728880)
         .setNormal(0.0F, 0.0F, 1.0F);
      var0.addVertex(var1, 0.5F, 0.5F, 0.0F)
         .setColor(ColorUtils.replAlpha(var4, var6))
         .setUv(1.0F, 0.0F)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(15728880)
         .setNormal(0.0F, 0.0F, 1.0F);
      var0.addVertex(var1, -0.5F, 0.5F, 0.0F)
         .setColor(ColorUtils.replAlpha(var5, var6))
         .setUv(0.0F, 0.0F)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(15728880)
         .setNormal(0.0F, 0.0F, 1.0F);
   }

   public void renderTargetEffects(WorldRenderEvent var1, LivingEntity var2) {
      if (mc.player != null && mc.level != null) {
         boolean var3 = this.typeiiliilliliiliil.is("Духи")
            || this.typeiiliilliliiliil.is("Молнии")
            || this.typeiiliilliliiliil.is("Бублик")
            || this.typeiiliilliliiliil.is("Скан модели")
            || this.isEnergyTargetMode();
         if (var3) {
            this.alpha.update();
            this.alpha.run(var2 != null && var2.isAlive() ? 1.0 : 0.0, 0.15F, EasingFunctions.SINE_OUT);
            float var4 = this.alpha.get();
            if (!(var4 <= 0.001F) && var2 != null) {
               this.targetRenderAllocator.clear();
               StagedImmediateRenderer var5 = this.targetRenderAllocator;
               this.renderGhosts(var1, var5, var2, var4);
               this.renderBublik(var1, var5, var2, var4);
               this.renderLightning(var1, var5, var2, var4);
               this.renderModelScan(var1, var5, var2, var4);
               this.renderEnergyGlow(var1, var5, var2, var4);
               this.renderCrystalRing(var1, var5, var2, var4);
               this.renderRing(var1, var5, var2, var4);
               this.renderCubes(var1, var5, var2, var4);
               var5.endBatch();
            }
         }
      }
   }

   private void renderModelScan(WorldRenderEvent var1, StagedImmediateRenderer var2, LivingEntity var3, float var4) {
      if (this.typeiiliilliliiliil.is("Скан модели")) {
         Vec3 var5 = var3.getPosition(var1.getTickDelta());
         Vec3 var6 = mc.gameRenderer.mainCamera().position();
         float var7 = var3.getBbHeight();
         float var8 = var3.getBbWidth() / 0.6F;
         double var9 = (double)System.currentTimeMillis() * 3.5E-4 * (double)this.scanSpeed.getValue().floatValue() % 2.0;
         float var11 = (float)(1.0 - Math.abs(var9 - 1.0));
         float var12 = 0.04F + var11 * Math.max(0.08F, var7 - 0.08F);
         float var13 = var7 / 1.8F;
         float var14 = Mth.clamp((float)Math.sin((double)var3.hurtTime * Math.PI / 10.0), 0.0F, 1.0F);
         int var15 = ColorUtils.overCol(ColorUtils.fade((int)(var11 * 360.0F)), ColorUtils.getColor(255, 95, 115, 255), var14);
         float var16 = 0.055F + this.scanGlow.getValue() * 0.045F;
         float[][] var17 = new float[][]{
            {-0.25F, 0.25F, 1.5F, 1.8F},
            {-0.25F, 0.25F, 0.75F, 1.5F},
            {-0.5F, -0.25F, 0.75F, 1.5F},
            {0.25F, 0.5F, 0.75F, 1.5F},
            {-0.24F, -0.02F, 0.0F, 0.75F},
            {0.02F, 0.24F, 0.0F, 0.75F}
         };
         float var18 = var3.walkAnimation.position(var1.getTickDelta());
         float var19 = Math.min(var3.walkAnimation.speed(), 1.0F);
         float var20 = Mth.cos((double)(var18 * 0.6662F)) * 2.0F * var19 * 0.5F;
         float var21 = Mth.cos((double)(var18 * 0.6662F + (float) Math.PI)) * 2.0F * var19 * 0.5F;
         float var22 = Mth.cos((double)(var18 * 0.6662F + (float) Math.PI)) * 1.4F * var19;
         float var23 = Mth.cos((double)(var18 * 0.6662F)) * 1.4F * var19;
         float var24 = var3.getVisualRotationYInDegrees();
         float var25 = Mth.clamp(Mth.wrapDegrees(var3.getYHeadRot() - var24), -75.0F, 75.0F);
         float[] var26 = new float[]{var3.getViewXRot(var1.getTickDelta()), 0.0F, var21, var20, var23, var22};
         float[] var27 = new float[]{var25, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F};
         PoseStack var28 = var1.getMatrixStack();

         for (int var29 = 0; var29 < var17.length; var29++) {
            float[] var30 = var17[var29];
            float var31 = var26[var29];
            float var32 = var27[var29];
            float var33 = 1.0F + Math.abs((float)Math.sin(Math.toRadians((double)var31))) * 0.08F;
            float var34 = var30[2] * var13 / var33;
            float var35 = var30[3] * var13 * var33;
            float var36 = var12 < var34 ? var34 - var12 : (var12 > var35 ? var12 - var35 : 0.0F);
            if (!(var36 > var16)) {
               float var37 = 1.0F - var36 / var16;
               float var38 = 1.0F + Math.abs((float)Math.sin(Math.toRadians((double)var32))) * 0.12F;
               float var39 = var30[0] * var13 * var8 * var38;
               float var40 = var30[1] * var13 * var8 * var38;
               float var41 = (var30[2] >= 1.5F ? 0.25F : 0.14F) * var13 * var8;
               int var42 = Math.max(5, (int)((var40 - var39) / 0.035F));

               for (int var43 = 0; var43 <= var42; var43++) {
                  float var44 = var39 + (var40 - var39) * (float)var43 / (float)var42;
                  this.renderGlowSprite(
                     var28, var2, var5, var6, (double)var44, (double)var12, (double)var41, 0.115F * this.scanGlow.getValue(), var15, var4 * var37
                  );
                  this.renderGlowSprite(
                     var28, var2, var5, var6, (double)var44, (double)var12, (double)(-var41), 0.115F * this.scanGlow.getValue(), var15, var4 * var37
                  );
               }

               this.renderGlowSprite(var28, var2, var5, var6, (double)var39, (double)var12, 0.0, 0.13F * this.scanGlow.getValue(), var15, var4 * var37);
               this.renderGlowSprite(var28, var2, var5, var6, (double)var40, (double)var12, 0.0, 0.13F * this.scanGlow.getValue(), var15, var4 * var37);
            }
         }
      }
   }

   private void renderGlowSprite(
      PoseStack var1, StagedImmediateRenderer var2, Vec3 var3, Vec3 var4, double var5, double var7, double var9, float var11, int var12, float var13
   ) {
      if (!(var13 <= 0.001F)) {
         var1.pushPose();
         var1.translate(var3.x - var4.x + var5, var3.y - var4.y + var7, var3.z - var4.z + var9);
         this.renderGlowSpriteContent(var1, var2, var11, var12, var13);
         var1.popPose();
      }
   }

   private void renderLocalGlowSprite(PoseStack var1, StagedImmediateRenderer var2, double var3, double var5, double var7, float var9, int var10, float var11) {
      if (!(var11 <= 0.001F)) {
         var1.pushPose();
         var1.translate(var3, var5, var7);
         this.renderGlowSpriteContent(var1, var2, var9, var10, var11);
         var1.popPose();
      }
   }

   private void renderGlowSpriteContent(PoseStack var1, StagedImmediateRenderer var2, float var3, int var4, float var5) {
      var1.rotate(mc.gameRenderer.mainCamera().rotation());
      var1.scale(var3 * 2.8F, var3 * 2.8F, var3 * 2.8F);
      drawGradientQuad(
         var2.getBuffer(ROMB_ESP.apply(Identifier.fromNamespaceAndPath("client", "textures/visuals/particles_2.png"))),
         var1.last().pose(),
         var4,
         var4,
         var4,
         var4,
         (int)(115.0F * var5)
      );
      var1.scale(0.32F, 0.32F, 0.32F);
      drawGradientQuad(
         var2.getBuffer(ROMB_ESP.apply(Identifier.fromNamespaceAndPath("client", "textures/visuals/particles_3.png"))),
         var1.last().pose(),
         var4,
         var4,
         var4,
         var4,
         (int)(245.0F * var5)
      );
   }

   private void renderEnergyGlow(WorldRenderEvent var1, StagedImmediateRenderer var2, LivingEntity var3, float var4) {
      if (this.isEnergyTargetMode()) {
         PoseStack var5 = var1.getMatrixStack();
         Vec3 var6 = var3.getPosition(var1.getTickDelta());
         Vec3 var7 = mc.gameRenderer.mainCamera().position();
         float var8 = var3.getBbHeight();
         float var9 = var3.getBbWidth();
         float var10 = this.energySize.getValue();
         double var11 = (double)System.currentTimeMillis() * 0.001 * (double)this.energySpeed.getValue().floatValue();
         float var13 = Mth.clamp((float)Math.sin((double)var3.hurtTime * Math.PI / 10.0), 0.0F, 1.0F);
         int var14 = this.typeiiliilliliiliil.is("Нимб") ? 72 : 64;
         if (!this.typeiiliilliliiliil.is("Кристалл")) {
            for (int var15 = 0; var15 < var14; var15++) {
               float var16 = (float)var15 / (float)var14;
               double var19;
               double var21;
               double var23;
               if (this.typeiiliilliliiliil.is("ДНК")) {
                  int var25 = var15 & 1;
                  float var26 = (float)(var15 / 2) / (float)(var14 / 2 - 1);
                  double var17 = var11 * 1.8 + (double)(var26 * (float) (Math.PI * 2)) * 2.0 + (double)var25 * Math.PI;
                  double var27 = (double)((var9 * 0.62F + 0.12F) * var10);
                  var19 = Math.cos(var17) * var27;
                  var21 = 0.1 + (double)(var26 * (var8 - 0.2F));
                  var23 = Math.sin(var17) * var27;
               } else if (this.typeiiliilliliiliil.is("Руны")) {
                  double var30 = (double)(var16 * (float) (Math.PI * 2)) - var11;
                  double var33 = (double)((var9 + 0.32F) * var10);
                  var19 = Math.cos(var30) * var33;
                  var21 = (double)(var8 * 0.52F) + Math.sin(var30 * 3.0 + var11) * 0.09;
                  var23 = Math.sin(var30) * var33;
               } else if (this.typeiiliilliliiliil.is("Пульсар")) {
                  double var31 = (double)(var16 * (float) (Math.PI * 2)) * 2.0 + var11 * 1.4;
                  double var34 = 1.0 + Math.sin(var11 * 3.0) * 0.12;
                  double var38 = (double)((var9 + 0.38F) * var10) * var34;
                  var19 = Math.cos(var31) * var38;
                  var21 = (double)(var8 * 0.5F) + Math.sin(var31 * 1.5) * (double)var8 * 0.38F;
                  var23 = Math.sin(var31) * var38;
               } else {
                  double var32 = (double)(var16 * (float) (Math.PI * 2)) + var11 * 0.8;
                  double var35 = (double)((var9 + 0.36F) * var10);
                  var19 = Math.cos(var32) * var35;
                  var21 = (double)var8 + 0.16 + Math.sin(var32 * 2.0 + var11) * 0.025;
                  var23 = Math.sin(var32) * var35;
               }

               int var36 = ColorUtils.fade((int)(var16 * 360.0F));
               int var37 = ColorUtils.getColor(255, 95, 115, 255);
               int var39 = ColorUtils.overCol(var36, var37, var13);
               float var28 = 0.9F + 0.18F * (float)Math.sin(var11 * 3.0 + (double)var15 * 0.7);
               float var29 = 0.13F * var10 * var28 * var4;
               var5.pushPose();
               var5.translate(
                  var6.x - var7.x + var19, var6.y - var7.y + var21, var6.z - var7.z + var23
               );
               var5.rotate(mc.gameRenderer.mainCamera().rotation());
               var5.scale(var29 * 3.2F, var29 * 3.2F, var29 * 3.2F);
               drawGradientQuad(
                  var2.getBuffer(ROMB_ESP.apply(Identifier.fromNamespaceAndPath("client", "textures/visuals/particles_2.png"))),
                  var5.last().pose(),
                  var39,
                  var39,
                  var39,
                  var39,
                  (int)(100.0F * var4)
               );
               var5.scale(0.34F, 0.34F, 0.34F);
               drawGradientQuad(
                  var2.getBuffer(ROMB_ESP.apply(Identifier.fromNamespaceAndPath("client", "textures/visuals/particles_3.png"))),
                  var5.last().pose(),
                  var39,
                  var39,
                  var39,
                  var39,
                  (int)(235.0F * var4)
               );
               var5.popPose();
            }
         }
      }
   }

   private void renderCrystalRing(WorldRenderEvent var1, StagedImmediateRenderer var2, LivingEntity var3, float var4) {
      if (this.typeiiliilliliiliil.is("Кристалл")) {
         PoseStack var5 = var1.getMatrixStack();
         Vec3 var6 = var3.getPosition(var1.getTickDelta());
         Vec3 var7 = mc.gameRenderer.mainCamera().position();
         float var8 = var3.getBbWidth() * 1.5F * this.energySize.getValue();
         float var9 = 1.25F - 0.5F * var4;
         float var10 = (float)(System.currentTimeMillis() % 360000L) / 2.5F;
         float var11 = Mth.clamp((float)Math.sin((double)var3.hurtTime * Math.PI / 20.0), 0.0F, 1.0F);
         int var12 = ColorUtils.overCol(ColorUtils.fade((int)var10), ColorUtils.getColor(255, 80, 90, 255), var11);
         int var13 = ColorUtils.overCol(ColorUtils.fade(((int)var10 + 120) % 360), ColorUtils.getColor(255, 60, 70, 255), var11);

         for (byte var14 = 0; var14 < 360; var14 += 20) {
            float var15 = (float)Math.toRadians((double)((float)var14 + var10 * 0.3F));
            float var16 = (float)Math.sin((double)var15) * var8 * var9;
            float var17 = (float)Math.cos((double)var15) * var8 * var9;
            float var18 = 0.1F + var3.getBbHeight() * Math.abs((float)Math.sin((double)var14));
            Vec3 var19 = var6.add((double)var16, (double)var18, (double)var17);
            var5.pushPose();
            var5.translate(var19.x - var7.x, var19.y - var7.y, var19.z - var7.z);
            var5.pushPose();
            var5.rotate(mc.gameRenderer.mainCamera().rotation());
            float var20 = (0.42F + 0.5F * var11) * this.energySize.getValue() * (0.9F + 0.12F * (float)Math.sin((double)(var10 * 2.2F + (float)var14)));
            var5.scale(var20, var20, var20);
            drawGradientQuad(
               var2.getBuffer(ROMB_ESP.apply(Identifier.fromNamespaceAndPath("client", "textures/visuals/particles_2.png"))),
               var5.last().pose(),
               var13,
               var13,
               var13,
               var13,
               (int)(95.0F * var4)
            );
            var5.popPose();
            Vector3f var21 = new Vector3f(
                  (float)(var6.x - var19.x),
                  (float)(var6.y + (double)(var3.getBbHeight() * 0.5F) - var19.y),
                  (float)(var6.z - var19.z)
               )
               .normalize();
            var5.rotate(new Quaternionf().rotationTo(new Vector3f(0.0F, 1.0F, 0.0F), var21));
            float var22 = 0.1F * this.energySize.getValue() * (1.0F + 0.25F * var11);
            var5.scale(var22, var22, var22);
            this.drawCrystalVertices(var5.last().pose(), var2.getBuffer(RING_FILL_LAYER), var12, (int)(255.0F * var4));
            var5.popPose();
         }
      }
   }

   private void drawCrystalVertices(Matrix4f var1, VertexConsumer var2, int var3, int var4) {
      int var5 = var3 >> 16 & 0xFF;
      int var6 = var3 >> 8 & 0xFF;
      int var7 = var3 & 0xFF;
      int[][] var8 = new int[][]{{0, 4, 2}, {0, 3, 4}, {0, 5, 3}, {0, 2, 5}, {1, 2, 4}, {1, 4, 3}, {1, 3, 5}, {1, 5, 2}};
      float[][] var9 = new float[][]{{0.0F, 1.5F, 0.0F}, {0.0F, -1.5F, 0.0F}, {1.0F, 0.0F, 0.0F}, {-1.0F, 0.0F, 0.0F}, {0.0F, 0.0F, 1.0F}, {0.0F, 0.0F, -1.0F}};
      float[] var10 = new float[]{1.0F, 0.8F, 0.6F, 0.9F, 0.7F, 0.5F, 0.4F, 0.6F};

      for (int var11 = 0; var11 < var8.length; var11++) {
         int var12 = ColorUtils.replAlpha(
            ColorUtils.getColor(
               Math.min(255, (int)((float)var5 * var10[var11])),
               Math.min(255, (int)((float)var6 * var10[var11])),
               Math.min(255, (int)((float)var7 * var10[var11]))
            ),
            var4
         );

         for (int var16 : var8[var11]) {
            var2.addVertex(var1, var9[var16][0], var9[var16][1], var9[var16][2]).setColor(var12);
         }
      }
   }

   private void renderImage(WorldRenderEvent var1, StagedImmediateRenderer var2, LivingEntity var3, float var4) {
      if (this.typeiiliilliliiliil.is("Картинка")) {
         int var5 = var3.hurtTime;
         float var6 = (float)Math.sin((double)var5 * (Math.PI / 20));
         this.alpha_2.update();
         this.alpha_2.run((double)var6, 0.15F, EasingFunctions.SINE_OUT);
         int var7 = ColorUtils.getColor(185, 80, 80, (int)(255.0F * var4));
         int var8 = ColorUtils.overCol(ColorUtils.multAlpha(ColorUtils.fade(0), var4), var7, this.alpha_2.get());
         int var9 = ColorUtils.overCol(ColorUtils.multAlpha(ColorUtils.fade(90), var4), var7, this.alpha_2.get());
         int var10 = ColorUtils.overCol(ColorUtils.multAlpha(ColorUtils.fade(180), var4), var7, this.alpha_2.get());
         int var11 = ColorUtils.overCol(ColorUtils.multAlpha(ColorUtils.fade(360), var4), var7, this.alpha_2.get());
         PoseStack var12 = var1.getMatrixStack();
         Vec3 var13 = var3.getPosition(var1.getTickDelta());
         Vec3 var14 = mc.gameRenderer.mainCamera().position();
         String var16 = this.typeImages.getValue();

         Identifier var15 = switch (var16) {
            case "2" -> Identifier.fromNamespaceAndPath("client", "textures/visuals/particles_1.png");
            case "3" -> Identifier.fromNamespaceAndPath("client", "textures/visuals/particles_3.png");
            case "4" -> Identifier.fromNamespaceAndPath("client", "textures/visuals/particles_4.png");
            default -> Identifier.fromNamespaceAndPath("client", "textures/visuals/marker.png");
         };
         VertexConsumer var19 = var2.getBuffer(ROMB_ESP.apply(var15));
         var12.pushPose();
         var12.translate(
            var13.x - var14.x,
            var13.y - var14.y + (double)(var3.getBbHeight() / 1.75F),
            var13.z - var14.z
         );
         var12.rotate(Axis.YP.rotationDegrees(-mc.gameRenderer.mainCamera().yRot()));
         var12.rotate(Axis.XP.rotationDegrees(mc.gameRenderer.mainCamera().xRot()));
         float var20 = (float)((Math.sin((double)System.currentTimeMillis() / this.imageSpeed.getValue().doubleValue()) + 1.0) / 2.0) * 720.0F;
         var12.rotate(Axis.ZP.rotationDegrees(var20));
         float var18 = this.imageSize.getValue() - this.imageSize.getValue() * 0.4F * this.alpha_2.get() + 0.8F - 0.8F * var4;
         var12.scale(var18, var18, 1.0F);
         drawGradientQuad(var19, var12.last().pose(), var8, var9, var10, var11, (int)(255.0F * var4));
         var12.popPose();
      }
   }

   private void renderGhosts(WorldRenderEvent var1, StagedImmediateRenderer var2, LivingEntity var3, float var4) {
      if (this.typeiiliilliliiliil.is("Духи")) {
         long var5 = System.currentTimeMillis();
         if (this.currentTimeSpirits == 0L) {
            this.currentTimeSpirits = var5;
         }

         long var7 = var5 - this.currentTimeSpirits;
         if (var7 > 0L) {
            this.animationNurik = this.animationNurik + (float)(5L * var7) / (float)this.ghostSpeed.getValue().longValue();
         }

         this.currentTimeSpirits = var5;
         int var9 = var3.hurtTime;
         float var10 = (float)Math.sin((double)var9 * (Math.PI / 20));
         int var11 = ColorUtils.getColor(255, 100, 100, (int)(255.0F * var4));
         int var12 = ColorUtils.overCol(ColorUtils.multAlpha(ColorUtils.fade(0), var4), var11, var10);
         int var13 = ColorUtils.overCol(ColorUtils.multAlpha(ColorUtils.fade(90), var4), var11, var10);
         int var14 = ColorUtils.overCol(ColorUtils.multAlpha(ColorUtils.fade(180), var4), var11, var10);
         int var15 = ColorUtils.overCol(ColorUtils.multAlpha(ColorUtils.fade(360), var4), var11, var10);
         PoseStack var16 = var1.getMatrixStack();
         Vec3 var17 = var3.getPosition(var1.getTickDelta());
         Vec3 var18 = mc.gameRenderer.mainCamera().position();
         float var19 = var3.getBbWidth() * 0.5F + 0.45F;
         String var20 = this.typeGhost.getValue();
         double var21 = Math.max(1.0, this.ghostSpeed.getValue().doubleValue());
         if (var20.equals("Обычный")) {
            for (byte var23 = 0; var23 < 9; var23 += 3) {
               for (int var24 = 0; var24 < 12; var24++) {
                  float var25 = this.animationNurik + (float)var24 * 0.1F;
                  int var26 = (int)Math.pow((double)var23, 2.0);
                  double var27 = 0.75 * Math.sin((double)(var25 + (float)var26));
                  double var29 = 0.5 + 0.3 * Math.sin((double)(this.animationNurik + (float)var24 * 0.2F)) + 0.2 * (double)var23;
                  double var31 = 0.75 * Math.cos((double)(var25 - (float)var26));
                  float var33 = (0.22F + (float)var24 * 0.018F) * var4;
                  this.renderGhostParticle(var16, var2, var17, var18, var27, var29, var31, var33, var12, var13, var14, var15, var4);
               }
            }
         } else if (var20.equals("Новый")) {
            for (int var34 = 0; var34 < 36; var34++) {
               double var38 = (double)var5 / var21 * 2.0 + (double)((float)var34 * (float) (Math.PI * 2)) / 18.0;
               float var43 = (float)var34 / 35.0F;
               this.renderGhostParticle(
                  var16,
                  var2,
                  var17,
                  var18,
                  Math.cos(var38) * (double)var19,
                  (double)(var43 * var3.getBbHeight()),
                  Math.sin(var38) * (double)var19,
                  0.105F,
                  var12,
                  var13,
                  var14,
                  var15,
                  var4 * (0.35F + 0.65F * (1.0F - var43))
               );
            }
         } else if (var20.equals("Старый")) {
            for (int var35 = 0; var35 < 28; var35++) {
               double var39 = (double)var5 / var21 * 2.8 + (double)((float)var35 * (float) (Math.PI * 2)) / 28.0;
               float var44 = 0.5F + 0.5F * (float)Math.sin(var39 * 2.0);
               this.renderGhostParticle(
                  var16,
                  var2,
                  var17,
                  var18,
                  Math.cos(var39) * (double)(var19 + 0.12F * var44),
                  (double)(var3.getBbHeight() * (0.25F + 0.5F * var44)),
                  Math.sin(var39) * (double)(var19 + 0.12F * var44),
                  0.13F,
                  var12,
                  var13,
                  var14,
                  var15,
                  var4 * (0.4F + 0.6F * var44)
               );
            }
         } else if (var20.equals("Орбита")) {
            for (int var36 = 0; var36 < 16; var36++) {
               double var40 = (double)var5 / var21 * 2.2 + (double)((float)var36 * (float) (Math.PI * 2)) / 16.0;
               this.renderGhostParticle(
                  var16,
                  var2,
                  var17,
                  var18,
                  Math.cos(var40) * (double)var19,
                  (double)(var3.getBbHeight() * 0.58F + (float)Math.sin(var40 * 2.0) * 0.14F),
                  Math.sin(var40) * (double)var19,
                  0.18F,
                  var12,
                  var13,
                  var14,
                  var15,
                  var4
               );
            }
         } else {
            for (int var37 = 0; var37 < 42; var37++) {
               float var41 = (float)var37 / 41.0F;
               double var42 = (double)var5 / var21 * 2.4 + (double)(var41 * (float) (Math.PI * 2)) * 2.5;
               this.renderGhostParticle(
                  var16,
                  var2,
                  var17,
                  var18,
                  Math.cos(var42) * (double)var19,
                  (double)(var41 * (var3.getBbHeight() + 0.35F)),
                  Math.sin(var42) * (double)var19,
                  0.11F,
                  var12,
                  var13,
                  var14,
                  var15,
                  var4 * (0.25F + 0.75F * (1.0F - var41))
               );
            }
         }
      }
   }

   private void renderGhostParticle(
      PoseStack var1,
      StagedImmediateRenderer var2,
      Vec3 var3,
      Vec3 var4,
      double var5,
      double var7,
      double var9,
      float var11,
      int var12,
      int var13,
      int var14,
      int var15,
      float var16
   ) {
      if (!(var16 <= 0.001F)) {
         var1.pushPose();
         var1.translate(var3.x - var4.x + var5, var3.y - var4.y + var7, var3.z - var4.z + var9);
         var1.rotate(Axis.YP.rotationDegrees(-mc.gameRenderer.mainCamera().yRot()));
         var1.rotate(Axis.XP.rotationDegrees(mc.gameRenderer.mainCamera().xRot()));
         float var17 = 2.2F + this.ghostGlowOff.getValue() * 3.0F;
         var1.scale(var11 * var17, var11 * var17, var11 * var17);
         drawGradientQuad(
            var2.getBuffer(ROMB_ESP.apply(Identifier.fromNamespaceAndPath("client", "textures/visuals/particles_2.png"))),
            var1.last().pose(),
            var12,
            var13,
            var14,
            var15,
            (int)(140.0F * var16 * (0.35F + this.ghostGlowSize.getValue()))
         );
         float var18 = 1.0F / var17;
         var1.scale(var18, var18, var18);
         Matrix4f var19 = var1.last().pose();
         drawGradientQuad(
            var2.getBuffer(ROMB_ESP.apply(Identifier.fromNamespaceAndPath("client", "textures/visuals/particles_3.png"))),
            var19,
            var12,
            var13,
            var14,
            var15,
            (int)(255.0F * var16)
         );
         var1.scale(0.45F, 0.45F, 0.45F);
         drawGradientQuad(
            var2.getBuffer(ROMB_ESP.apply(Identifier.fromNamespaceAndPath("client", "textures/visuals/particles_2.png"))),
            var1.last().pose(),
            var12,
            var13,
            var14,
            var15,
            (int)(120.0F * var16)
         );
         var1.popPose();
      }
   }

   private void renderBublik(WorldRenderEvent var1, StagedImmediateRenderer var2, LivingEntity var3, float var4) {
      if (this.typeiiliilliliiliil.is("Бублик")) {
         int var5 = var3.hurtTime;
         float var6 = (float)Math.sin((double)var5 * (Math.PI / 20));
         int var7 = ColorUtils.getColor(255, 100, 100, (int)(255.0F * var4));
         int var8 = ColorUtils.overCol(ColorUtils.multAlpha(ColorUtils.fade(0), var4), var7, var6);
         int var9 = ColorUtils.overCol(ColorUtils.multAlpha(ColorUtils.fade(90), var4), var7, var6);
         int var10 = ColorUtils.overCol(ColorUtils.multAlpha(ColorUtils.fade(180), var4), var7, var6);
         int var11 = ColorUtils.overCol(ColorUtils.multAlpha(ColorUtils.fade(360), var4), var7, var6);
         double var12 = this.bublikSpeed.getValue().doubleValue();
         double var14 = (double)System.currentTimeMillis() % var12;
         boolean var16 = var14 > var12 / 2.0;
         double var17 = var14 / (var12 / 2.0);
         var17 = var16 ? var17 - 1.0 : 1.0 - var17;
         double var19 = var17 < 0.5 ? 2.0 * var17 * var17 : 1.0 - Math.pow(-2.0 * var17 + 2.0, 2.0) / 2.0;
         float var21 = var3.getBbHeight();
         float var22 = 0.12F + (float)var19 * Math.max(0.2F, var21 - 0.24F);
         float var23 = var16 ? -1.0F : 1.0F;
         double var24 = (double)System.currentTimeMillis() / (this.bublikSpeed.getValue().doubleValue() * 0.55);
         float var26 = var3.getBbWidth() - 0.15F;
         int var27 = Math.max(1, (int)(144.0F * var4));
         PoseStack var28 = var1.getMatrixStack();
         Vec3 var29 = var3.getPosition(var1.getTickDelta());
         Vec3 var30 = mc.gameRenderer.mainCamera().position();

         for (int var31 = 2; var31 >= 0; var31--) {
            float var32 = var4 * (1.0F - (float)var31 * 0.28F);
            float var33 = var22 + var23 * (float)var31 * 0.075F;
            float var34 = var26 + (float)var31 * 0.025F;

            for (int var35 = 0; var35 < var27; var35++) {
               float var36 = (float)var35 / (float)var27;
               double var37 = (double)(var36 * (float) (Math.PI * 2)) + var24 + (double)var31 * 0.18;
               double var39 = Math.cos(var37) * (double)var34;
               double var41 = Math.sin(var37) * (double)var34;
               float var43 = (0.2F + (float)var31 * 0.018F) * this.bublikSize.getValue();
               if (var31 == 0) {
                  var28.pushPose();
                  var28.translate(
                     var29.x - var30.x + var39,
                     var29.y - var30.y + (double)var33,
                     var29.z - var30.z + var41
                  );
                  var28.rotate(Axis.YP.rotationDegrees(-mc.gameRenderer.mainCamera().yRot()));
                  var28.rotate(Axis.XP.rotationDegrees(mc.gameRenderer.mainCamera().xRot()));
                  var28.rotate(Axis.ZP.rotationDegrees((float)Math.toDegrees(-var37) + (float)(var24 * 80.0)));
                  var28.scale(var43 * 1.25F, var43 * 1.25F, var43);
                  drawGradientQuad(
                     var2.getBuffer(ROMB_ESP.apply(Identifier.fromNamespaceAndPath("client", "textures/visuals/particles_3.png"))),
                     var28.last().pose(),
                     var8,
                     var9,
                     var10,
                     var11,
                     (int)((float)(var31 == 0 ? 255 : 105) * var32)
                  );
                  var28.popPose();
               }
            }
         }
      }
   }

   private void renderLightning(WorldRenderEvent var1, StagedImmediateRenderer var2, LivingEntity var3, float var4) {
      if (this.typeiiliilliliiliil.is("Молнии")) {
         long var5 = System.currentTimeMillis();
         if (var5 - this.lastLightningSpawn >= 42L && this.lightningBolts.size() < 16) {
            this.lightningBolts.add(this.spawnLightningBolt(var3, var5));
            if (this.lightningRandom.nextBoolean() && this.lightningBolts.size() < 16) {
               this.lightningBolts.add(this.spawnLightningBolt(var3, var5));
            }

            this.lastLightningSpawn = var5;
         }

         this.lightningBolts.removeIf(var2x -> var5 - var2x.spawnTime > var2x.lifetime);
         if (!this.lightningBolts.isEmpty()) {
            float var7 = Mth.clamp((float)Math.sin((double)var3.hurtTime * Math.PI / 20.0), 0.0F, 1.0F);
            int var8 = ColorUtils.overCol(
               ColorUtils.multBright(ColorUtils.fade(1), 0.7F), ColorUtils.getColor(255, 100, 100, 255), var7
            );
            int var9 = ColorUtils.overCol(
               ColorUtils.getColor(255, 255, 255, 255), ColorUtils.getColor(255, 55, 55, 255), var7 * 0.9F
            );
            PoseStack var10 = var1.getMatrixStack();
            Vec3 var11 = var3.getPosition(var1.getTickDelta());
            Vec3 var12 = mc.gameRenderer.mainCamera().position();
            var10.pushPose();
            var10.translate(var11.x - var12.x, var11.y - var12.y, var11.z - var12.z);
            Matrix4f var13 = var10.last().pose();

            for (AttackAura.iiliilliliilliliilliliillilliililliililiililli var15 : this.lightningBolts) {
               float var16 = (float)(var5 - var15.spawnTime) / (float)var15.lifetime;
               float var17 = Mth.clamp(1.0F - var16, 0.0F, 1.0F) * var4;
               int var18 = ColorUtils.replAlpha(var8, (int)(160.0F * var17));
               int var19 = ColorUtils.replAlpha(var9, (int)(255.0F * var17));

               for (int var20 = 0; var20 < var15.points.size() - 1; var20++) {
                  Vec3 var21 = var15.points.get(var20);
                  Vec3 var22 = var15.points.get(var20 + 1);
                  Vec3 var23 = var21.add(var22).scale(0.5);
                  float var24 = 0.055F + (float)var21.distanceTo(var22) * 0.2F;
                  this.renderLocalGlowSprite(var10, var2, var23.x, var23.y, var23.z, var24, var8, var17 * 0.85F);
                  VertexConsumer var25 = var2.getBuffer(RING_LINE_LAYER);
                  var25.addVertex(var13, (float)var21.x, (float)var21.y, (float)var21.z).setColor(var18);
                  var25.addVertex(var13, (float)var22.x, (float)var22.y, (float)var22.z).setColor(var18);
                  var25.addVertex(var13, (float)var21.x, (float)var21.y, (float)var21.z).setColor(var19);
                  var25.addVertex(var13, (float)var22.x, (float)var22.y, (float)var22.z).setColor(var19);
               }
            }

            var10.popPose();
         }
      }
   }

   private AttackAura.iiliilliliilliliilliliillilliililliililiililli spawnLightningBolt(LivingEntity var1, long var2) {
      double var4 = (double)var1.getBbWidth() * 0.5 + 0.04;
      double var6 = this.lightningRandom.nextDouble() * (float) (Math.PI * 2);
      Vec3 var8 = new Vec3(Math.cos(var6) * var4, this.lightningRandom.nextDouble() * (double)var1.getBbHeight(), Math.sin(var6) * var4);
      Vec3 var9 = new Vec3(this.lightningRandom.nextDouble() - 0.5, this.lightningRandom.nextDouble() - 0.5, this.lightningRandom.nextDouble() - 0.5)
         .normalize();
      Vec3 var10 = var8.add(var9.scale(0.25 + this.lightningRandom.nextDouble() * 0.3));
      AttackAura.iiliilliliilliliilliliillilliililliililiililli var11 = new AttackAura.iiliilliliilliliilliliillilliililliililiililli();
      var11.points = this.lightningPath(var8, var10, 4, 0.12);
      var11.spawnTime = var2;
      var11.lifetime = 130L + (long)this.lightningRandom.nextInt(140);
      return var11;
   }

   private List<Vec3> lightningPath(Vec3 var1, Vec3 var2, int var3, double var4) {
      if (var3 <= 0) {
         return new ArrayList<>(List.of(var1, var2));
      } else {
         Vec3 var6 = var2.subtract(var1);
         Vec3 var7 = var1.add(var6.scale(0.5));
         Vec3 var8 = var6.cross(Math.abs(var6.y) < 0.9 ? new Vec3(0.0, 1.0, 0.0) : new Vec3(1.0, 0.0, 0.0)).normalize();
         var7 = var7.add(var8.scale((this.lightningRandom.nextDouble() - 0.5) * 2.0 * var4));
         List var9 = this.lightningPath(var1, var7, var3 - 1, var4 * 0.5);
         List var10 = this.lightningPath(var7, var2, var3 - 1, var4 * 0.5);
         var9.remove(var9.size() - 1);
         var9.addAll(var10);
         return var9;
      }
   }

   private void renderRing(WorldRenderEvent var1, StagedImmediateRenderer var2, LivingEntity var3, float var4) {
      if (this.typeiiliilliliiliil.is("Кольцо")) {
         int var5 = var3.hurtTime;
         float var6 = (float)Math.sin((double)var5 * (Math.PI / 10));
         int var7 = ColorUtils.getColor(255, 100, 100, (int)(255.0F * var4));
         double var8 = this.ringSpeed.getValue().doubleValue();
         double var10 = (double)System.currentTimeMillis() % var8;
         boolean var12 = var10 > var8 / 2.0;
         double var13 = var10 / (var8 / 2.0);
         var13 = var12 ? var13 - 1.0 : 1.0 - var13;
         double var15 = var13 < 0.5 ? 2.0 * var13 * var13 : 1.0 - Math.pow(-2.0 * var13 + 2.0, 2.0) / 2.0;
         float var17 = var3.getBbHeight();
         double var18 = (double)var17 / 1.7 * (var15 > 0.5 ? 1.0 - var15 : var15) * (double)(var12 ? -1 : 1) / 0.7;
         PoseStack var20 = var1.getMatrixStack();
         Vec3 var21 = var3.getPosition(var1.getTickDelta());
         Vec3 var22 = mc.gameRenderer.mainCamera().position();
         var20.pushPose();
         var20.translate(var21.x - var22.x, var21.y - var22.y, var21.z - var22.z);
         Matrix4f var23 = var20.last().pose();
         float var24 = var3.getBbWidth() - 0.1F + 0.35F - 0.35F * var4;
         float var25 = (float)((double)var17 * var15);
         float var26 = (float)((double)var17 * var15 + var18);
         VertexConsumer var27 = var2.getBuffer(RING_FILL_LAYER);

         for (int var28 = 0; var28 < 360; var28++) {
            float var29 = (float)Math.toRadians((double)var28);
            float var30 = (float)Math.toRadians((double)(var28 + 1));
            int var31 = ColorUtils.overCol(ColorUtils.multAlpha(ColorUtils.fade(var28), var4), var7, var6);
            int var32 = ColorUtils.overCol(ColorUtils.multAlpha(ColorUtils.fade(var28), var4), var7, var6);
            float var33 = (float)(Math.cos((double)var29) * (double)var24);
            float var34 = (float)(Math.sin((double)var29) * (double)var24);
            float var35 = (float)(Math.cos((double)var30) * (double)var24);
            float var36 = (float)(Math.sin((double)var30) * (double)var24);
            var27.addVertex(var23, var33, var25, var34).setColor(ColorUtils.replAlpha(var31, (int)(120.0F * var4)));
            var27.addVertex(var23, var35, var25, var36).setColor(ColorUtils.replAlpha(var32, (int)(120.0F * var4)));
            var27.addVertex(var23, var35, var26, var36).setColor(ColorUtils.replAlpha(var32, 0));
            var27.addVertex(var23, var33, var26, var34).setColor(ColorUtils.replAlpha(var31, 0));
         }

         VertexConsumer var38 = var2.getBuffer(RING_LINE_LAYER);

         for (int var39 = 0; var39 < 360; var39++) {
            float var40 = (float)Math.toRadians((double)var39);
            float var41 = (float)Math.toRadians((double)(var39 + 1));
            int var42 = ColorUtils.multAlpha(
               ColorUtils.overCol(ColorUtils.multBright(ColorUtils.fade(1), 0.7F), var7, var6), var4
            );
            var38.addVertex(var23, (float)(Math.cos((double)var40) * (double)var24), var25, (float)(Math.sin((double)var40) * (double)var24))
               .setColor(ColorUtils.replAlpha(var42, (int)(150.0F * var4)));
            var38.addVertex(var23, (float)(Math.cos((double)var41) * (double)var24), var25, (float)(Math.sin((double)var41) * (double)var24))
               .setColor(ColorUtils.replAlpha(var42, (int)(150.0F * var4)));
         }

         var20.popPose();
      }
   }

   private void renderCubes(WorldRenderEvent var1, StagedImmediateRenderer var2, LivingEntity var3, float var4) {
      if (this.typeiiliilliliiliil.is("Кубики")) {
         int var5 = var3.hurtTime;
         float var6 = (float)Math.sin((double)var5 * (Math.PI / 10));
         this.alpha_2.update();
         this.alpha_2.run((double)var6, 0.1F, EasingFunctions.SINE_OUT);
         int var7 = ColorUtils.getColor(255, 100, 100, (int)(255.0F * var4));
         int var8 = ColorUtils.overCol(ColorUtils.multAlpha(ColorUtils.fade(1), var4), var7, this.alpha_2.get());
         PoseStack var9 = var1.getMatrixStack();
         Vec3 var10 = mc.gameRenderer.mainCamera().position();
         Vec3 var11 = var3.getPosition(var1.getTickDelta());
         float var12 = (float)(Math.cos((double)System.currentTimeMillis() / 2000.0) * 360.0 + (double)(this.alpha_2.get() * 20.0F));
         byte var13 = 12;
         float var14 = var3.getBbWidth() * 1.5F;
         float var15 = (1.0F - 0.3F * this.alpha_2.get()) * var4;
         Camera var16 = mc.gameRenderer.mainCamera();

         for (byte var17 = 0; var17 < 360; var17 += var13) {
            float var18 = 0.7F;
            float var19 = (float)(Math.sin(Math.toRadians((double)((float)var17 + var12))) * (double)var14 * (double)var18);
            float var20 = (float)(Math.cos(Math.toRadians((double)((float)var17 + var12))) * (double)var14 * (double)var18);
            double var21 = var11.x + (double)var19;
            double var23 = var11.z + (double)var20;
            double var25 = var11.y + (double)var3.getBbHeight() * Math.abs(RenderMathUtils.sin((double)var17));
            Vec3 var27 = new Vec3(var21, var25, var23);
            Vector3f var28 = new Vector3f(
                  (float)(var11.x - var27.x), (float)(var11.y - var27.y), (float)(var11.z - var27.z)
               )
               .normalize();
            var9.pushPose();
            var9.translate(var21 - var10.x, var25 - var10.y, var23 - var10.z);
            if (var17 % 30 < 15) {
               var9.rotate(var16.rotation());
               float var29 = 0.6F * var15;
               var9.scale(var29, var29, var29);
               drawGradientQuad(
                  var2.getBuffer(ROMB_ESP.apply(Identifier.fromNamespaceAndPath("client", "textures/visuals/particles_1.png"))),
                  var9.last().pose(),
                  ColorUtils.multAlpha(var8, 0.3F),
                  ColorUtils.multAlpha(var8, 0.3F),
                  ColorUtils.multAlpha(var8, 0.3F),
                  ColorUtils.multAlpha(var8, 0.3F),
                  (int)(var4 * 0.35F * 255.0F)
               );
            } else {
               var9.rotate(new Quaternionf().rotationTo(new Vector3f(0.0F, 1.0F, 0.0F), var28));
               Matrix4f var33 = var9.last().pose();
               float var30 = 0.06F * var15;
               VertexConsumer var31 = var2.getBuffer(RING_FILL_LAYER);
               this.drawCubeFill(var31, var33, var30, ColorUtils.replAlpha(var8, (int)(var4 * 0.2F * 255.0F)));
               VertexConsumer var32 = var2.getBuffer(RING_LINE_LAYER);
               this.drawCubeOutline(var32, var33, var30, ColorUtils.replAlpha(var8, (int)(var4 * 255.0F)));
            }

            var9.popPose();
         }
      }
   }

   private void drawCubeFill(VertexConsumer var1, Matrix4f var2, float var3, int var4) {
      var1.addVertex(var2, -var3, var3, -var3).setColor(var4);
      var1.addVertex(var2, var3, var3, -var3).setColor(var4);
      var1.addVertex(var2, var3, var3, var3).setColor(var4);
      var1.addVertex(var2, -var3, var3, var3).setColor(var4);
      var1.addVertex(var2, -var3, -var3, var3).setColor(var4);
      var1.addVertex(var2, var3, -var3, var3).setColor(var4);
      var1.addVertex(var2, var3, -var3, -var3).setColor(var4);
      var1.addVertex(var2, -var3, -var3, -var3).setColor(var4);
      var1.addVertex(var2, var3, -var3, -var3).setColor(var4);
      var1.addVertex(var2, var3, -var3, var3).setColor(var4);
      var1.addVertex(var2, var3, var3, var3).setColor(var4);
      var1.addVertex(var2, var3, var3, -var3).setColor(var4);
      var1.addVertex(var2, -var3, -var3, var3).setColor(var4);
      var1.addVertex(var2, -var3, -var3, -var3).setColor(var4);
      var1.addVertex(var2, -var3, var3, -var3).setColor(var4);
      var1.addVertex(var2, -var3, var3, var3).setColor(var4);
      var1.addVertex(var2, -var3, -var3, var3).setColor(var4);
      var1.addVertex(var2, var3, -var3, var3).setColor(var4);
      var1.addVertex(var2, var3, var3, var3).setColor(var4);
      var1.addVertex(var2, -var3, var3, var3).setColor(var4);
      var1.addVertex(var2, var3, -var3, -var3).setColor(var4);
      var1.addVertex(var2, -var3, -var3, -var3).setColor(var4);
      var1.addVertex(var2, -var3, var3, -var3).setColor(var4);
      var1.addVertex(var2, var3, var3, -var3).setColor(var4);
   }

   private void drawCubeOutline(VertexConsumer var1, Matrix4f var2, float var3, int var4) {
      var1.addVertex(var2, -var3, -var3, -var3).setColor(var4);
      var1.addVertex(var2, var3, -var3, -var3).setColor(var4);
      var1.addVertex(var2, var3, -var3, -var3).setColor(var4);
      var1.addVertex(var2, var3, -var3, var3).setColor(var4);
      var1.addVertex(var2, var3, -var3, var3).setColor(var4);
      var1.addVertex(var2, -var3, -var3, var3).setColor(var4);
      var1.addVertex(var2, -var3, -var3, var3).setColor(var4);
      var1.addVertex(var2, -var3, -var3, -var3).setColor(var4);
      var1.addVertex(var2, -var3, var3, -var3).setColor(var4);
      var1.addVertex(var2, var3, var3, -var3).setColor(var4);
      var1.addVertex(var2, var3, var3, -var3).setColor(var4);
      var1.addVertex(var2, var3, var3, var3).setColor(var4);
      var1.addVertex(var2, var3, var3, var3).setColor(var4);
      var1.addVertex(var2, -var3, var3, var3).setColor(var4);
      var1.addVertex(var2, -var3, var3, var3).setColor(var4);
      var1.addVertex(var2, -var3, var3, -var3).setColor(var4);
      var1.addVertex(var2, -var3, -var3, -var3).setColor(var4);
      var1.addVertex(var2, -var3, var3, -var3).setColor(var4);
      var1.addVertex(var2, var3, -var3, -var3).setColor(var4);
      var1.addVertex(var2, var3, var3, -var3).setColor(var4);
      var1.addVertex(var2, var3, -var3, var3).setColor(var4);
      var1.addVertex(var2, var3, var3, var3).setColor(var4);
      var1.addVertex(var2, -var3, -var3, var3).setColor(var4);
      var1.addVertex(var2, -var3, var3, var3).setColor(var4);
   }

   @Environment(EnvType.CLIENT)
   static class iiliilliliilliliilliliillilliililliililiililli {
      List<Vec3> points;
      long spawnTime;
      long lifetime;
   }

   @Environment(EnvType.CLIENT)
   static class MoluchClient {
      Vec3 previousCenter;
      Vec3 center;
      Vector3f previousOffset;
      Vector3f offset;
      Vec3 velocity;
      final Vector3f axis;
      float angularSpeed;
      final double groundY;
      final int maxAge;
      int age;

      MoluchClient(Vec3 var1, Vector3f var2, Vec3 var3, Vector3f var4, float var5, double var6, int var8) {
         this.previousCenter = var1;
         this.center = var1;
         this.previousOffset = new Vector3f(var2);
         this.offset = var2;
         this.velocity = var3;
         this.axis = var4;
         this.angularSpeed = var5;
         this.groundY = var6;
         this.maxAge = var8;
      }
   }
}

