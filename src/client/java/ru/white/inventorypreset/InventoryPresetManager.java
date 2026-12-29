package ru.white.inventorypreset;

import ru.white.MoluchClient;
import ru.white.alt.AccountData;
import ru.white.alt.AltManager;
import ru.white.module.impl.utils.UnHookModule;
import ru.white.utils.ClientPaths;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.regex.Pattern;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import ru.white.manager.event_impl.EmptyBaseEvent;
import ru.white.utils.ChatMessageUtils;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.manager.event_impl.CooldownTickEvent;

@Environment(value=EnvType.CLIENT)
public final class InventoryPresetManager {
    private static final Path DIRECTORY = ClientPaths.PRESETS_DIR;
    private static final Path CURRENT_FILE = DIRECTORY.resolve("current.txt");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final EquipmentSlot[] ARMOR = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final Pattern DECORATIVE_BRACKETS = Pattern.compile("^\\s*[\\[({<\u3010\u3016].*?[\\])}>\u3011\u3017]\\s*");
    private static final Pattern EDGE_DECORATION = Pattern.compile("^[^\\p{L}\\p{N}]+|[^\\p{L}\\p{N}]+$");

    private final Minecraft mc = Minecraft.getInstance();
    private final Map<String, InventoryPreset> presets = new LinkedHashMap<String, InventoryPreset>();
    private final ArrayDeque<ru.white.inventorypreset.InventoryPresetManager.MoluchClient> clickSteps = new ArrayDeque();
    private final Random random = new Random();
    private String activeName;
    private boolean arranging;
    private int arrangeSyncId = -1;
    private int recoverySlot = -1;
    private int missingScroll;
    private int noMovePasses;
    private long nextClickAt;

    public void init() {
        this.loadAll();
        ru.white.MoluchClient.eventHandler().subscribe(this);
    }

    public List<InventoryPreset> presets() {
        return this.presets.values().stream().sorted(Comparator.comparingLong(InventoryPreset::createdAt).reversed()).toList();
    }

    public Optional<InventoryPreset> activePreset() {
        return Optional.ofNullable(this.activeName == null ? null : this.presets.get(InventoryPresetManager.key(this.activeName)));
    }

    public String activeName() {
        return this.activeName;
    }

    public boolean isArranging() {
        return this.arranging;
    }

    public int missingScroll(int n, int n2) {
        this.missingScroll = Math.max(0, Math.min(this.missingScroll, Math.max(0, n - n2)));
        return this.missingScroll;
    }

    public void scrollMissing(int n, int n2, int n3) {
        this.missingScroll = Math.max(0, Math.min(Math.max(0, n2 - n3), this.missingScroll + n));
    }

    public InventoryPreset saveCurrent(String string) {
        int object = 0;
        if (this.mc.player == null) {
            return null;
        }

        String string2 = InventoryPresetManager.normalizeName(string);
        if (string2.isBlank()) {
            return null;
        }

        ArrayList<InventoryPreset.MoluchClient> arrayList = new ArrayList<InventoryPreset.MoluchClient>(41);
        while (object < 36) {
            arrayList.add(InventoryPreset.MoluchClient.fromStack(this.mc.player.getInventory().getItem(object)));
            ++object;
        }

        for (EquipmentSlot equipmentSlot : ARMOR) {
            arrayList.add(InventoryPreset.MoluchClient.fromStack(this.mc.player.getItemBySlot(equipmentSlot)));
        }

        arrayList.add(InventoryPreset.MoluchClient.fromStack(this.mc.player.getOffhandItem()));
        InventoryPreset InventoryPreset2 = new InventoryPreset(string2, System.currentTimeMillis(), arrayList);
        this.presets.put(InventoryPresetManager.key(string2), InventoryPreset2);
        this.save(InventoryPreset2);
        return InventoryPreset2;
    }

    public void activate(InventoryPreset InventoryPreset2) {
        if (InventoryPreset2 == null) {
            return;
        }

        this.cancelArrange(false);
        this.activeName = InventoryPreset2.name();
        this.missingScroll = 0;
        this.saveCurrentName();
    }

    public void deactivate() {
        this.cancelArrange(false);
        this.activeName = null;
        this.missingScroll = 0;
        this.saveCurrentName();
    }

    public void delete(InventoryPreset InventoryPreset2) {
        if (InventoryPreset2 == null) {
            return;
        }

        this.presets.remove(InventoryPresetManager.key(InventoryPreset2.name()));
        if (this.activeName != null && this.activeName.equalsIgnoreCase(InventoryPreset2.name())) {
            this.deactivate();
        }

        try {
            Files.deleteIfExists(this.fileFor(InventoryPreset2.name()));
        } catch (IOException iOException) {
            iOException.printStackTrace();
        }
    }

    public ItemStack currentStack(int n) {
        if (this.mc.player == null) {
            return ItemStack.EMPTY;
        }

        if (n >= 0 && n < 36) {
            return this.mc.player.getInventory().getItem(n);
        }

        if (n >= 36 && n < 40) {
            return this.mc.player.getItemBySlot(ARMOR[n - 36]);
        }

        return n == 40 ? this.mc.player.getOffhandItem() : ItemStack.EMPTY;
    }

    public ru.white.inventorypreset.InventoryPresetManager.AccountData stateFor(int n) {
        InventoryPreset InventoryPreset2 = this.activePreset().orElse(null);
        if (InventoryPreset2 == null) {
            return ru.white.inventorypreset.InventoryPresetManager.AccountData.NONE;
        }

        InventoryPreset.MoluchClient MoluchClient2 = InventoryPreset2.slot(n);
        if (MoluchClient2.isEmpty()) {
            return ru.white.inventorypreset.InventoryPresetManager.AccountData.CORRECT;
        }

        if (MoluchClient2.matches(this.currentStack(n))) {
            return ru.white.inventorypreset.InventoryPresetManager.AccountData.CORRECT;
        }

        return this.missingCounts(InventoryPreset2).containsKey(MoluchClient2.matchKey()) ? ru.white.inventorypreset.InventoryPresetManager.AccountData.MISSING : ru.white.inventorypreset.InventoryPresetManager.AccountData.WRONG_SLOT;
    }

    public Map<String, iiliilliliilliliilliliillilliililliililiililli> missingItems() {
        InventoryPreset InventoryPreset2 = this.activePreset().orElse(null);
        if (InventoryPreset2 == null) {
            return Map.of();
        }

        Map<String, Integer> map = this.missingCounts(InventoryPreset2);
        LinkedHashMap<String, iiliilliliilliliilliliillilliililliililiililli> linkedHashMap = new LinkedHashMap<String, iiliilliliilliliilliliillilliililliililiililli>();
        for (Map.Entry<String, Integer> entry : map.entrySet()) {
            InventoryPreset.MoluchClient MoluchClient3 = InventoryPreset2.slots().stream()
                    .filter(MoluchClient2 -> MoluchClient2.matchKey().equals(entry.getKey()))
                    .findFirst()
                    .orElse(InventoryPreset.MoluchClient.EMPTY);
            linkedHashMap.put(entry.getKey(), new iiliilliliilliliilliliillilliililliililiililli(MoluchClient3, entry.getValue()));
        }

        return linkedHashMap;
    }

    public boolean isComplete() {
        InventoryPreset InventoryPreset2 = this.activePreset().orElse(null);
        if (InventoryPreset2 == null || this.mc.player == null) {
            return false;
        }

        for (int i = 0; i < 41; ++i) {
            InventoryPreset.MoluchClient MoluchClient2 = InventoryPreset2.slot(i);
            if (MoluchClient2.isEmpty() || MoluchClient2.matches(this.currentStack(i))) continue;
            return false;
        }

        return true;
    }

    public boolean startArrange() {
        if (UnHookModule.unhooked) return false;

        if (this.activePreset().isEmpty() || this.mc.player == null || !(this.mc.gui.screen() instanceof InventoryScreen)) {
            return false;
        }

        if (!this.mc.player.containerMenu.getCarried().isEmpty()) {
            ChatMessageUtils.addChatMessage("Сначала положите предмет с курсора в слот");
            return false;
        }

        this.clickSteps.clear();
        this.arranging = true;
        this.arrangeSyncId = this.mc.player.containerMenu.containerId;
        this.recoverySlot = -1;
        this.noMovePasses = 0;
        this.nextClickAt = 0L;
        return true;
    }

    public void cancelArrange(boolean bl) {
        if (this.arranging && bl) {
            ChatMessageUtils.addChatMessage("Раскладка пресета остановлена");
        }

        this.recoverCursor();
        this.arranging = false;
        this.clickSteps.clear();
        this.arrangeSyncId = -1;
        this.recoverySlot = -1;
        this.noMovePasses = 0;
        this.nextClickAt = 0L;
    }

    public void searchAuction(iiliilliliilliliilliliillilliililliililiililli iiliilliliilliliilliliillilliililliililiililli2) {
        if (UnHookModule.unhooked) return;

        if (this.mc.player == null || iiliilliliilliliilliliillilliililliililiililli2 == null) {
            return;
        }

        String string = InventoryPresetManager.cleanSearchName(iiliilliliilliliilliliillilliililliililiililli2.entry().displayName());
        if (string.isBlank()) {
            ItemStack itemStack = iiliilliliilliliilliliillilliililliililiililli2.entry().toStack();
            String string2 = string = itemStack.isEmpty() ? iiliilliliilliliilliliillilliililliililiililli2.entry().itemId() : itemStack.getHoverName().getString();
        }

        if (!(string = InventoryPresetManager.cleanSearchName(string)).isBlank()) {
            this.mc.player.connection.sendCommand("ah search " + string);
        }
    }

    public static String cleanSearchName(String string) {
        if (string == null) {
            return "";
        }

        String string2 = ChatFormatting.stripFormatting(string);
        if (string2 == null) {
            return "";
        }

        string2 = DECORATIVE_BRACKETS.matcher(string2).replaceFirst("");
        String[] stringArray = (string2 = string2.replaceAll("\\s+", " ").trim()).split(" ");
        if (stringArray.length >= 3 && stringArray[0].equalsIgnoreCase(stringArray[stringArray.length - 1])) {
            string2 = String.join(" ", Arrays.copyOfRange(stringArray, 1, stringArray.length - 1));
        }

        string2 = EDGE_DECORATION.matcher(string2.trim()).replaceAll("").trim();
        return string2.replaceAll("\\s+", " ");
    }

    public static int logicalToScreenSlot(int n) {
        if (n >= 0 && n < 9) {
            return 36 + n;
        }

        if (n >= 9 && n < 36) {
            return n;
        }

        if (n >= 36 && n < 40) {
            return 5 + (n - 36);
        }

        return n == 40 ? 45 : -1;
    }

    public static int screenToLogicalSlot(int n) {
        if (n >= 36 && n <= 44) {
            return n - 36;
        }

        if (n >= 9 && n <= 35) {
            return n;
        }

        if (n >= 5 && n <= 8) {
            return 36 + (n - 5);
        }

        return n == 45 ? 40 : -1;
    }

    @PriorityAnnotation
    public void onTick(CooldownTickEvent var1) {
        if (UnHookModule.unhooked) {
            if (this.arranging) {
                this.arranging = false;
                this.clickSteps.clear();
                this.arrangeSyncId = -1;
                this.recoverySlot = -1;
                this.noMovePasses = 0;
                this.nextClickAt = 0L;
            }
            return;
        }

        if (this.activePreset().isPresent() && !this.arranging && this.mc.player != null && this.mc.player.containerMenu.getCarried().isEmpty() && this.isComplete()) {
            this.activeName = null;
            this.saveCurrentName();
        }

        if (!this.arranging) {
            return;
        }

        if (this.mc.player == null || this.mc.gameMode == null || !(this.mc.gui.screen() instanceof InventoryScreen) || this.mc.player.containerMenu.containerId != this.arrangeSyncId) {
            this.cancelArrange(true);
            return;
        }

        if (System.currentTimeMillis() < this.nextClickAt) {
            return;
        }

        if (this.clickSteps.isEmpty() && !this.mc.player.containerMenu.getCarried().isEmpty()) {
            if (!this.queueCursorRecovery()) {
                this.nextClickAt = System.currentTimeMillis() + 150L;
            }
            return;
        }

        if (this.clickSteps.isEmpty() && !this.planNextMove()) {
            if (this.isComplete()) {
                this.arranging = false;
                ChatMessageUtils.addChatMessage("Пресет полностью разложен");
                this.deactivate();
                return;
            }

            if (++this.noMovePasses >= 20) {
                this.arranging = false;
                ChatMessageUtils.addChatMessage("Нет безопасного перемещения: проверьте количество предметов и свободный слот");
            } else {
                this.nextClickAt = System.currentTimeMillis() + 100L;
            }
            return;
        }

        ru.white.inventorypreset.InventoryPresetManager.MoluchClient MoluchClient2 = this.clickSteps.peekFirst();
        if (MoluchClient2 == null) {
            return;
        }

        if (MoluchClient2.slot() < 0 || MoluchClient2.slot() >= this.mc.player.containerMenu.slots.size()) {
            this.clickSteps.clear();
            this.nextClickAt = System.currentTimeMillis() + 150L;
            return;
        }

        if (!MoluchClient2.matches(
                this.mc.player.containerMenu.getCarried(),
                this.mc.player.containerMenu.getSlot(MoluchClient2.slot()).getItem(),
                MoluchClient2.actionType() == ContainerInput.SWAP
                        ? this.mc.player.containerMenu.getSlot(InventoryPresetManager.logicalToScreenSlot(MoluchClient2.button())).getItem()
                        : ItemStack.EMPTY
        )) {
            this.clickSteps.clear();
            if (!this.mc.player.containerMenu.getCarried().isEmpty()) {
                this.queueCursorRecovery();
            }
            this.nextClickAt = System.currentTimeMillis() + 150L;
            return;
        }

        this.clickSteps.pollFirst();
        this.mc.gameMode.handleContainerInput(this.mc.player.containerMenu.containerId, MoluchClient2.slot(), MoluchClient2.button(), MoluchClient2.actionType(), (Player)this.mc.player);
        this.noMovePasses = 0;
        long l = MoluchClient2.actionType() == ContainerInput.SWAP || MoluchClient2.button() == 1 ? 35L : 65L;
        this.nextClickAt = System.currentTimeMillis() + l + (long)this.random.nextInt(31);
        if (this.clickSteps.isEmpty() && this.mc.player.containerMenu.getCarried().isEmpty()) {
            this.recoverySlot = -1;
        }
    }

    @PriorityAnnotation
    public void onWorldLoad(EmptyBaseEvent var1) {
        this.cancelArrange(false);
    }

    private boolean planNextMove() {
        int n;
        InventoryPreset InventoryPreset2 = this.activePreset().orElse(null);
        if (InventoryPreset2 == null) {
            return false;
        }

        for (n = 36; n < 40; ++n) {
            if (!this.planTargetIfNeeded(InventoryPreset2, n)) continue;
            return true;
        }

        if (this.planTargetIfNeeded(InventoryPreset2, 40)) {
            return true;
        }

        for (n = 0; n < 9; ++n) {
            if (!this.planTargetIfNeeded(InventoryPreset2, n)) continue;
            return true;
        }

        for (n = 9; n < 36; ++n) {
            if (!this.planTargetIfNeeded(InventoryPreset2, n)) continue;
            return true;
        }

        return false;
    }

    private boolean planTargetIfNeeded(InventoryPreset InventoryPreset2, int n) {
        InventoryPreset.MoluchClient MoluchClient2 = InventoryPreset2.slot(n);
        ItemStack itemStack = this.currentStack(n);
        return !MoluchClient2.isEmpty() && !MoluchClient2.matches(itemStack) && this.planTargetMove(InventoryPreset2, MoluchClient2, n, itemStack);
    }

    private boolean planTargetMove(InventoryPreset InventoryPreset2, InventoryPreset.MoluchClient MoluchClient2, int n, ItemStack itemStack) {
        int n2 = InventoryPresetManager.logicalToScreenSlot(n);
        if (n2 < 0) {
            return false;
        }

        if (MoluchClient2.sameItem(itemStack)) {
            int n3 = this.findSource(InventoryPreset2, MoluchClient2, n, false);
            if (n3 < 0) {
                return false;
            }

            ItemStack itemStack2 = this.currentStack(n3);
            int n4 = InventoryPresetManager.logicalToScreenSlot(n3);
            if (n4 < 0) {
                return false;
            }

            if (!ItemStack.isSameItemSameComponents(itemStack2, itemStack)) {
                return this.queueWholeMove(n3, n, itemStack2, itemStack);
            }

            int n5 = MoluchClient2.count() - itemStack.getCount();
            if (itemStack2.getCount() > n5) {
                return this.queuePartialMove(n4, n2, itemStack2, itemStack, n5);
            }

            this.recoverySlot = n4;
            ru.white.inventorypreset.InventoryPresetManager.AltManager iillillililiilliilii2 = ru.white.inventorypreset.InventoryPresetManager.AltManager.of(itemStack2);
            ru.white.inventorypreset.InventoryPresetManager.AltManager iillillililiilliilii3 = ru.white.inventorypreset.InventoryPresetManager.AltManager.of(itemStack);
            this.addPickup(n4, ru.white.inventorypreset.InventoryPresetManager.AltManager.EMPTY, iillillililiilliilii2);
            this.addPickup(n2, iillillililiilliilii2, iillillililiilliilii3);
            int n6 = Math.max(0, itemStack2.getCount() + itemStack.getCount() - itemStack.getMaxStackSize());
            if (n6 > 0) {
                this.addPickup(n4, iillillililiilliilii2.withCount(n6), ru.white.inventorypreset.InventoryPresetManager.AltManager.EMPTY);
            }

            return true;
        }

        int n7 = this.findSource(InventoryPreset2, MoluchClient2, n, true);
        if (n7 < 0) {
            n7 = this.findSource(InventoryPreset2, MoluchClient2, n, false);
        }

        if (n7 < 0) {
            return false;
        }

        int n8 = InventoryPresetManager.logicalToScreenSlot(n7);
        if (n8 < 0) {
            return false;
        }

        ItemStack itemStack3 = this.currentStack(n7);
        if (itemStack.isEmpty() && itemStack3.getCount() > MoluchClient2.count()) {
            return this.queuePartialMove(n8, n2, itemStack3, itemStack, MoluchClient2.count());
        }

        return this.queueWholeMove(n7, n, itemStack3, itemStack);
    }

    private boolean queueWholeMove(int n, int n2, ItemStack itemStack, ItemStack itemStack2) {
        int n3 = InventoryPresetManager.logicalToScreenSlot(n);
        int n4 = InventoryPresetManager.logicalToScreenSlot(n2);
        if (n3 < 0 || n4 < 0) {
            return false;
        }

        this.recoverySlot = -1;
        ru.white.inventorypreset.InventoryPresetManager.AltManager iillillililiilliilii2 = ru.white.inventorypreset.InventoryPresetManager.AltManager.of(itemStack);
        ru.white.inventorypreset.InventoryPresetManager.AltManager iillillililiilliilii3 = ru.white.inventorypreset.InventoryPresetManager.AltManager.of(itemStack2);

        if (n2 >= 0 && n2 < 9) {
            this.addSwap(n3, n2, iillillililiilliilii2, iillillililiilliilii3);
            return true;
        }

        if (n >= 0 && n < 9) {
            this.addSwap(n4, n, iillillililiilliilii3, iillillililiilliilii2);
            return true;
        }

        int n5 = this.chooseHotbarBuffer();
        if (n5 < 0) {
            return false;
        }

        int n6 = InventoryPresetManager.logicalToScreenSlot(n5);
        ru.white.inventorypreset.InventoryPresetManager.AltManager iillillililiilliilii4 = ru.white.inventorypreset.InventoryPresetManager.AltManager.of(this.currentStack(n5));
        this.addSwap(n3, n5, iillillililiilliilii2, iillillililiilliilii4);
        this.addSwap(n4, n5, iillillililiilliilii3, iillillililiilliilii2);
        this.addSwap(n3, n5, iillillililiilliilii4, iillillililiilliilii3);
        return true;
    }

    private int chooseHotbarBuffer() {
        for (int i = 0; i < 9; ++i) {
            if (!this.currentStack(i).isEmpty()) continue;
            return i;
        }

        return 0;
    }

    private boolean queuePartialMove(int n, int n2, ItemStack itemStack, ItemStack itemStack2, int n3) {
        int n4;
        if (n3 <= 0 || itemStack.isEmpty() || itemStack.getCount() <= n3) {
            return false;
        }

        if (!itemStack2.isEmpty() && !ItemStack.isSameItemSameComponents(itemStack, itemStack2)) {
            return false;
        }

        if (itemStack2.getCount() + n3 > itemStack.getMaxStackSize()) {
            return false;
        }

        this.recoverySlot = n;
        ru.white.inventorypreset.InventoryPresetManager.AltManager iillillililiilliilii2 = ru.white.inventorypreset.InventoryPresetManager.AltManager.of(itemStack);
        this.addPickup(n, ru.white.inventorypreset.InventoryPresetManager.AltManager.EMPTY, iillillililiilliilii2);

        for (n4 = 0; n4 < n3; ++n4) {
            ru.white.inventorypreset.InventoryPresetManager.AltManager iillillililiilliilii3 = iillillililiilliilii2.withCount(itemStack.getCount() - n4);
            int n5 = itemStack2.getCount() + n4;
            ru.white.inventorypreset.InventoryPresetManager.AltManager iillillililiilliilii4 = n5 == 0 ? ru.white.inventorypreset.InventoryPresetManager.AltManager.EMPTY : iillillililiilliilii2.withCount(n5);
            this.addPickup(n2, 1, iillillililiilliilii3, iillillililiilliilii4);
        }

        n4 = itemStack.getCount() - n3;
        if (n4 > 0) {
            this.addPickup(n, iillillililiilliilii2.withCount(n4), ru.white.inventorypreset.InventoryPresetManager.AltManager.EMPTY);
        }

        return true;
    }

    private int findSource(InventoryPreset InventoryPreset2, InventoryPreset.MoluchClient MoluchClient2, int n, boolean bl) {
        for (int i = 0; i < 41; ++i) {
            InventoryPreset.MoluchClient MoluchClient3;
            ItemStack itemStack;
            if (i == n
                    || !MoluchClient2.sameItem(itemStack = this.currentStack(i))
                    || bl && itemStack.getCount() < MoluchClient2.count()
                    || !(MoluchClient3 = InventoryPreset2.slot(i)).isEmpty() && MoluchClient3.matches(itemStack)) continue;
            return i;
        }

        return -1;
    }

    private void addPickup(int n, ru.white.inventorypreset.InventoryPresetManager.AltManager iillillililiilliilii2, ru.white.inventorypreset.InventoryPresetManager.AltManager iillillililiilliilii3) {
        this.addPickup(n, 0, iillillililiilliilii2, iillillililiilliilii3);
    }

    private void addPickup(int n, int n2, ru.white.inventorypreset.InventoryPresetManager.AltManager iillillililiilliilii2, ru.white.inventorypreset.InventoryPresetManager.AltManager iillillililiilliilii3) {
        this.clickSteps.add(new ru.white.inventorypreset.InventoryPresetManager.MoluchClient(n, n2, ContainerInput.PICKUP, iillillililiilliilii2, iillillililiilliilii3, ru.white.inventorypreset.InventoryPresetManager.AltManager.EMPTY));
    }

    private void addSwap(int n, int n2, ru.white.inventorypreset.InventoryPresetManager.AltManager iillillililiilliilii2, ru.white.inventorypreset.InventoryPresetManager.AltManager iillillililiilliilii3) {
        this.clickSteps.add(new ru.white.inventorypreset.InventoryPresetManager.MoluchClient(n, n2, ContainerInput.SWAP, ru.white.inventorypreset.InventoryPresetManager.AltManager.EMPTY, iillillililiilliilii2, iillillililiilliilii3));
    }

    private void recoverCursor() {
        if (this.mc.player == null || this.mc.gameMode == null || !(this.mc.gui.screen() instanceof InventoryScreen) || this.mc.player.containerMenu.getCarried().isEmpty()) {
            return;
        }

        int n = this.findCursorDestination(this.mc.player.containerMenu.getCarried());
        if (n >= 0) {
            this.mc.gameMode.handleContainerInput(this.mc.player.containerMenu.containerId, n, 0, ContainerInput.PICKUP, (Player)this.mc.player);
        }
    }

    private boolean queueCursorRecovery() {
        if (this.mc.player == null || this.mc.player.containerMenu.getCarried().isEmpty()) {
            return true;
        }

        ItemStack itemStack = this.mc.player.containerMenu.getCarried();
        int n = this.findCursorDestination(itemStack);
        if (n < 0) {
            return false;
        }

        this.clickSteps.add(new ru.white.inventorypreset.InventoryPresetManager.MoluchClient(n, 0, ContainerInput.PICKUP, ru.white.inventorypreset.InventoryPresetManager.AltManager.of(itemStack), ru.white.inventorypreset.InventoryPresetManager.AltManager.of(this.mc.player.containerMenu.getSlot(n).getItem()), ru.white.inventorypreset.InventoryPresetManager.AltManager.EMPTY));
        this.recoverySlot = -1;
        return true;
    }

    private int findCursorDestination(ItemStack itemStack) {
        int n;
        if (this.recoverySlot >= 0 && this.recoverySlot < this.mc.player.containerMenu.slots.size() && this.canPlaceCursor(this.recoverySlot, itemStack)) {
            return this.recoverySlot;
        }

        for (n = 0; n < 36; ++n) {
            int n2 = InventoryPresetManager.logicalToScreenSlot(n);
            if (!this.canPlaceCursor(n2, itemStack)) continue;
            return n2;
        }

        n = InventoryPresetManager.logicalToScreenSlot(40);
        return this.canPlaceCursor(n, itemStack) ? n : -1;
    }

    private boolean canPlaceCursor(int n, ItemStack itemStack) {
        if (n < 0 || n >= this.mc.player.containerMenu.slots.size()) {
            return false;
        }

        Slot slot = this.mc.player.containerMenu.getSlot(n);
        if (!slot.mayPlace(itemStack)) {
            return false;
        }

        ItemStack itemStack2 = slot.getItem();
        return itemStack2.isEmpty() || ItemStack.isSameItemSameComponents(itemStack2, itemStack) && itemStack2.getCount() + itemStack.getCount() <= itemStack2.getMaxStackSize();
    }

    private Map<String, Integer> missingCounts(InventoryPreset InventoryPreset2) {
        ItemStack itemStack;
        LinkedHashMap<String, Integer> linkedHashMap = new LinkedHashMap<String, Integer>();
        HashMap<String, Integer> hashMap = new HashMap<String, Integer>();
        ArrayList<InventoryPreset.MoluchClient> arrayList = new ArrayList<InventoryPreset.MoluchClient>();

        for (InventoryPreset.MoluchClient object : InventoryPreset2.slots()) {
            if (object.isEmpty()) continue;
            linkedHashMap.merge(object.matchKey(), object.count(), Integer::sum);
            if (!arrayList.stream().noneMatch(MoluchClient3 -> MoluchClient3.matchKey().equals(object.matchKey()))) continue;
            arrayList.add(object);
        }

        for (int i = 0; i < 41; ++i) {
            ItemStack itemStack2 = this.currentStack(i);
            if (itemStack2.isEmpty()) continue;
            arrayList.stream().filter(MoluchClient2 -> MoluchClient2.sameItem(itemStack2)).findFirst().ifPresent(MoluchClient2 -> hashMap.merge(MoluchClient2.matchKey(), itemStack2.getCount(), Integer::sum));
        }

        if (this.mc.player != null && !(itemStack = this.mc.player.containerMenu.getCarried()).isEmpty()) {
            arrayList.stream().filter(MoluchClient2 -> MoluchClient2.sameItem(itemStack)).findFirst().ifPresent(MoluchClient2 -> hashMap.merge(MoluchClient2.matchKey(), itemStack.getCount(), Integer::sum));
        }

        LinkedHashMap<String, Integer> linkedHashMap2 = new LinkedHashMap<String, Integer>();
        for (Map.Entry<String, Integer> entry : linkedHashMap.entrySet()) {
            int n = entry.getValue() - (Integer)hashMap.getOrDefault(entry.getKey(), 0);
            if (n <= 0) continue;
            linkedHashMap2.put(entry.getKey(), n);
        }

        return linkedHashMap2;
    }

    private void loadAll() {
        this.presets.clear();

        try {
            Files.createDirectories(DIRECTORY, new FileAttribute[0]);

            try (java.util.stream.Stream<java.nio.file.Path> stream = Files.list(DIRECTORY)) {
                stream.filter(path -> path.getFileName().toString().endsWith(".json")).forEach(this::load);
            }

            if (Files.exists(CURRENT_FILE, new LinkOption[0])) {
                String curName = Files.readString(CURRENT_FILE, StandardCharsets.UTF_8).trim();
                if (this.presets.containsKey(InventoryPresetManager.key(curName))) {
                    this.activeName = this.presets.get(InventoryPresetManager.key(curName)).name();
                }
            }
        } catch (IOException iOException) {
            iOException.printStackTrace();
        }
    }

    private void load(Path path) {
        try (BufferedReader bufferedReader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            JsonObject jsonObject = JsonParser.parseReader((Reader)bufferedReader).getAsJsonObject();
            String string = jsonObject.has("name") ? jsonObject.get("name").getAsString() : path.getFileName().toString();
            long l = jsonObject.has("createdAt") ? jsonObject.get("createdAt").getAsLong() : 0L;
            ArrayList<InventoryPreset.MoluchClient> arrayList = new ArrayList<InventoryPreset.MoluchClient>();
            JsonArray jsonArray = jsonObject.getAsJsonArray("slots");

            if (jsonArray != null) {
                for (JsonElement jsonElement : jsonArray) {
                    Object object;
                    JsonObject jsonObject2 = jsonElement.getAsJsonObject();
                    String string2 = jsonObject2.has("item") ? jsonObject2.get("item").getAsString() : "";
                    int n = jsonObject2.has("count") ? jsonObject2.get("count").getAsInt() : 0;
                    String string3 = jsonObject2.has("displayName") ? jsonObject2.get("displayName").getAsString() : "";
                    Object object2 = object = jsonObject2.has("potionSignature") ? jsonObject2.get("potionSignature").getAsString() : "";
                    if (((String)object).isBlank() && InventoryPreset.MoluchClient.canHavePotionContents(string2) && !string3.isBlank()) {
                        object = "legacy-name:" + string3;
                    }

                    String string4 = jsonObject2.has("potionData") ? jsonObject2.get("potionData").toString() : "";
                    Identifier identifier = Identifier.tryParse(string2);
                    arrayList.add(identifier != null && BuiltInRegistries.ITEM.containsKey(identifier) ? new InventoryPreset.MoluchClient(string2, n, string3, (String)object, string4) : InventoryPreset.MoluchClient.EMPTY);
                }
            }

            InventoryPreset InventoryPreset2 = new InventoryPreset(string, l, arrayList);
            this.presets.put(InventoryPresetManager.key(string), InventoryPreset2);
        } catch (Exception exception) {
            exception.printStackTrace();
        }
    }

    private void save(InventoryPreset InventoryPreset2) {
        JsonObject jsonObject = new JsonObject();
        jsonObject.addProperty("name", InventoryPreset2.name());
        jsonObject.addProperty("createdAt", (Number)InventoryPreset2.createdAt());
        JsonArray jsonArray = new JsonArray();

        for (InventoryPreset.MoluchClient MoluchClient2 : InventoryPreset2.slots()) {
            JsonObject jsonObject2 = new JsonObject();
            jsonObject2.addProperty("item", MoluchClient2.itemId());
            jsonObject2.addProperty("count", (Number)MoluchClient2.count());
            if (!MoluchClient2.displayName().isBlank()) {
                jsonObject2.addProperty("displayName", MoluchClient2.displayName());
            }
            if (!MoluchClient2.potionSignature().isBlank()) {
                jsonObject2.addProperty("potionSignature", MoluchClient2.potionSignature());
            }
            if (!MoluchClient2.potionData().isBlank()) {
                jsonObject2.add("potionData", JsonParser.parseString(MoluchClient2.potionData()));
            }

            jsonArray.add((JsonElement)jsonObject2);
        }

        jsonObject.add("slots", (JsonElement)jsonArray);

        try {
            Files.createDirectories(DIRECTORY, new FileAttribute[0]);

            try (BufferedWriter bufferedWriter = Files.newBufferedWriter(this.fileFor(InventoryPreset2.name()), StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {
                GSON.toJson((JsonElement)jsonObject, (Appendable)bufferedWriter);
            }
        } catch (IOException iOException) {
            iOException.printStackTrace();
        }
    }

    private void saveCurrentName() {
        try {
            Files.createDirectories(DIRECTORY, new FileAttribute[0]);
            Files.writeString(CURRENT_FILE, this.activeName == null ? "" : this.activeName, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException iOException) {
            iOException.printStackTrace();
        }
    }

    private Path fileFor(String string) {
        return DIRECTORY.resolve(InventoryPresetManager.normalizeName(string).toLowerCase(Locale.ROOT).replace(' ', '_') + ".json");
    }

    private static String normalizeName(String string) {
        if (string == null) {
            return "";
        }

        String string2 = string.replaceAll("[\\\\/:*?\"<>|]", "").replaceAll("\\s+", " ").trim();
        return string2.length() > 32 ? string2.substring(0, 32).trim() : string2;
    }

    private static String key(String string) {
        return string == null ? "" : string.toLowerCase(Locale.ROOT);
    }

    @Environment(value=EnvType.CLIENT)
    public static enum AccountData {
        NONE,
        CORRECT,
        WRONG_SLOT,
        MISSING;
    }

    @Environment(value=EnvType.CLIENT)
    public record iiliilliliilliliilliliillilliililliililiililli(InventoryPreset.MoluchClient entry, int count) {
        public ItemStack stack() {
            return this.entry.toStack();
        }
    }

    @Environment(value=EnvType.CLIENT)
    record MoluchClient(int slot, int button, ContainerInput actionType, ru.white.inventorypreset.InventoryPresetManager.AltManager expectedCursor, ru.white.inventorypreset.InventoryPresetManager.AltManager expectedSlot, ru.white.inventorypreset.InventoryPresetManager.AltManager expectedHotbar) {
        boolean matches(ItemStack itemStack, ItemStack itemStack2, ItemStack itemStack3) {
            return this.expectedCursor.matches(itemStack) && this.expectedSlot.matches(itemStack2) && (this.actionType != ContainerInput.SWAP || this.expectedHotbar.matches(itemStack3));
        }
    }

    @Environment(value=EnvType.CLIENT)
    record AltManager(String itemId, int count, String components, boolean empty) {
        static final ru.white.inventorypreset.InventoryPresetManager.AltManager EMPTY = new ru.white.inventorypreset.InventoryPresetManager.AltManager("", 0, "", true);

        static ru.white.inventorypreset.InventoryPresetManager.AltManager of(ItemStack itemStack) {
            if (itemStack == null || itemStack.isEmpty()) {
                return EMPTY;
            }

            return new ru.white.inventorypreset.InventoryPresetManager.AltManager(BuiltInRegistries.ITEM.getKey(itemStack.getItem()).toString(), itemStack.getCount(), itemStack.getComponents().toString(), false);
        }

        ru.white.inventorypreset.InventoryPresetManager.AltManager withCount(int n) {
            return this.empty || n <= 0 ? EMPTY : new ru.white.inventorypreset.InventoryPresetManager.AltManager(this.itemId, n, this.components, false);
        }

        boolean matches(ItemStack itemStack) {
            if (this.empty) {
                return itemStack == null || itemStack.isEmpty();
            }

            if (itemStack == null || itemStack.isEmpty() || itemStack.getCount() != this.count) {
                return false;
            }

            return this.itemId.equals(BuiltInRegistries.ITEM.getKey(itemStack.getItem()).toString()) && this.components.equals(itemStack.getComponents().toString());
        }
    }
}