package ru.white.utils.math;

import ru.white.MoluchClient;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import ru.white.utils.math.ColorUtils;

@Environment(value=EnvType.CLIENT)
public final class TextFormatUtils {
    public static final Pattern PATTERN = Pattern.compile("\\$\\{(rgba|rgb)\\((\\d{1,3}),(\\d{1,3}),(\\d{1,3})(?:,(\\d{1,3}))?\\)}|\\$\\{reset}", 2);
    private static final HashMap<String, String> FORMATS = new HashMap();

    public static String get(String string) {
        if (string == null || string.isEmpty()) {
            return string;
        }
        if (string.indexOf("${") < 0) {
            return string;
        }
        String string2 = string;
        for (Map.Entry<String, String> entry : FORMATS.entrySet()) {
            string2 = string2.replace(entry.getKey(), entry.getValue());
        }
        return string2;
    }

    public static String getColor(int n, int n2, int n3) {
        return "${rgb(" + n + "," + n2 + "," + n3 + ")}";
    }

    public static String getColor(int n, int n2, int n3, int n4) {
        return "${rgba(" + n + "," + n2 + "," + n3 + "," + n4 + ")}";
    }

    public static String getColor(int n) {
        return TextFormatUtils.getColor(ColorUtils.red(n), ColorUtils.green(n), ColorUtils.blue(n), ColorUtils.alpha(n));
    }

    public static Component gradient(String string) {
        MutableComponent mutableText = Component.empty();
        for (int i = 0; i < string.length(); ++i) {
            int n = ColorUtils.fade(i);
            mutableText.append((Component)Component.literal((String)String.valueOf(string.charAt(i))).withStyle(style -> style.withColor(n)));
        }
        return mutableText;
    }

    public static int overColor(int n, int n2, float f) {
        return ColorUtils.overCol(n, n2, f);
    }

    public static String reset() {
        return "${reset}";
    }

    public static String removeFormatting(String string) {
        if (string == null || string.isEmpty()) {
            return string;
        }
        if (string.indexOf("${") < 0) {
            return string;
        }
        return PATTERN.matcher(string).replaceAll("");
    }

    public static String typeRGB() {
        return "rgb";
    }

    public static String typeRGBA() {
        return "rgba";
    }

    public static String replaceColor(String string, int n, int n2, int n3) {
        return PATTERN.matcher(string).replaceAll(Matcher.quoteReplacement(TextFormatUtils.getColor(n, n2, n3)));
    }

    public static String replaceColor(String string, int n, int n2, int n3, int n4) {
        return PATTERN.matcher(string).replaceAll(Matcher.quoteReplacement(TextFormatUtils.getColor(n, n2, n3, n4)));
    }

    public static ru.white.utils.math.TextFormatUtils.MoluchClient parseTag(String string, int n, int n2) {
        if (string == null || n < 0 || n >= string.length() - 1) {
            return null;
        }
        if (string.charAt(n) != '$' || string.charAt(n + 1) != '{') {
            return null;
        }
        Matcher matcher = PATTERN.matcher(string);
        if (!matcher.find(n) || matcher.start() != n) {
            return null;
        }
        if (matcher.group().equalsIgnoreCase(TextFormatUtils.reset())) {
            return new ru.white.utils.math.TextFormatUtils.MoluchClient(n2, matcher.end() - n);
        }
        String string2 = matcher.group(1).toLowerCase();
        int n3 = TextFormatUtils.clamp255(Integer.parseInt(matcher.group(2)));
        int n4 = TextFormatUtils.clamp255(Integer.parseInt(matcher.group(3)));
        int n5 = TextFormatUtils.clamp255(Integer.parseInt(matcher.group(4)));
        int n6 = string2.equals(TextFormatUtils.typeRGBA()) && matcher.group(5) != null ? TextFormatUtils.clamp255(Integer.parseInt(matcher.group(5))) : ColorUtils.alpha(n2);
        return new ru.white.utils.math.TextFormatUtils.MoluchClient(ColorUtils.getColor(n3, n4, n5, n6), matcher.end() - n);
    }

    public static String stripForWidth(String string) {
        if (string == null || string.isEmpty()) {
            return string;
        }
        return TextFormatUtils.removeFormatting(TextFormatUtils.get(string));
    }

    private static int clamp255(int n) {
        return Math.max(0, Math.min(255, n));
    }

        private TextFormatUtils() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }

    static {
        FORMATS.put("${black}", ChatFormatting.BLACK.toString());
        FORMATS.put("${dark_blue}", ChatFormatting.DARK_BLUE.toString());
        FORMATS.put("${dark_green}", ChatFormatting.DARK_GREEN.toString());
        FORMATS.put("${dark_aqua}", ChatFormatting.DARK_AQUA.toString());
        FORMATS.put("${dark_red}", ChatFormatting.DARK_RED.toString());
        FORMATS.put("${dark_purple}", ChatFormatting.DARK_PURPLE.toString());
        FORMATS.put("${orange}", ChatFormatting.GOLD.toString());
        FORMATS.put("${gray}", ChatFormatting.GRAY.toString());
        FORMATS.put("${dark_gray}", ChatFormatting.DARK_GRAY.toString());
        FORMATS.put("${blue}", ChatFormatting.BLUE.toString());
        FORMATS.put("${green}", ChatFormatting.GREEN.toString());
        FORMATS.put("${aqua}", ChatFormatting.AQUA.toString());
        FORMATS.put("${red}", ChatFormatting.RED.toString());
        FORMATS.put("${purple}", ChatFormatting.LIGHT_PURPLE.toString());
        FORMATS.put("${yellow}", ChatFormatting.YELLOW.toString());
        FORMATS.put("${white}", ChatFormatting.WHITE.toString());
        FORMATS.put("${bold}", ChatFormatting.BOLD.toString());
        FORMATS.put("${reset}", ChatFormatting.RESET.toString());
    }

    @Environment(value=EnvType.CLIENT)
    public record MoluchClient(int color, int length) {}
}


