package ru.white.module.impl.render;

import ru.white.MoluchClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import ru.white.module.api.settings.MultiBoolSetting;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.Module;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.impl.ModeSetting;
import ru.white.module.api.settings.impl.StringSetting;
import ru.white.module.api.ModuleCategory;

@ModuleInfoAnnotation(name="Board Spoofer", desc="\u041f\u043e\u0434\u043c\u0435\u043d\u044f\u0435\u0442 \u0437\u043d\u0430\u0447\u0435\u043d\u0438\u044f \u0440\u0430\u043d\u0433\u0430, \u043c\u043e\u043d\u0435\u0442 \u0438 \u0442\u043e\u043a\u0435\u043d\u043e\u0432 \u0432 scoreboard", category=ModuleCategory.RENDER)
@Environment(value=EnvType.CLIENT)
public class BoardSpoofer
extends Module {
    private static final String RANK_LABEL = "\u0420\u0430\u043d\u0433: ";
    private static final String COINS_LABEL = "\u041c\u043e\u043d\u0435\u0442: ";
    private static final String TOKENS_LABEL = "\u0422\u043e\u043a\u0435\u043d\u043e\u0432: ";
    public final MultiBoolSetting elements = new MultiBoolSetting((Module)this, "\u042d\u043b\u0435\u043c\u0435\u043d\u0442\u044b \u043d\u0430\u0441\u0442\u0440\u043e\u0439\u043a\u0438", new BoolSetting("\u0420\u0430\u043d\u0433", true), new BoolSetting("\u041c\u043e\u043d\u0435\u0442\u044b", true), new BoolSetting("\u0422\u043e\u043a\u0435\u043d\u044b", true));
    public final ModeSetting rank = new ModeSetting((Module)this, "\u0412\u044b\u0431\u0435\u0440\u0438\u0442\u0435 \u043f\u0440\u0438\u0432\u0438\u043b\u0435\u0433\u0438\u044e", "\u0418\u0433\u0440\u043e\u043a", "\u0411\u0430\u0440\u043e\u043d", "\u0421\u0442\u0440\u0430\u0436", "\u0413\u0435\u0440\u043e\u0439", "\u0410\u0441\u043f\u0438\u0434", "\u0421\u043a\u0432\u0438\u0434", "\u0413\u043b\u0430\u0432\u0430", "\u042d\u043b\u0438\u0442\u0430", "\u0422\u0438\u0442\u0430\u043d", "\u041f\u0440\u0438\u043d\u0446", "\u041a\u043d\u044f\u0437\u044c", "\u0413\u0435\u0440\u0446\u043e\u0433").setVisible(() -> this.elements.getValue("\u0420\u0430\u043d\u0433"));
    public final StringSetting coins = new StringSetting(this, "\u0427\u0438\u0441\u043b\u043e \u043c\u043e\u043d\u0435\u0442", "", true).setVisible(() -> this.elements.getValue("\u041c\u043e\u043d\u0435\u0442\u044b"));
    public final StringSetting tokens = new StringSetting(this, "\u0427\u0438\u0441\u043b\u043e \u0442\u043e\u043a\u0435\u043d\u043e\u0432", "", true).setVisible(() -> this.elements.getValue("\u0422\u043e\u043a\u0435\u043d\u044b"));

    public Component replace(Component text) {
        Component text2 = text;
        if (this.elements.getValue("\u0420\u0430\u043d\u0433")) {
            text2 = this.replaceValue(text2, RANK_LABEL, this.rank.getValue());
        }
        if (this.elements.getValue("\u041c\u043e\u043d\u0435\u0442\u044b") && !this.coins.getValue().isBlank()) {
            text2 = this.replaceValue(text2, COINS_LABEL, this.numericValue(this.coins.getValue()));
        }
        if (this.elements.getValue("\u0422\u043e\u043a\u0435\u043d\u044b") && !this.tokens.getValue().isBlank()) {
            text2 = this.replaceValue(text2, TOKENS_LABEL, this.numericValue(this.tokens.getValue()));
        }
        return text2;
    }

    private MutableComponent replaceValue(Component text, String string2, String string3) {
        ArrayList<ru.white.module.impl.render.BoardSpoofer.MoluchClient> arrayList = new ArrayList<ru.white.module.impl.render.BoardSpoofer.MoluchClient>();
        StringBuilder stringBuilder = new StringBuilder();
        text.visit((style, string) -> {
            if (!string.isEmpty()) {
                arrayList.add(new ru.white.module.impl.render.BoardSpoofer.MoluchClient(string, style));
                stringBuilder.append(string);
            }
            return Optional.empty();
        }, Style.EMPTY);
        String string4 = stringBuilder.toString();
        if (string2.isEmpty() || string3.isEmpty() || string4.indexOf(string2) == -1) {
            return text.copy();
        }
        int[] nArray = new int[arrayList.size()];
        for (int i = 1; i < arrayList.size(); ++i) {
            nArray[i] = nArray[i - 1] + ((ru.white.module.impl.render.BoardSpoofer.MoluchClient)arrayList.get(i - 1)).text().length();
        }
        MutableComponent mutableText = Component.empty();
        boolean bl = RANK_LABEL.equals(string2);
        int n = 0;
        while (true) {
            int n2;
            if ((n2 = string4.indexOf(string2, n)) == -1) break;
            this.appendRange(mutableText, arrayList, nArray, n, n2);
            Style style2 = bl ? this.rankStyle(string3) : this.styleAt(arrayList, nArray, n2 + string2.length() - 1);
            mutableText.append((Component)Component.literal((String)string3).setStyle(style2));
            n = n2 + string2.length();
        }
        this.appendRange(mutableText, arrayList, nArray, n, string4.length());
        return mutableText;
    }

    private void appendRange(MutableComponent mutableText, List<ru.white.module.impl.render.BoardSpoofer.MoluchClient> list, int[] nArray, int n, int n2) {
        for (int i = 0; i < list.size(); ++i) {
            int n3;
            ru.white.module.impl.render.BoardSpoofer.MoluchClient MoluchClient2 = list.get(i);
            int n4 = nArray[i];
            int n5 = n4 + MoluchClient2.text().length();
            int n6 = Math.max(n, n4);
            if (n6 >= (n3 = Math.min(n2, n5))) continue;
            mutableText.append((Component)Component.literal((String)MoluchClient2.text().substring(n6 - n4, n3 - n4)).setStyle(MoluchClient2.style()));
        }
    }

    private Style styleAt(List<ru.white.module.impl.render.BoardSpoofer.MoluchClient> list, int[] nArray, int n) {
        for (int i = list.size() - 1; i >= 0; --i) {
            if (n < nArray[i]) continue;
            return list.get(i).style();
        }
        return Style.EMPTY;
    }

    private String numericValue(String string) {
        if (string == null || string.isBlank()) {
            return "0";
        }
        try {
            return Long.toString(Long.parseLong(string));
        }
        catch (NumberFormatException numberFormatException) {
            return "0";
        }
    }

    private Style rankStyle(String string) {
        ChatFormatting formatting = switch (string) {
            case "\u0421\u0442\u0440\u0430\u0436" -> ChatFormatting.YELLOW;
            case "\u0411\u0430\u0440\u043e\u043d", "\u0421\u043a\u0432\u0438\u0434" -> ChatFormatting.AQUA;
            case "\u0413\u0435\u0440\u043e\u0439" -> ChatFormatting.GREEN;
            case "\u0410\u0441\u043f\u0438\u0434" -> ChatFormatting.DARK_AQUA;
            case "\u0413\u043b\u0430\u0432\u0430", "\u0422\u0438\u0442\u0430\u043d" -> ChatFormatting.GOLD;
            case "\u042d\u043b\u0438\u0442\u0430" -> ChatFormatting.DARK_PURPLE;
            case "\u041f\u0440\u0438\u043d\u0446", "\u041a\u043d\u044f\u0437\u044c" -> ChatFormatting.RED;
            case "\u0413\u0435\u0440\u0446\u043e\u0433" -> ChatFormatting.DARK_RED;
            default -> ChatFormatting.WHITE;
        };
        return Style.EMPTY.applyFormat(formatting);
    }

    @Environment(value=EnvType.CLIENT)
    record MoluchClient(String text, Style style) {}
}


