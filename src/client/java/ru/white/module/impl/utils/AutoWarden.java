package ru.white.module.impl.utils;

import ru.white.MoluchClient;
import ru.white.alt.AccountData;
import ru.white.alt.AltManager;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.ChestType;
import net.minecraft.client.gui.hud.ClientBossBar;
import net.minecraft.client.gui.screen.DeathScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.EquippableComponent;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.WardenEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ArrowItem;
import net.minecraft.item.AxeItem;
import net.minecraft.item.BannerItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.ShovelItem;
import net.minecraft.item.SmithingTemplateItem;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.CloseHandledScreenC2SPacket;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.network.packet.s2c.play.GameMessageS2CPacket;
import net.minecraft.potion.Potions;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.state.property.Properties;
import net.minecraft.state.property.Property;
import net.minecraft.util.Hand;
import net.minecraft.util.PlayerInput;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.RaycastContext;
import ru.white.utils.TargetESP;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.Module;
import ru.white.utils.ChatMessageUtils;
import ru.white.module.impl.render.WardenChestEspModule;
import ru.white.manager.rotation.RotationState;
import ru.white.manager.event_impl.PacketEvent;
import ru.white.utils.player.ServerInfoTracker;
import ru.white.utils.player.PlayerInputData;
import ru.white.module.api.ModuleRegistry;
import ru.white.module.api.settings.BoolSetting;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.manager.event_impl.SoundPlayEvent;
import ru.white.utils.player.BaritoneIntegration;
import ru.white.module.api.settings.impl.ModeSetting;
import ru.white.manager.event_impl.CooldownTickEvent;
import ru.white.module.api.ModuleCategory;

@ModuleInfoAnnotation(name="Auto Warden", desc="\u0410\u0432\u0442\u043e\u043c\u0430\u0442\u0438\u0437\u0438\u0440\u0443\u0435\u0442 \u0444\u0430\u0440\u043c \u0432\u0430\u0440\u0434\u0435\u043d\u043e\u0432 \u043d\u0430 \u0430\u043d\u0430\u0440\u0445\u0438\u0438", category=ModuleCategory.OTHER)
@Environment(value=EnvType.CLIENT)
public class AutoWarden
extends Module {
    private static final Set<Item> TOP_VALUE_LOOT = Set.of(Items.NETHERITE_INGOT, Items.NETHERITE_BLOCK, Items.NETHERITE_SCRAP, Items.ANCIENT_DEBRIS, Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS, Items.NETHERITE_SWORD, Items.NETHERITE_PICKAXE, Items.NETHERITE_AXE, Items.NETHERITE_SHOVEL, Items.NETHERITE_HOE, Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE, Items.ENCHANTED_GOLDEN_APPLE, Items.TOTEM_OF_UNDYING, Items.HEAVY_CORE, Items.MACE);
    private static final Set<Item> HIGH_VALUE_LOOT = Set.of(Items.DIAMOND, Items.DIAMOND_BLOCK, Items.DIAMOND_SWORD, Items.DIAMOND_PICKAXE, Items.DIAMOND_AXE, Items.DIAMOND_SHOVEL, Items.GOLD_BLOCK, Items.GOLD_INGOT, Items.IRON_BLOCK, Items.IRON_INGOT, Items.EMERALD, Items.EMERALD_BLOCK, Items.EXPERIENCE_BOTTLE);
    private static final Set<Item> MID_VALUE_LOOT = Set.of(Items.ENDER_PEARL, Items.SLIME_BALL, Items.OBSIDIAN, Items.AMETHYST_SHARD, Items.COAL_BLOCK, Items.REDSTONE_BLOCK, Items.LAPIS_BLOCK, Items.COPPER_BLOCK, Items.COPPER_INGOT);
    private final List<Integer> anarchyList = new ArrayList<Integer>();
    private final Map<BlockPos, Integer> chestOpenCounts = new HashMap<BlockPos, Integer>();
    private final Map<BlockPos, Integer> wardenPositions = new HashMap<BlockPos, Integer>();
    private final BoolSetting useSpeed = new BoolSetting((Module)this, "\u0418\u0441\u043f\u043e\u043b\u044c\u0437\u043e\u0432\u0430\u0442\u044c \u0441\u043a\u043e\u0440\u043e\u0441\u0442\u044c", false);
    private final BoolSetting reportKillers = new BoolSetting((Module)this, "\u0420\u0435\u043f\u043e\u0440\u0442\u0438\u0442\u044c \u043e\u0431\u0438\u0434\u0447\u0438\u043a\u043e\u0432", false);
    private final BoolSetting dropJunk = new BoolSetting((Module)this, "\u0412\u044b\u043a\u0438\u0434\u044b\u0432\u0430\u0442\u044c \u043c\u0443\u0441\u043e\u0440", false);
    private final ModeSetting lootPriority = new ModeSetting((Module)this, "\u041f\u0440\u0438\u043e\u0440\u0438\u0442\u0435\u0442\u044b \u043b\u0443\u0442\u0430", "\u041d\u0438\u0437\u043a\u0438\u0439", "C\u0440\u0435\u0434\u043d\u0438\u0439", "\u0410\u0445\u0443\u0435\u043d\u043d\u044b\u0439");
    private final BoolSetting debug = new BoolSetting((Module)this, "\u041e\u0442\u043b\u0430\u0434\u043a\u0430", false);
    private final MoluchClient counter = new MoluchClient();
    private final List<AltManager> interactTasks = new ArrayList<AltManager>();
    private final List<iiliilliliilliliilliliillilliililliililiililli> moveTasks = new ArrayList<iiliilliliilliliilliliillilliililliililiililli>();
    private int roarTimer;
    private boolean died;
    private Box farmArea;
    private BlockPos targetChest;
    private String killerName;
    private int anarchyIndex = 1;
    private AccountData state = AccountData.SAVE;
    private boolean waitForLoot;
    private long lootWaitStart;
    private static final String SUPPLY_INVIS = "\u0437\u0435\u043b\u044c\u0435 \u043d\u0435\u0432\u0438\u0434\u0438\u043c\u043e\u0441\u0442\u0438";
    private static final String SUPPLY_SPEED = "\u0437\u0435\u043b\u044c\u0435 \u0441\u043a\u043e\u0440\u043e\u0441\u0442\u0438";
    private static final String SUPPLY_CARROT = "\u0437\u043e\u043b\u043e\u0442\u0430\u044f \u043c\u043e\u0440\u043a\u043e\u0432\u044c";
    private final Map<String, Integer> supplyFailures = new HashMap<String, Integer>();
    private String verifyKind;
    private int verifyCount;
    private int verifyItemSlot;
    private int verifyHotbarSlot;
    private int verifyDeadline;
    private int useCooldown;

    public List<Integer> getAnarchyList() {
        return this.anarchyList;
    }

    private static WardenChestEspModule esp() {
        return ModuleRegistry.get(WardenChestEspModule.class);
    }

    private static int serverAnarchy() {
        return ServerInfoTracker.getAnarchy();
    }

    @Override
    public void onEnable() {
        super.onEnable();
        int n = AutoWarden.serverAnarchy();
        if (n >= 0) {
            this.anarchyList.remove((Object)n);
            this.anarchyList.add(0, n);
        }
        this.anarchyIndex = 1;
        this.state = AccountData.COLLECTING;
        this.waitForLoot = false;
        this.wardenPositions.clear();
        this.resetSupplyFailures();
        if (!AutoWarden.esp().isEnabled()) {
            AutoWarden.esp().setEnabled(true);
        }
        ChatMessageUtils.addChatMessage("Shift + \u041f\u0440\u043e\u0431\u0435\u043b \u2014 \u0431\u044b\u0441\u0442\u0440\u043e\u0435 \u0432\u044b\u043a\u043b\u044e\u0447\u0435\u043d\u0438\u0435 \u0444\u0443\u043d\u043a\u0446\u0438\u0438");
        BaritoneIntegration.MoluchClient MoluchClient2 = BaritoneIntegration.config();
        MoluchClient2.avoidance = true;
        MoluchClient2.maxFallHeightNoWater = 256;
        MoluchClient2.blockFreeLook = true;
        MoluchClient2.randomLooking = 1.0;
        MoluchClient2.randomLooking113 = 1.0;
        this.updateCandleAvoidance(true);
    }

    @Override
    public void onDisable() {
        super.onDisable();
        BaritoneIntegration.MoluchClient MoluchClient2 = BaritoneIntegration.config();
        MoluchClient2.allowBreak = false;
        MoluchClient2.allowPlace = false;
        MoluchClient2.avoidance = false;
        MoluchClient2.maxFallHeightNoWater = 3;
        this.updateCandleAvoidance(false);
        this.interactTasks.clear();
        this.moveTasks.clear();
        this.waitForLoot = false;
        this.resetSupplyFailures();
        if (AutoWarden.mc.options != null) {
            AutoWarden.mc.options.useKey.setPressed(false);
        }
        TargetESP.resetParentTimeout();
    }

    private void updateCandleAvoidance(boolean bl) {
        List<Block> list = BaritoneIntegration.config().blocksToAvoid;
        try {
            for (Block block : Registries.BLOCK) {
                if (!block.getDefaultState().isIn(BlockTags.CANDLES)) continue;
                if (!bl) {
                    list.remove(block);
                    continue;
                }
                if (list.contains(block)) continue;
                list.add(block);
            }
        }
        catch (IllegalStateException illegalStateException) {
            // empty catch block
        }
    }

    @PriorityAnnotation
    public void onTick(CooldownTickEvent lliilliillillilliilliillilliiliilliillilii2) {
        this.tickHandlers();
        if (AutoWarden.mc.player == null || AutoWarden.mc.world == null) {
            return;
        }
        this.tickSupplyVerify();
        if (AutoWarden.mc.currentScreen instanceof DeathScreen && AutoWarden.mc.player.deathTime >= 5) {
            AutoWarden.mc.player.requestRespawn();
        }
        if (this.debug.getValue().booleanValue() && AutoWarden.mc.player.age % 20 == 0) {
            this.debugOutput();
        }
        if (AutoWarden.mc.options.sneakKey.isPressed() && AutoWarden.mc.options.jumpKey.isPressed()) {
            this.toggle();
            return;
        }
        for (WardenEntity wardenEntity2 : AutoWarden.mc.world.getEntitiesByClass(WardenEntity.class, AutoWarden.mc.player.getBoundingBox().expand(256.0), wardenEntity -> true)) {
            this.wardenPositions.put(wardenEntity2.getBlockPos(), AutoWarden.mc.player.age + 100);
        }
        this.wardenPositions.values().removeIf(n -> AutoWarden.mc.player.age > n);
        if (this.killerName != null) {
            if (AutoWarden.mc.player.age >= 20 && AutoWarden.mc.player.age < 30) {
                AutoWarden.mc.player.networkHandler.sendChatMessage("/report " + this.killerName + " \u0447\u0438\u0442");
                this.killerName = null;
                return;
            }
            return;
        }
        if (AutoWarden.mc.player.age < 5) {
            this.roarTimer = 0;
            this.chestOpenCounts.clear();
            return;
        }
        if (AutoWarden.serverAnarchy() < 0) {
            if (AutoWarden.mc.player.age > 40 && AutoWarden.mc.player.age % 80 == 0) {
                ChatMessageUtils.addChatMessage(AutoWarden.fmt("&7[AW] &c\u0421\u0435\u0440\u0432\u0435\u0440/\u0430\u043d\u0430\u0440\u0445\u0438\u044f \u043d\u0435 \u043e\u043f\u0440\u0435\u0434\u0435\u043b\u0435\u043d\u044b &7\u2014 \u0440\u0430\u0431\u043e\u0442\u0430\u0435\u0442 \u0442\u043e\u043b\u044c\u043a\u043e \u043d\u0430 FunTime/HolyWorld (\u043d\u043e\u043c\u0435\u0440 \u0430\u043d\u0430\u0440\u0445\u0438\u0438 \u0431\u0435\u0440\u0451\u0442\u0441\u044f \u0438\u0437 \u0442\u0430\u0431\u043b\u043e \u0441\u0431\u043e\u043a\u0443)"));
            }
            if (AutoWarden.mc.player.age % 100 == 0 && this.currentAnarchy() >= 0 && AutoWarden.mc.player.age > 300) {
                AutoWarden.mc.player.networkHandler.sendChatCommand("an" + this.currentAnarchy());
            }
            this.state = AccountData.SAVE;
            return;
        }
        if (AutoWarden.mc.player.age % 100 == 0 && this.isInFarmArea() && (this.farmArea == null || !this.isInsideFarmArea())) {
            this.updateFarmArea();
        }
        if (AutoWarden.mc.player.hasStatusEffect(StatusEffects.GLOWING) && this.isPlayerNearby(32.0)) {
            this.findEscapeSpot(false);
            return;
        }
        if (AutoWarden.mc.player.hasStatusEffect(StatusEffects.GLOWING) && this.isPlayerNearby(32.0)) {
            this.findEscapeSpot(false);
            return;
        }
        switch (this.state.ordinal()) {
            case 0: {
                this.handleSave();
                break;
            }
            case 1: {
                this.handleTake();
                break;
            }
            case 2: {
                this.handleCollecting();
                break;
            }
            case 3: {
                this.handleEscape();
            }
        }
        if (!this.isStuck() || AutoWarden.mc.player.age % 15 != 0) {
            return;
        }
        this.cancelPathing();
    }

    @PriorityAnnotation
    public void onPacket(PacketEvent illiiliillililii2) {
        if (illiiliillililii2.isSend()) {
            return;
        }
        Object object = illiiliillililii2.getPacket();
        if (!(object instanceof GameMessageS2CPacket)) {
            return;
        }
        GameMessageS2CPacket gameMessageS2CPacket = (GameMessageS2CPacket)object;
        if (!gameMessageS2CPacket.content().getString().contains("\u041f\u043e\u043c\u044f\u043d\u0435\u043c. \u0412\u044b \u043f\u043e\u0433\u0438\u0431\u043b\u0438")) {
            return;
        }
        this.died = true;
        object = gameMessageS2CPacket.content().getString();
        if (this.reportKillers.getValue().booleanValue() && AutoWarden.mc.player != null && ((String)object).contains("\u0412\u0430\u0441 \u0443\u0431\u0438\u043b")) {
            StringBuilder stringBuilder = new StringBuilder();
            for (StatusEffectInstance statusEffectInstance : AutoWarden.mc.player.getStatusEffects()) {
                stringBuilder.append(((StatusEffect)statusEffectInstance.getEffectType().value()).getName().getString()).append(", ");
            }
            ChatMessageUtils.addChatMessage("\u042d\u0444\u0444\u0435\u043a\u0442\u044b \u043f\u0440\u0438 \u0441\u043c\u0435\u0440\u0442\u0438: " + (stringBuilder.isEmpty() ? "\u043d\u0435\u0442" : stringBuilder.toString().trim()));
            if (!AutoWarden.mc.player.hasStatusEffect(StatusEffects.GLOWING) && !this.isNearChest(2.0)) {
                this.killerName = ((String)object).split("\u0412\u0430\u0441 \u0443\u0431\u0438\u043b ")[1].split(",")[0].trim();
            }
        }
    }

    @PriorityAnnotation
    public void onSound(SoundPlayEvent lillilliliillillili2) {
        String string = lillilliliillillili2.getSound().getId().getPath();
        if (AutoWarden.mc.player != null && (string.contains("warden.roar") || string.contains("warden.angry") || string.contains("warden.sonic"))) {
            this.roarTimer = AutoWarden.mc.player.age + 100;
        }
    }

    @PriorityAnnotation
    public void onInput(PlayerInputData liilililliliillii2) {
        if (AutoWarden.mc.player == null) {
            return;
        }
        if (!AutoWarden.mc.player.isOnGround() && !AutoWarden.mc.player.isClimbing()) {
            liilililliliillii2.setInput(new PlayerInput(liilililliliillii2.getInput().forward(), liilililliliillii2.getInput().backward(), liilililliliillii2.getInput().left(), liilililliliillii2.getInput().right(), liilililliliillii2.getInput().jump(), false, liilililliliillii2.getInput().sprint()));
        }
        if (this.isStuck() && AutoWarden.mc.player.getMainHandStack().isEmpty() && !this.isNearChest(3.0)) {
            int n = (float)(AutoWarden.mc.player.age % 10) <= AutoWarden.randomFloat(3.0f, 8.0f) ? -1 : 1;
            liilililliliillii2.setDirectional(n > 0, n < 0, n > 0, n < 0);
        }
    }

    private boolean isPvpActive() {
        if (AutoWarden.mc.player == null) {
            return false;
        }
        for (ClientBossBar clientBossBar : AutoWarden.mc.inGameHud.getBossBarHud().bossBars.values()) {
            String string = clientBossBar.getName().getString().toLowerCase(Locale.ROOT);
            if (!string.contains("pvp") && !string.contains("\u043f\u0432\u043f")) continue;
            return true;
        }
        return false;
    }

    private int pvpTimeRemaining() {
        if (AutoWarden.mc.player == null) {
            return -1;
        }
        for (ClientBossBar clientBossBar : AutoWarden.mc.inGameHud.getBossBarHud().bossBars.values()) {
            String string = clientBossBar.getName().getString().toLowerCase(Locale.ROOT);
            if (!string.contains("pvp") && !string.contains("\u043f\u0432\u043f")) continue;
            Matcher matcher = Pattern.compile("(\\d+):(\\d+)").matcher(string);
            if (matcher.find()) {
                return Integer.parseInt(matcher.group(1)) * 60 + Integer.parseInt(matcher.group(2));
            }
            Matcher matcher2 = Pattern.compile("(\\d+)").matcher(string);
            if (!matcher2.find()) continue;
            return Integer.parseInt(matcher2.group(1));
        }
        return -1;
    }

    private boolean isStuck() {
        if (AutoWarden.mc.world.getBlockState(AutoWarden.mc.player.getBlockPos()).isIn(BlockTags.CANDLES) || AutoWarden.mc.world.getBlockState(AutoWarden.mc.player.getBlockPos().down()).isIn(BlockTags.CANDLES)) {
            return true;
        }
        return !this.isWardenAggro() && this.state == AccountData.COLLECTING && this.isInFarmArea() && AutoWarden.mc.currentScreen == null && !this.isMoving() && !this.hasTasks() && this.isInsideBlock();
    }

    private boolean isInsideBlock() {
        Box box = AutoWarden.mc.player.getBoundingBox().expand(0.05000000009506496, 0.0, 0.05000000009506496);
        for (BlockPos blockPos : BlockPos.iterate((BlockPos)BlockPos.ofFloored((double)box.minX, (double)box.minY, (double)box.minZ), (BlockPos)BlockPos.ofFloored((double)box.maxX, (double)box.maxY, (double)box.maxZ))) {
            if (AutoWarden.mc.world.getBlockState(blockPos).isAir()) continue;
            return true;
        }
        return false;
    }

    private boolean isNearChest(double d) {
        for (BlockPos blockPos : AutoWarden.esp().scanChests()) {
            if (!(AutoWarden.mc.player.squaredDistanceTo(Vec3d.ofCenter((Vec3i)blockPos)) <= d * d)) continue;
            return true;
        }
        return false;
    }

    private int currentAnarchy() {
        if (this.anarchyList.isEmpty()) {
            return -1;
        }
        return this.anarchyList.getFirst();
    }

    private boolean isOnTargetAnarchy() {
        return this.currentAnarchy() >= 0 && this.currentAnarchy() == AutoWarden.serverAnarchy();
    }

    private void handleSave() {
        if (this.currentAnarchy() >= 0 && AutoWarden.serverAnarchy() != this.currentAnarchy() && !this.isPvpActive() && AutoWarden.mc.player.age % 5 == 0 && AutoWarden.mc.player.age > 5) {
            AutoWarden.mc.player.networkHandler.sendChatCommand("an" + this.currentAnarchy());
        }
        if (this.isOnTargetAnarchy()) {
            this.moveToHotbar();
            this.transition(this.hasLoot(), true, AccountData.TAKE);
        }
    }

    private void handleTake() {
        if (this.died && this.anarchyList.size() > 1) {
            int n;
            this.anarchyIndex = n = this.anarchyIndex + 1;
            if (n >= this.anarchyList.size()) {
                this.anarchyIndex = 1;
            }
            this.died = false;
        }
        this.roarTimer = 0;
        this.chestOpenCounts.clear();
        if (AutoWarden.mc.player.age % 20 == 0) {
            StringBuilder stringBuilder = new StringBuilder("\u0421\u043e\u0431\u0438\u0440\u0430\u0435\u043c (\u0432\u043e\u0437\u043c\u043e\u0436\u043d\u043e \u043d\u0435 \u0445\u0432\u0430\u0442\u0430\u0435\u0442) -> ");
            if (this.invisibilityCount() < 1) {
                stringBuilder.append("\u0437\u0435\u043b\u044c\u0435 \u043d\u0435\u0432\u0438\u0434\u0438\u043c\u043e\u0441\u0442\u0438, ");
            }
            if (this.countItem(Items.GOLDEN_CARROT) < 3) {
                stringBuilder.append("\u0437\u043e\u043b\u043e\u0442\u0430\u044f \u043c\u043e\u0440\u043a\u043e\u0432\u044c, ");
            }
            if (this.useSpeed.getValue().booleanValue() && this.findSlot(this::isSpeedPotion) < 0) {
                stringBuilder.append("\u0437\u0435\u043b\u044c\u0435 \u0441\u043a\u043e\u0440\u043e\u0441\u0442\u0438 ");
            }
            if (AutoWarden.mc.player.age % 100 == 0 && !stringBuilder.isEmpty() && !this.hasCursorItem()) {
                AutoWarden.mc.player.closeHandledScreen();
            }
        }
        if (this.isOnTargetAnarchy()) {
            this.transition(this.isMissingItems() || this.hasCursorItem(), false, AccountData.COLLECTING);
        }
    }

    private void handleCollecting() {
        if (this.dropJunkItems()) {
            return;
        }
        if (this.shouldEscape()) {
            return;
        }
        this.autoEat(18);
        if (this.hasTasks()) {
            if (this.isMoving()) {
                this.cancelPathing();
                return;
            }
            return;
        }
        if (this.anarchyList.size() <= 1) {
            if (AutoWarden.mc.player.age % 20 == 0) {
                ChatMessageUtils.addChatMessage(AutoWarden.fmt("&7[AW] &c\u0412 \u0441\u043f\u0438\u0441\u043a\u0435 \u043c\u0435\u043d\u044c\u0448\u0435 2 \u0430\u043d\u0430\u0440\u0445\u0438\u0439 \u2014 \u0434\u043e\u0431\u0430\u0432\u044c \u043a\u043e\u043c\u0430\u043d\u0434\u043e\u0439 &f.warden add <\u043d\u043e\u043c\u0435\u0440>"));
            }
            return;
        }
        if (this.anarchyIndex >= this.anarchyList.size()) {
            this.anarchyIndex = 1;
        }
        int n = this.anarchyList.get(this.anarchyIndex);
        if (AutoWarden.serverAnarchy() != n) {
            if (AutoWarden.mc.player.age % 10 != 0 || AutoWarden.mc.player.age <= 10) {
                return;
            }
            AutoWarden.mc.player.networkHandler.sendChatCommand("an" + n);
            return;
        }
        if (AutoWarden.mc.player.age > 5) {
            this.collect();
        }
    }

    private void autoEat(int n) {
        int n2;
        if (AutoWarden.mc.player != null && AutoWarden.mc.player.getHungerManager().getFoodLevel() < n && (n2 = this.findFoodSlot()) >= 0) {
            this.addUseTask(n2);
        }
    }

    private int findFoodSlot() {
        Set<Item> set = Set.of(Items.CHORUS_FRUIT, Items.PUFFERFISH, Items.DRIED_KELP);
        Set<Item> set2 = Set.of(Items.BEEF, Items.PORKCHOP, Items.CHICKEN, Items.MUTTON, Items.RABBIT, Items.COD, Items.SALMON, Items.POTATO);
        int n = -1;
        int n2 = Integer.MAX_VALUE;
        for (int i = 0; i < 36 && n2 > 0; ++i) {
            int n3;
            ItemStack itemStack = AutoWarden.mc.player.getInventory().getStack(i);
            FoodComponent foodComponent = (FoodComponent)itemStack.get(DataComponentTypes.FOOD);
            if (foodComponent == null || set.contains(itemStack.getItem()) || itemStack.contains(DataComponentTypes.CUSTOM_NAME)) continue;
            if (itemStack.isOf(Items.ENCHANTED_GOLDEN_APPLE)) {
                n3 = 3;
            } else if (itemStack.isOf(Items.GOLDEN_APPLE)) {
                n3 = 2;
            } else {
                int n4 = n3 = set2.contains(itemStack.getItem()) ? 1 : 0;
            }
            if (n3 >= n2) continue;
            n2 = n3;
            n = i;
        }
        return n;
    }

    private int priorityMultiplier(int n) {
        double d = n;
        double d2 = this.lootPriority.is("\u041d\u0438\u0437\u043a\u0438\u0439") ? 1.5 : (this.lootPriority.is("\u0410\u0445\u0443\u0435\u043d\u043d\u044b\u0439") ? 0.80000014538821 : 1.0);
        return (int)(d * d2);
    }

    private boolean shouldEscape() {
        boolean bl = this.isWardenAggro();
        if ((bl || this.inventoryCount() > this.priorityMultiplier(20) || AutoWarden.mc.player.getHungerManager().getFoodLevel() < 8 || this.chestOpenCounts.values().stream().filter(n -> n >= 2).count() >= 3L && AutoWarden.mc.player.age % 30 == 0) && AutoWarden.mc.player.age > 100) {
            if (bl) {
                this.died = true;
            }
            this.state = AccountData.ESCAPE;
            return true;
        }
        if (!this.isPvpActive() && this.inventoryCount() > this.priorityMultiplier(8)) {
            this.state = AccountData.ESCAPE;
            return true;
        }
        int n2 = this.pvpTimeRemaining();
        if (n2 >= 0 && n2 < 7 && !this.isPlayerNearby(14.0) && this.inventoryCount() > this.priorityMultiplier(7)) {
            this.state = AccountData.ESCAPE;
            return true;
        }
        return false;
    }

    private void collect() {
        boolean bl;
        StatusEffectInstance statusEffectInstance = AutoWarden.mc.player.getStatusEffect(StatusEffects.INVISIBILITY);
        boolean bl2 = bl = AutoWarden.mc.player.hasStatusEffect(StatusEffects.GLOWING) || statusEffectInstance != null && statusEffectInstance.getDuration() >= 400;
        if (!bl && statusEffectInstance == null && this.invisibilityCount() < 1 && AutoWarden.mc.player.age % 5 == 0 && !this.isPvpActive()) {
            this.state = AccountData.ESCAPE;
            return;
        }
        if (!bl) {
            this.drinkInvisibilityPotion();
        }
        if (!this.isInFarmArea()) {
            if (AutoWarden.mc.player.age % 50 == 0) {
                AutoWarden.mc.player.networkHandler.sendChatCommand("home");
                ChatMessageUtils.addChatMessage(AutoWarden.fmt("&7[AW] &f\u0422\u0435\u043b\u0435\u043f\u043e\u0440\u0442\u0438\u0440\u0443\u044e\u0441\u044c \u043d\u0430 /home &7(\u0442\u043e\u0447\u043a\u0430 \u0434\u043e\u043c\u0430 \u0434\u043e\u043b\u0436\u043d\u0430 \u0441\u0442\u043e\u044f\u0442\u044c \u043d\u0430 \u0444\u0435\u0440\u043c\u0435 \u0432\u0430\u0440\u0434\u0435\u043d\u043e\u0432)"));
            }
        } else if (bl) {
            int n;
            int n2 = n = this.useSpeed.getValue() != false && AutoWarden.mc.player.getStatusEffect(StatusEffects.SPEED) == null ? this.findSlot(this::isSpeedPotion) : -1;
            if (n < 0 || !this.addUseTask(n)) {
                this.handleChest();
            }
        }
    }

    private boolean isWardenAggro() {
        if (AutoWarden.mc.player.age < this.roarTimer) {
            for (Entity entity : AutoWarden.mc.world.getEntities()) {
                WardenEntity wardenEntity;
                double d;
                if (!(entity instanceof WardenEntity) || !((d = AutoWarden.mc.player.squaredDistanceTo((Entity)(wardenEntity = (WardenEntity)entity))) < 900.0) || !this.isWardenFacing(wardenEntity) || !(d < 16.0) && !this.isWardenApproaching(wardenEntity)) continue;
                return true;
            }
            return false;
        }
        return false;
    }

    private boolean isWardenApproaching(WardenEntity wardenEntity) {
        return (AutoWarden.mc.player.getX() - wardenEntity.getX()) * (wardenEntity.getX() - wardenEntity.lastX) + (AutoWarden.mc.player.getZ() - wardenEntity.getZ()) * (wardenEntity.getZ() - wardenEntity.lastZ) > 0.010000003841705648;
    }

    private boolean isWardenFacing(WardenEntity wardenEntity) {
        double d = Math.toDegrees(Math.atan2(-(AutoWarden.mc.player.getX() - wardenEntity.getX()), AutoWarden.mc.player.getZ() - wardenEntity.getZ()));
        return Math.abs((((double)wardenEntity.getBodyYaw() - d) % 360.0 + 540.0) % 360.0 - 180.0) < 10.0;
    }

    private void handleEscape() {
        if (this.isOnTargetAnarchy()) {
            this.state = AccountData.SAVE;
            return;
        }
        if (this.isWardenAggro() && this.isPvpActive()) {
            this.findEscapeSpot(true);
            return;
        }
        BlockPos blockPos = this.findNearestChest();
        if (AutoWarden.mc.currentScreen instanceof GenericContainerScreen || blockPos != null && AutoWarden.esp().getRemainingTime(blockPos) < 0L && AutoWarden.mc.player.getEyePos().squaredDistanceTo(Vec3d.ofCenter((Vec3i)blockPos)) <= 16.0) {
            this.handleChest();
            return;
        }
        if (this.isPvpActive()) {
            if (this.inventoryCount() >= 23 || this.isPlayerNearby(2.0) || this.pvpTimeRemaining() <= 16 || blockPos == null) {
                this.findEscapeSpot(true);
                return;
            }
            this.handleChest();
            return;
        }
        this.state = AccountData.SAVE;
    }

    private void findEscapeSpot(boolean bl) {
        this.closeScreen();
        this.moveToHotbar();
        BlockPos blockPos = null;
        double d = -1.0;
        int n = AutoWarden.mc.player.getBlockPos().getY();
        for (int i = 0; i < 360; i += 30) {
            int n2;
            int n3 = this.clampX((int)(AutoWarden.mc.player.getX() + Math.cos(Math.toRadians(i)) * 25.0));
            double d2 = this.escapeScore(n3, n2 = this.clampZ((int)(AutoWarden.mc.player.getZ() + Math.sin(Math.toRadians(i)) * 25.0)), bl);
            if (!(d2 > d)) continue;
            d = d2;
            blockPos = new BlockPos(n3, n, n2);
        }
        this.pathTo(blockPos);
    }

    private void pathTo(BlockPos blockPos) {
        if (blockPos != null && (AutoWarden.mc.player.age % 10 == 0 || !this.isMoving() && AutoWarden.mc.player.age % 5 == 0)) {
            BaritoneIntegration.setPath(new BlockPos(this.clampX(blockPos.getX()), blockPos.getY(), this.clampZ(blockPos.getZ())));
        }
    }

    private void cancelPathing() {
        BaritoneIntegration.cancel();
    }

    private void debugOutput() {
        String string = BaritoneIntegration.isConnected() ? (BaritoneIntegration.hasPath() ? "\u0438\u0434\u0451\u0442" : "\u0441\u0442\u043e\u0438\u0442") : "\u043d\u0435 \u043d\u0430\u0439\u0434\u0435\u043d";
        ChatMessageUtils.addChatMessage(AutoWarden.fmt("&7[AW] \u0441\u043e\u0441\u0442\u043e\u044f\u043d\u0438\u0435 &f" + String.valueOf((Object)this.state) + " &7| \u0430\u043d\u0430\u0440\u0445\u0438\u044f &f" + AutoWarden.serverAnarchy() + "&7, \u043d\u0443\u0436\u043d\u0430 &f" + this.currentAnarchy() + " &7(\u0441\u043f\u0438\u0441\u043e\u043a: &f" + this.anarchyList.size() + "&7) | \u0432 \u0437\u043e\u043d\u0435 \u0444\u0435\u0440\u043c\u044b &f" + this.isInFarmArea() + " &7| \u0441\u0443\u043d\u0434\u0443\u043a\u043e\u0432 \u0443 ESP &f" + AutoWarden.esp().scanChests().size() + " &7| \u0432\u0430\u0440\u0434\u0435\u043d &f" + this.isWardenAggro() + " &7| \u043f\u0432\u043f &f" + this.isPvpActive() + " &7| baritone: &f" + string));
        ChatMessageUtils.addChatMessage(AutoWarden.fmt("&7[AW] \u0437\u0430\u0441\u0442\u0440\u044f\u043b(r) &c" + this.isStuck() + " &7| \u0434\u0432\u0438\u0433\u0430\u044e\u0441\u044c(L) &f" + this.isMoving() + " &7| \u0432 \u0431\u043b\u043e\u043a\u0435(s) &f" + this.isInsideBlock() + " &7| \u0441\u0432\u0435\u0447\u0438 &f" + (AutoWarden.mc.world.getBlockState(AutoWarden.mc.player.getBlockPos()).isIn(BlockTags.CANDLES) || AutoWarden.mc.world.getBlockState(AutoWarden.mc.player.getBlockPos().down()).isIn(BlockTags.CANDLES))));
        BlockPos blockPos = this.findChestInHand(true);
        BlockPos blockPos2 = this.findNearestReceiver();
        ChatMessageUtils.addChatMessage(AutoWarden.fmt("&7[AW] \u043b\u0443\u0442 \u0432 \u0438\u043d\u0432\u0435\u043d\u0442\u0430\u0440\u0435(R) &f" + this.hasLoot() + " &7| \u043f\u0440\u0438\u0451\u043c\u043d\u0438\u043a \u0432 \u0440\u0443\u043a\u0435 &f" + (blockPos == null ? "\u043d\u0435\u0442" : String.valueOf(blockPos)) + " &7| \u0431\u043b\u0438\u0436\u0430\u0439\u0448\u0438\u0439 \u043f\u0440\u0438\u0451\u043c\u043d\u0438\u043a &f" + (String)(blockPos2 == null ? "\u043d\u0435 \u043d\u0430\u0439\u0434\u0435\u043d \u0432 \u0440\u0430\u0434\u0438\u0443\u0441\u0435 16" : String.valueOf(blockPos2) + " (" + (int)Math.sqrt(AutoWarden.mc.player.squaredDistanceTo(Vec3d.ofCenter((Vec3i)blockPos2))) + " \u0431\u043b.)") + " &7| \u044d\u043a\u0440\u0430\u043d &f" + (AutoWarden.mc.currentScreen == null ? "\u043d\u0435\u0442" : AutoWarden.mc.currentScreen.getClass().getSimpleName())));
    }

    private static String fmt(String string) {
        return string.replace('&', '\u00a7');
    }

    private BlockPos findNearestReceiver() {
        BlockPos blockPos = AutoWarden.mc.player.getBlockPos();
        BlockPos.Mutable mutable = new BlockPos.Mutable();
        BlockPos blockPos2 = null;
        double d = Double.MAX_VALUE;
        for (int i = -16; i <= 16; ++i) {
            for (int j = -6; j <= 6; ++j) {
                for (int k = -16; k <= 16; ++k) {
                    double d2;
                    mutable.set(blockPos.getX() + i, blockPos.getY() + j, blockPos.getZ() + k);
                    if (!AutoWarden.mc.world.getBlockState((BlockPos)mutable).isOf(Blocks.CHEST) || !this.isHopperChest((BlockPos)mutable) || !AutoWarden.mc.world.getBlockState(mutable.up()).isAir() || !((d2 = AutoWarden.mc.player.squaredDistanceTo(Vec3d.ofCenter((Vec3i)mutable))) < d)) continue;
                    d = d2;
                    blockPos2 = mutable.toImmutable();
                }
            }
        }
        return blockPos2;
    }

    private double escapeScore(int n, int n2, boolean bl) {
        double d = 1.7976922776554316E308;
        for (Entity entity : AutoWarden.mc.world.getEntities()) {
            if (entity == AutoWarden.mc.player || !(entity instanceof PlayerEntity) && (!bl || !(entity instanceof WardenEntity))) continue;
            d = Math.min(d, Math.hypot(entity.getX() - (double)n, entity.getZ() - (double)n2));
        }
        return d;
    }

    private int inventoryCount() {
        int n = 0;
        for (int i = 0; i < 36; ++i) {
            if (AutoWarden.mc.player.getInventory().getStack(i).isEmpty()) continue;
            ++n;
        }
        return n;
    }

    private boolean isInFarmArea() {
        return AutoWarden.mc.world.getRegistryKey().getValue().toString().equals("minecraft:overworld") && AutoWarden.mc.player.getX() <= -1921.0 && AutoWarden.mc.player.getX() >= -2070.0 && AutoWarden.mc.player.getZ() <= -1929.0 && AutoWarden.mc.player.getZ() >= -2076.0;
    }

    private void updateFarmArea() {
        this.farmArea = new Box(-2070.0, (double)AutoWarden.mc.player.getBlockPos().getY(), -2076.0, -1921.0, (double)AutoWarden.mc.player.getBlockPos().getY(), -1929.0);
    }

    private boolean isInsideFarmArea() {
        return this.farmArea != null && AutoWarden.mc.player.getX() >= this.farmArea.minX && AutoWarden.mc.player.getX() <= this.farmArea.maxX && AutoWarden.mc.player.getZ() >= this.farmArea.minZ && AutoWarden.mc.player.getZ() <= this.farmArea.maxZ;
    }

    private int clampX(int n) {
        return this.farmArea == null ? n : (int)Math.max(this.farmArea.minX + 10.0, Math.min(this.farmArea.maxX - 10.0, (double)n));
    }

    private int clampZ(int n) {
        return this.farmArea == null ? n : (int)Math.max(this.farmArea.minZ + 10.0, Math.min(this.farmArea.maxZ - 10.0, (double)n));
    }

    private void handleChest() {
        double d;
        long l;
        BlockPos blockPos;
        boolean bl;
        Screen screen = AutoWarden.mc.currentScreen;
        if (screen instanceof GenericContainerScreen) {
            GenericContainerScreen genericContainerScreen = (GenericContainerScreen)screen;
            this.handleLootScreen(genericContainerScreen);
            return;
        }
        BlockPos blockPos2 = this.findNearestChest();
        if (blockPos2 == null) {
            blockPos2 = this.findBestChest();
        }
        boolean bl2 = bl = blockPos2 != null && this.targetChest != null && !blockPos2.equals((Object)this.targetChest) && AutoWarden.esp().getRemainingTime(this.targetChest) > 25000L;
        if (!bl) {
            this.counter.reset();
        }
        if (!bl || this.counter.reached(1000L)) {
            this.targetChest = blockPos2;
        }
        if ((blockPos = this.targetChest) == null && AutoWarden.mc.player.age % 40 == 0) {
            this.state = AccountData.ESCAPE;
            this.died = true;
        }
        long l2 = l = blockPos == null ? Long.MAX_VALUE : AutoWarden.esp().getRemainingTime(blockPos);
        if (blockPos != null && l > 2200L && this.isPlayerNear(blockPos, 7.0)) {
            BlockPos blockPos3 = this.findStandSpot(blockPos);
            if (blockPos3 != null) {
                if (AutoWarden.mc.player.squaredDistanceTo(Vec3d.ofCenter((Vec3i)blockPos3)) > 2.0) {
                    this.pathTo(blockPos3);
                    return;
                }
                this.cancelPathing();
                return;
            }
            return;
        }
        if (l > 6000L) {
            if (blockPos != null) {
                this.pathTo(this.orbitSpot(blockPos));
            }
            return;
        }
        double d2 = d = blockPos == null ? Double.MAX_VALUE : AutoWarden.mc.player.getEyePos().squaredDistanceTo(Vec3d.ofCenter((Vec3i)blockPos));
        if (d <= 20.0) {
            boolean bl3;
            boolean bl4 = bl3 = l <= 2000L;
            if (blockPos != null && bl3 && this.chestOpenCounts.getOrDefault(blockPos, 0) < 4) {
                if (this.interactChest(blockPos, 1)) {
                    this.waitForLoot = l >= 0L;
                    this.lootWaitStart = System.currentTimeMillis();
                    this.chestOpenCounts.merge(blockPos, 1, Integer::sum);
                    return;
                }
                return;
            }
            return;
        }
        if (d > 10.0) {
            this.moveToHotbar();
        }
        this.pathTo(this.findStandSpot(blockPos));
    }

    private void handleLootScreen(GenericContainerScreen genericContainerScreen) {
        if (this.isMoving()) {
            this.cancelPathing();
        }
        if (this.waitForLoot && !this.hasContainerItems(genericContainerScreen)) {
            if (System.currentTimeMillis() - this.lootWaitStart > 4500L) {
                this.waitForLoot = false;
                this.closeScreen();
            }
            return;
        }
        this.waitForLoot = false;
        this.quickMoveLoot(genericContainerScreen);
    }

    private boolean hasContainerItems(GenericContainerScreen genericContainerScreen) {
        for (Slot slot : ((GenericContainerScreenHandler)genericContainerScreen.getScreenHandler()).slots) {
            if (slot.inventory == AutoWarden.mc.player.getInventory() || ((net.minecraft.screen.slot.Slot)slot).getStack().isEmpty()) continue;
            return true;
        }
        return false;
    }

    private BlockPos orbitSpot(BlockPos blockPos) {
        double d = (double)(AutoWarden.mc.player.age / 40) * 2.4000011930854526;
        return new BlockPos(this.clampX(blockPos.getX() + (int)(Math.cos(d) * 10.0)), blockPos.getY(), this.clampZ(blockPos.getZ() + (int)(Math.sin(d) * 10.0)));
    }

    private BlockPos findBestChest() {
        WardenChestEspModule WardenChestEspModule2 = AutoWarden.esp();
        BlockPos blockPos = null;
        long l = 45000L;
        for (BlockPos blockPos2 : WardenChestEspModule2.scanChests()) {
            long l2 = WardenChestEspModule2.getRemainingTime(blockPos2);
            if (l2 < 0L || l2 >= l || !this.hasStandSpot(blockPos2) || this.isNearWarden(blockPos2) || this.isArmoredPlayerNear(blockPos2)) continue;
            l = l2;
            blockPos = blockPos2;
        }
        return blockPos;
    }

    private BlockPos findNearestChest() {
        WardenChestEspModule WardenChestEspModule2 = AutoWarden.esp();
        BlockPos blockPos = null;
        int n = 99;
        double d = 1.7976922776554316E308;
        for (BlockPos blockPos2 : WardenChestEspModule2.scanChests()) {
            if (!this.hasStandSpot(blockPos2) || this.isArmoredPlayerNear(blockPos2)) continue;
            double d2 = AutoWarden.mc.player.getEyePos().squaredDistanceTo(Vec3d.ofCenter((Vec3i)blockPos2));
            long l = WardenChestEspModule2.getRemainingTime(blockPos2);
            if (this.isNearWarden(blockPos2) && (l >= 0L || !(d2 <= 16.0)) || l < 0L && this.chestOpenCounts.getOrDefault(blockPos2, 0) >= 3) continue;
            int n2 = -1;
            if (l < 0L && d2 <= 25.0) {
                n2 = 0;
            } else if (l >= 0L && l <= 5000L && d2 <= 144.0) {
                n2 = 1;
            } else if (l < 0L && d2 <= 144.0) {
                n2 = 2;
            } else if (l >= 0L && l <= 15000L && d2 <= 625.0) {
                n2 = 3;
            } else if (l < 0L) {
                n2 = 4;
            }
            if (n2 < 0) continue;
            double d3 = Vec3d.ofCenter((Vec3i)blockPos2).y - AutoWarden.mc.player.getEyeY();
            double d4 = (double)blockPos2.getX() + 0.5 - AutoWarden.mc.player.getX();
            double d5 = (double)blockPos2.getZ() + 0.5 - AutoWarden.mc.player.getZ();
            double d6 = d4 * d4 + d5 * d5 + (double)(d3 > 0.0 ? 2 : 1) * d3 * d3;
            if (n2 >= n && (n2 != n || !(d6 < d))) continue;
            n = n2;
            d = d6;
            blockPos = blockPos2;
        }
        return blockPos;
    }

    private boolean isPlayerNearby(double d) {
        for (Entity entity : AutoWarden.mc.world.getEntities()) {
            PlayerEntity playerEntity;
            if (!(entity instanceof PlayerEntity) || (playerEntity = (PlayerEntity)entity) == AutoWarden.mc.player || !(AutoWarden.mc.player.squaredDistanceTo((Entity)playerEntity) < d * d)) continue;
            return true;
        }
        return false;
    }

    private void quickMoveLoot(GenericContainerScreen genericContainerScreen) {
        if (this.isMoving()) {
            this.cancelPathing();
            return;
        }
        if (!((GenericContainerScreenHandler)genericContainerScreen.getScreenHandler()).getCursorStack().isEmpty()) {
            AutoWarden.mc.player.closeHandledScreen();
            return;
        }
        ArrayList<Object> arrayList = new ArrayList<Object>();
        for (Object object : ((GenericContainerScreenHandler)genericContainerScreen.getScreenHandler()).slots) {
            if (((Slot)object).inventory == AutoWarden.mc.player.getInventory() || ((net.minecraft.screen.slot.Slot)object).getStack().isEmpty()) continue;
            arrayList.add(object);
        }
        arrayList.sort((slot, slot2) -> Integer.compare(this.itemValue(((net.minecraft.screen.slot.Slot)slot2).getStack()), this.itemValue(((net.minecraft.screen.slot.Slot)slot).getStack())));
        int n = 0;
        for (Slot slot3 : (Iterable<Slot>)(Iterable<?>)arrayList) {
            if (n >= 14) break;
            ItemStack itemStack = slot3.getStack();
            if (this.dropJunk.getValue().booleanValue() && this.isJunk(itemStack) && !this.isRequiredSupply(itemStack)) {
                this.clickSlot(genericContainerScreen, slot3, 1, SlotActionType.THROW);
                ++n;
                continue;
            }
            int n2 = this.neededCount(itemStack);
            if (n2 >= itemStack.getCount()) {
                this.clickSlot(genericContainerScreen, slot3, 0, SlotActionType.QUICK_MOVE);
            } else if (n2 > 0) {
                this.clickSlot(genericContainerScreen, slot3, 0, SlotActionType.PICKUP);
                Slot slot4 = this.findScreenSlot(genericContainerScreen, true, ItemStack::isEmpty);
                for (int i = 0; i < n2 && slot4 != null; ++i) {
                    this.clickSlot(genericContainerScreen, slot4, 1, SlotActionType.PICKUP);
                }
                this.clickSlot(genericContainerScreen, slot3, 0, SlotActionType.PICKUP);
            } else {
                if (!this.hasFreeInventorySlot()) break;
                this.clickSlot(genericContainerScreen, slot3, 0, SlotActionType.QUICK_MOVE);
            }
            ++n;
        }
        if (n == 0) {
            this.closeScreen();
        }
    }

    private boolean hasFreeInventorySlot() {
        for (int i = 0; i < 36; ++i) {
            if (!AutoWarden.mc.player.getInventory().getStack(i).isEmpty()) continue;
            return true;
        }
        return false;
    }

    private int itemValue(ItemStack itemStack) {
        if (itemStack.isEmpty()) {
            return -1;
        }
        if (this.isInvisibilityPotion(itemStack) || this.useSpeed.getValue().booleanValue() && this.isSpeedPotion(itemStack)) {
            return 1200;
        }
        if (itemStack.isOf(Items.GOLDEN_CARROT)) {
            return 1100;
        }
        if (this.isServerValuable(itemStack)) {
            return 1050;
        }
        Item item = itemStack.getItem();
        if (TOP_VALUE_LOOT.contains(item)) {
            return 1000;
        }
        if (itemStack.isIn(ItemTags.SHULKER_BOXES)) {
            return 950;
        }
        if (HIGH_VALUE_LOOT.contains(item)) {
            return 900;
        }
        if (!((ItemEnchantmentsComponent)itemStack.getOrDefault(DataComponentTypes.ENCHANTMENTS, (Object)ItemEnchantmentsComponent.DEFAULT)).isEmpty()) {
            return 800;
        }
        if (MID_VALUE_LOOT.contains(item)) {
            return 700;
        }
        return 500;
    }

    private boolean isServerValuable(ItemStack itemStack) {
        if (itemStack.isOf(Items.DRAGON_HEAD) || itemStack.isOf(Items.NETHER_STAR)) {
            return true;
        }
        String string = this.plainName(itemStack);
        if (string.isEmpty()) {
            return false;
        }
        if (string.contains("\u0442\u0430\u043b\u0438\u0441\u043c\u0430\u043d") || string.contains("\u0441\u0444\u0435\u0440") || string.contains("\u0430\u043c\u0443\u043b\u0435\u0442")) {
            return true;
        }
        if (string.contains("\u0437\u0435\u043b\u044c\u0435") && !this.isInvisibilityPotion(itemStack) && !this.isSpeedPotion(itemStack)) {
            return true;
        }
        return string.contains("\u0437\u0432\u0435\u0437\u0434\u0430 \u044d\u043d\u0434\u0435\u0440\u0430") || string.contains("\u0433\u043e\u043b\u043e\u0432\u0430 \u0434\u0440\u0430\u043a\u043e\u043d\u0430");
    }

    private String plainName(ItemStack itemStack) {
        String string = itemStack.getName().getString();
        return string == null ? "" : string.replaceAll("(?i)\u00a7[0-9A-FK-OR]", "").toLowerCase(Locale.ROOT);
    }

    private boolean dropJunkItems() {
        if (!this.dropJunk.getValue().booleanValue() || AutoWarden.mc.currentScreen != null || this.hasTasks() || AutoWarden.mc.player.age % 2 != 0) {
            return false;
        }
        for (int i = 0; i < 36; ++i) {
            ItemStack itemStack = AutoWarden.mc.player.getInventory().getStack(i);
            if (itemStack.isEmpty() || !this.isJunk(itemStack) || this.isRequiredSupply(itemStack)) continue;
            AutoWarden.mc.interactionManager.clickSlot(AutoWarden.mc.player.playerScreenHandler.syncId, AutoWarden.normalizeSlot(i), 1, SlotActionType.THROW, (PlayerEntity)AutoWarden.mc.player);
            return true;
        }
        return false;
    }

    private boolean isRequiredSupply(ItemStack itemStack) {
        return this.isInvisibilityPotion(itemStack) || this.useSpeed.getValue() != false && this.isSpeedPotion(itemStack) || itemStack.isOf(Items.GOLDEN_CARROT) || itemStack.get(DataComponentTypes.FOOD) != null;
    }

    private BlockPos findStandSpot(BlockPos blockPos) {
        for (int i = -1; i <= 1; ++i) {
            for (int j = -1; j <= 1; ++j) {
                BlockPos blockPos2;
                if (i == 0 && j == 0 || !AutoWarden.mc.world.getBlockState(blockPos2 = blockPos.add(i, 0, j)).isAir() || !AutoWarden.mc.world.getBlockState(blockPos2.up()).isAir() || AutoWarden.mc.world.getBlockState(blockPos2.down()).isAir() || !this.canReachChest(blockPos2, blockPos)) continue;
                return blockPos2;
            }
        }
        if (AutoWarden.mc.world.getBlockState(blockPos.up()).isAir() && AutoWarden.mc.world.getBlockState(blockPos.up().up()).isAir() && this.canReachChest(blockPos.up(), blockPos)) {
            return blockPos.up();
        }
        return null;
    }

    private boolean canReachChest(BlockPos blockPos, BlockPos blockPos2) {
        return this.findVisiblePoint(Vec3d.ofCenter((Vec3i)blockPos).add(0.0, (double)AutoWarden.mc.player.getEyeHeight(AutoWarden.mc.player.getPose()) - 0.5, 0.0), blockPos2) != null;
    }

    private Vec3d findVisiblePoint(Vec3d vec3d, BlockPos blockPos) {
        Vec3d vec3d2 = Vec3d.ofCenter((Vec3i)blockPos);
        Vec3d vec3d3 = null;
        double d = Double.MAX_VALUE;
        for (double d2 = -0.3999999563044224; d2 <= 0.41000000193542635; d2 += 0.4000000009895358) {
            for (double d3 = -0.3999999563044224; d3 <= 0.41000000193542635; d3 += 0.4000000009895358) {
                for (double d4 = -0.3999999563044224; d4 <= 0.41000000193542635; d4 += 0.4000000009895358) {
                    Vec3d vec3d4 = vec3d2.add(d2, d3, d4);
                    double d5 = vec3d4.squaredDistanceTo(vec3d2);
                    if (!(d5 < d) || !AutoWarden.mc.world.raycast(new RaycastContext(vec3d, vec3d4, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, (Entity)AutoWarden.mc.player)).getBlockPos().equals((Object)blockPos)) continue;
                    d = d5;
                    vec3d3 = vec3d4;
                }
            }
        }
        return vec3d3;
    }

    private boolean isNearWarden(BlockPos blockPos) {
        for (BlockPos blockPos2 : this.wardenPositions.keySet()) {
            if (!(blockPos2.getSquaredDistance((Vec3i)blockPos) < 25.0)) continue;
            return true;
        }
        return false;
    }

    private boolean isArmoredPlayerNear(BlockPos blockPos) {
        for (Entity entity : AutoWarden.mc.world.getEntities()) {
            PlayerEntity playerEntity;
            if (!(entity instanceof PlayerEntity) || (playerEntity = (PlayerEntity)entity) == AutoWarden.mc.player || !(playerEntity.getEntityPos().squaredDistanceTo(Vec3d.ofCenter((Vec3i)blockPos)) < 20.0) || !Stream.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET).anyMatch(equipmentSlot -> AutoWarden.isEquippedFor(playerEntity, equipmentSlot))) continue;
            return true;
        }
        return false;
    }

    private static boolean isEquippedFor(PlayerEntity playerEntity, EquipmentSlot equipmentSlot) {
        EquippableComponent equippableComponent = (EquippableComponent)playerEntity.getEquippedStack(equipmentSlot).get(DataComponentTypes.EQUIPPABLE);
        return equippableComponent != null && equippableComponent.slot() == equipmentSlot;
    }

    private boolean isPlayerNear(BlockPos blockPos, double d) {
        for (Entity entity : AutoWarden.mc.world.getEntities()) {
            PlayerEntity playerEntity;
            if (!(entity instanceof PlayerEntity) || (playerEntity = (PlayerEntity)entity) == AutoWarden.mc.player || !(playerEntity.getEntityPos().squaredDistanceTo(Vec3d.ofCenter((Vec3i)blockPos)) < d * d)) continue;
            return true;
        }
        return false;
    }

    private boolean hasStandSpot(BlockPos blockPos) {
        return this.findStandSpot(blockPos) != null;
    }

    private void drinkInvisibilityPotion() {
        int n = this.findSlot(this::isInvisibilityPotion);
        if (n >= 0 && AutoWarden.mc.player.age > 20) {
            this.addUseTask(n);
        }
    }

    private int findSlot(Predicate<ItemStack> predicate) {
        for (int i = 0; i < 36; ++i) {
            if (!predicate.test(AutoWarden.mc.player.getInventory().getStack(i))) continue;
            return i;
        }
        return -1;
    }

    private void transition(boolean bl, boolean bl2, AccountData iillilliilliillilliliili2) {
        if (!bl) {
            if (this.closeScreen()) {
                this.state = iillilliilliillilliliili2;
            }
            return;
        }
        Screen screen = AutoWarden.mc.currentScreen;
        if (screen instanceof GenericContainerScreen) {
            GenericContainerScreen genericContainerScreen = (GenericContainerScreen)screen;
            if (!bl2) {
                this.sortInventory(genericContainerScreen);
            } else {
                this.moveLootToHopper(genericContainerScreen);
            }
            return;
        }
        BlockPos blockPos = this.findChestInHand(bl2);
        BlockPos standSpot = null;
        if (blockPos == null && AutoWarden.mc.player.age % 10 == 0 && (blockPos = this.findNearestStorageChest(bl2, 16)) != null && (standSpot = this.findStandSpot(blockPos)) != null && AutoWarden.mc.player.squaredDistanceTo(Vec3d.ofCenter((Vec3i)standSpot)) > 2.0) {
            this.pathTo(standSpot);
            return;
        }
        if (blockPos == null) {
            if (AutoWarden.mc.currentScreen == null && AutoWarden.mc.player.age % 80 == 0) {
                ChatMessageUtils.addChatMessage(AutoWarden.fmt(bl2 ? "&7[AW] &f\u0420\u044f\u0434\u043e\u043c \u043d\u0435\u0442 \u0441\u0443\u043d\u0434\u0443\u043a\u0430-\u043f\u0440\u0438\u0451\u043c\u043d\u0438\u043a\u0430 &7(\u0441\u0443\u043d\u0434\u0443\u043a \u043d\u0430\u0434 \u0432\u043e\u0440\u043e\u043d\u043a\u043e\u0439, 3-4 \u0431\u043b\u043e\u043a\u0430) \u2014 \u043d\u0435\u043a\u0443\u0434\u0430 \u0441\u0434\u0430\u0432\u0430\u0442\u044c \u043b\u0443\u0442" : "&7[AW] &f\u0420\u044f\u0434\u043e\u043c \u043d\u0435\u0442 \u0441\u0443\u043d\u0434\u0443\u043a\u0430 \u0441 \u043a\u0438\u0442\u043e\u043c &7(\u0437\u0435\u043b\u044c\u0435 \u043d\u0435\u0432\u0438\u0434\u0438\u043c\u043e\u0441\u0442\u0438 + 3 \u0437\u043e\u043b\u043e\u0442\u044b\u0435 \u043c\u043e\u0440\u043a\u043e\u0432\u0438, 3-4 \u0431\u043b\u043e\u043a\u0430, \u0432 \u0437\u043e\u043d\u0435 \u0432\u0438\u0434\u0438\u043c\u043e\u0441\u0442\u0438)"));
            }
            return;
        }
        this.interactChest(blockPos, 2);
    }

    private BlockPos findNearestStorageChest(boolean bl, int n) {
        BlockPos blockPos = AutoWarden.mc.player.getBlockPos();
        BlockPos.Mutable mutable = new BlockPos.Mutable();
        BlockPos blockPos2 = null;
        double d = Double.MAX_VALUE;
        for (int i = -n; i <= n; ++i) {
            for (int j = -6; j <= 6; ++j) {
                for (int k = -n; k <= n; ++k) {
                    double d2;
                    BlockPos blockPos3;
                    mutable.set(blockPos.getX() + i, blockPos.getY() + j, blockPos.getZ() + k);
                    if (!AutoWarden.mc.world.getBlockState((BlockPos)mutable).isOf(Blocks.CHEST) || this.isHopperChest((BlockPos)mutable) != bl || !AutoWarden.mc.world.getBlockState(mutable.up()).isAir() || this.findStandSpot(blockPos3 = mutable.toImmutable()) == null || !((d2 = AutoWarden.mc.player.squaredDistanceTo(Vec3d.ofCenter((Vec3i)blockPos3))) < d)) continue;
                    d = d2;
                    blockPos2 = blockPos3;
                }
            }
        }
        return blockPos2;
    }

    private boolean interactChest(BlockPos blockPos, int n) {
        Vec3d vec3d;
        Vec3d vec3d2;
        block7: {
            block6: {
                if (blockPos == null || AutoWarden.mc.currentScreen instanceof GenericContainerScreen) {
                    return false;
                }
                vec3d2 = AutoWarden.mc.player.getEyePos();
                vec3d = this.findVisiblePoint(vec3d2, blockPos);
                if (vec3d == null) {
                    return false;
                }
                RotationState iilliiliilililli2 = this.computeRotation(vec3d2, vec3d);
                float f = (float)AutoWarden.mc.player.age + mc.getRenderTickCounter().getTickProgress(false);
                float f2 = (float)((Math.sin(f * 0.31f) * 0.5 + Math.sin(f * 0.73f + 1.1f) * 0.3000000317022817 + Math.sin(f * 1.7f + 2.6f) * 0.1999999860971588) * 8.0);
                TargetESP.update(new RotationState(iilliiliilililli2.getYaw() + f2, MathHelper.clamp((float)(iilliiliilililli2.getPitch() + f2 / 4.0f), (float)-90.0f, (float)90.0f)), 120.0f, 120.0f, 120.0f, 120.0f, 2, 20, false);
                if (AutoWarden.mc.player.age % n != 0) break block6;
                RotationState iilliiliilililli3 = new RotationState((Entity)AutoWarden.mc.player);
                if (!((double)iilliiliilililli3.getDelta(iilliiliilililli2) > 5.0)) break block7;
            }
            return false;
        }
        BlockHitResult blockHitResult = AutoWarden.mc.world.raycast(new RaycastContext(vec3d2, vec3d, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, (Entity)AutoWarden.mc.player));
        if (!blockHitResult.getBlockPos().equals((Object)blockPos)) {
            return false;
        }
        AutoWarden.mc.interactionManager.interactBlock(AutoWarden.mc.player, Hand.MAIN_HAND, blockHitResult);
        AutoWarden.mc.player.swingHand(Hand.MAIN_HAND);
        return true;
    }

    private RotationState computeRotation(Vec3d vec3d, Vec3d vec3d2) {
        double d = vec3d2.x - vec3d.x;
        double d2 = vec3d2.y - vec3d.y;
        double d3 = vec3d2.z - vec3d.z;
        double d4 = Math.sqrt(d * d + d3 * d3);
        float f = (float)Math.toDegrees(Math.atan2(-d, d3));
        float f2 = (float)(-Math.toDegrees(Math.atan2(d2, d4)));
        return new RotationState(f, f2);
    }

    private boolean isMoving() {
        return AutoWarden.mc.player.getVelocity().horizontalLengthSquared() > 0.002500001077917312;
    }

    private void moveToHotbar() {
        int n;
        if (AutoWarden.mc.player.getMainHandStack().isEmpty()) {
            return;
        }
        for (n = 0; n < 9; ++n) {
            if (!AutoWarden.mc.player.getInventory().getStack(n).isEmpty()) continue;
            AutoWarden.mc.player.getInventory().setSelectedSlot(n);
            return;
        }
        for (n = 9; n < 36; ++n) {
            if (!AutoWarden.mc.player.getInventory().getStack(n).isEmpty()) continue;
            if (AutoWarden.mc.player.age % 10 >= 2 && this.isMoving()) {
                this.cancelPathing();
            }
            if (AutoWarden.mc.player.age % 10 == 4) {
                this.enqueueMove(AutoWarden.mc.player.getInventory().getSelectedSlot(), n);
                return;
            }
            return;
        }
    }

    private boolean closeScreen() {
        if (AutoWarden.mc.currentScreen instanceof GenericContainerScreen && AutoWarden.mc.player.age % 2 == 0) {
            this.waitForLoot = false;
            AutoWarden.mc.player.closeHandledScreen();
        }
        return !(AutoWarden.mc.currentScreen instanceof GenericContainerScreen);
    }

    private void moveLootToHopper(GenericContainerScreen genericContainerScreen) {
        if (AutoWarden.mc.player.age % 2 != 0) {
            return;
        }
        boolean bl = false;
        boolean bl2 = false;
        int n = 0;
        for (Slot slot : ((GenericContainerScreenHandler)genericContainerScreen.getScreenHandler()).slots) {
            if (n < 4) {
                ItemStack itemStack = ((net.minecraft.screen.slot.Slot)slot).getStack();
                if (slot.inventory != AutoWarden.mc.player.getInventory() || itemStack.isEmpty() || this.useSpeed.getValue().booleanValue() && this.isSpeedPotion(itemStack)) continue;
                if (!bl && this.isInvisibilityPotion(itemStack)) {
                    bl = true;
                    continue;
                }
                if (bl2 || !itemStack.isOf(Items.GOLDEN_CARROT)) {
                    this.clickSlot(genericContainerScreen, slot, 0, SlotActionType.QUICK_MOVE);
                    ++n;
                    continue;
                }
                bl2 = true;
                continue;
            }
            return;
        }
    }

    private void sortInventory(GenericContainerScreen genericContainerScreen) {
        if (AutoWarden.mc.player.age % 2 != 0) {
            return;
        }
        ItemStack itemStack = ((GenericContainerScreenHandler)genericContainerScreen.getScreenHandler()).getCursorStack();
        Predicate<ItemStack> predicate = itemStack2 -> itemStack2.isEmpty() || ItemStack.areItemsAndComponentsEqual((ItemStack)itemStack2, (ItemStack)itemStack);
        if (!itemStack.isEmpty()) {
            if (!this.shouldKeep(itemStack)) {
                this.clickSlot(genericContainerScreen, this.findScreenSlot(genericContainerScreen, false, predicate), 0, SlotActionType.PICKUP);
                return;
            }
            this.clickSlot(genericContainerScreen, this.findScreenSlot(genericContainerScreen, true, predicate), 1, SlotActionType.PICKUP);
            return;
        }
        this.clickSlot(genericContainerScreen, this.findScreenSlot(genericContainerScreen, false, this::shouldKeep), 0, SlotActionType.PICKUP);
    }

    private Slot findScreenSlot(GenericContainerScreen genericContainerScreen, boolean bl, Predicate<ItemStack> predicate) {
        for (Slot slot : ((GenericContainerScreenHandler)genericContainerScreen.getScreenHandler()).slots) {
            if (slot.inventory == AutoWarden.mc.player.getInventory() != bl || !predicate.test(((net.minecraft.screen.slot.Slot)slot).getStack())) continue;
            return slot;
        }
        return null;
    }

    private void clickSlot(GenericContainerScreen genericContainerScreen, Slot slot, int n, SlotActionType slotActionType) {
        if (slot != null) {
            AutoWarden.mc.interactionManager.clickSlot(((GenericContainerScreenHandler)genericContainerScreen.getScreenHandler()).syncId, slot.id, n, slotActionType, (PlayerEntity)AutoWarden.mc.player);
        }
    }

    private boolean hasCursorItem() {
        Screen screen = AutoWarden.mc.currentScreen;
        if (screen instanceof GenericContainerScreen) {
            GenericContainerScreen genericContainerScreen = (GenericContainerScreen)screen;
            return !((GenericContainerScreenHandler)genericContainerScreen.getScreenHandler()).getCursorStack().isEmpty();
        }
        return false;
    }

    private boolean shouldKeep(ItemStack itemStack) {
        if (itemStack.isEmpty()) {
            return false;
        }
        return this.neededCount(itemStack) > 0;
    }

    private int neededCount(ItemStack itemStack) {
        if (itemStack.isEmpty()) {
            return 0;
        }
        if (itemStack.isOf(Items.GOLDEN_CARROT)) {
            return Math.max(0, 3 - this.countItem(Items.GOLDEN_CARROT));
        }
        if (this.isInvisibilityPotion(itemStack)) {
            return this.invisibilityCount() < 1 ? 1 : 0;
        }
        if (this.useSpeed.getValue().booleanValue() && this.isSpeedPotion(itemStack)) {
            return this.findSlot(this::isSpeedPotion) < 0 ? 1 : 0;
        }
        return 0;
    }

    private boolean isMissingItems() {
        return this.invisibilityCount() < 1 || this.countItem(Items.GOLDEN_CARROT) < 3 || this.useSpeed.getValue() != false && this.findSlot(this::isSpeedPotion) < 0;
    }

    private int countItem(Item item) {
        int n = 0;
        for (int i = 0; i < 36; ++i) {
            ItemStack itemStack = AutoWarden.mc.player.getInventory().getStack(i);
            if (itemStack.getItem() != item) continue;
            n += itemStack.getCount();
        }
        return n;
    }

    private int invisibilityCount() {
        int n = 0;
        for (int i = 0; i < 36; ++i) {
            ItemStack itemStack = AutoWarden.mc.player.getInventory().getStack(i);
            if (!this.isInvisibilityPotion(itemStack)) continue;
            ++n;
        }
        return n;
    }

    private boolean isJunk(ItemStack itemStack) {
        if (this.lootPriority.is("\u041d\u0438\u0437\u043a\u0438\u0439")) {
            return false;
        }
        return this.isHighPriorityJunk(itemStack) || this.lootPriority.is("\u0410\u0445\u0443\u0435\u043d\u043d\u044b\u0439") && this.isLowPriorityJunk(itemStack);
    }

    private boolean isLowPriorityJunk(ItemStack itemStack) {
        Item item = itemStack.getItem();
        return item instanceof ArrowItem || itemStack.isIn(ItemTags.PICKAXES) || item instanceof AxeItem || itemStack.isOf(Items.CHORUS_FRUIT) || itemStack.isOf(Items.DISC_FRAGMENT_5) || itemStack.isOf(Items.NAUTILUS_SHELL) || itemStack.isOf(Items.BOOKSHELF) || itemStack.isOf(Items.COOKED_MUTTON) || itemStack.isOf(Items.SKELETON_SPAWN_EGG) || itemStack.isOf(Items.CREEPER_SPAWN_EGG) || itemStack.isOf(Items.ZOMBIE_SPAWN_EGG) || itemStack.isOf(Items.VINDICATOR_SPAWN_EGG) || itemStack.isOf(Items.PIGLIN_SPAWN_EGG) || itemStack.isOf(Items.FIRE_CHARGE) || itemStack.isOf(Items.LEATHER) || itemStack.isOf(Items.SHULKER_SHELL) || itemStack.isOf(Items.EXPERIENCE_BOTTLE) || itemStack.isOf(Items.WITHER_ROSE) || itemStack.isOf(Items.EMERALD) || itemStack.isOf(Items.SUGAR) || this.hasCustomTag(itemStack, "potion-popper") || itemStack.contains(DataComponentTypes.JUKEBOX_PLAYABLE) || itemStack.isOf(Items.GHAST_TEAR) || itemStack.isOf(Items.DRAGON_BREATH) || itemStack.isOf(Items.VEX_SPAWN_EGG) || itemStack.isOf(Items.ENDERMITE_SPAWN_EGG) || itemStack.isOf(Items.CAT_SPAWN_EGG) || itemStack.isOf(Items.ENCHANTING_TABLE) || itemStack.isOf(Items.DIAMOND_HELMET) || itemStack.isOf(Items.DIAMOND_CHESTPLATE) || itemStack.isOf(Items.DIAMOND_LEGGINGS) || itemStack.isOf(Items.DIAMOND_BOOTS);
    }

    private boolean isHighPriorityJunk(ItemStack itemStack) {
        Item item = itemStack.getItem();
        return item instanceof ShovelItem || item instanceof AxeItem || item instanceof BannerItem || item instanceof SmithingTemplateItem && !itemStack.isOf(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE) || itemStack.isOf(Items.BLAZE_ROD) || itemStack.isOf(Items.ENCHANTED_BOOK) || itemStack.isOf(Items.TRIDENT) || itemStack.isOf(Items.NAME_TAG) || itemStack.isOf(Items.SCULK) || itemStack.isOf(Items.SCULK_SENSOR) || itemStack.isOf(Items.ENDER_CHEST) || itemStack.isOf(Items.REINFORCED_DEEPSLATE) || itemStack.isOf(Items.PUFFERFISH) || itemStack.isOf(Items.HONEY_BOTTLE) || itemStack.isOf(Items.FERMENTED_SPIDER_EYE) || itemStack.isOf(Items.ANVIL) || itemStack.isOf(Items.COOKED_PORKCHOP);
    }

    private boolean hasCustomTag(ItemStack itemStack, String string) {
        NbtComponent nbtComponent = (NbtComponent)itemStack.get(DataComponentTypes.CUSTOM_DATA);
        if (nbtComponent == null) {
            return false;
        }
        boolean[] blArray = new boolean[]{false};
        nbtComponent.apply(nbtCompound2 -> {
            blArray[0] = string.equals(nbtCompound2.getCompound("PublicBukkitValues").map(nbtCompound -> nbtCompound.getString("minecraft:ftid").orElse("")).orElse(""));
        });
        return blArray[0];
    }

    private boolean isInvisibilityPotion(ItemStack itemStack) {
        RegistryEntry registryEntry = ((PotionContentsComponent)itemStack.getOrDefault(DataComponentTypes.POTION_CONTENTS, (Object)PotionContentsComponent.DEFAULT)).potion().orElse(null);
        return registryEntry != null && (registryEntry.equals((Object)Potions.INVISIBILITY) || registryEntry.equals((Object)Potions.LONG_INVISIBILITY));
    }

    private boolean isSpeedPotion(ItemStack itemStack) {
        if (itemStack.isOf(Items.POTION)) {
            for (StatusEffectInstance statusEffectInstance : ((PotionContentsComponent)itemStack.getOrDefault(DataComponentTypes.POTION_CONTENTS, (Object)PotionContentsComponent.DEFAULT)).getEffects()) {
                if (!statusEffectInstance.getEffectType().equals((Object)StatusEffects.SPEED)) continue;
                return true;
            }
            return false;
        }
        return false;
    }

    private BlockPos findChestInHand(boolean bl) {
        BlockPos blockPos = AutoWarden.mc.player.getBlockPos();
        BlockPos.Mutable mutable = new BlockPos.Mutable();
        for (int i = -4; i <= 4; ++i) {
            for (int j = -4; j <= 4; ++j) {
                for (int k = -4; k <= 4; ++k) {
                    mutable.set(blockPos.getX() + i, blockPos.getY() + j, blockPos.getZ() + k);
                    if (!AutoWarden.mc.world.getBlockState((BlockPos)mutable).isOf(Blocks.CHEST) || this.isHopperChest((BlockPos)mutable) != bl || !AutoWarden.mc.world.getBlockState(mutable.up()).isAir() || !AutoWarden.mc.world.raycast(new RaycastContext(AutoWarden.mc.player.getEyePos(), Vec3d.ofCenter((Vec3i)mutable), RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, (Entity)AutoWarden.mc.player)).getBlockPos().equals((Object)mutable)) continue;
                    return mutable.toImmutable();
                }
            }
        }
        return null;
    }

    private boolean isHopperChest(BlockPos blockPos) {
        if (AutoWarden.mc.world.getBlockState(blockPos.down()).isOf(Blocks.HOPPER)) {
            return true;
        }
        BlockState blockState = AutoWarden.mc.world.getBlockState(blockPos);
        if (blockState.get((Property)Properties.CHEST_TYPE) != ChestType.SINGLE) {
            for (Direction direction : Direction.Type.HORIZONTAL) {
                BlockPos blockPos2 = blockPos.offset(direction);
                BlockState blockState2 = AutoWarden.mc.world.getBlockState(blockPos2);
                if (!blockState2.isOf(Blocks.CHEST) || blockState2.get((Property)Properties.CHEST_TYPE) == ChestType.SINGLE || blockState2.get((Property)Properties.CHEST_TYPE) == blockState.get((Property)Properties.CHEST_TYPE) || blockState2.get((Property)Properties.HORIZONTAL_FACING) != blockState.get((Property)Properties.HORIZONTAL_FACING) || !AutoWarden.mc.world.getBlockState(blockPos2.down()).isOf(Blocks.HOPPER)) continue;
                return true;
            }
            return false;
        }
        return false;
    }

    private boolean hasLoot() {
        boolean bl = false;
        boolean bl2 = false;
        for (int i = 0; i < 36; ++i) {
            ItemStack itemStack = AutoWarden.mc.player.getInventory().getStack(i);
            if (itemStack.isEmpty() || this.useSpeed.getValue().booleanValue() && this.isSpeedPotion(itemStack)) continue;
            if (!bl && this.isInvisibilityPotion(itemStack)) {
                bl = true;
                continue;
            }
            if (bl2 || !itemStack.isOf(Items.GOLDEN_CARROT)) {
                return true;
            }
            bl2 = true;
        }
        return false;
    }

    private static float randomFloat(float f, float f2) {
        return (float)(Math.random() * (double)(f2 - f) + (double)f);
    }

    private boolean hasTasks() {
        return !this.interactTasks.isEmpty() || !this.moveTasks.isEmpty();
    }

    private boolean addUseTask(int n) {
        if (!this.interactTasks.isEmpty() || !this.moveTasks.isEmpty()) {
            return false;
        }
        if (AutoWarden.mc.player.age < this.useCooldown) {
            return false;
        }
        if (this.verifyKind != null && AutoWarden.mc.player.age < this.verifyDeadline) {
            return false;
        }
        String string = this.supplyKind(AutoWarden.mc.player.getInventory().getStack(n));
        this.interactTasks.add(new AltManager(AutoWarden.mc.player.getInventory().getSelectedSlot(), n, string, string == null ? 0 : this.countSupply(string)));
        return true;
    }

    private void resetSupplyFailures() {
        this.supplyFailures.clear();
        this.verifyKind = null;
        this.verifyDeadline = 0;
        this.useCooldown = 0;
    }

    private String supplyKind(ItemStack itemStack) {
        if (itemStack == null || itemStack.isEmpty()) {
            return null;
        }
        if (this.isInvisibilityPotion(itemStack)) {
            return SUPPLY_INVIS;
        }
        if (this.isSpeedPotion(itemStack)) {
            return SUPPLY_SPEED;
        }
        if (itemStack.isOf(Items.GOLDEN_CARROT)) {
            return SUPPLY_CARROT;
        }
        return null;
    }

    private int countSupply(String string) {
        int n = 0;
        for (int i = 0; i < 36; ++i) {
            ItemStack itemStack = AutoWarden.mc.player.getInventory().getStack(i);
            if (!string.equals(this.supplyKind(itemStack))) continue;
            n += itemStack.getCount();
        }
        return n;
    }

    private int findSupplySlot(String string, int n) {
        if (n >= 0 && n < 36 && string.equals(this.supplyKind(AutoWarden.mc.player.getInventory().getStack(n)))) {
            return n;
        }
        for (int i = 0; i < 36; ++i) {
            if (!string.equals(this.supplyKind(AutoWarden.mc.player.getInventory().getStack(i)))) continue;
            return i;
        }
        return -1;
    }

    private void armSupplyVerify(AltManager iillillililiilliilii2) {
        if (iillillililiilliilii2.supplyKind() == null) {
            return;
        }
        this.verifyKind = iillillililiilliilii2.supplyKind();
        this.verifyCount = iillillililiilliilii2.supplyCount();
        this.verifyItemSlot = iillillililiilliilii2.eatSlot();
        this.verifyHotbarSlot = iillillililiilliilii2.eatSlot() > 8 ? iillillililiilliilii2.selectedSlot() : iillillililiilliilii2.eatSlot();
        this.verifyDeadline = AutoWarden.mc.player.age + (iillillililiilliilii2.sawUsing() ? 30 : 5);
    }

    private void tickSupplyVerify() {
        if (this.verifyKind == null || this.hasTasks() || AutoWarden.mc.player.age < this.verifyDeadline) {
            return;
        }
        if (AutoWarden.mc.currentScreen != null) {
            return;
        }
        String string = this.verifyKind;
        this.verifyKind = null;
        if (this.countSupply(string) < this.verifyCount) {
            this.supplyFailures.remove(string);
            return;
        }
        this.relocateSupply(string);
    }

    private void relocateSupply(String string) {
        int n;
        int n2;
        int n3 = this.findSupplySlot(string, this.verifyItemSlot);
        if (n3 < 0) {
            this.supplyFailures.remove(string);
            return;
        }
        int n4 = this.supplyFailures.merge(string, 1, Integer::sum);
        if (n4 > 9) {
            this.supplyFailures.remove(string);
        }
        if ((n2 = (MathHelper.clamp((int)(n = n3 <= 8 ? n3 : this.verifyHotbarSlot), (int)0, (int)8) + 1) % 9) == n3) {
            return;
        }
        this.enqueueMove(n3, n2);
        this.useCooldown = AutoWarden.mc.player.age + 15;
        if (this.debug.getValue().booleanValue()) {
            ChatMessageUtils.addChatMessage(AutoWarden.fmt("&7[AW] &c\u041d\u0435 \u0443\u0434\u0430\u043b\u043e\u0441\u044c \u0438\u0441\u043f\u043e\u043b\u044c\u0437\u043e\u0432\u0430\u0442\u044c " + string + " &7\u2014 \u043f\u0435\u0440\u0435\u043a\u043b\u0430\u0434\u044b\u0432\u0430\u044e \u0441\u043b\u043e\u0442 &f" + (n + 1) + " &7-> &f" + (n2 + 1) + " &7(\u043f\u043e\u043f\u044b\u0442\u043a\u0430 &f" + n4 + "&7)"));
        }
    }

    private void tickHandlers() {
        this.tickInteractHandler();
        this.tickInventoryHandler();
    }

    private void tickInteractHandler() {
        if (AutoWarden.mc.player == null || AutoWarden.mc.interactionManager == null) {
            return;
        }
        if (this.interactTasks.isEmpty() || AutoWarden.mc.player.age <= 40) {
            return;
        }
        AltManager iillillililiilliilii2 = this.interactTasks.getFirst();
        boolean bl = iillillililiilliilii2.eatSlot() > 8;
        ++iillillililiilliilii2.ticks;
        if (iillillililiilliilii2.ticks == 1) {
            if (bl) {
                this.enqueueMove(iillillililiilliilii2.eatSlot(), iillillililiilliilii2.selectedSlot());
            } else {
                AutoWarden.mc.player.getInventory().setSelectedSlot(iillillililiilliilii2.eatSlot());
                AutoWarden.mc.player.networkHandler.sendPacket((Packet)new UpdateSelectedSlotC2SPacket(iillillililiilliilii2.eatSlot()));
            }
            return;
        }
        if (!iillillililiilliilii2.started() && this.moveTasks.isEmpty() && iillillililiilliilii2.ticks >= 3) {
            AutoWarden.mc.options.useKey.setPressed(true);
            AutoWarden.mc.interactionManager.interactItem((PlayerEntity)AutoWarden.mc.player, Hand.MAIN_HAND);
            iillillililiilliilii2.setStarted(true);
            return;
        }
        if (iillillililiilliilii2.started() && AutoWarden.mc.player.isUsingItem()) {
            AutoWarden.mc.options.useKey.setPressed(true);
            iillillililiilliilii2.setSawUsing(true);
            return;
        }
        if (iillillililiilliilii2.sawUsing() && !AutoWarden.mc.player.isUsingItem() && this.moveTasks.isEmpty()) {
            AutoWarden.mc.options.useKey.setPressed(false);
            if (bl) {
                this.enqueueMove(iillillililiilliilii2.selectedSlot(), iillillililiilliilii2.eatSlot());
            } else {
                AutoWarden.mc.player.getInventory().setSelectedSlot(iillillililiilliilii2.selectedSlot());
                AutoWarden.mc.player.networkHandler.sendPacket((Packet)new UpdateSelectedSlotC2SPacket(iillillililiilliilii2.selectedSlot()));
            }
            this.finishUseTask(iillillililiilliilii2);
            return;
        }
        if (iillillililiilliilii2.ticks >= 120) {
            AutoWarden.mc.options.useKey.setPressed(false);
            if (bl && this.moveTasks.isEmpty()) {
                this.enqueueMove(iillillililiilliilii2.selectedSlot(), iillillililiilliilii2.eatSlot());
            }
            this.finishUseTask(iillillililiilliilii2);
        }
    }

    private void finishUseTask(AltManager iillillililiilliilii2) {
        this.interactTasks.remove(iillillililiilliilii2);
        this.armSupplyVerify(iillillililiilliilii2);
    }

    private void enqueueMove(int n, int n2) {
        if (n != -1 && n2 != -1) {
            this.moveTasks.add(new iiliilliliilliliilliliillilliililliililiililli(n, n2));
        }
    }

    private void tickInventoryHandler() {
        if (AutoWarden.mc.player == null || AutoWarden.mc.interactionManager == null) {
            return;
        }
        if (this.moveTasks.isEmpty()) {
            return;
        }
        iiliilliliilliliilliliillilliililliililiililli iiliilliliilliliilliliillilliililliililiililli2 = this.moveTasks.getFirst();
        int n = AutoWarden.normalizeSlot(iiliilliliilliliilliliillilliililliililiililli2.fromSlot());
        int n2 = AutoWarden.normalizeSlot(iiliilliliilliliilliliillilliililliililiililli2.toSlot());
        if (AutoWarden.mc.player.playerScreenHandler.getSlot(n).getStack().contains(DataComponentTypes.BUNDLE_CONTENTS)) {
            AutoWarden.mc.interactionManager.clickSlot(AutoWarden.mc.player.playerScreenHandler.syncId, n, 1, SlotActionType.PICKUP, (PlayerEntity)AutoWarden.mc.player);
            AutoWarden.mc.interactionManager.clickSlot(AutoWarden.mc.player.playerScreenHandler.syncId, n2, 0, SlotActionType.PICKUP, (PlayerEntity)AutoWarden.mc.player);
            if (!AutoWarden.mc.player.playerScreenHandler.getCursorStack().isEmpty()) {
                AutoWarden.mc.interactionManager.clickSlot(AutoWarden.mc.player.playerScreenHandler.syncId, n, 0, SlotActionType.PICKUP, (PlayerEntity)AutoWarden.mc.player);
            }
        } else {
            int n3 = AutoWarden.findSwapButton(iiliilliliilliliilliliillilliililliililiililli2.toSlot(), n2);
            if (n3 != -1) {
                AutoWarden.mc.interactionManager.clickSlot(AutoWarden.mc.player.playerScreenHandler.syncId, n, n3, SlotActionType.SWAP, (PlayerEntity)AutoWarden.mc.player);
            } else {
                int n4 = AutoWarden.findSwapButton(iiliilliliilliliilliliillilliililliililiililli2.fromSlot(), n);
                if (n4 != -1) {
                    AutoWarden.mc.interactionManager.clickSlot(AutoWarden.mc.player.playerScreenHandler.syncId, n2, n4, SlotActionType.SWAP, (PlayerEntity)AutoWarden.mc.player);
                } else if (n != n2) {
                    AutoWarden.mc.interactionManager.clickSlot(AutoWarden.mc.player.playerScreenHandler.syncId, n, 0, SlotActionType.SWAP, (PlayerEntity)AutoWarden.mc.player);
                    AutoWarden.mc.interactionManager.clickSlot(AutoWarden.mc.player.playerScreenHandler.syncId, n2, 0, SlotActionType.SWAP, (PlayerEntity)AutoWarden.mc.player);
                    AutoWarden.mc.interactionManager.clickSlot(AutoWarden.mc.player.playerScreenHandler.syncId, n, 0, SlotActionType.SWAP, (PlayerEntity)AutoWarden.mc.player);
                }
            }
        }
        AutoWarden.mc.player.networkHandler.sendPacket((Packet)new CloseHandledScreenC2SPacket(AutoWarden.mc.player.currentScreenHandler.syncId));
        this.moveTasks.remove(iiliilliliilliliilliliillilliililliililiililli2);
    }

    private static int normalizeSlot(int n) {
        return n < 0 || n > 8 ? n : n + 36;
    }

    private static int findSwapButton(int n, int n2) {
        if (n == 40 || n == 45 || n2 == 45) {
            return 40;
        }
        if (n2 < 36 || n2 > 44) {
            return -1;
        }
        return n2 - 36;
    }

    @Environment(value=EnvType.CLIENT)
    static class MoluchClient {
        private long lastMillis = System.currentTimeMillis();

        MoluchClient() {
        }

        public void reset() {
            this.lastMillis = System.currentTimeMillis();
        }

        public long elapsed() {
            return System.currentTimeMillis() - this.lastMillis;
        }

        public boolean reached(long l) {
            return this.elapsed() >= l;
        }
    }

    @Environment(value=EnvType.CLIENT)
    static enum AccountData {
        SAVE,
        TAKE,
        COLLECTING,
        ESCAPE;

    }

    @Environment(value=EnvType.CLIENT)
    static final class AltManager {
        private final int selectedSlot;
        private final int eatSlot;
        private final String supplyKind;
        private final int supplyCount;
        private boolean returned;
        private boolean started;
        private boolean sawUsing;
        int ticks;

        AltManager(int n, int n2, String string, int n3) {
            this.selectedSlot = n;
            this.eatSlot = n2;
            this.supplyKind = string;
            this.supplyCount = n3;
        }

        public int selectedSlot() {
            return this.selectedSlot;
        }

        public int eatSlot() {
            return this.eatSlot;
        }

        public String supplyKind() {
            return this.supplyKind;
        }

        public int supplyCount() {
            return this.supplyCount;
        }

        public boolean returned() {
            return this.returned;
        }

        public void setReturned(boolean bl) {
            this.returned = bl;
        }

        public boolean started() {
            return this.started;
        }

        public void setStarted(boolean bl) {
            this.started = bl;
        }

        public boolean sawUsing() {
            return this.sawUsing;
        }

        public void setSawUsing(boolean bl) {
            this.sawUsing = bl;
        }
    }

    @Environment(value=EnvType.CLIENT)
    record iiliilliliilliliilliliillilliililliililiililli(int fromSlot, int toSlot) {}
}


