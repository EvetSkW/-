package ru.white.module.impl.render;

import ru.white.MoluchClient;
import ru.white.manager.event_impl.CooldownTickEvent;
import ru.white.manager.event_impl.EmptyBaseEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.preview.ModulePreview;
import ru.white.module.api.preview.PreviewContext;
import ru.white.module.api.preview.PreviewSettings;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.FloatSetting;
import ru.white.module.api.settings.impl.ButtonSetting;
import ru.white.module.api.settings.impl.ColorSetting;
import ru.white.module.api.settings.impl.ModeSetting;
import ru.white.utils.render.ESPGlowRenderer;
import ru.white.utils.render.GlowEspRenderer;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.InputStream;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;

@ModuleInfoAnnotation(
   name = "Shader ESP",
   category = ModuleCategory.RENDER,
   desc = "Шейдерный ESP с ореолом свечения для сущностей"
)
@Environment(EnvType.CLIENT)
public class ShaderESP extends Module implements ModulePreview {
   private static ShaderESP instance;
   private static final Identifier TOTEM_TEXTURE = Identifier.fromNamespaceAndPath("minecraft", "textures/item/totem_of_undying.png");
   private static final long AUTO_COLOR_REFRESH_MS = 1000L;
   public ButtonSetting previewButton = PreviewSettings.button(this);
   public BoolSetting localPlayer = new BoolSetting(this, "Локальный игрок", true);
   public BoolSetting players = new BoolSetting(this, "Игроки", true);
   public BoolSetting ignoreNaked = new BoolSetting(this, "Игнорировать голых", false)
      .setVisible(() -> this.players.getValue());
   public BoolSetting mobs = new BoolSetting(this, "Мобы", true);
   public BoolSetting totems = new BoolSetting(this, "Тотемы", false);
   public ModeSetting typeColor = new ModeSetting(this, "Режим цвета", "Авто", "Свой");
   public ColorSetting tintColor = new ColorSetting(this, "Цвет", -52395).setVisible(() -> this.typeColor.is("Свой"));
   public FloatSetting saturation = new FloatSetting(this, "Насыщенность", 1.15F, 0.0F, 2.0F, 0.05F);
   public FloatSetting opacity = new FloatSetting(this, "Прозрачность", 1.0F, 0.05F, 1.0F, 0.01F);
   public BoolSetting friendColor = new BoolSetting(this, "Цвет друзей", true);
   public ColorSetting friendTint = new ColorSetting(this, "Цвет друга", -11141291).setVisible(() -> this.friendColor.getValue());
   public BoolSetting glow = new BoolSetting(this, "Свечение", true);
   public FloatSetting glowRadius = new FloatSetting(
         this, "Радиус свечения", 0.55F, 0.0F, 1.0F, 0.01F
      )
      .setVisible(() -> this.glow.getValue());
   public FloatSetting glowStrength = new FloatSetting(this, "Сила свечения", 1.6F, 0.0F, 4.0F, 0.05F)
      .setVisible(() -> this.glow.getValue());
   public FloatSetting glowFalloff = new FloatSetting(this, "Спад свечения", 1.1F, 0.2F, 4.0F, 0.05F)
      .setVisible(() -> this.glow.getValue());
   public BoolSetting fill = new BoolSetting(this, "Заливка", true);
   public FloatSetting fillOpacity = new FloatSetting(
         this, "Плотность заливки", 0.45F, 0.0F, 1.5F, 0.01F
      )
      .setVisible(() -> this.fill.getValue());
   public FloatSetting innerGlow = new FloatSetting(
         this, "Внутреннее свечение", 0.6F, 0.0F, 2.0F, 0.05F
      )
      .setVisible(() -> this.fill.getValue());
   public BoolSetting outline = new BoolSetting(this, "Обводка", true);
   public ModeSetting outlineMode = new ModeSetting(this, "Тип обводки", "Снаружи", "Внутри", "Обе")
      .setVisible(() -> this.outline.getValue());
   public FloatSetting outlineWidth = new FloatSetting(this, "Ширина обводки", 2.0F, 1.0F, 5.0F, 1.0F)
      .setVisible(() -> this.outline.getValue());
   public FloatSetting outlineStrength = new FloatSetting(
         this, "Яркость обводки", 1.8F, 0.0F, 3.0F, 0.05F
      )
      .setVisible(() -> this.outline.getValue());
   public FloatSetting outlineWhite = new FloatSetting(
         this, "Белизна обводки", 0.45F, 0.0F, 1.0F, 0.01F
      )
      .setVisible(() -> this.outline.getValue());
   public BoolSetting pulse = new BoolSetting(this, "Пульсация", false);
   public FloatSetting pulseSpeed = new FloatSetting(
         this, "Скорость пульсации", 1.0F, 0.1F, 5.0F, 0.1F
      )
      .setVisible(() -> this.pulse.getValue());
   public FloatSetting pulseAmount = new FloatSetting(this, "Сила пульсации", 0.3F, 0.0F, 1.0F, 0.05F)
      .setVisible(() -> this.pulse.getValue());
   public BoolSetting shimmer = new BoolSetting(this, "Шиммер", false);
   public FloatSetting shimmerWidth = new FloatSetting(
         this, "Ширина шиммера", 0.04F, 0.01F, 0.15F, 0.01F
      )
      .setVisible(() -> this.shimmer.getValue());
   public FloatSetting shimmerPeriod = new FloatSetting(
         this, "Период шиммера", 5.0F, 1.0F, 15.0F, 0.5F
      )
      .setVisible(() -> this.shimmer.getValue());
   public FloatSetting shimmerBrightness = new FloatSetting(
         this, "Яркость шиммера", 0.8F, 0.0F, 2.0F, 0.05F
      )
      .setVisible(() -> this.shimmer.getValue());
   private final PreviewSettings previewSettings = PreviewSettings.withoutInterval(this, 4.0F, 0.0F);
   private static final Set<Entity> allTargets = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
   public RenderTarget customFboReference;
   private int automaticTotemColor = -12138128;
   private long nextAutoColorRefresh;
   private Entity previewDummy;

   public ShaderESP() {
      instance = this;
   }

   public static ShaderESP getInstance() {
      return instance;
   }

   public static boolean isEspTarget(Entity var0) {
      ShaderESP var1 = getInstance();
      return var1 != null && var0 == mc.player && mc.options.getCameraType().isFirstPerson() ? false : allTargets.contains(var0);
   }

   public static Set<Entity> getAllTargets() {
      return allTargets;
   }

   public static boolean shouldSuppressVanillaOutline(Entity var0) {
      ShaderESP var1 = getInstance();
      if (var1 == null || !var1.isEnabled()) {
         return false;
      } else if (var0 instanceof Player var2) {
         if (!isEspTarget(var0)) {
            return false;
         } else {
            CustomModel var3 = CustomModel.getInstance();
            return var3 != null && var3.isModelActive(var2);
         }
      } else {
         return false;
      }
   }

   public int getColor() {
      if (this.typeColor.is("Авто")) {
         this.updateAutomaticTotemColor();
         return this.automaticTotemColor;
      } else {
         return this.tintColor.getValue();
      }
   }

   private void updateAutomaticTotemColor() {
      long var1 = System.currentTimeMillis();
      if (var1 >= this.nextAutoColorRefresh) {
         this.nextAutoColorRefresh = var1 + 1000L;
         mc.getResourceManager().getResource(TOTEM_TEXTURE).ifPresent(var1x -> {
            try (InputStream var2 = var1x.open()) {
               NativeImage var3 = NativeImage.read(var2);

               try {
                  long var4 = 0L;
                  long var6 = 0L;
                  long var8 = 0L;
                  long var10 = 0L;

                  for (int var12 = 0; var12 < var3.getHeight(); var12++) {
                     for (int var13 = 0; var13 < var3.getWidth(); var13++) {
                        int var14 = var3.getPixel(var13, var12);
                        int var15 = var14 >>> 24;
                        if (var15 >= 16) {
                           int var16 = var14 >> 16 & 0xFF;
                           int var17 = var14 >> 8 & 0xFF;
                           int var18 = var14 & 0xFF;
                           int var19 = Math.max(var16, Math.max(var17, var18)) - Math.min(var16, Math.min(var17, var18));
                           int var20 = var15 * (32 + var19);
                           var4 += (long)var16 * (long)var20;
                           var6 += (long)var17 * (long)var20;
                           var8 += (long)var18 * (long)var20;
                           var10 += (long)var20;
                        }
                     }
                  }

                  if (var10 > 0L) {
                     this.automaticTotemColor = 0xFF000000 | (int)(var4 / var10) << 16 | (int)(var6 / var10) << 8 | (int)(var8 / var10);
                  }
               } catch (Throwable var23) {
                  if (var3 != null) {
                     try {
                        var3.close();
                     } catch (Throwable var22) {
                        var23.addSuppressed(var22);
                     }
                  }

                  throw var23;
               }

               if (var3 != null) {
                  var3.close();
               }
            } catch (Exception var25) {
            }
         });
      }
   }

   @Override
   protected void onEnable() {
      GlowEspRenderer.getInstance().invalidate();
   }

   private void clearOutlineMask() {
      RenderTarget var1 = this.customFboReference;
      if (var1 != null && var1.getColorTexture() != null) {
         RenderSystem.getDevice().createCommandEncoder().clearColorTexture(var1.getColorTexture(), new org.joml.Vector4f(0.0F, 0.0F, 0.0F, 0.0F));
      }
   }

   @Override
   protected void onDisable() {
      allTargets.clear();
      this.clearOutlineMask();
   }

   @PriorityAnnotation
   public void onWorldLoad(EmptyBaseEvent var1) {
      allTargets.clear();
      this.clearOutlineMask();
      if (this.isEnabled()) {
         GlowEspRenderer.getInstance().invalidate();
      }
   }

   @PriorityAnnotation
   public void onTick(CooldownTickEvent var1) {
      allTargets.clear();
      if (mc.level != null && mc.player != null) {
         for (Entity var3 : mc.level.entitiesForRendering()) {
            if (this.shouldTarget(var3)) {
               allTargets.add(var3);
            }
         }

         if (this.previewDummy != null && !this.previewDummy.isRemoved()) {
            allTargets.add(this.previewDummy);
         }
      }
   }

   @Override
   public PreviewSettings previewSettings() {
      return this.previewSettings;
   }

   @Override
   public boolean previewNeedsDummy() {
      return true;
   }

   @Override
   public void previewStart(PreviewContext var1) {
      this.previewDummy = var1.dummy();
   }

   @Override
   public void previewTick(PreviewContext var1) {
      this.previewDummy = var1.dummy();
   }

   @Override
   public void previewSpawn(PreviewContext var1) {
   }

   @Override
   public void previewStop() {
      this.previewDummy = null;
      allTargets.clear();
   }

   public void onRender3D() {
      if (mc.level != null && mc.player != null) {
         if (!allTargets.isEmpty()) {
            RenderTarget var1 = mc.gameRenderer.mainRenderTarget();
            if (var1 != null) {
               RenderTarget var2 = this.customFboReference;
               if (var2 != null && var2.getColorTextureView() != null) {
                  GlowEspRenderer var3 = GlowEspRenderer.getInstance();
                  this.applySettings(var3.params);
                  var3.renderFromFbo(var2, var1.width, var1.height);
               }
            }
         }
      }
   }

   private void applySettings(ESPGlowRenderer.MoluchClient var1) {
      var1.color = this.getColor();
      var1.friendEnabled = this.friendColor.getValue();
      var1.friendColor = -11468936;
      var1.opacity = this.opacity.getValue();
      var1.saturation = this.saturation.getValue();
      var1.glowEnabled = this.glow.getValue();
      var1.glowRadius = this.glowRadius.getValue();
      var1.glowStrength = this.glowStrength.getValue();
      var1.glowFalloff = this.glowFalloff.getValue();
      var1.fillEnabled = this.fill.getValue();
      var1.fillOpacity = this.fillOpacity.getValue();
      var1.innerGlow = this.innerGlow.getValue();
      var1.outlineEnabled = this.outline.getValue();
      var1.outlineMode = this.outlineMode.getIndex();
      var1.outlineWidth = this.outlineWidth.getValue().intValue();
      var1.outlineStrength = this.outlineStrength.getValue();
      var1.outlineWhite = this.outlineWhite.getValue();
      var1.pulseEnabled = this.pulse.getValue();
      var1.pulseSpeed = this.pulseSpeed.getValue();
      var1.pulseAmount = this.pulseAmount.getValue();
      var1.shimmerEnabled = this.shimmer.getValue();
      var1.shimmerWidth = this.shimmerWidth.getValue();
      var1.shimmerPeriodSec = this.shimmerPeriod.getValue();
      var1.shimmerBrightness = this.shimmerBrightness.getValue();
   }

   private boolean shouldTarget(Entity var1) {
      if (var1 instanceof LocalPlayer) {
         return this.localPlayer.getValue();
      } else if (var1 instanceof Player var3) {
         if (var3.getCustomName() != null && var3.getCustomName().getString().startsWith("Ghost_")) {
            return false;
         } else {
            return !this.players.getValue() ? false : !this.ignoreNaked.getValue() || hasArmor(var3);
         }
      } else if (var1 instanceof LivingEntity) {
         return this.mobs.getValue();
      } else {
         return !(var1 instanceof ItemEntity var2) ? false : this.totems.getValue() && var2.getItem().is(Items.TOTEM_OF_UNDYING);
      }
   }

   private static boolean hasArmor(Player var0) {
      return !var0.getItemBySlot(EquipmentSlot.HEAD).isEmpty()
         || !var0.getItemBySlot(EquipmentSlot.CHEST).isEmpty()
         || !var0.getItemBySlot(EquipmentSlot.LEGS).isEmpty()
         || !var0.getItemBySlot(EquipmentSlot.FEET).isEmpty();
   }
}

