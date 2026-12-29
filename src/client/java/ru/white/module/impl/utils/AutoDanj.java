package ru.white.module.impl.utils;

import ru.white.MoluchClient;
import ru.white.alt.AccountData;
import ru.white.alt.AltManager;
import ru.white.manager.ChestSortManager;
import ru.white.utils.render.ChestSortRenderer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Vec3i;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import ru.white.utils.TargetESP;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.Module;
import ru.white.utils.ChatMessageUtils;
import ru.white.manager.rotation.RotationState;
import ru.white.utils.player.ServerInfoTracker;
import ru.white.module.api.ModuleRegistry;
import ru.white.module.api.settings.BoolSetting;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.impl.utils.DungeonBarrelHelper;
import ru.white.utils.player.BaritoneIntegration;
import ru.white.module.api.settings.impl.ModeSetting;
import ru.white.manager.event_impl.CooldownTickEvent;
import ru.white.module.api.settings.impl.StringSetting;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.settings.FloatSetting;

@ModuleInfoAnnotation(name="AutoDanj", desc="\u0410\u0432\u0442\u043e-\u0444\u0430\u0440\u043c \u0434\u0430\u043d\u0436\u0430 \u043a\u0430\u043a AutoWarden: \u0431\u0430\u0440\u0438\u0442\u043e\u043d \u0445\u043e\u0434\u0438\u0442, \u0431\u043e\u0447\u043a\u0438 \u043e\u0442\u043a\u0440\u044b\u0432\u0430\u0435\u0442 \u043f\u043e \u0442\u0430\u0439\u043c\u0435\u0440\u0443, \u043a\u0443\u0432\u0448\u0438\u043d\u044b \u043b\u043e\u043c\u0430\u0435\u0442", category=ModuleCategory.OTHER)
@Environment(value=EnvType.CLIENT)
public class AutoDanj
extends Module {
    private final ModeSetting homeType = new ModeSetting((Module)this, "\u0422\u0438\u043f \u0434\u043e\u043c\u0430", "\u041b\u043e\u043a\u0430\u043b\u044c\u043d\u044b\u0439", "\u041a\u043b\u0430\u043d\u043e\u0432\u044b\u0439");
    private final StringSetting homeName = new StringSetting((Module)this, "\u041d\u0430\u0437\u0432\u0430\u043d\u0438\u0435 \u0434\u043e\u043c\u0430", "");
    private final FloatSetting hideCooldown = new FloatSetting(this, "\u041a\u0414 \u0431\u043e\u0447\u0435\u043a (\u0441\u0435\u043a)", 30.0f, 0.0f, 600.0f, 5.0f);
    private final FloatSetting lootRadius = new FloatSetting(this, "\u0420\u0430\u0434\u0438\u0443\u0441 \u043b\u0443\u0442\u0430", 24.0f, 6.0f, 48.0f, 1.0f);
    private final BoolSetting breakVases = new BoolSetting((Module)this, "\u041b\u043e\u043c\u0430\u0442\u044c \u043a\u0443\u0432\u0448\u0438\u043d\u044b", true);
    private final BoolSetting drinkInvis = new BoolSetting((Module)this, "\u041f\u0438\u0442\u044c \u0438\u043d\u0432\u0438\u0437", true);
    private final BoolSetting noInvis = new BoolSetting((Module)this, "\u0411\u0435\u0437 \u0438\u043d\u0432\u0438\u0437\u0430", false);
    private final BoolSetting debug = new BoolSetting((Module)this, "\u041e\u0442\u043b\u0430\u0434\u043a\u0430", false);
    private ru.white.module.impl.utils.AutoDanj.AltManager state = ru.white.module.impl.utils.AutoDanj.AltManager.GET_INVIS;
    private int timer;
    private int idleTicks;
    private int retreatTicks;
    private int breakTicks;
    private boolean diedFlag;
    private BlockPos potionChest;
    private BlockPos target;
    private ru.white.module.impl.utils.AutoDanj.ChestSortManager targetType;
    private BlockPos openedPos;
    private final Set<BlockPos> depositTried = new HashSet<BlockPos>();
    private final Map<BlockPos, Integer> openCounts = new HashMap<BlockPos, Integer>();
    private final Map<BlockPos, Long> barrelBusyUntil = new HashMap<BlockPos, Long>();
    private final Map<BlockPos, Long> vaseRetryAt = new HashMap<BlockPos, Long>();
    private int lootedCount;
    private int vasesBroken;
    private final iiliilliliilliliilliliillilliililliililiililli counter = new iiliilliliilliliilliliillilliililliililiililli();
    private final List<ru.white.module.impl.utils.AutoDanj.ChestSortRenderer> interactTasks = new ArrayList<ru.white.module.impl.utils.AutoDanj.ChestSortRenderer>();
    private final List<ru.white.module.impl.utils.AutoDanj.AccountData> moveTasks = new ArrayList<ru.white.module.impl.utils.AutoDanj.AccountData>();
    private final List<Integer> anarchyList = new ArrayList<Integer>();

    public List<Integer> getAnarchyList() {
        return this.anarchyList;
    }

    private int homeAnarchy() {
        return this.anarchyList.isEmpty() ? -1 : this.anarchyList.getFirst();
    }

    private int danjAnarchy() {
        return this.anarchyList.size() > 1 ? this.anarchyList.get(1) : -1;
    }

    private static int serverAnarchy() {
        return ServerInfoTracker.getAnarchy();
    }

    private boolean onAnarchy(int n) {
        return n < 0 || AutoDanj.serverAnarchy() == n;
    }

    private void switchAnarchy(int n) {
        if (AutoDanj.mc.player.tickCount % 10 == 0 && AutoDanj.mc.player.tickCount > 10) {
            AutoDanj.mc.player.connection.sendCommand("an" + n);
        }
    }

    @Override
    protected void onEnable() {
        this.resetRun();
        BaritoneIntegration.MoluchClient MoluchClient2 = BaritoneIntegration.config();
        MoluchClient2.avoidance = true;
        MoluchClient2.maxFallHeightNoWater = 30;
        MoluchClient2.blockFreeLook = true;
        MoluchClient2.randomLooking = 1.0;
        MoluchClient2.randomLooking113 = 1.0;
        MoluchClient2.allowBreak = false;
        MoluchClient2.allowPlace = true;
        ChatMessageUtils.addChatMessage("\u00a7b[AutoDanj] \u00a7f\u0437\u0430\u043f\u0443\u0449\u0435\u043d. \u0414\u043e\u043c: \u00a7a" + this.homeCommand() + (this.noInvis.getValue() != false ? " \u00a77(\u0431\u0435\u0437 \u0438\u043d\u0432\u0438\u0437\u0430)" : ""));
        ChatMessageUtils.addChatMessage("\u00a7b[AutoDanj] \u00a7f\u0430\u043d\u043a\u0438: \u0434\u043e\u043c \u00a7a" + this.homeAnarchy() + "\u00a77, \u0434\u0430\u043d\u0436 \u00a7a" + this.danjAnarchy() + " \u00a78(.danj home <\u0430\u043d\u043a> / .danj danj <\u0430\u043d\u043a>)");
        ChatMessageUtils.addChatMessage("Shift + \u041f\u0440\u043e\u0431\u0435\u043b \u2014 \u0431\u044b\u0441\u0442\u0440\u043e\u0435 \u0432\u044b\u043a\u043b\u044e\u0447\u0435\u043d\u0438\u0435 \u0444\u0443\u043d\u043a\u0446\u0438\u0438");
    }

    @Override
    protected void onDisable() {
        this.releaseKeys();
        BaritoneIntegration.cancel();
        this.interactTasks.clear();
        this.moveTasks.clear();
        if (AutoDanj.mc.player != null && AutoDanj.mc.gui.screen() != null) {
            AutoDanj.mc.player.closeContainer();
        }
        TargetESP.resetParentTimeout();
        this.resetRun();
    }

    private void resetRun() {
        this.state = this.noInvis.getValue() != false ? ru.white.module.impl.utils.AutoDanj.AltManager.WAIT_HOME : ru.white.module.impl.utils.AutoDanj.AltManager.GET_INVIS;
        this.timer = this.noInvis.getValue() != false ? 30 : 0;
        this.idleTicks = 0;
        this.retreatTicks = 0;
        this.breakTicks = 0;
        this.diedFlag = false;
        this.potionChest = null;
        this.target = null;
        this.targetType = null;
        this.openedPos = null;
        this.depositTried.clear();
        this.openCounts.clear();
        this.barrelBusyUntil.clear();
        this.vaseRetryAt.clear();
        this.lootedCount = 0;
        this.vasesBroken = 0;
    }

    @PriorityAnnotation
    public void onTick(CooldownTickEvent lliilliillillilliilliillilliiliilliillilii2) {
        this.tickHandlers();
        if (AutoDanj.mc.player == null || AutoDanj.mc.level == null || AutoDanj.mc.gameMode == null) {
            return;
        }
        if (this.timer > 0) {
            --this.timer;
        }
        if (AutoDanj.mc.gui.screen() instanceof DeathScreen) {
            this.diedFlag = true;
            if (AutoDanj.mc.player.deathTime >= 5) {
                AutoDanj.mc.player.respawn();
            }
            return;
        }
        if (this.diedFlag && AutoDanj.mc.player.tickCount < 10) {
            this.diedFlag = false;
            ChatMessageUtils.addChatMessage("\u00a7b[AutoDanj] \u00a7c\u0443\u043c\u0435\u0440 \u2014 \u043d\u0430\u0447\u0438\u043d\u0430\u044e \u0446\u0438\u043a\u043b \u0437\u0430\u043d\u043e\u0432\u043e");
            this.resetRun();
            return;
        }
        if (AutoDanj.mc.options.keyShift.isDown() && AutoDanj.mc.options.keyJump.isDown()) {
            this.toggle();
            return;
        }
        if (this.debug.getValue().booleanValue() && AutoDanj.mc.player.tickCount % 20 == 0) {
            this.debugOutput();
        }
        if (AutoDanj.mc.player.tickCount < 5) {
            this.target = null;
            this.openCounts.clear();
            return;
        }
        switch (this.state.ordinal()) {
            case 0: {
                this.tickGetInvis();
                break;
            }
            case 1: {
                if (!this.onAnarchy(this.danjAnarchy())) {
                    this.switchAnarchy(this.danjAnarchy());
                    return;
                }
                if (this.timer > 0) break;
                this.sendHome();
                this.state = ru.white.module.impl.utils.AutoDanj.AltManager.COLLECTING;
                this.idleTicks = 0;
                break;
            }
            case 2: {
                this.tickCollecting();
                break;
            }
            case 3: {
                this.tickRetreat();
                break;
            }
            case 4: {
                this.tickCooldownWait();
                break;
            }
            case 5: {
                if (!this.onAnarchy(this.homeAnarchy())) {
                    this.switchAnarchy(this.homeAnarchy());
                    return;
                }
                this.state = ru.white.module.impl.utils.AutoDanj.AltManager.USE_DARENA;
                break;
            }
            case 6: {
                AutoDanj.mc.player.connection.sendCommand("darena");
                this.state = ru.white.module.impl.utils.AutoDanj.AltManager.WAIT_DARENA;
                this.timer = 20;
                break;
            }
            case 7: {
                if (this.timer > 0) break;
                this.clickPufferfish();
                this.state = ru.white.module.impl.utils.AutoDanj.AltManager.CLAN_HOME;
                this.timer = 60;
                break;
            }
            case 8: {
                if (this.timer > 0) break;
                AutoDanj.mc.player.connection.sendCommand(this.homeCommand());
                ChatMessageUtils.addChatMessage("\u00a7b[AutoDanj] \u00a77\u0435\u0434\u0443 \u0432 \u0445\u0440\u0430\u043d\u0438\u043b\u0438\u0449\u0435");
                this.state = ru.white.module.impl.utils.AutoDanj.AltManager.WAIT_CLAN_STORAGE;
                this.timer = 160;
                break;
            }
            case 9: {
                if (this.timer > 0) break;
                this.depositTried.clear();
                this.timer = 400;
                this.state = ru.white.module.impl.utils.AutoDanj.AltManager.DEPOSIT;
                break;
            }
            case 10: {
                this.tickDeposit();
            }
        }
        if (!this.isStuck() || AutoDanj.mc.player.tickCount % 15 != 0) {
            return;
        }
        this.cancelPathing();
    }

    private void tickGetInvis() {
        Screen screen;
        if (this.potionChest == null) {
            this.potionChest = this.findPotionChest();
            if (this.potionChest == null) {
                this.stop("\u0441\u0443\u043d\u0434\u0443\u043a \u0441 \u0438\u043d\u0432\u0438\u0437\u043e\u043c (\u0442\u0430\u0431\u043b\u0438\u0447\u043a\u0430 'inv') \u043d\u0435 \u043d\u0430\u0439\u0434\u0435\u043d \u0440\u044f\u0434\u043e\u043c");
                return;
            }
        }
        if ((screen = AutoDanj.mc.gui.screen()) instanceof ContainerScreen) {
            ContainerScreen genericContainerScreen = (ContainerScreen)screen;
            ChestMenu handler = (ChestMenu)genericContainerScreen.getMenu();
            for (int i = 0; i < handler.getRowCount() * 9; ++i) {
                ItemStack itemStack = handler.getSlot(i).getItem();
                if (itemStack.isEmpty() || !AutoDanj.isInvisPotion(itemStack)) continue;
                AutoDanj.mc.gameMode.handleContainerInput(handler.containerId, handler.getSlot((int)i).index, 0, ContainerInput.QUICK_MOVE, (Player)AutoDanj.mc.player);
                ChatMessageUtils.addChatMessage("\u00a7b[AutoDanj] \u00a7a\u0432\u0437\u044f\u043b \u0438\u043d\u0432\u0438\u0437");
                AutoDanj.mc.player.closeContainer();
                this.timer = 160;
                this.state = ru.white.module.impl.utils.AutoDanj.AltManager.WAIT_HOME;
                return;
            }
            AutoDanj.mc.player.closeContainer();
            this.stop("\u0432 \u043f\u043e\u043c\u0435\u0447\u0435\u043d\u043d\u043e\u043c \u0441\u0443\u043d\u0434\u0443\u043a\u0435 \u043d\u0435\u0442 \u0437\u0435\u043b\u044c\u044f \u043d\u0435\u0432\u0438\u0434\u0438\u043c\u043e\u0441\u0442\u0438");
            return;
        }
        this.interactRotated(this.potionChest, 4);
    }

    private BlockPos findPotionChest() {
        BlockPos blockPos = AutoDanj.mc.player.blockPosition();
        for (int i = blockPos.getX() - 64; i <= blockPos.getX() + 64; i += 16) {
            for (int j = blockPos.getZ() - 64; j <= blockPos.getZ() + 64; j += 16) {
                LevelChunk worldChunk = AutoDanj.mc.level.getChunk(i >> 4, j >> 4);
                if (worldChunk == null) continue;
                for (BlockEntity blockEntity : worldChunk.getBlockEntities().values()) {
                    ChestBlockEntity chestBlockEntity;
                    BlockPos blockPos2;
                    SignBlockEntity signBlockEntity;
                    if (!(blockEntity instanceof ChestBlockEntity) || (signBlockEntity = this.findNearbySign(blockPos2 = (chestBlockEntity = (ChestBlockEntity)blockEntity).getBlockPos())) == null) continue;
                    for (int k = 0; k < 4; ++k) {
                        String string = signBlockEntity.getText(net.minecraft.world.level.block.entity.SignTextSlot.BACK).getMessages(false).get(k).getString().toLowerCase();
                        if (!string.contains("inv") && !string.contains("\u0438\u043d\u0432\u0438\u0437")) continue;
                        return blockPos2;
                    }
                }
            }
        }
        return null;
    }

    private SignBlockEntity findNearbySign(BlockPos blockPos) {
        BlockPos[] blockPosArray;
        for (BlockPos blockPos2 : blockPosArray = new BlockPos[]{blockPos.above(), blockPos.north(), blockPos.south(), blockPos.west(), blockPos.east()}) {
            BlockEntity blockEntity = AutoDanj.mc.level.getBlockEntity(blockPos2);
            if (!(blockEntity instanceof SignBlockEntity)) continue;
            SignBlockEntity signBlockEntity = (SignBlockEntity)blockEntity;
            return signBlockEntity;
        }
        return null;
    }

    private static boolean isInvisPotion(ItemStack itemStack) {
        if (itemStack.isEmpty()) {
            return false;
        }
        Holder registryEntry = ((PotionContents)itemStack.getOrDefault(DataComponents.POTION_CONTENTS, (Object)PotionContents.EMPTY)).potion().orElse(null);
        if (registryEntry != null && (registryEntry.equals((Object)Potions.INVISIBILITY) || registryEntry.equals((Object)Potions.LONG_INVISIBILITY))) {
            return true;
        }
        String string = itemStack.getHoverName().getString().toLowerCase();
        return string.contains("invis") || string.contains("\u043d\u0435\u0432\u0438\u0434\u0438\u043c\u043e\u0441\u0442");
    }

    private void tickCollecting() {
        int n;
        if (this.isInventoryFull()) {
            this.startHide();
            return;
        }
        Screen screen = AutoDanj.mc.gui.screen();
        if (screen instanceof ContainerScreen) {
            ContainerScreen genericContainerScreen = (ContainerScreen)screen;
            if (this.isMoving()) {
                this.cancelPathing();
            }
            this.quickMoveAllFromContainer(genericContainerScreen);
            AutoDanj.mc.player.closeContainer();
            if (this.openedPos != null) {
                this.barrelBusyUntil.put(this.openedPos, System.currentTimeMillis() + 60000L);
                ++this.lootedCount;
            }
            this.openedPos = null;
            this.target = null;
            this.idleTicks = 0;
            return;
        }
        if (this.hasTasks()) {
            if (this.isMoving()) {
                this.cancelPathing();
            }
            return;
        }
        this.autoEat(17);
        int n2 = n = this.drinkInvis.getValue() != false && !AutoDanj.mc.player.hasEffect(MobEffects.INVISIBILITY) ? this.findSlot(AutoDanj::isInvisPotion) : -1;
        if (n >= 0) {
            this.addUseTask(n);
            return;
        }
        if (this.target != null && this.isTargetGone()) {
            this.target = null;
        }
        if (this.target == null || this.counter.reached(700L)) {
            this.pickTarget();
            this.counter.reset();
        }
        if (this.target == null) {
            this.handleIdle();
            return;
        }
        double d = AutoDanj.mc.player.getEyePosition().distanceToSqr(Vec3.atCenterOf((Vec3i)this.target));
        if (this.targetType == ru.white.module.impl.utils.AutoDanj.ChestSortManager.BARREL) {
            this.tickBarrel(d);
        } else {
            this.tickVase(d);
        }
    }

    private void tickBarrel(double d) {
        float f = AutoDanj.danj().getTimerSeconds(this.target);
        if (f > 2.0f) {
            if (f > 8.0f) {
                this.pathTo(this.orbitSpot(this.target));
            } else if (d > 20.25) {
                this.approach(this.target);
            } else {
                this.cancelPathing();
            }
            this.idleTicks = 0;
            return;
        }
        if (d > 20.25) {
            this.approach(this.target);
            this.idleTicks = 0;
            return;
        }
        this.cancelPathing();
        if (!this.interactRotated(this.target, 2)) {
            return;
        }
        this.openedPos = this.target;
        this.idleTicks = 0;
        int n = this.openCounts.merge(this.target, 1, Integer::sum);
        if (n >= 4) {
            this.barrelBusyUntil.put(this.target, System.currentTimeMillis() + 120000L);
            this.target = null;
            ChatMessageUtils.addChatMessage("\u00a7b[AutoDanj] \u00a77\u0431\u043e\u0447\u043a\u0430 \u043d\u0435 \u043e\u0442\u043a\u0440\u044b\u0432\u0430\u0435\u0442\u0441\u044f, \u043f\u0440\u043e\u043f\u0443\u0441\u043a\u0430\u044e");
        }
    }

    private void tickVase(double d) {
        Long l = this.vaseRetryAt.get(this.target);
        if (l != null && System.currentTimeMillis() < l) {
            this.target = null;
            return;
        }
        if (d > 12.25) {
            this.approach(this.target);
            this.idleTicks = 0;
            return;
        }
        this.cancelPathing();
        ++this.breakTicks;
        if (this.lookAtVase(this.target) && this.breakTicks % 3 == 0) {
            AutoDanj.mc.gameMode.startDestroyBlock(this.target, Direction.UP);
            AutoDanj.mc.player.swingAndResetAttackStrength(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
        }
        if (AutoDanj.mc.level.getBlockState(this.target).isAir()) {
            ++this.vasesBroken;
            this.vaseRetryAt.remove(this.target);
            this.breakTicks = 0;
            this.target = null;
            this.idleTicks = 0;
            return;
        }
        if (this.breakTicks > 60) {
            this.vaseRetryAt.put(this.target, System.currentTimeMillis() + 30000L);
            ChatMessageUtils.addChatMessage("\u00a7b[AutoDanj] \u00a77\u043a\u0443\u0432\u0448\u0438\u043d \u043d\u0435 \u043b\u043e\u043c\u0430\u0435\u0442\u0441\u044f, \u043f\u0440\u043e\u043f\u0443\u0441\u043a\u0430\u044e");
            this.breakTicks = 0;
            this.target = null;
        }
        this.idleTicks = 0;
    }

    private boolean isTargetGone() {
        if (this.target == null) {
            return true;
        }
        if (this.targetType == ru.white.module.impl.utils.AutoDanj.ChestSortManager.VASE) {
            return AutoDanj.mc.level.getBlockState(this.target).isAir();
        }
        BlockEntity blockEntity = AutoDanj.mc.level.getBlockEntity(this.target);
        return !(blockEntity instanceof BarrelBlockEntity) && !(blockEntity instanceof ChestBlockEntity);
    }

    private void pickTarget() {
        ru.white.module.impl.utils.AutoDanj.MoluchClient bestChoice;
        ru.white.module.impl.utils.AutoDanj.MoluchClient barrelChoice = null;
        ru.white.module.impl.utils.AutoDanj.MoluchClient MoluchClient2 = null;
        double d = Double.MAX_VALUE;
        long l = Long.MAX_VALUE;
        long l2 = System.currentTimeMillis();
        double d2 = this.lootRadius.getValue().floatValue() * this.lootRadius.getValue().floatValue();
        for (BlockEntity blockEntity : this.containersAround()) {
            BlockPos blockPos = blockEntity.getBlockPos();
            double d3 = AutoDanj.mc.player.distanceToSqr((double)blockPos.getX(), (double)blockPos.getY(), (double)blockPos.getZ());
            if (d3 > d2) continue;
            float f = AutoDanj.danj().getTimerSeconds(blockPos);
            double d4 = this.weightedDist(blockPos);
            if (f > 0.0f) {
                long l3 = (long)(f * 1000.0f);
                if (l3 >= l && (l3 != l || MoluchClient2 == null || !(d4 < MoluchClient2.weight()))) continue;
                l = l3;
                MoluchClient2 = new ru.white.module.impl.utils.AutoDanj.MoluchClient(blockPos, ru.white.module.impl.utils.AutoDanj.ChestSortManager.BARREL, d4);
                continue;
            }
            Long l4 = this.barrelBusyUntil.get(blockPos);
            if (l4 != null && l2 < l4 || !(d4 < d)) continue;
            d = d4;
            barrelChoice = new ru.white.module.impl.utils.AutoDanj.MoluchClient(blockPos, ru.white.module.impl.utils.AutoDanj.ChestSortManager.BARREL, d4);
        }
        ru.white.module.impl.utils.AutoDanj.MoluchClient vaseChoice = null;
        if (this.breakVases.getValue().booleanValue()) {
            BlockPos vasePos = this.findNearestVase();
            if (vasePos != null && this.weightedDist(vasePos) < Double.MAX_VALUE) {
                vaseChoice = new ru.white.module.impl.utils.AutoDanj.MoluchClient(vasePos, ru.white.module.impl.utils.AutoDanj.ChestSortManager.VASE, this.weightedDist(vasePos));
            }
        }
        bestChoice = barrelChoice != null && vaseChoice != null ? (barrelChoice.weight() <= vaseChoice.weight() ? barrelChoice : vaseChoice) : (barrelChoice != null ? barrelChoice : vaseChoice);
        if (bestChoice == null) {
            ru.white.module.impl.utils.AutoDanj.MoluchClient finalChoice = MoluchClient2;
            if (finalChoice == null) {
                this.target = null;
                this.targetType = null;
                return;
            }
            bestChoice = finalChoice;
        }
        this.setTarget(bestChoice.pos(), bestChoice.type());
    }

    private void setTarget(BlockPos blockPos, ru.white.module.impl.utils.AutoDanj.ChestSortManager ChestSortManager2) {
        if (!blockPos.equals((Object)this.target)) {
            this.breakTicks = 0;
            this.openCounts.remove(blockPos);
        }
        this.target = blockPos.immutable();
        this.targetType = ChestSortManager2;
    }

    private void handleIdle() {
        if (++this.idleTicks >= 40) {
            if (this.lootedCount > 0 || this.vasesBroken > 0) {
                this.startHide();
            } else {
                this.stop("\u0440\u044f\u0434\u043e\u043c \u043d\u0435\u0442 \u0431\u043e\u0447\u0435\u043a/\u043a\u0443\u0432\u0448\u0438\u043d\u043e\u0432 \u0434\u043b\u044f \u043b\u0443\u0442\u0430");
            }
        }
    }

    private static DungeonBarrelHelper danj() {
        return ModuleRegistry.get(DungeonBarrelHelper.class);
    }

    private void startHide() {
        if (AutoDanj.mc.gui.screen() != null) {
            AutoDanj.mc.player.closeContainer();
        }
        this.cancelPathing();
        this.releaseKeys();
        this.target = null;
        this.retreatTicks = 40;
        this.state = ru.white.module.impl.utils.AutoDanj.AltManager.RETREAT;
        ChatMessageUtils.addChatMessage("\u00a7b[AutoDanj] \u00a7e\u0438\u043d\u0432\u0435\u043d\u0442\u0430\u0440\u044c \u0437\u0430\u0431\u0438\u0442 \u2014 \u043e\u0442\u0445\u043e\u0436\u0443 \u0438 \u0436\u0434\u0443 \u041a\u0414 " + this.barrelCooldownSeconds() + " \u0441\u0435\u043a");
    }

    private void tickRetreat() {
        AutoDanj.mc.options.keyDown.setDown(true);
        if (--this.retreatTicks <= 0) {
            AutoDanj.mc.options.keyDown.setDown(false);
            this.timer = this.barrelCooldownSeconds() * 20;
            this.state = ru.white.module.impl.utils.AutoDanj.AltManager.COOLDOWN_WAIT;
            ChatMessageUtils.addChatMessage("\u00a7b[AutoDanj] \u00a77\u043f\u0440\u044f\u0447\u0443\u0441\u044c \u00a7f" + this.barrelCooldownSeconds() + "\u00a77 \u0441\u0435\u043a");
        }
    }

    private void tickCooldownWait() {
        AutoDanj.mc.options.keyShift.setDown(true);
        if (this.timer <= 0) {
            AutoDanj.mc.options.keyShift.setDown(false);
            if (!this.onAnarchy(this.homeAnarchy())) {
                this.state = ru.white.module.impl.utils.AutoDanj.AltManager.GO_HOME;
                ChatMessageUtils.addChatMessage("\u00a7b[AutoDanj] \u00a77\u043a\u0434 \u043f\u0440\u043e\u0448\u0451\u043b, \u043f\u0435\u0440\u0435\u0435\u0437\u0436\u0430\u044e \u043d\u0430 \u0430\u043d\u043a\u0443 \u0434\u043e\u043c\u0430 \u00a7f" + this.homeAnarchy());
            } else {
                this.state = ru.white.module.impl.utils.AutoDanj.AltManager.USE_DARENA;
                ChatMessageUtils.addChatMessage("\u00a7b[AutoDanj] \u00a7a\u043a\u0434 \u043f\u0440\u043e\u0448\u0451\u043b, \u0441\u0434\u0430\u044e \u043b\u0443\u0442");
            }
        }
    }

    private List<BlockEntity> containersAround() {
        ArrayList<BlockEntity> arrayList = new ArrayList<BlockEntity>();
        BlockPos blockPos = AutoDanj.mc.player.blockPosition();
        int n = Math.min((Integer)AutoDanj.mc.options.renderDistance().get(), 2);
        for (int i = blockPos.getX() - 16 * n; i <= blockPos.getX() + 16 * n; i += 16) {
            for (int j = blockPos.getZ() - 16 * n; j <= blockPos.getZ() + 16 * n; j += 16) {
                LevelChunk worldChunk = AutoDanj.mc.level.getChunk(i >> 4, j >> 4);
                if (worldChunk == null) continue;
                for (BlockEntity blockEntity : worldChunk.getBlockEntities().values()) {
                    if (!(blockEntity instanceof ChestBlockEntity) && !(blockEntity instanceof BarrelBlockEntity)) continue;
                    arrayList.add(blockEntity);
                }
            }
        }
        return arrayList;
    }

    private BlockPos findNearestVase() {
        BlockPos blockPos = AutoDanj.mc.player.blockPosition();
        int n = Math.min(12, this.lootRadius.getValue().intValue());
        BlockPos blockPos2 = null;
        double d = Double.MAX_VALUE;
        for (int i = -n; i <= n; ++i) {
            for (int j = -6; j <= 6; ++j) {
                for (int k = -n; k <= n; ++k) {
                    double d2;
                    BlockPos blockPos3 = blockPos.offset(i, j, k);
                    Block block = AutoDanj.mc.level.getBlockState(blockPos3).getBlock();
                    if (block != Blocks.FLOWER_POT && block != Blocks.DECORATED_POT || !((d2 = AutoDanj.mc.player.distanceToSqr((double)blockPos3.getX(), (double)blockPos3.getY(), (double)blockPos3.getZ())) < d)) continue;
                    d = d2;
                    blockPos2 = blockPos3.immutable();
                }
            }
        }
        return blockPos2;
    }

    private double weightedDist(BlockPos blockPos) {
        double d = Vec3.atCenterOf((Vec3i)blockPos).y - AutoDanj.mc.player.getEyeY();
        double d2 = (double)blockPos.getX() + 0.5 - AutoDanj.mc.player.getX();
        double d3 = (double)blockPos.getZ() + 0.5 - AutoDanj.mc.player.getZ();
        return d2 * d2 + d3 * d3 + (double)(d > 0.0 ? 2 : 1) * d * d;
    }

    private void pathTo(BlockPos blockPos) {
        if (blockPos == null) {
            return;
        }
        if (AutoDanj.mc.player.tickCount % 10 == 0 || !this.isMoving() && AutoDanj.mc.player.tickCount % 5 == 0) {
            BaritoneIntegration.setPath(blockPos);
        }
    }

    private void cancelPathing() {
        BaritoneIntegration.cancel();
    }

    private void approach(BlockPos blockPos) {
        BlockPos blockPos2 = this.findStandSpot(blockPos);
        if (blockPos2 == null) {
            Vec3 vec3d = AutoDanj.mc.player.position().subtract(Vec3.atCenterOf((Vec3i)blockPos));
            BlockPos blockPos3 = blockPos.offset((int)Math.signum(vec3d.x), 0, (int)Math.signum(vec3d.z));
            BlockPos blockPos4 = blockPos2 = blockPos3.equals((Object)blockPos) ? blockPos.above() : blockPos3;
        }
        if (AutoDanj.mc.player.distanceToSqr(Vec3.atCenterOf((Vec3i)blockPos2)) > 2.0) {
            this.pathTo(blockPos2);
        } else {
            this.cancelPathing();
        }
    }

    private BlockPos orbitSpot(BlockPos blockPos) {
        double d = (double)(AutoDanj.mc.player.tickCount / 40) * 2.4;
        return new BlockPos(blockPos.getX() + (int)(Math.cos(d) * 6.0), blockPos.getY(), blockPos.getZ() + (int)(Math.sin(d) * 6.0));
    }

    private BlockPos findStandSpot(BlockPos blockPos) {
        for (int i = -1; i <= 1; ++i) {
            for (int j = -1; j <= 1; ++j) {
                BlockPos blockPos2;
                if (i == 0 && j == 0 || !AutoDanj.mc.level.getBlockState(blockPos2 = blockPos.offset(i, 0, j)).isAir() || !AutoDanj.mc.level.getBlockState(blockPos2.above()).isAir() || AutoDanj.mc.level.getBlockState(blockPos2.below()).isAir()) continue;
                return blockPos2;
            }
        }
        if (AutoDanj.mc.level.getBlockState(blockPos.above()).isAir() && AutoDanj.mc.level.getBlockState(blockPos.above().above()).isAir()) {
            return blockPos.above();
        }
        return null;
    }

    private boolean interactRotated(BlockPos blockPos, int n) {
        Vec3 vec3d;
        Vec3 vec3d2;
        block7: {
            block6: {
                if (blockPos == null || AutoDanj.mc.gui.screen() instanceof ContainerScreen) {
                    return false;
                }
                vec3d2 = AutoDanj.mc.player.getEyePosition();
                vec3d = this.findVisiblePoint(vec3d2, blockPos);
                if (vec3d == null) {
                    vec3d = Vec3.atCenterOf((Vec3i)blockPos);
                }
                RotationState iilliiliilililli2 = this.computeRotation(vec3d2, vec3d);
                float f = (float)AutoDanj.mc.player.tickCount + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
                float f2 = (float)((Math.sin(f * 0.31f) * 0.5 + Math.sin(f * 0.73f + 1.1f) * 0.3 + Math.sin(f * 1.7f + 2.6f) * 0.2) * 8.0);
                TargetESP.update(new RotationState(iilliiliilililli2.getYaw() + f2, Mth.clamp((float)(iilliiliilililli2.getPitch() + f2 / 4.0f), (float)-90.0f, (float)90.0f)), 120.0f, 120.0f, 120.0f, 120.0f, 2, 20, false);
                if (AutoDanj.mc.player.tickCount % n != 0) break block6;
                RotationState iilliiliilililli3 = new RotationState((Entity)AutoDanj.mc.player);
                if (!((double)iilliiliilililli3.getDelta(iilliiliilililli2) > 5.0)) break block7;
            }
            return false;
        }
        BlockHitResult blockHitResult = AutoDanj.mc.level.clip(new ClipContext(vec3d2, vec3d, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, (Entity)AutoDanj.mc.player));
        if (!blockHitResult.getBlockPos().equals((Object)blockPos)) {
            blockHitResult = new BlockHitResult(Vec3.atCenterOf((Vec3i)blockPos), Direction.UP, blockPos, false);
        }
        AutoDanj.mc.gameMode.useItemOn(AutoDanj.mc.player, InteractionHand.MAIN_HAND, blockHitResult);
        AutoDanj.mc.player.swingAndResetAttackStrength(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
        return true;
    }

    private boolean lookAtVase(BlockPos blockPos) {
        Vec3 vec3d = AutoDanj.mc.player.getEyePosition();
        Vec3 vec3d2 = this.findVisiblePoint(vec3d, blockPos);
        if (vec3d2 == null) {
            vec3d2 = Vec3.atCenterOf((Vec3i)blockPos);
        }
        RotationState iilliiliilililli2 = this.computeRotation(vec3d, vec3d2);
        float f = (float)AutoDanj.mc.player.tickCount + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float f2 = (float)(Math.sin(f * 0.31f) * 0.5 + Math.sin(f * 0.73f + 1.1f) * 0.3) * 4.0f;
        TargetESP.update(new RotationState(iilliiliilililli2.getYaw() + f2, Mth.clamp((float)(iilliiliilililli2.getPitch() + f2 / 4.0f), (float)-90.0f, (float)90.0f)), 120.0f, 120.0f, 120.0f, 120.0f, 2, 20, false);
        return (double)new RotationState((Entity)AutoDanj.mc.player).getDelta(iilliiliilililli2) <= 5.0;
    }

    private RotationState computeRotation(Vec3 vec3d, Vec3 vec3d2) {
        double d = vec3d2.x - vec3d.x;
        double d2 = vec3d2.y - vec3d.y;
        double d3 = vec3d2.z - vec3d.z;
        double d4 = Math.sqrt(d * d + d3 * d3);
        float f = (float)Math.toDegrees(Math.atan2(-d, d3));
        float f2 = (float)(-Math.toDegrees(Math.atan2(d2, d4)));
        return new RotationState(f, f2);
    }

    private Vec3 findVisiblePoint(Vec3 vec3d, BlockPos blockPos) {
        Vec3 vec3d2 = Vec3.atCenterOf((Vec3i)blockPos);
        Vec3 vec3d3 = null;
        double d = Double.MAX_VALUE;
        for (double d2 = -0.4; d2 <= 0.41; d2 += 0.4) {
            for (double d3 = -0.4; d3 <= 0.41; d3 += 0.4) {
                for (double d4 = -0.4; d4 <= 0.41; d4 += 0.4) {
                    Vec3 vec3d4 = vec3d2.add(d2, d3, d4);
                    double d5 = vec3d4.distanceToSqr(vec3d2);
                    if (!(d5 < d) || !AutoDanj.mc.level.clip(new ClipContext(vec3d, vec3d4, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, (Entity)AutoDanj.mc.player)).getBlockPos().equals((Object)blockPos)) continue;
                    d = d5;
                    vec3d3 = vec3d4;
                }
            }
        }
        return vec3d3;
    }

    private boolean isMoving() {
        return AutoDanj.mc.player.getDeltaMovement().horizontalDistanceSqr() > 0.0025;
    }

    private boolean isInsideBlock() {
        AABB box = AutoDanj.mc.player.getBoundingBox().inflate(0.05, 0.0, 0.05);
        for (BlockPos blockPos : BlockPos.betweenClosed((BlockPos)BlockPos.containing((double)box.minX, (double)box.minY, (double)box.minZ), (BlockPos)BlockPos.containing((double)box.maxX, (double)box.maxY, (double)box.maxZ))) {
            if (AutoDanj.mc.level.getBlockState(blockPos).isAir()) continue;
            return true;
        }
        return false;
    }

    private boolean isStuck() {
        return this.state == ru.white.module.impl.utils.AutoDanj.AltManager.COLLECTING && AutoDanj.mc.gui.screen() == null && !this.isMoving() && !BaritoneIntegration.hasPath() && !this.hasTasks() && this.isInsideBlock();
    }

    private void tickDeposit() {
        if (!this.hasLootableItems()) {
            ChatMessageUtils.addChatMessage("\u00a7b[AutoDanj] \u00a7a\u0438\u043d\u0432\u0435\u043d\u0442\u0430\u0440\u044c \u0441\u0434\u0430\u043d (\u0431\u043e\u0447\u0435\u043a: " + this.lootedCount + ", \u043a\u0443\u0432\u0448\u0438\u043d\u043e\u0432: " + this.vasesBroken + ")");
            this.resetRun();
            return;
        }
        if (this.timer <= 0) {
            this.stop("\u043d\u0435 \u0443\u0434\u0430\u043b\u043e\u0441\u044c \u0441\u0434\u0430\u0442\u044c \u0432\u0435\u0449\u0438: \u0437\u0430\u043a\u043e\u043d\u0447\u0438\u043b\u043e\u0441\u044c \u0432\u0440\u0435\u043c\u044f");
            return;
        }
        Screen screen = AutoDanj.mc.gui.screen();
        if (screen instanceof ContainerScreen) {
            ContainerScreen genericContainerScreen = (ContainerScreen)screen;
            this.depositInto(genericContainerScreen);
            AutoDanj.mc.player.closeContainer();
            if (this.openedPos != null) {
                this.depositTried.add(this.openedPos);
            }
            this.openedPos = null;
            return;
        }
        BlockPos blockPos = this.findDepositChest();
        if (blockPos == null) {
            this.stop("\u0440\u044f\u0434\u043e\u043c \u043d\u0435\u0442 \u0441\u0443\u043d\u0434\u0443\u043a\u043e\u0432 \u0434\u043b\u044f \u0441\u0434\u0430\u0447\u0438");
            return;
        }
        this.interactRotated(blockPos, 4);
        this.openedPos = blockPos;
    }

    private BlockPos findDepositChest() {
        BlockPos blockPos = null;
        double d = Double.MAX_VALUE;
        double d2 = this.lootRadius.getValue().floatValue() * this.lootRadius.getValue().floatValue();
        for (BlockEntity blockEntity : this.containersAround()) {
            double d3;
            BlockPos blockPos2 = blockEntity.getBlockPos();
            if (this.depositTried.contains(blockPos2) || blockPos2.equals((Object)this.potionChest) || !((d3 = AutoDanj.mc.player.distanceToSqr((double)blockPos2.getX(), (double)blockPos2.getY(), (double)blockPos2.getZ())) <= d2) || !(d3 < d)) continue;
            d = d3;
            blockPos = blockPos2;
        }
        return blockPos;
    }

    private void depositInto(ContainerScreen genericContainerScreen) {
        ChestMenu genericContainerScreenHandler = (ChestMenu)genericContainerScreen.getMenu();
        int n = genericContainerScreenHandler.getRowCount() * 9;
        for (int i = 0; i < 3; ++i) {
            boolean bl = false;
            for (int j = n; j < genericContainerScreenHandler.slots.size(); ++j) {
                ItemStack itemStack;
                Slot slot = genericContainerScreenHandler.getSlot(j);
                if (!slot.hasItem() || (itemStack = slot.getItem()).isEmpty() || AutoDanj.isInvisPotion(itemStack)) continue;
                AutoDanj.mc.gameMode.handleContainerInput(genericContainerScreenHandler.containerId, slot.index, 0, ContainerInput.QUICK_MOVE, (Player)AutoDanj.mc.player);
                bl = true;
            }
            if (!bl) break;
        }
    }

    private boolean hasLootableItems() {
        for (int i = 0; i < 36; ++i) {
            ItemStack itemStack = AutoDanj.mc.player.getInventory().getItem(i);
            if (itemStack.isEmpty() || AutoDanj.isInvisPotion(itemStack)) continue;
            return true;
        }
        return false;
    }

    private boolean isInventoryFull() {
        for (int i = 0; i < 36; ++i) {
            if (!AutoDanj.mc.player.getInventory().getItem(i).isEmpty()) continue;
            return false;
        }
        return true;
    }

    private boolean quickMoveAllFromContainer(ContainerScreen genericContainerScreen) {
        ChestMenu genericContainerScreenHandler = (ChestMenu)genericContainerScreen.getMenu();
        boolean bl = false;
        for (int i = 0; i < 3; ++i) {
            boolean bl2 = false;
            for (int j = 0; j < genericContainerScreenHandler.getRowCount() * 9; ++j) {
                Slot slot = genericContainerScreenHandler.getSlot(j);
                if (!slot.hasItem() || slot.getItem().isEmpty()) continue;
                AutoDanj.mc.gameMode.handleContainerInput(genericContainerScreenHandler.containerId, slot.index, 0, ContainerInput.QUICK_MOVE, (Player)AutoDanj.mc.player);
                bl2 = true;
                bl = true;
            }
            if (!bl2) break;
        }
        return bl;
    }

    private void clickPufferfish() {
        Screen screen = AutoDanj.mc.gui.screen();
        if (!(screen instanceof ContainerScreen)) {
            return;
        }
        ContainerScreen genericContainerScreen = (ContainerScreen)screen;
        ChestMenu handler2 = (ChestMenu)genericContainerScreen.getMenu();
        for (int i = 0; i < handler2.getRowCount() * 9; ++i) {
            Slot slot = handler2.getSlot(i);
            if (!slot.hasItem() || !slot.getItem().is(Items.PUFFERFISH)) continue;
            AutoDanj.mc.gameMode.handleContainerInput(handler2.containerId, slot.index, 0, ContainerInput.PICKUP, (Player)AutoDanj.mc.player);
            AutoDanj.mc.gameMode.handleContainerInput(handler2.containerId, slot.index, 0, ContainerInput.PICKUP, (Player)AutoDanj.mc.player);
            break;
        }
        AutoDanj.mc.player.closeContainer();
    }

    private void autoEat(int n) {
        int n2;
        if (AutoDanj.mc.player.getFoodData().getFoodLevel() < n && (n2 = this.findFoodSlot()) >= 0) {
            this.addUseTask(n2);
        }
    }

    private int findFoodSlot() {
        Set<Item> set = Set.of(Items.CHORUS_FRUIT, Items.PUFFERFISH, Items.DRIED_KELP);
        int n = -1;
        int n2 = Integer.MAX_VALUE;
        for (int i = 0; i < 36 && n2 > 0; ++i) {
            int n3;
            ItemStack itemStack = AutoDanj.mc.player.getInventory().getItem(i);
            FoodProperties foodComponent = (FoodProperties)itemStack.get(DataComponents.FOOD);
            if (foodComponent == null || set.contains(itemStack.getItem())) continue;
            int n4 = n3 = itemStack.is(Items.GOLDEN_APPLE) ? 1 : 0;
            if (n3 >= n2) continue;
            n2 = n3;
            n = i;
        }
        return n;
    }

    private int findSlot(Predicate<ItemStack> predicate) {
        for (int i = 0; i < 36; ++i) {
            if (!predicate.test(AutoDanj.mc.player.getInventory().getItem(i))) continue;
            return i;
        }
        return -1;
    }

    private String homeCommand() {
        String string = this.homeName.getValue().trim();
        String string2 = this.homeType.is("\u041a\u043b\u0430\u043d\u043e\u0432\u044b\u0439") ? "clan home" : "home";
        return string.isEmpty() ? string2 : string2 + " " + string;
    }

    private void sendHome() {
        AutoDanj.mc.player.connection.sendCommand(this.homeCommand());
        ChatMessageUtils.addChatMessage("\u00a7b[AutoDanj] \u00a77\u0442\u0435\u043b\u0435\u043f\u043e\u0440\u0442: \u00a7f/" + this.homeCommand());
    }

    private int barrelCooldownSeconds() {
        return this.hideCooldown.getValue().intValue();
    }

    private void releaseKeys() {
        AutoDanj.mc.options.keyDown.setDown(false);
        AutoDanj.mc.options.keyShift.setDown(false);
        AutoDanj.mc.options.keyUse.setDown(false);
    }

    private void debugOutput() {
        String string = BaritoneIntegration.isConnected() ? (BaritoneIntegration.hasPath() ? "\u0438\u0434\u0451\u0442" : "\u0441\u0442\u043e\u0438\u0442") : "\u043d\u0435 \u043d\u0430\u0439\u0434\u0435\u043d";
        ChatMessageUtils.addChatMessage("\u00a77[AD] \u0441\u043e\u0441\u0442\u043e\u044f\u043d\u0438\u0435 \u00a7f" + String.valueOf((Object)this.state) + " \u00a77| \u0430\u043d\u043a\u0430 \u00a7f" + AutoDanj.serverAnarchy() + " \u00a77(\u0434\u043e\u043c \u00a7f" + this.homeAnarchy() + "\u00a77, \u0434\u0430\u043d\u0436 \u00a7f" + this.danjAnarchy() + "\u00a77) \u00a77| \u0446\u0435\u043b\u044c \u00a7f" + (String)(this.target == null ? "\u043d\u0435\u0442" : String.valueOf((Object)this.targetType) + " " + this.target.toShortString()) + " \u00a77| \u0442\u0430\u0439\u043c\u0435\u0440 \u0431\u043e\u0447\u043a\u0438 \u00a7f" + String.valueOf(this.target == null || this.targetType != ru.white.module.impl.utils.AutoDanj.ChestSortManager.BARREL ? "-" : Float.valueOf(AutoDanj.danj().getTimerSeconds(this.target))) + " \u00a77| \u043b\u0443\u0442\u0430 \u0441\u043e\u0431\u0440\u0430\u043d\u043e \u00a7f" + this.lootedCount + "/" + this.vasesBroken + " \u00a77| baritone: \u00a7f" + string);
    }

    private void stop(String string) {
        ChatMessageUtils.addChatMessage("\u00a7c[AutoDanj] \u043e\u0441\u0442\u0430\u043d\u043e\u0432\u043b\u0435\u043d: \u00a7f" + string);
        this.setEnabled(false);
    }

    private boolean hasTasks() {
        return !this.interactTasks.isEmpty() || !this.moveTasks.isEmpty();
    }

    private void addUseTask(int n) {
        if (this.interactTasks.isEmpty() && this.moveTasks.isEmpty()) {
            this.interactTasks.add(new ru.white.module.impl.utils.AutoDanj.ChestSortRenderer(AutoDanj.mc.player.getInventory().getSelectedSlot(), n));
        }
    }

    private void tickHandlers() {
        this.tickInteractHandler();
        this.tickInventoryHandler();
    }

    private void tickInteractHandler() {
        if (AutoDanj.mc.player == null || AutoDanj.mc.gameMode == null) {
            return;
        }
        if (this.interactTasks.isEmpty() || AutoDanj.mc.player.tickCount <= 40) {
            return;
        }
        ru.white.module.impl.utils.AutoDanj.ChestSortRenderer ChestSortRenderer2 = this.interactTasks.getFirst();
        boolean bl = ChestSortRenderer2.eatSlot() > 8;
        ++ChestSortRenderer2.ticks;
        if (ChestSortRenderer2.ticks == 1) {
            if (bl) {
                this.enqueueMove(ChestSortRenderer2.eatSlot(), ChestSortRenderer2.selectedSlot());
            } else {
                AutoDanj.mc.player.getInventory().setSelectedSlot(ChestSortRenderer2.eatSlot());
                AutoDanj.mc.player.connection.send((Packet)new ServerboundSetCarriedItemPacket(ChestSortRenderer2.eatSlot()));
            }
            return;
        }
        if (!ChestSortRenderer2.started() && this.moveTasks.isEmpty() && ChestSortRenderer2.ticks >= 3) {
            AutoDanj.mc.options.keyUse.setDown(true);
            AutoDanj.mc.gameMode.useItem((Player)AutoDanj.mc.player, InteractionHand.MAIN_HAND);
            ChestSortRenderer2.setStarted(true);
            return;
        }
        if (ChestSortRenderer2.started() && AutoDanj.mc.player.isUsingItem()) {
            AutoDanj.mc.options.keyUse.setDown(true);
            ChestSortRenderer2.setSawUsing(true);
            return;
        }
        if (ChestSortRenderer2.sawUsing() && !AutoDanj.mc.player.isUsingItem() && this.moveTasks.isEmpty()) {
            AutoDanj.mc.options.keyUse.setDown(false);
            if (bl) {
                this.enqueueMove(ChestSortRenderer2.selectedSlot(), ChestSortRenderer2.eatSlot());
            } else {
                AutoDanj.mc.player.getInventory().setSelectedSlot(ChestSortRenderer2.selectedSlot());
                AutoDanj.mc.player.connection.send((Packet)new ServerboundSetCarriedItemPacket(ChestSortRenderer2.selectedSlot()));
            }
            this.interactTasks.remove(ChestSortRenderer2);
        }
        if (ChestSortRenderer2.ticks >= 120) {
            AutoDanj.mc.options.keyUse.setDown(false);
            if (bl && this.moveTasks.isEmpty()) {
                this.enqueueMove(ChestSortRenderer2.selectedSlot(), ChestSortRenderer2.eatSlot());
            }
            this.interactTasks.remove(ChestSortRenderer2);
        }
    }

    private void enqueueMove(int n, int n2) {
        if (n != -1 && n2 != -1) {
            this.moveTasks.add(new ru.white.module.impl.utils.AutoDanj.AccountData(n, n2));
        }
    }

    private void tickInventoryHandler() {
        int n;
        if (AutoDanj.mc.player == null || AutoDanj.mc.gameMode == null) {
            return;
        }
        if (this.moveTasks.isEmpty()) {
            return;
        }
        ru.white.module.impl.utils.AutoDanj.AccountData iillilliilliillilliliili2 = this.moveTasks.getFirst();
        int n2 = AutoDanj.normalizeSlot(iillilliilliillilliliili2.fromSlot());
        if (n2 != (n = AutoDanj.normalizeSlot(iillilliilliillilliliili2.toSlot()))) {
            int n3 = AutoDanj.findSwapButton(iillilliilliillilliliili2.toSlot(), n);
            if (n3 != -1) {
                AutoDanj.mc.gameMode.handleContainerInput(AutoDanj.mc.player.inventoryMenu.containerId, n2, n3, ContainerInput.SWAP, (Player)AutoDanj.mc.player);
            } else {
                int n4 = AutoDanj.findSwapButton(iillilliilliillilliliili2.fromSlot(), n2);
                if (n4 != -1) {
                    AutoDanj.mc.gameMode.handleContainerInput(AutoDanj.mc.player.inventoryMenu.containerId, n, n4, ContainerInput.SWAP, (Player)AutoDanj.mc.player);
                } else {
                    AutoDanj.mc.gameMode.handleContainerInput(AutoDanj.mc.player.inventoryMenu.containerId, n2, 0, ContainerInput.SWAP, (Player)AutoDanj.mc.player);
                    AutoDanj.mc.gameMode.handleContainerInput(AutoDanj.mc.player.inventoryMenu.containerId, n, 0, ContainerInput.SWAP, (Player)AutoDanj.mc.player);
                    AutoDanj.mc.gameMode.handleContainerInput(AutoDanj.mc.player.inventoryMenu.containerId, n2, 0, ContainerInput.SWAP, (Player)AutoDanj.mc.player);
                }
            }
        }
        AutoDanj.mc.player.connection.send((Packet)new ServerboundContainerClosePacket(AutoDanj.mc.player.containerMenu.containerId));
        this.moveTasks.remove(iillilliilliillilliliili2);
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
    static enum AltManager {
        GET_INVIS,
        WAIT_HOME,
        COLLECTING,
        RETREAT,
        COOLDOWN_WAIT,
        GO_HOME,
        USE_DARENA,
        WAIT_DARENA,
        CLAN_HOME,
        WAIT_CLAN_STORAGE,
        DEPOSIT;

    }

    @Environment(value=EnvType.CLIENT)
    static final class iiliilliliilliliilliliillilliililliililiililli {
        private long lastMillis = System.currentTimeMillis();

        iiliilliliilliliilliliillilliililliililiililli() {
        }

        public void reset() {
            this.lastMillis = System.currentTimeMillis();
        }

        public boolean reached(long l) {
            return System.currentTimeMillis() - this.lastMillis >= l;
        }
    }

    @Environment(value=EnvType.CLIENT)
    static enum ChestSortManager {
        BARREL,
        VASE;

    }

    @Environment(value=EnvType.CLIENT)
    record MoluchClient(BlockPos pos, ru.white.module.impl.utils.AutoDanj.ChestSortManager type, double weight) {}

    @Environment(value=EnvType.CLIENT)
    static final class ChestSortRenderer {
        private final int selectedSlot;
        private final int eatSlot;
        private boolean started;
        private boolean sawUsing;
        int ticks;

        ChestSortRenderer(int n, int n2) {
            this.selectedSlot = n;
            this.eatSlot = n2;
        }

        public int selectedSlot() {
            return this.selectedSlot;
        }

        public int eatSlot() {
            return this.eatSlot;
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
    record AccountData(int fromSlot, int toSlot) {}
}


