package ru.white.module.impl.render;

import ru.white.MoluchClient;
import ru.white.manager.event_impl.AttackTargetEvent;
import ru.white.manager.event_impl.PacketEvent;
import ru.white.manager.event_impl.WorldRenderEvent;
import ru.white.manager.event_impl.TickEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.impl.ButtonSetting;
import ru.white.module.api.settings.MultiBoolSetting;
import ru.white.module.api.settings.impl.ModeSetting;
import dev.pulse.cosmetics.PulseOnlineCosmetics;
import ru.white.module.api.settings.FloatSetting;
import ru.white.module.impl.render.models.FpvDroneController;
import ru.white.module.impl.render.models.FpvDroneModel;
import ru.white.module.impl.render.models.WheelchairModel;
import ru.white.screen.CosmeticsGuiScreen;
import ru.white.module.api.ModuleRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderSetup;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;

import java.lang.reflect.Field;
import java.util.*;

@ModuleInfoAnnotation(
        name = "Cosmetics",
        desc = "Кастомные 3D аксессуары и косметика",
        category = ModuleCategory.RENDER
)
public class Cosmetics extends Module {

    public static boolean isPulseLoaded() {
        return true;
    }


    public static final String VISIBILITY_FRIENDS = "Друзьям";
    public static final String VISIBILITY_ALL = "Всем";
    public static final String VISIBILITY_SELF = "Только мне";

    public final ModeSetting visibility = new ModeSetting(this, "Показывать косметику",
            VISIBILITY_FRIENDS, VISIBILITY_ALL, VISIBILITY_SELF)
            .onAction(() -> PulseOnlineCosmetics.getInstance().publishLocalState());

    public final ButtonSetting openMenu = new ButtonSetting(this, "Открыть меню косметики", this::openCosmeticsScreen);

    public final MultiBoolSetting cosmetics = new MultiBoolSetting(this, "Кастомная косметика",
            new BoolSetting("Инвалидная коляска", false),
            new BoolSetting("FPV-Drun", false),
            new BoolSetting("Figura", false)
    );

    public final BoolSetting wheelchairFriends = new BoolSetting(this, "Коляска на друзей", true)
            .setVisible(() -> isCosmeticActive("инвалидная коляска"));

    public final BoolSetting fpvDroneFriends = new BoolSetting(this, "Дрон на друзей", true)
            .setVisible(() -> isCosmeticActive("fpv-drun"));
    public final FloatSetting fpvDroneSize = new FloatSetting(this, "Размер дрона", 1.0f, 0.2f, 2.5f, 0.05f)
            .setVisible(() -> isCosmeticActive("fpv-drun"));
    public final FloatSetting fpvDroneHeight = new FloatSetting(this, "Высота дрона", 0.0f, -1.0f, 2.0f, 0.05f)
            .setVisible(() -> isCosmeticActive("fpv-drun"));
    public final BoolSetting fpvDroneKamikaze = new BoolSetting(this, "При смерти", true)
            .setVisible(() -> isCosmeticActive("fpv-drun"));
    public final FloatSetting fpvDroneKamikazeHp = new FloatSetting(this, "ХП для атаки", 3.0f, 1.0f, 10.0f, 0.5f)
            .setVisible(() -> isCosmeticActive("fpv-drun") && fpvDroneKamikaze.getValue());

    public final BoolSetting figuraAutoLoad = new BoolSetting(this, "Автозагрузка Figura", true)
            .setVisible(() -> isCosmeticActive("figura"));
    public final BoolSetting figuraShowToFriends = new BoolSetting(this, "Figura у друзей", true)
            .setVisible(() -> isCosmeticActive("figura"));

    private WheelchairModel wheelchairModel;
    private FpvDroneModel fpvDroneModel;
    private final FpvDroneController droneController = new FpvDroneController();

    private static final Map<Identifier, RenderLayer> LAYERS = new HashMap<>();

    public Cosmetics() {
    }

    public void openCosmeticsScreen() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc != null) {
            mc.setScreen(new CosmeticsGuiScreen(mc.currentScreen));
        }
    }

    public static RenderLayer getLayer(Identifier texture) {
        return LAYERS.computeIfAbsent(texture, id -> RenderLayer.of(
                "cosmetic_model_" + id.getPath().replace('/', '_').replace('.', '_'),
                RenderSetup.builder(RenderPipelines.ENTITY_CUTOUT_NO_CULL)
                        .texture("Sampler0", id)
                        .useLightmap()
                        .useOverlay()
                        .expectedBufferSize(1 << 20)
                        .build()
        ));
    }

    public static Cosmetics getInstance() {
        return ModuleRegistry.get(Cosmetics.class);
    }

    public boolean isCosmeticActive(String name) {
        if (!isEnabled()) return false;
        BoolSetting setting = cosmetics.get(name);
        return setting != null && setting.getValue();
    }

    public WheelchairModel getWheelchairModel() {
        if (wheelchairModel == null) {
            wheelchairModel = new WheelchairModel();
        }
        return wheelchairModel;
    }

    public FpvDroneModel getFpvDroneModel() {
        if (fpvDroneModel == null) {
            fpvDroneModel = new FpvDroneModel();
        }
        return fpvDroneModel;
    }

    public FpvDroneController getDroneController() {
        return droneController;
    }

    @Override
    protected void onEnable() {
        super.onEnable();
        PulseOnlineCosmetics.getInstance().publishLocalState();
    }

    @Override
    public void onDisable() {
        super.onDisable();
        PulseOnlineCosmetics.getInstance().publishLocalState();
        if (droneController != null) {
            droneController.reset();
        }
    }

    @PriorityAnnotation
    public void onUpdate(TickEvent event) {
        if (droneController != null && isCosmeticActive("fpv-drun")) {
            droneController.onUpdate(event, this);
        }
    }

    @PriorityAnnotation
    public void onAttack(AttackTargetEvent event) {
        if (droneController != null && isCosmeticActive("fpv-drun")) {
            droneController.onAttack(event);
        }
    }

    @PriorityAnnotation
    public void onPacket(PacketEvent event) {
        if (droneController != null && isCosmeticActive("fpv-drun")) {
            droneController.onPacket(event);
        }
    }

    @PriorityAnnotation
    public void onRender3D(WorldRenderEvent event) {
        if (droneController != null && isCosmeticActive("fpv-drun")) {
            droneController.onRender3D(event, this);
        }
    }

    public boolean isWheelchairEnabled(PlayerEntity player) {
        if (!isEnabled() || !isCosmeticActive("инвалидная коляска")) return false;
        return shouldRenderCosmeticForPlayer(player, wheelchairFriends.getValue());
    }

    public boolean isDroneEnabled(PlayerEntity player) {
        if (!isEnabled() || !isCosmeticActive("fpv-drun")) return false;
        return shouldRenderCosmeticForPlayer(player, fpvDroneFriends.getValue());
    }

    public boolean isFiguraEnabled() {
        return isEnabled() && isCosmeticActive("figura");
    }

    public boolean isFiguraAutoLoadEnabled() {
        return isFiguraEnabled() && figuraAutoLoad.getValue();
    }

    public boolean isFiguraShowToFriendsEnabled() {
        return isFiguraEnabled() && figuraShowToFriends.getValue();
    }

    public boolean shouldRenderFiguraAvatarForPlayer(String playerName, UUID playerUuid) {
        if (!isFiguraEnabled()) {
            return true;
        }

        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc != null && mc.player != null) {
            String localName = mc.player.getName().getString();
            UUID localUuid = mc.player.getUuid();

            boolean isSelf = (playerUuid != null && localUuid.equals(playerUuid))
                    || (playerName != null && !playerName.isEmpty() && localName.equalsIgnoreCase(playerName.trim()));
            if (isSelf) {
                return true;
            }

            if (playerName == null && playerUuid != null && mc.world != null) {
                PlayerEntity player = mc.world.getPlayerByUuid(playerUuid);
                if (player != null) {
                    playerName = player.getName().getString();
                }
            }
        }

        if (figuraShowToFriends.getValue()) {
            if (playerName != null && !playerName.isEmpty() && MoluchClient.get() != null && MoluchClient.get().friendManager() != null) {
                return MoluchClient.get().friendManager().isFriend(playerName.trim());
            }
        }

        return false;
    }

    public static void applySittingPose(PlayerEntityRenderState state) {
        if (state == null) return;
        Class<?> clazz = state.getClass();
        while (clazz != null && clazz != Object.class) {
            for (Field f : clazz.getDeclaredFields()) {
                if (f.getType() == boolean.class) {
                    String name = f.getName().toLowerCase();
                    if (name.contains("riding") || name.contains("vehicle") || name.contains("sit")) {
                        try {
                            f.setAccessible(true);
                            f.setBoolean(state, true);
                        } catch (Throwable ignored) {}
                    }
                }
            }
            clazz = clazz.getSuperclass();
        }
    }

    public boolean shouldRenderCosmeticForPlayer(PlayerEntity player, boolean friendsEnabled) {
        if (mc.player == null || player == null) return false;
        if (player == mc.player) return true;
        return friendsEnabled && MoluchClient.get() != null
                && MoluchClient.get().friendManager() != null
                && MoluchClient.get().friendManager().isFriend(player.getName().getString());
    }
}
