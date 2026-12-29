package ru.white.module.impl.render;

import ru.white.MoluchClient;
import ru.white.manager.event_impl.MouseButtonEvent;
import ru.white.manager.event_impl.MouseClickedEvent;
import ru.white.manager.event_impl.RenderContextEvent;
import ru.white.manager.event_impl.TickEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.ModuleRegistry;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.FloatSetting;
import ru.white.module.api.settings.HudElementSetting;
import ru.white.module.api.settings.MultiBoolSetting;
import ru.white.module.api.settings.Setting;
import ru.white.module.api.settings.impl.ButtonSetting;
import ru.white.module.api.settings.impl.ModeSetting;
import ru.white.utils.HudSettingsPopup;
import ru.white.utils.animation.AnimationState;
import ru.white.utils.render.ArmorHudRenderer;
import ru.white.utils.render.CooldownHudRenderer;
import ru.white.utils.render.HUDPreviewRenderer;
import ru.white.utils.render.HotbarHudRenderer;
import ru.white.utils.render.HudPanelDrawer;
import ru.white.utils.render.HudPositionDisplay;
import ru.white.utils.render.HudRenderer;
import ru.white.utils.render.InventoryHudRenderer;
import ru.white.utils.render.MediaPlayerHud;
import ru.white.utils.render.NotificationHudRenderer;
import ru.white.utils.render.StatusEffectsHud;
import ru.white.utils.render.TargetInfoHud;
import ru.white.utils.render.TargetTrackerHud;
import ru.white.utils.render.TotemHudWidget;
import ru.white.utils.render.WatermarkHud;
import ru.white.utils.render.WatermarkHudRenderer;

import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screens.ChatScreen;
import org.joml.Matrix3x2fStack;
import org.joml.Vector2f;

@ModuleInfoAnnotation(
        name = "Inter Face",
        desc = "Настройка интерфейса (HUD) клиента",
        category = ModuleCategory.RENDER
)
@Environment(EnvType.CLIENT)
public class HudSettingsModule extends Module {
    public MultiBoolSetting element = new MultiBoolSetting(
            this,
            "Элементы",
            new BoolSetting("Water mark", true),
            new BoolSetting("Information", true),
            new BoolSetting("Key Binds", true),
            new BoolSetting("Potions", true),
            new BoolSetting("Music Player", true),
            new BoolSetting("Notifications", true),
            new BoolSetting("Target Hud", true),
            new BoolSetting("Item hud", true),
            new BoolSetting("Use Tracker", true),
            new BoolSetting("Inventory", true),
            new BoolSetting("Armor", true),
            new BoolSetting("Cooldowns", true),
            new BoolSetting("Totem Counter", true),
            new BoolSetting("Hotbar", true)
    );
    public FloatSetting volume = new FloatSetting(
            this, "Громкость уведомления", 0.5F, 0.1F, 1.0F, 0.1F
    );
    public ModeSetting typeNotify = new ModeSetting(this, "Тип уведомления", "Первый", "Второй", "Третий");
    public FloatSetting sizeHud = new FloatSetting(this, "Размер HUD", 1.0F, 0.5F, 1.5F, 0.05F);
    public FloatSetting alphaHUD = new FloatSetting(this, "Прозрачность худа", 1.0F, 0.0F, 1.0F, 0.05F);
    public ModeSetting potionsEffectFilter = new ModeSetting(this, "Potions: эффекты", "Все", "Негативные", "Позитивные");
    public ModeSetting totemFilter = new ModeSetting(this, "Totem Counter: тотемы", "Обычные", "Все");
    public ButtonSetting resetHud = new ButtonSetting(
            this, "Сбросить весь HUD", this::resetHudLayout
    );
    public FloatSetting watermarkTextSize = this.customElementText("Watermark: размер текста", 1.0F);
    public BoolSetting watermarkIcons = new BoolSetting(this, "Watermark: иконки", true);
    public MultiBoolSetting watermarkMetrics = new MultiBoolSetting(
            this,
            "Watermark: значения",
            new BoolSetting("FPS", true),
            new BoolSetting("PING", true),
            new BoolSetting("BPS", true),
            new BoolSetting("TPS", true),
            new BoolSetting("NICK", true),
            new BoolSetting("TIME", true)
    );
    public FloatSetting targetTextSize = this.customElementText("Target HUD: размер текста", 1.0F);
    public FloatSetting targetIconSize = this.customElementText("Target HUD: размер иконки", 1.0F);
    public BoolSetting targetAbsorptionBar = new BoolSetting(this, "Target HUD: золотая полоса сердец", false);
    public BoolSetting targetArmorDurabilityBar = new BoolSetting(
            this, "Target HUD: полоска прочности брони", true
    );
    public BoolSetting targetShowMainHand = new BoolSetting(this, "Target HUD: правая рука", true);
    public BoolSetting targetShowOffHand = new BoolSetting(this, "Target HUD: левая рука", true);
    public BoolSetting targetShowArmor = new BoolSetting(this, "Target HUD: броня", true);
    public ModeSetting targetHealthColor = new ModeSetting(this, "Target HUD: цвет полосы хп", "Тема", "Здоровье");
    public FloatSetting musicTextSize = this.customElementText("Music HUD: размер текста", 1.0F);
    public FloatSetting musicIconSize = this.customElementText("Music HUD: размер иконки", 1.0F);
    public BoolSetting notifyEffects = new BoolSetting(this, "эффектах", true);
    public BoolSetting notifyModules = new BoolSetting(this, "модулях", true);
    public BoolSetting notifyArmor = new BoolSetting(this, "броне", true);
    public HudElementSetting waterMark = new HudElementSetting(this, "WaterMark", new Vector2f(10.0F, 10.0F));
    public HudElementSetting information = new HudElementSetting(this, "Information", new Vector2f(10.0F, 30.0F));
    public HudElementSetting keyBind = new HudElementSetting(this, "Key Binds", new Vector2f(10.0F, 50.0F));
    public HudElementSetting potion = new HudElementSetting(this, "Potions", new Vector2f(90.0F, 50.0F));
    public HudElementSetting music = new HudElementSetting(this, "Music Player", new Vector2f(10.0F, 400.0F));
    public HudElementSetting notifications = new HudElementSetting(this, "Notifications", new Vector2f(0.0F, 200.0F));
    public HudElementSetting targetHudDrag = new HudElementSetting(this, "Target Hud", new Vector2f(90.0F, 40.0F));
    public HudElementSetting itemHud = new HudElementSetting(this, "Item hud", new Vector2f(200.0F, 90.0F));
    public HudElementSetting useTracker = new HudElementSetting(this, "Use Tracker", new Vector2f(200.0F, 120.0F));
    public HudElementSetting inventory = new HudElementSetting(this, "Inventory", new Vector2f(160.0F, 170.0F));
    public HudElementSetting armor = new HudElementSetting(this, "Armor", new Vector2f(160.0F, 215.0F));
    public HudElementSetting cooldowns = new HudElementSetting(this, "Cooldowns", new Vector2f(160.0F, 260.0F));
    public HudElementSetting totemCounter = new HudElementSetting(this, "Totem Counter", new Vector2f(160.0F, 300.0F));
    public HudElementSetting hotbar = new HudElementSetting(this, "Hotbar", new Vector2f(0.0F, 0.0F));
    private final WatermarkHudRenderer waterMarkElemnt = new WatermarkHudRenderer();
    private final HudPositionDisplay informationElemnt = new HudPositionDisplay();
    private final WatermarkHud keyBinds = new WatermarkHud();
    private final StatusEffectsHud potions = new StatusEffectsHud();
    private final MediaPlayerHud musicHud = new MediaPlayerHud();
    private final NotificationHudRenderer notifyHud = new NotificationHudRenderer();
    private final TargetInfoHud targetHud = new TargetInfoHud();
    private final TargetTrackerHud useTrackerHud = new TargetTrackerHud();
    private final InventoryHudRenderer inventoryHud = new InventoryHudRenderer();
    private final ArmorHudRenderer armorHud = new ArmorHudRenderer();
    private final CooldownHudRenderer cooldownsHud = new CooldownHudRenderer();
    private final TotemHudWidget totemCounterHud = new TotemHudWidget();
    private final HotbarHudRenderer hotbarHud = new HotbarHudRenderer();
    private final HUDPreviewRenderer chatPreview = new HUDPreviewRenderer();
    public final HudSettingsPopup elementPopup = new HudSettingsPopup();

    public static HudSettingsModule getInstance() {
        return ModuleRegistry.get(HudSettingsModule.class);
    }

    private FloatSetting customElementText(String var1, float var2) {
        return new FloatSetting(this, var1, var2, 0.6F, 1.8F, 0.05F);
    }

    public float textScale() {
        return 1.0F;
    }

    public float scaleFor(HudElementSetting var1) {
        return this.sizeHud.getValue() * (var1 == null ? 1.0F : var1.elementScale);
    }

    public List<HudElementSetting> elementDrags() {
        return List.of(
                this.waterMark,
                this.information,
                this.keyBind,
                this.potion,
                this.music,
                this.notifications,
                this.targetHudDrag,
                this.itemHud,
                this.useTracker,
                this.inventory,
                this.armor,
                this.cooldowns,
                this.totemCounter
        );
    }

    public HudSettingsModule() {
        this.notifications.lockX = true;
        this.targetHudDrag.hideWhenEmpty = true;
        this.itemHud.hideWhenEmpty = true;
        this.armor.hideWhenEmpty = true;
        this.notifications.hideWhenEmpty = true;
        this.totemCounter.hideWhenEmpty = true;
        this.hotbar.structure = true;
        this.hotbar.active = false;
    }

    public void resetHudLayout() {
        for (Setting var2 : this.getSettings()) {
            if (var2 instanceof HudElementSetting var3) {
                var3.reset();
            }
        }
    }

    @Override
    protected void onDisable() {
        this.musicHud.shutdown();
    }

    @PriorityAnnotation
    public void onUpdate(TickEvent var1) {
        if (mc.player != null && mc.level != null && this.isEnabled()) {
            if (this.element.getValue("Music Player")) {
                this.musicHud.onTick();
            }

            if (this.element.getValue("Notifications")) {
                this.notifyHud.onTick(this.notifyModules, this.notifyArmor, this.notifyEffects);
            }
        }
    }

    @PriorityAnnotation
    public void onMousePress(MouseButtonEvent var1) {
        if (this.isEnabled()) {
            if (var1.getScreen() instanceof ChatScreen) {
                if (this.elementPopup.onPress(var1)) {
                    return;
                }

                if (var1.getButton() == 1 && var1.getAction() == 1) {
                    float var2 = (float)mc.getWindow().getGuiScale();
                    float var3 = (float)(var1.getMouseX() * (double)var2 / 2.0);
                    float var4 = (float)(var1.getMouseY() * (double)var2 / 2.0);
                    HudElementSetting var5 = this.hitElement(var3, var4);
                    if (var5 != null && var5 != this.hotbar) {
                        this.elementPopup.open(var5, var5.getName(), var3, var4);
                        return;
                    }

                    this.elementPopup.openGlobal(var3, var4);
                    return;
                }
            }

            if (this.element.getValue("Music Player")) {
                this.musicHud.onMouseClick(var1);
            }
        }
    }

    @PriorityAnnotation
    public void onMouseRelease(MouseClickedEvent var1) {
        this.elementPopup.onRelease(var1);
    }

    private HudElementSetting hitElement(float var1, float var2) {
        List<HudElementSetting> var3 = this.elementDrags();
        HudElementSetting var4 = null;
        float var5 = Float.MAX_VALUE;

        for (HudElementSetting var7 : var3) {
            if (var7.active
                    && !var7.structure
                    && var1 >= var7.position.x
                    && var2 >= var7.position.y
                    && var1 <= var7.position.x + Math.max(1.0F, var7.size.x)
                    && var2 <= var7.position.y + Math.max(1.0F, var7.size.y)) {
                float var8 = Math.max(1.0F, var7.size.x) * Math.max(1.0F, var7.size.y);
                if (var8 < var5) {
                    var5 = var8;
                    var4 = var7;
                }
            }
        }

        return var4;
    }

    @PriorityAnnotation
    public void onDisplayEvent(RenderContextEvent var1) {
        if (mc.gui.screen() != null && !(mc.gui.screen() instanceof ChatScreen) && !(mc.gui.screen() instanceof ClickGuiScreen)) {
            return;
        }

        if (mc.player != null && mc.level != null && this.isEnabled()) {
            boolean var2 = mc.gui.screen() instanceof ChatScreen;
            if (!var2) {
                this.elementPopup.close();
            }

            this.targetHudDrag.hideWhenEmpty = true;
            this.itemHud.hideWhenEmpty = true;
            this.notifications.hideWhenEmpty = true;
            boolean var3 = this.enabled("Water mark") && (!this.waterMark.hideWhenEmpty || !this.waterMarkElemnt.isEmpty());
            this.waterMark.active = var3;
            this.fadeElement("Water mark", var3, this.waterMark, var1, () -> this.waterMarkElemnt.onRender(this.waterMark, this));
            boolean var4 = this.enabled("Information") && (!this.information.hideWhenEmpty || !this.informationElemnt.isEmpty());
            this.information.active = var4;
            this.fadeElement("Information", var4, this.information, var1, () -> this.informationElemnt.onRender(this.information, this));
            this.fadeElement("Key Binds", this.enabled("Key Binds"), this.keyBind, var1, () -> this.keyBinds.onRender(this.keyBind, this));
            this.fadeElement("Potions", this.enabled("Potions"), this.potion, var1, () -> this.potions.onRender(this.potion, this, var1));
            this.fadeElement("Music Player", this.enabled("Music Player"), this.music, var1, () -> this.musicHud.onRender(this.music, this));
            boolean var5 = this.enabled("Notifications") && (this.notifyHud.hasVisibleNotifications() || !this.notifications.hideWhenEmpty);
            this.notifications.active = var5;
            this.fadeElement("Notifications", var5, this.notifications, var1, () -> this.notifyHud.onRender(this.notifications, this, var1));
            boolean var6 = this.enabled("Target Hud");
            if (!var6) {
                this.targetHudDrag.active = false;
            }

            this.fadeElement("Target Hud", var6, this.targetHudDrag, var1, () -> this.targetHud.onRender(this.targetHudDrag, this, var1));
            boolean var7 = this.enabled("Use Tracker") && this.visible(this.useTracker, this.useTrackerHud);
            if (!var7) {
                this.useTracker.active = false;
            }

            this.fadeElement("Use Tracker", var7, this.useTracker, var1, () -> this.useTrackerHud.onRender(this.useTracker, this));
            this.fadeElement("Inventory", this.enabled("Inventory"), this.inventory, var1, () -> this.inventoryHud.onRender(this.inventory, this, var1));
            this.fadeElement("Armor", this.enabled("Armor"), this.armor, var1, () -> this.armorHud.onRender(this.armor, this, var1));
            this.fadeElement("Cooldowns", this.enabled("Cooldowns"), this.cooldowns, var1, () -> this.cooldownsHud.onRender(this.cooldowns, this, var1));
            boolean var8 = this.enabled("Totem Counter") && this.visible(this.totemCounter, this.totemCounterHud);
            if (!var8) {
                this.totemCounter.active = false;
            }

            this.fadeElement("Totem Counter", var8, this.totemCounter, var1, () -> this.totemCounterHud.onRender(this.totemCounter, this, var1));
            if (this.enabled("Hotbar")) {
                this.hotbarHud.onRender(this.hotbar, this, var1);
            } else {
                this.hotbar.active = false;
            }

            if (!var2) {
                Vector2f var9 = ItemHud.getInstance().getHudSize();
                this.itemHud.size.set(var9.x, var9.y);
                boolean var10 = var9.x > 0.0F && var9.y > 0.0F;
                boolean var11 = this.enabled("Item hud") && (var10 || !this.itemHud.hideWhenEmpty);
                this.itemHud.active = var11;
                this.fadeElement("Item hud", var11, this.itemHud, var1, () -> {
                    if (var10) {
                        ItemHud.getInstance().renderHud(var1.getDrawContext(), this.itemHud.position.x, this.itemHud.position.y);
                    } else {
                        float var3x = this.scaleFor(this.itemHud);
                        float var4x = 20.0F * var3x;
                        HudPanelDrawer.draw(this.itemHud.position.x, this.itemHud.position.y, var4x, var4x, 5.0F * var3x, 1.0F);
                        this.itemHud.size.set(var4x, var4x);
                    }
                });
            } else {
                this.itemHud.active = false;
            }

            this.chatPreview.render(this, var1, var2);
        }
    }

    private void fadeElement(String var1, boolean var2, HudElementSetting var3, RenderContextEvent var4, Runnable var5) {
        float var6 = AnimationState.progress(var1, var2);
        if (!(var6 <= 0.001F)) {
            Matrix3x2fStack var7 = var4.getDrawContext().pose();
            var7.pushMatrix();
            AnimationState.begin(var6);

            try {
                var5.run();
            } finally {
                AnimationState.end();
                var7.popMatrix();
            }
        }
    }

    private boolean enabled(String var1) {
        return this.element.getValue(var1);
    }

    private boolean visible(HudElementSetting var1, HudRenderer var2) {
        return !var1.hideWhenEmpty || !var2.isEmpty();
    }
}