package ru.white.inventorypreset;

import ru.white.MoluchClient;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

@Environment(value=EnvType.CLIENT)
public final class InventoryPreset {
    public static final int INVENTORY_SLOTS = 36;
    public static final int ARMOR_SLOTS = 4;
    public static final int OFFHAND_SLOT = 40;
    public static final int SLOT_COUNT = 41;
    private final String name;
    private final long createdAt;
    private final List<MoluchClient> slots;

    public InventoryPreset(String string, long l, List<MoluchClient> list) {
        this.name = string;
        this.createdAt = l;
        ArrayList<MoluchClient> arrayList = new ArrayList<MoluchClient>(41);
        for (int i = 0; i < 41; ++i) {
            MoluchClient MoluchClient2 = i < list.size() ? list.get(i) : MoluchClient.EMPTY;
            arrayList.add(MoluchClient2 == null ? MoluchClient.EMPTY : MoluchClient2);
        }
        this.slots = Collections.unmodifiableList(arrayList);
    }

    public String name() {
        return this.name;
    }

    public long createdAt() {
        return this.createdAt;
    }

    public List<MoluchClient> slots() {
        return this.slots;
    }

    public MoluchClient slot(int n) {
        return n >= 0 && n < this.slots.size() ? this.slots.get(n) : MoluchClient.EMPTY;
    }

    @Environment(value=EnvType.CLIENT)
    public record MoluchClient(String itemId, int count, String displayName, String potionSignature, String potionData) {
        public static final MoluchClient EMPTY = new MoluchClient("", 0, "", "", "");
        public static final String LEGACY_NAME_PREFIX = "legacy-name:";

        

        public static MoluchClient fromStack(ItemStack itemStack) {
            if (itemStack == null || itemStack.isEmpty()) {
                return EMPTY;
            }
            Identifier identifier = Registries.ITEM.getId(itemStack.getItem());
            PotionContentsComponent potionContentsComponent = (PotionContentsComponent)itemStack.get(DataComponentTypes.POTION_CONTENTS);
            Object object = potionContentsComponent != null ? "potion:" + String.valueOf(potionContentsComponent) : (identifier.getPath().endsWith("bundle") ? "bundle:" + String.valueOf(itemStack.getComponents()) : "");
            return new MoluchClient(identifier.toString(), itemStack.getCount(), itemStack.getName().getString(), (String)object, MoluchClient.encodePotion(potionContentsComponent));
        }

        private static String encodePotion(PotionContentsComponent potionContentsComponent) {
            if (potionContentsComponent == null) {
                return "";
            }
            return PotionContentsComponent.CODEC.encodeStart(JsonOps.INSTANCE, potionContentsComponent).result().map(o -> o.toString()).orElse("");
        }

        private static PotionContentsComponent decodePotion(String string) {
            if (string == null || string.isBlank()) {
                return null;
            }
            try {
                return (PotionContentsComponent) PotionContentsComponent.CODEC.parse((DynamicOps)JsonOps.INSTANCE, JsonParser.parseString(string)).result().orElse(null);
            }
            catch (Exception exception) {
                return null;
            }
        }

        public boolean isEmpty() {
            return this.itemId.isBlank() || this.count <= 0;
        }

        public boolean matches(ItemStack itemStack) {
            if (this.isEmpty()) {
                return itemStack == null || itemStack.isEmpty();
            }
            if (itemStack == null || itemStack.isEmpty() || itemStack.getCount() < this.count) {
                return false;
            }
            return this.sameItem(itemStack);
        }

        public boolean sameItem(ItemStack itemStack) {
            if (this.isEmpty() || itemStack == null || itemStack.isEmpty()) {
                return false;
            }
            if (!Registries.ITEM.getId(itemStack.getItem()).toString().equals(this.itemId)) {
                return false;
            }
            if (this.potionSignature.isBlank()) {
                return true;
            }
            if (this.potionSignature.startsWith(LEGACY_NAME_PREFIX)) {
                return this.potionSignature.substring(LEGACY_NAME_PREFIX.length()).equals(itemStack.getName().getString());
            }
            if (this.potionSignature.startsWith("bundle:")) {
                return this.potionSignature.equals("bundle:" + String.valueOf(itemStack.getComponents()));
            }
            Object object = itemStack.get(DataComponentTypes.POTION_CONTENTS);
            if (object == null) {
                return false;
            }
            return this.potionSignature.equals(object.toString()) || this.potionSignature.equals("potion:" + String.valueOf(object));
        }

        public String matchKey() {
            return this.itemId + "\u0000" + this.potionSignature;
        }

        public static boolean canHavePotionContents(String string) {
            return string.equals("minecraft:potion") || string.equals("minecraft:splash_potion") || string.equals("minecraft:lingering_potion") || string.equals("minecraft:tipped_arrow");
        }

        public ItemStack toStack() {
            if (this.isEmpty()) {
                return ItemStack.EMPTY;
            }
            Identifier identifier = Identifier.tryParse((String)this.itemId);
            if (identifier == null) {
                return ItemStack.EMPTY;
            }
            ItemStack itemStack = Registries.ITEM.getOptionalValue(identifier).map(item -> new ItemStack((ItemConvertible)item, this.count)).orElse(ItemStack.EMPTY);
            if (itemStack.isEmpty()) {
                return itemStack;
            }
            PotionContentsComponent potionContentsComponent = MoluchClient.decodePotion(this.potionData);
            if (potionContentsComponent != null) {
                itemStack.set(DataComponentTypes.POTION_CONTENTS, potionContentsComponent);
            }
            if (!this.displayName.isBlank() && !this.displayName.equals(itemStack.getName().getString())) {
                itemStack.set(DataComponentTypes.CUSTOM_NAME, Text.literal(this.displayName));
            }
            return itemStack;
        }
    }
}


