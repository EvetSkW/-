package ru.white.command.impl;

import ru.white.MoluchClient;
import ru.white.alt.AccountData;
import ru.white.module.impl.utils.UnHookModule;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.world.phys.Vec3;
import ru.white.utils.render.font.FontHelper;
import ru.white.utils.ChatMessageUtils;
import ru.white.utils.render.font.FontRegistry;
import ru.white.utils.render.DrawUtils;
import ru.white.theme.ThemeColors;
import ru.white.utils.math.TextFormatUtils;
import ru.white.manager.event_impl.RenderContextEvent;
import ru.white.utils.math.ProjectionUtils;
import ru.white.utils.MinecraftAccessor;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.utils.math.ColorUtils;
import ru.white.command.AbstractCommand;
import ru.white.utils.ClientPaths;

@Environment(value=EnvType.CLIENT)
public class WaypointCommand
        extends AbstractCommand
        implements MinecraftAccessor {
    private static final Path FILE = ClientPaths.WAYPOINTS_FILE;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private final Map<String, ru.white.command.impl.WaypointCommand.MoluchClient> waypoints = new ConcurrentHashMap<String, ru.white.command.impl.WaypointCommand.MoluchClient>();

    public WaypointCommand() {
        super("way", ".way <add|delete|clear|list>", "\u0412\u0435\u0439\u043f\u043e\u0438\u043d\u0442\u044b \u2014 \u043c\u0435\u0442\u043a\u0438 \u043d\u0430 \u043a\u043e\u043e\u0440\u0434\u0438\u043d\u0430\u0442\u0430\u0445");
        this.load();
        ru.white.MoluchClient.eventHandler().subscribe(this);
    }

    @Override
    public void execute(String[] stringArray) {
        if (stringArray.length == 0) {
            this.showHelp();
            return;
        }
        switch (stringArray[0].toLowerCase()) {
            case "add": {
                Vec3 vec3d;
                if (stringArray.length < 2) {
                    ChatMessageUtils.addChatMessage("\u00a77\u0418\u0441\u043f\u043e\u043b\u044c\u0437\u043e\u0432\u0430\u043d\u0438\u0435: \u00a7f.way add <\u0438\u043c\u044f> [x y z]");
                    return;
                }
                String string = stringArray[1];
                if (stringArray.length >= 5) {
                    try {
                        vec3d = new Vec3(Double.parseDouble(stringArray[2]), Double.parseDouble(stringArray[3]), Double.parseDouble(stringArray[4]));
                    }
                    catch (NumberFormatException numberFormatException) {
                        ChatMessageUtils.addChatMessage("\u00a7c\u041e\u0448\u0438\u0431\u043a\u0430: \u043d\u0435\u0432\u0435\u0440\u043d\u044b\u0435 \u043a\u043e\u043e\u0440\u0434\u0438\u043d\u0430\u0442\u044b");
                        return;
                    }
                } else {
                    if (WaypointCommand.mc.player == null) {
                        ChatMessageUtils.addChatMessage("\u00a7c\u0412\u044b \u043d\u0435 \u0432 \u043c\u0438\u0440\u0435, \u0443\u043a\u0430\u0436\u0438\u0442\u0435 \u043a\u043e\u043e\u0440\u0434\u0438\u043d\u0430\u0442\u044b: \u00a7f.way add <\u0438\u043c\u044f> <x> <y> <z>");
                        return;
                    }
                    vec3d = WaypointCommand.mc.player.position();
                }
                boolean bl = this.waypoints.put(string.toLowerCase(), new ru.white.command.impl.WaypointCommand.MoluchClient(string, vec3d)) != null;
                this.save();
                ChatMessageUtils.addChatMessage((bl ? "\u00a7a\u0412\u0435\u0439\u043f\u043e\u0438\u043d\u0442 \u043e\u0431\u043d\u043e\u0432\u043b\u0451\u043d: \u00a7f" : "\u00a7a\u0412\u0435\u0439\u043f\u043e\u0438\u043d\u0442 \u0434\u043e\u0431\u0430\u0432\u043b\u0435\u043d: \u00a7f") + string + " \u00a77(" + (int)vec3d.x + ", " + (int)vec3d.y + ", " + (int)vec3d.z + ")");
                break;
            }
            case "delete":
            case "del":
            case "remove": {
                if (stringArray.length < 2) {
                    ChatMessageUtils.addChatMessage("\u00a77\u0418\u0441\u043f\u043e\u043b\u044c\u0437\u043e\u0432\u0430\u043d\u0438\u0435: \u00a7f.way delete <\u0438\u043c\u044f>");
                    return;
                }
                if (this.waypoints.remove(stringArray[1].toLowerCase()) != null) {
                    this.save();
                    ChatMessageUtils.addChatMessage("\u00a7a\u0412\u0435\u0439\u043f\u043e\u0438\u043d\u0442 \u0443\u0434\u0430\u043b\u0451\u043d: \u00a7f" + stringArray[1]);
                    break;
                }
                ChatMessageUtils.addChatMessage("\u00a7c\u0412\u0435\u0439\u043f\u043e\u0438\u043d\u0442 \u043d\u0435 \u043d\u0430\u0439\u0434\u0435\u043d: \u00a7f" + stringArray[1]);
                break;
            }
            case "clear": {
                int n = this.waypoints.size();
                this.waypoints.clear();
                this.save();
                ChatMessageUtils.addChatMessage("\u00a7a\u0423\u0434\u0430\u043b\u0435\u043d\u043e \u0432\u0435\u0439\u043f\u043e\u0438\u043d\u0442\u043e\u0432: \u00a7f" + n);
                break;
            }
            case "list": {
                if (this.waypoints.isEmpty()) {
                    ChatMessageUtils.addChatMessage("\u00a77\u0412\u0435\u0439\u043f\u043e\u0438\u043d\u0442\u043e\u0432 \u043d\u0435\u0442");
                    return;
                }
                ChatMessageUtils.addChatMessage("\u00a77\u0412\u0435\u0439\u043f\u043e\u0438\u043d\u0442\u044b (\u00a7f" + this.waypoints.size() + "\u00a77):");
                for (ru.white.command.impl.WaypointCommand.MoluchClient MoluchClient2 : this.waypoints.values()) {
                    ChatMessageUtils.addChatMessage("\u00a78\u2022 \u00a7f" + MoluchClient2.name() + " \u00a77\u2014 \u00a7f" + (int)MoluchClient2.pos().x + ", " + (int)MoluchClient2.pos().y + ", " + (int)MoluchClient2.pos().z);
                }
                break;
            }
            default: {
                this.showHelp();
            }
        }
    }

    @Override
    public List<String> getSuggestions(String string) {
        String string3 = string.toLowerCase();
        if (string3.startsWith("delete ") || string3.startsWith("del ") || string3.startsWith("remove ")) {
            String string4 = string3.substring(0, string3.indexOf(32));
            String string5 = string3.substring(string4.length() + 1);
            return this.waypoints.values().stream().filter(MoluchClient2 -> MoluchClient2.name().toLowerCase().startsWith(string5)).map(MoluchClient2 -> string4 + " " + MoluchClient2.name()).toList();
        }
        return Stream.of("add", "delete", "del", "remove", "clear", "list").filter(string2 -> string2.startsWith(string3)).toList();
    }

    @PriorityAnnotation
    public void onDisplay(RenderContextEvent liiliilliillililiiliilillililil2) {
        if (UnHookModule.unhooked) return;

        if (WaypointCommand.mc.player == null || WaypointCommand.mc.level == null || this.waypoints.isEmpty()) {
            return;
        }
        if (WaypointCommand.mc.gui.hud.isHidden()) {
            return;
        }
        FontHelper FontHelper2 = FontRegistry.sf_medium;
        float f = 8.0f;
        Vec3 vec3d = WaypointCommand.mc.gameRenderer.mainCamera().position();
        float f2 = Math.max(64, (Integer)WaypointCommand.mc.options.renderDistance().get() * 16 - 16);
        for (ru.white.command.impl.WaypointCommand.MoluchClient MoluchClient2 : this.waypoints.values()) {
            boolean bl;
            float f3 = (float)vec3d.distanceTo(MoluchClient2.pos());
            Vec3 vec3d2 = MoluchClient2.pos();
            boolean bl2 = bl = f3 > f2;
            if (bl) {
                vec3d2 = vec3d.add(MoluchClient2.pos().subtract(vec3d).normalize().scale((double)f2));
            }
            Vec3 vec3d3 = ProjectionUtils.worldSpaceToScreenSpace(vec3d2);
            if (vec3d3.z <= 0.0 || vec3d3.z >= 1.0) continue;
            String string = MoluchClient2.name() + " " + TextFormatUtils.getColor(ThemeColors.getDarkTextColor(1.0f)) + (int)f3 + "\u043c";
            float f4 = FontHelper2.getWidth(string, f) + 10.0f;
            float f5 = 13.0f;
            float f6 = (float)vec3d3.x - f4 / 2.0f;
            float f7 = (float)vec3d3.y - f5 - 6.0f;
            DrawUtils.Blur.blur(f6, f7, f4, f5, 1.0f, 4.0f, ColorUtils.getRectColor(1.0f));
            DrawUtils.Shape.outline(f6, f7, f4, f5, 0.5f, ThemeColors.getOutlineColor(1.0f), 4.0f);
            FontHelper2.drawCentered(string, f6 + f4 / 2.0f, f7 + 1.8f, f, ThemeColors.getTextColor(1.0f));
            if (bl) continue;
            DrawUtils.Shape.rect((float)vec3d3.x - 1.5f, (float)vec3d3.y - 1.5f, 3.0f, 3.0f, ColorUtils.getClientColor1(1), 1.5f);
        }
    }

    private void save() {
        JsonArray jsonArray = new JsonArray();
        for (ru.white.command.impl.WaypointCommand.MoluchClient MoluchClient2 : this.waypoints.values()) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("name", MoluchClient2.name());
            jsonObject.addProperty("x", (Number)MoluchClient2.pos().x);
            jsonObject.addProperty("y", (Number)MoluchClient2.pos().y);
            jsonObject.addProperty("z", (Number)MoluchClient2.pos().z);
            jsonArray.add((JsonElement)jsonObject);
        }
        try {
            Files.createDirectories(FILE.getParent(), new FileAttribute[0]);
            try (OutputStreamWriter outputStreamWriter = new OutputStreamWriter((OutputStream)new FileOutputStream(FILE.toFile()), StandardCharsets.UTF_8);){
                GSON.toJson((JsonElement)jsonArray, (Appendable)outputStreamWriter);
            }
        }
        catch (IOException iOException) {
            iOException.printStackTrace();
        }
    }

    private void load() {
        if (!Files.exists(FILE, new LinkOption[0])) {
            return;
        }
        try (InputStreamReader inputStreamReader = new InputStreamReader((InputStream)new FileInputStream(FILE.toFile()), StandardCharsets.UTF_8);){
            JsonArray jsonArray = JsonParser.parseReader((Reader)inputStreamReader).getAsJsonArray();
            this.waypoints.clear();
            for (JsonElement jsonElement : jsonArray) {
                JsonObject jsonObject = jsonElement.getAsJsonObject();
                String string = jsonObject.get("name").getAsString();
                Vec3 vec3d = new Vec3(jsonObject.get("x").getAsDouble(), jsonObject.get("y").getAsDouble(), jsonObject.get("z").getAsDouble());
                this.waypoints.put(string.toLowerCase(), new ru.white.command.impl.WaypointCommand.MoluchClient(string, vec3d));
            }
        }
        catch (Exception exception) {
            exception.printStackTrace();
        }
    }

    private void showHelp() {
        ChatMessageUtils.addChatMessage("\u00a77.way \u00a7fadd \u00a77<\u0438\u043c\u044f> [x y z] \u00a78| \u00a77.way \u00a7fdelete \u00a77<\u0438\u043c\u044f> \u00a78| \u00a77.way \u00a7fclear \u00a78| \u00a77.way \u00a7flist");
    }

    @Environment(value=EnvType.CLIENT)
    record MoluchClient(String name, Vec3 pos) {}
}