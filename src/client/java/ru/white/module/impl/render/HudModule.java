package ru.white.module.impl.render;

import ru.white.MoluchClient;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.FloatSetting;
import ru.white.module.api.settings.HudElementSetting;
import ru.white.module.api.settings.MultiBoolSetting;
import ru.white.module.api.settings.impl.ModeSetting;
import ru.white.theme.ThemeColors;
import ru.white.utils.animation.AnimationEasing;
import ru.white.utils.animation.Animator;
import ru.white.utils.animation.EaseOutQuad;
import ru.white.utils.render.AnimatedGifRenderer;

import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.effect.StatusEffectInstance;
import org.joml.Vector2f;

@ModuleInfoAnnotation(
   name = "Hud",
   desc = "Настройка интерфейса (HUD) клиента",
   category = ModuleCategory.RENDER,
   hidden = true
)
@Environment(EnvType.CLIENT)
public class HudModule extends Module {
   public BoolSetting waterMark = new BoolSetting("Лого клиента", true);
   public BoolSetting cortds = new BoolSetting("Координаты", true);
   public BoolSetting bpstps = new BoolSetting("BPS и TPS", true);
   public BoolSetting porionList = new BoolSetting("Активные эффекты", true);
   public BoolSetting keybindslist = new BoolSetting("Активные клавиши", true);
   public BoolSetting armorHud = new BoolSetting("Armor", true);
   public BoolSetting inventoryHud = new BoolSetting("Inventory", true);
   public MultiBoolSetting elempt = new MultiBoolSetting(
      this, "Отображать", this.waterMark, this.keybindslist, this.porionList, this.bpstps, this.cortds, this.armorHud, this.inventoryHud
   );
   public FloatSetting volume = new FloatSetting(
      this, "Громкость уведомления", 0.5F, 0.1F, 1.0F, 0.1F
   );
   public ModeSetting typeNotify = new ModeSetting(this, "Тип уведомления", "Первый", "Второй", "Третий");
   public Animator withpan = new Animator();
   public HudElementSetting watermark_drag = new HudElementSetting(this, "watermark_draggings");
   public HudElementSetting keybinds_drag = new HudElementSetting(this, "Keybinds_dragings");
   public HudElementSetting potions_drag = new HudElementSetting(this, "Potions_dragings");
   public HudElementSetting clickbinds_drag = new HudElementSetting(this, "ClickBinds_dragings", new Vector2f(8.0F, 100.0F));
   public HudElementSetting arraylist_drag = new HudElementSetting(this, "ArrayList_dragings", new Vector2f(10000.0F, 4.0F));
   public HudElementSetting armor_drag = new HudElementSetting(this, "Armor_dragings", new Vector2f(160.0F, 90.0F));
   public HudElementSetting inventory_drag = new HudElementSetting(this, "Inventory_dragings", new Vector2f(160.0F, 170.0F));
   public HudElementSetting cords_drag = new HudElementSetting(this, "Cords_dragings", new Vector2f(-999.0F, -999.0F));
   public HudElementSetting bps_drag = new HudElementSetting(this, "Bps_dragings", new Vector2f(-999.0F, -999.0F));
   public HudElementSetting tps_drag = new HudElementSetting(this, "Tps_dragings", new Vector2f(-999.0F, -999.0F));
   private float smoothMaxKeyWidth = -1.0F;
   public Animator mainAnim = new Animator();
   public Animator keybindsWidthAnim = new Animator();
   public Animator keybindsMaxKeyWidthAnim = new Animator();
   private final Map<String, HudModule.MoluchClient> displayedEffects = new LinkedHashMap<>();
   AnimationEasing animation = new EaseOutQuad(200, 1.0);
   public MinecraftClient mc = MinecraftClient.getInstance();
   private double prevX;
   private double prevY;
   private double prevZ;
   private long prevTime;
   private float bps;
   private AnimatedGifRenderer testGif;
   private boolean gifLoaded = false;

   public static boolean getShadow() {
      return false;
   }

   public static int getVisualsColor() {
      return ThemeColors.getVisualColor();
   }

   public static int getHudColor() {
      return ThemeColors.getHudColor();
   }

   public static float getAlpha() {
      return ThemeColors.getOpacity() < 0.98F ? ThemeColors.getOpacity() : 0.98F;
   }

   @Environment(EnvType.CLIENT)
   static class MoluchClient {
      String name;
      String duration;
      Animator animation;
      boolean active;
      boolean negative;
      int durationTicks;
      int lvl;
      StatusEffectInstance effectInstance;

      public MoluchClient(String var1, String var2, int var3, boolean var4, int var5, StatusEffectInstance var6) {
         this.name = var1;
         this.duration = var2;
         this.lvl = var3;
         this.negative = var4;
         this.durationTicks = var5;
         this.animation = new Animator();
         this.active = true;
         this.effectInstance = var6;
      }
   }
}

