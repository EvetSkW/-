package ru.white.module.impl.utils;

import ru.white.MoluchClient;
import ru.white.alt.AccountData;
import java.awt.Color;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import ru.white.utils.render.font.FontHelper;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.Module;
import ru.white.utils.ChatMessageUtils;
import ru.white.utils.math.SoundPlayer;
import ru.white.utils.render.font.FontRegistry;
import ru.white.utils.render.DrawUtils;
import ru.white.theme.ThemeColors;
import ru.white.manager.event_impl.KeyPressEvent;
import ru.white.utils.math.TextFormatUtils;
import ru.white.manager.event_impl.RenderContextEvent;
import ru.white.module.api.ModuleRegistry;
import ru.white.utils.math.ProjectionUtils;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.KeybindSetting;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.utils.math.ColorUtils;
import ru.white.manager.event_impl.CooldownTickEvent;
import ru.white.module.api.ModuleCategory;

@ModuleInfoAnnotation(name="Party", desc="Party \u0433\u0440\u0443\u043f\u043f\u0430 \u0434\u043b\u044f \u0445\u043e\u0440\u043e\u0448\u0435\u0439 \u0438\u0433\u0440\u044b \u0441 \u0434\u0440\u0443\u0433\u043e\u043c, \u0438\u0441\u043f\u043e\u043b\u044c\u0437\u0443\u0439\u0442\u0435 .party \u0447\u0442\u043e\u0431\u044b \u0440\u0430\u0431\u043e\u0442\u0430\u043b\u043e", category=ModuleCategory.OTHER)
@Environment(value=EnvType.CLIENT)
public class PartyManager
extends Module {
    private static final String SERVER_HOST = "127.0.0.1";
    private static final int SERVER_PORT = 6667;
    private static final String CHANNEL_PREFIX = "#MoluchP-";
    private static final String PROTO = "[MP] ";
    private static final int MAX_MEMBERS = 10;
    private static final long RECONNECT_DELAY = 15000L;
    private static final long JOIN_TIMEOUT = 10000L;
    private static final long MEMBERS_SYNC_INTERVAL = 8000L;
    private static final int CHAT_MAX_LENGTH = 200;
    private static final long MARKER_LIFETIME_MS = 20000L;
    private static final long MARKER_ENTITY_LIFETIME_MS = 30000L;
    private static final double MARKER_RANGE = 64.0;
    private static final long MARKER_FADE_IN = 250L;
    private static final long MARKER_FADE_OUT = 2500L;
    private static final long STATUS_INTERVAL = 5000L;
    private static final long STATUS_TTL = 30000L;
    private static final long INFO_COLLECT_MS = 1500L;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final Identifier MARKER_ICON = Identifier.fromNamespaceAndPath((String)"client", (String)"textures/ui/metkabind.png");
    private static final float MARKER_ICON_SIZE = 13.0f;
    private static final float MARKER_DOT_SIZE = 5.5f;
    public final KeybindSetting markerBind = new KeybindSetting(this, "\u0411\u0438\u043d\u0434 \u043c\u0435\u0442\u043a\u0438");
    public final BoolSetting sound = new BoolSetting((Module)this, "\u0417\u0432\u0443\u043a\u043e\u0432\u044b\u0435 \u044d\u0444\u0444\u0435\u043a\u0442\u044b", true);
    public final BoolSetting showMarkers = new BoolSetting((Module)this, "\u041f\u043e\u043a\u0430\u0437\u044b\u0432\u0430\u0442\u044c \u043c\u0435\u0442\u043a\u0438", true);
    public final BoolSetting autoFriends = new BoolSetting((Module)this, "\u0410\u0432\u0442\u043e-\u0434\u043e\u0431\u0430\u0432\u043b\u0435\u043d\u0438\u0435 \u0432 \u0434\u0440\u0443\u0437\u044c\u044f", true);
    public final BoolSetting shareInfo = new BoolSetting((Module)this, "\u041e\u0442\u043f\u0440\u0430\u0432\u043b\u044f\u0442\u044c \u0441\u0432\u043e\u0438 \u043a\u043e\u043e\u0440\u0434\u0438\u043d\u0430\u0442\u044b (.party info)", true);
    private final Map<String, ru.white.module.impl.utils.PartyManager.MoluchClient> markers = new ConcurrentHashMap<String, ru.white.module.impl.utils.PartyManager.MoluchClient>();
    private final Map<String, iiliilliliilliliilliliillilliililliililiililli> statuses = new ConcurrentHashMap<String, iiliilliliilliliilliliillilliililliililiililli>();
    private final List<String> members = new CopyOnWriteArrayList<String>();
    private String code;
    private boolean owner;
    private boolean joined;
    private volatile boolean pendingJoin;
    private volatile long joinDeadline;
    private volatile long lastMembersSync;
    private volatile long lastStatusSync;
    private String mcNick;
    private String ircNick;
    private Socket socket;
    private BufferedReader reader;
    private BufferedWriter writer;
    private volatile boolean running = false;
    private volatile boolean connected = false;
    private volatile boolean connecting = false;
    private volatile long lastAttempt = 0L;

    public static PartyManager getInstance() {
        return ModuleRegistry.get(PartyManager.class);
    }

    private static long lifetimeOf(ru.white.module.impl.utils.PartyManager.MoluchClient MoluchClient2) {
        return MoluchClient2.isEntity() ? 30000L : 20000L;
    }

    public boolean isInParty() {
        return this.code != null;
    }

    public boolean isJoined() {
        return this.joined;
    }

    public String getCode() {
        return this.code;
    }

    public void createParty() {
        if (this.code != null) {
            ChatMessageUtils.addChatMessage("\u00a7c\u0422\u044b \u0443\u0436\u0435 \u0432 \u043a\u043e\u043c\u0430\u043d\u0434\u0435 \u00a7f" + this.code + "\u00a7c. \u0421\u043d\u0430\u0447\u0430\u043b\u0430 \u0432\u044b\u0439\u0434\u0438: \u00a7f.party leave");
            return;
        }
        if (PartyManager.mc.player == null) {
            ChatMessageUtils.addChatMessage("\u00a7c\u0412\u043e\u0439\u0434\u0438 \u0432 \u043c\u0438\u0440, \u0447\u0442\u043e\u0431\u044b \u0441\u043e\u0437\u0434\u0430\u0442\u044c \u043a\u043e\u043c\u0430\u043d\u0434\u0443");
            return;
        }
        this.ensureEnabled();
        this.code = String.valueOf(100000 + ThreadLocalRandom.current().nextInt(900000));
        this.owner = true;
        this.joined = true;
        this.pendingJoin = false;
        this.members.clear();
        this.markers.clear();
        this.members.add(this.selfNick());
        this.connect();
        ChatMessageUtils.addChatMessage("\u00a7a\u041a\u043e\u043c\u0430\u043d\u0434\u0430 \u0441\u043e\u0437\u0434\u0430\u043d\u0430! \u00a77\u041a\u043e\u0434 \u0434\u043b\u044f \u0434\u0440\u0443\u0437\u0435\u0439: \u00a7f" + this.code);
        ChatMessageUtils.addChatMessage("\u00a77\u0414\u0440\u0443\u0433 \u0432\u0432\u043e\u0434\u0438\u0442 \u00a7f.party join " + this.code + " \u00a77\u2014 \u0438 \u043f\u043e\u043f\u0430\u0434\u0430\u0435\u0442 \u0432 \u0442\u0432\u043e\u044e \u043a\u043e\u043c\u0430\u043d\u0434\u0443");
        this.playSound("tone_enable", 0.7f);
    }

    public void joinParty(String string) {
        if (this.code != null) {
            ChatMessageUtils.addChatMessage("\u00a7c\u0422\u044b \u0443\u0436\u0435 \u0432 \u043a\u043e\u043c\u0430\u043d\u0434\u0435 \u00a7f" + this.code + "\u00a7c. \u0421\u043d\u0430\u0447\u0430\u043b\u0430 \u0432\u044b\u0439\u0434\u0438: \u00a7f.party leave");
            return;
        }
        if (string == null || !string.matches("\\d{6}")) {
            ChatMessageUtils.addChatMessage("\u00a7c\u041a\u043e\u0434 \u043a\u043e\u043c\u0430\u043d\u0434\u044b \u2014 6 \u0446\u0438\u0444\u0440, \u043d\u0430\u043f\u0440\u0438\u043c\u0435\u0440: \u00a7f.party join 123456");
            return;
        }
        if (PartyManager.mc.player == null) {
            ChatMessageUtils.addChatMessage("\u00a7c\u0412\u043e\u0439\u0434\u0438 \u0432 \u043c\u0438\u0440, \u0447\u0442\u043e\u0431\u044b \u043f\u0440\u0438\u0441\u043e\u0435\u0434\u0438\u043d\u0438\u0442\u044c\u0441\u044f \u043a \u043a\u043e\u043c\u0430\u043d\u0434\u0435");
            return;
        }
        this.ensureEnabled();
        this.code = string;
        this.owner = false;
        this.joined = false;
        this.pendingJoin = true;
        this.joinDeadline = System.currentTimeMillis() + 10000L;
        this.members.clear();
        this.markers.clear();
        this.connect();
        ChatMessageUtils.addChatMessage("\u00a77\u041f\u043e\u0434\u043a\u043b\u044e\u0447\u0435\u043d\u0438\u0435 \u043a \u043a\u043e\u043c\u0430\u043d\u0434\u0435 \u00a7f" + string + "\u00a77...");
    }

    public void leaveParty() {
        if (this.code == null) {
            ChatMessageUtils.addChatMessage("\u00a77\u0422\u044b \u043d\u0435 \u0432 \u043a\u043e\u043c\u0430\u043d\u0434\u0435. \u0421\u043e\u0437\u0434\u0430\u0439: \u00a7f.party create \u00a77\u0438\u043b\u0438 \u0432\u043e\u0439\u0434\u0438: \u00a7f.party join <\u043a\u043e\u0434>");
            return;
        }
        this.send("LEAVE " + this.selfNick());
        if (this.owner && this.members.size() > 1) {
            ChatMessageUtils.addChatMessage("\u00a77\u0422\u044b \u043f\u043e\u043a\u0438\u043d\u0443\u043b \u043a\u043e\u043c\u0430\u043d\u0434\u0443 \u00a7f" + this.code + " \u00a77\u2014 \u043d\u043e\u0432\u044b\u0439 \u0432\u043b\u0430\u0434\u0435\u043b\u0435\u0446: \u00a7f" + this.members.get(1));
        } else {
            ChatMessageUtils.addChatMessage("\u00a77\u0422\u044b \u043f\u043e\u043a\u0438\u043d\u0443\u043b \u043a\u043e\u043c\u0430\u043d\u0434\u0443 \u00a7f" + this.code);
        }
        this.playSound("tone_disable", 0.7f);
        this.resetParty();
        this.disconnect();
    }

    public void disbandParty() {
        if (this.code == null) {
            ChatMessageUtils.addChatMessage("\u00a77\u0422\u044b \u043d\u0435 \u0432 \u043a\u043e\u043c\u0430\u043d\u0434\u0435");
            return;
        }
        if (!this.owner) {
            ChatMessageUtils.addChatMessage("\u00a7c\u0420\u0430\u0441\u043f\u0443\u0441\u0442\u0438\u0442\u044c \u043a\u043e\u043c\u0430\u043d\u0434\u0443 \u043c\u043e\u0436\u0435\u0442 \u0442\u043e\u043b\u044c\u043a\u043e \u0432\u043b\u0430\u0434\u0435\u043b\u0435\u0446");
            return;
        }
        this.send("DISBAND");
        ChatMessageUtils.addChatMessage("\u00a7a\u041a\u043e\u043c\u0430\u043d\u0434\u0430 \u00a7f" + this.code + " \u00a7a\u0440\u0430\u0441\u043f\u0443\u0449\u0435\u043d\u0430");
        this.playSound("tone_disable", 0.7f);
        this.resetParty();
        this.disconnect();
    }

    public void sendChat(String string) {
        if (this.code == null || !this.joined) {
            ChatMessageUtils.addChatMessage("\u00a77\u0422\u044b \u043d\u0435 \u0432 \u043a\u043e\u043c\u0430\u043d\u0434\u0435. \u0421\u043e\u0437\u0434\u0430\u0439: \u00a7f.party create \u00a77\u0438\u043b\u0438 \u0432\u043e\u0439\u0434\u0438: \u00a7f.party join <\u043a\u043e\u0434>");
            return;
        }
        String string2 = PartyManager.sanitize(string);
        if (string2.isEmpty()) {
            return;
        }
        if (this.send("MSG " + this.selfNick() + " " + string2)) {
            PartyManager.printChatLine(this.selfNick(), string2, true);
        } else {
            ChatMessageUtils.addChatMessage("\u00a7c\u041d\u0435\u0442 \u0441\u043e\u0435\u0434\u0438\u043d\u0435\u043d\u0438\u044f \u0441 \u043a\u043e\u043c\u0430\u043d\u0434\u043e\u0439, \u0441\u043e\u043e\u0431\u0449\u0435\u043d\u0438\u0435 \u043d\u0435 \u043e\u0442\u043f\u0440\u0430\u0432\u043b\u0435\u043d\u043e");
        }
    }

    public void listMembers() {
        if (this.code == null) {
            ChatMessageUtils.addChatMessage("\u00a77\u0422\u044b \u043d\u0435 \u0432 \u043a\u043e\u043c\u0430\u043d\u0434\u0435. \u0421\u043e\u0437\u0434\u0430\u0439: \u00a7f.party create \u00a77\u0438\u043b\u0438 \u0432\u043e\u0439\u0434\u0438: \u00a7f.party join <\u043a\u043e\u0434>");
            return;
        }
        StringBuilder stringBuilder = new StringBuilder();
        for (int i = 0; i < this.members.size(); ++i) {
            if (i > 0) {
                stringBuilder.append("\u00a77, ");
            }
            stringBuilder.append(TextFormatUtils.getColor(PartyManager.memberColor(this.members.get(i)))).append(this.members.get(i));
            if (i != 0) continue;
            stringBuilder.append(" \u00a78[\u0432\u043b\u0430\u0434\u0435\u043b\u0435\u0446]");
        }
        ChatMessageUtils.addChatMessage("\u00a77\u041a\u043e\u043c\u0430\u043d\u0434\u0430 \u00a7f" + this.code + " \u00a78| \u00a77\u0423\u0447\u0430\u0441\u0442\u043d\u0438\u043a\u0438 \u00a78[\u00a7f" + this.members.size() + "\u00a78/\u00a7f10\u00a78]\u00a77: \u00a7a" + String.valueOf(stringBuilder));
    }

    public void showInfo() {
        if (this.code == null) {
            ChatMessageUtils.addChatMessage("\u00a77\u0422\u044b \u043d\u0435 \u0432 \u043a\u043e\u043c\u0430\u043d\u0434\u0435. \u0421\u043e\u0437\u0434\u0430\u0439: \u00a7f.party create \u00a77\u0438\u043b\u0438 \u0432\u043e\u0439\u0434\u0438: \u00a7f.party join <\u043a\u043e\u0434>");
            return;
        }
        this.send("WHO");
        Minecraft minecraftClient = Minecraft.getInstance();
        CompletableFuture.delayedExecutor(1500L, TimeUnit.MILLISECONDS).execute(() -> minecraftClient.execute(this::printInfo));
    }

    private void printInfo() {
        Object object;
        if (this.code == null) {
            return;
        }
        ChatMessageUtils.addChatMessage("\u00a77\u041a\u043e\u043c\u0430\u043d\u0434\u0430 \u00a7f" + this.code + " \u00a78| \u00a77\u0423\u0447\u0430\u0441\u0442\u043d\u0438\u043a\u0438 \u00a78[\u00a7f" + this.members.size() + "\u00a78/\u00a7f10\u00a78]:");
        if (PartyManager.mc.player != null && PartyManager.mc.level != null) {
            Vec3 vec3d = PartyManager.mc.player.position();
            object = PartyManager.prettyServer(this.currentServerToken()) + " \u00a78\u00b7 \u00a77" + PartyManager.prettyDim(this.curDim()) + " \u00a78\u00b7 \u00a7f" + (int)vec3d.x + ", " + (int)vec3d.y + ", " + (int)vec3d.z;
        } else {
            object = "\u00a78\u043d\u0435\u0442 \u0441\u043e\u0435\u0434\u0438\u043d\u0435\u043d\u0438\u044f";
        }
        ChatMessageUtils.addChatMessage("  " + TextFormatUtils.getColor(PartyManager.memberColor(this.selfNick())) + this.selfNick() + (this.owner ? " \u00a78[\u0432\u043b\u0430\u0434\u0435\u043b\u0435\u0446]" : "") + " \u00a77(\u0442\u044b) \u00a78\u2014 \u00a77" + (String)object);
        long l = System.currentTimeMillis();
        for (String string : this.members) {
            if (string.equalsIgnoreCase(this.selfNick())) continue;
            String string2 = "  " + TextFormatUtils.getColor(PartyManager.memberColor(string)) + string + (this.members.indexOf(string) == 0 ? " \u00a78[\u0432\u043b\u0430\u0434\u0435\u043b\u0435\u0446]\u00a77" : "") + " \u00a78\u2014 \u00a77";
            iiliilliliilliliilliliillilliililliililiililli iiliilliliilliliilliliillilliililliililiililli2 = this.statuses.get(string.toLowerCase());
            if (iiliilliliilliliilliliillilliililliililiililli2 == null || l - iiliilliliilliliilliliillilliililliililiililli2.updatedAt() > 30000L) {
                ChatMessageUtils.addChatMessage(string2 + "\u00a78\u043d\u0435\u0442 \u0434\u0430\u043d\u043d\u044b\u0445 \u00a77(\u043d\u0435 \u0432 \u0441\u0435\u0442\u0438 \u0438\u043b\u0438 \u0441\u043a\u0440\u044b\u043b \u043a\u043e\u043e\u0440\u0434\u0438\u043d\u0430\u0442\u044b)");
                continue;
            }
            ChatMessageUtils.addChatMessage(string2 + PartyManager.prettyServer(iiliilliliilliliilliliillilliililliililiililli2.server()) + " \u00a78\u00b7 \u00a77" + PartyManager.prettyDim(iiliilliliilliliilliliillilliililliililiililli2.dim()) + " \u00a78\u00b7 \u00a7f" + iiliilliliilliliilliliillilliililliililiililli2.x() + ", " + iiliilliliilliliilliliillilliililliililiililli2.y() + ", " + iiliilliliilliliilliliillilliililliililiililli2.z());
        }
    }

    private String curDim() {
        return PartyManager.mc.level != null ? PartyManager.mc.level.dimension().identifier().toString() : "";
    }

    private String currentServerToken() {
        if (mc.getConnection() != null && mc.getConnection().getServerData() != null) {
            return PartyManager.mc.getConnection().getServerData().ip.replaceAll("\\s+", "_");
        }
        return "singleplayer";
    }

    private static String prettyServer(String string) {
        return switch (string) {
            case "singleplayer" -> "\u041e\u0434\u0438\u043d\u043e\u0447\u043d\u0430\u044f \u0438\u0433\u0440\u0430";
            default -> string;
        };
    }

    private static String prettyDim(String string) {
        return switch (string) {
            case "minecraft:overworld" -> "\u041e\u0431\u044b\u0447\u043d\u044b\u0439 \u043c\u0438\u0440";
            case "minecraft:the_nether" -> "\u041d\u0435\u0437\u0435\u0440";
            case "minecraft:the_end" -> "\u042d\u043d\u0434";
            default -> string.replace("minecraft:", "");
        };
    }

    private void sendStatus() {
        if (PartyManager.mc.player == null || PartyManager.mc.level == null) {
            return;
        }
        Vec3 vec3d = PartyManager.mc.player.position();
        this.send("STATUS " + this.selfNick() + " " + this.currentServerToken() + " " + this.curDim() + " " + String.format(Locale.ROOT, "%.1f %.1f %.1f", vec3d.x, vec3d.y, vec3d.z));
    }

    public void placeMarker() {
        ru.white.module.impl.utils.PartyManager.MoluchClient MoluchClient2;
        Object object;
        if (this.code == null || !this.joined) {
            ChatMessageUtils.addChatMessage("\u00a7c\u0421\u043d\u0430\u0447\u0430\u043b\u0430 \u0432\u043e\u0439\u0434\u0438 \u0432 \u043a\u043e\u043c\u0430\u043d\u0434\u0443: \u00a7f.party create \u00a77\u0438\u043b\u0438 \u00a7f.party join <\u043a\u043e\u0434>");
            return;
        }
        if (PartyManager.mc.player == null || PartyManager.mc.level == null) {
            return;
        }
        Vec3 vec3d = PartyManager.mc.player.getEyePosition(1.0f);
        Vec3 vec3d2 = PartyManager.mc.player.getViewVector(1.0f);
        Vec3 vec3d3 = vec3d.add(vec3d2.scale(64.0));
        BlockHitResult blockHitResult = PartyManager.mc.level.clip(new ClipContext(vec3d, vec3d3, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, (Entity)PartyManager.mc.player));
        EntityHitResult entityHitResult = ProjectileUtil.getEntityHitResult((Entity)PartyManager.mc.player, (Vec3)vec3d, (Vec3)vec3d3, (AABB)PartyManager.mc.player.getBoundingBox().expandTowards(vec3d2.scale(64.0)).inflate(1.0), entity -> entity != PartyManager.mc.player && !entity.isSpectator() && entity.isAlive() && entity.isPickable(), (double)4096.0);
        boolean bl = entityHitResult != null && entityHitResult.getLocation().distanceToSqr(vec3d) < blockHitResult.getLocation().distanceToSqr(vec3d);
        String string = PartyManager.mc.level.dimension().identifier().toString();
        if (bl) {
            object = entityHitResult.getEntity();
            Vec3 vec3d4 = ((Player)object).position().add(0.0, (double)((Player)object).getBbHeight() + 0.6, 0.0);
            MoluchClient2 = new ru.white.module.impl.utils.PartyManager.MoluchClient(this.selfNick(), vec3d4, string, System.currentTimeMillis(), ((Player)object).getUUID().toString(), ((Player)object).getName().getString());
        } else {
            object = blockHitResult.getType() == HitResult.Type.MISS ? vec3d3 : blockHitResult.getLocation().add(0.0, 0.05, 0.0);
            MoluchClient2 = new ru.white.module.impl.utils.PartyManager.MoluchClient(this.selfNick(), (Vec3)object, string, System.currentTimeMillis(), null, null);
        }
        this.markers.put(this.selfNick().toLowerCase(), MoluchClient2);
        object = "MARKER " + this.selfNick() + " " + String.format(Locale.ROOT, "%.1f", MoluchClient2.pos().x) + " " + String.format(Locale.ROOT, "%.1f", MoluchClient2.pos().y) + " " + String.format(Locale.ROOT, "%.1f", MoluchClient2.pos().z) + " " + string;
        if (MoluchClient2.isEntity()) {
            object = (String)object + " " + MoluchClient2.entityUuid() + " " + MoluchClient2.targetName();
        }
        boolean bl2 = this.send((String)object);
        if (bl) {
            ChatMessageUtils.addChatMessage((bl2 ? "\u00a7a\u041c\u0435\u0442\u043a\u0430 \u0441\u043e\u0437\u0434\u0430\u043d\u0430 \u0434\u043b\u044f \u043a\u043e\u043c\u0430\u043d\u0434\u044b" : "\u00a7c\u041c\u0435\u0442\u043a\u0430 \u0441\u043e\u0437\u0434\u0430\u043d\u0430 \u043b\u043e\u043a\u0430\u043b\u044c\u043d\u043e (\u043d\u0435\u0442 \u0441\u043e\u0435\u0434\u0438\u043d\u0435\u043d\u0438\u044f)") + " \u00a77\u2014 \u00a7f\u043d\u0430 " + MoluchClient2.targetName());
        } else {
            ChatMessageUtils.addChatMessage((bl2 ? "\u00a7a\u041c\u0435\u0442\u043a\u0430 \u0441\u043e\u0437\u0434\u0430\u043d\u0430 \u0434\u043b\u044f \u043a\u043e\u043c\u0430\u043d\u0434\u044b" : "\u00a7c\u041c\u0435\u0442\u043a\u0430 \u0441\u043e\u0437\u0434\u0430\u043d\u0430 \u043b\u043e\u043a\u0430\u043b\u044c\u043d\u043e (\u043d\u0435\u0442 \u0441\u043e\u0435\u0434\u0438\u043d\u0435\u043d\u0438\u044f)") + " \u00a77\u2014 \u00a7f" + (int)MoluchClient2.pos().x + ", " + (int)MoluchClient2.pos().y + ", " + (int)MoluchClient2.pos().z);
        }
        this.playSound("notify_enable", 0.9f, 1.5f);
    }

    @PriorityAnnotation
    public void onKey(KeyPressEvent iillilliiliilliililiilliilli2) {
        int n = this.markerBind.get();
        if (n == -1 || iillilliiliilliililiilliilli2.getKey() != n) {
            return;
        }
        this.placeMarker();
    }

    @PriorityAnnotation
    public void onTick(CooldownTickEvent lliilliillillilliilliillilliiliilliillilii2) {
        long l = System.currentTimeMillis();
        this.markers.values().removeIf(MoluchClient2 -> l - MoluchClient2.createdAt() > PartyManager.lifetimeOf(MoluchClient2));
        if (this.code == null) {
            return;
        }
        if (this.pendingJoin && System.currentTimeMillis() > this.joinDeadline) {
            this.pendingJoin = false;
            ChatMessageUtils.addChatMessage("\u00a7c\u041d\u0435 \u0443\u0434\u0430\u043b\u043e\u0441\u044c \u0432\u043e\u0439\u0442\u0438 \u0432 \u043a\u043e\u043c\u0430\u043d\u0434\u0443: \u043d\u0435\u0432\u0435\u0440\u043d\u044b\u0439 \u043a\u043e\u0434 \u0438\u043b\u0438 \u0432\u043b\u0430\u0434\u0435\u043b\u0435\u0446 \u043d\u0435 \u0432 \u0441\u0435\u0442\u0438");
            this.playSound("tone_disable", 0.7f);
            this.resetParty();
            this.disconnect();
            return;
        }
        if (!this.connected && !this.connecting && System.currentTimeMillis() - this.lastAttempt > 15000L) {
            this.connect();
        }
        if (this.owner && this.joined && this.connected && System.currentTimeMillis() - this.lastMembersSync > 8000L) {
            this.lastMembersSync = System.currentTimeMillis();
            this.broadcastMembers();
        }
        if (this.joined && this.connected && this.shareInfo.getValue().booleanValue() && System.currentTimeMillis() - this.lastStatusSync > 5000L) {
            this.lastStatusSync = System.currentTimeMillis();
            this.sendStatus();
        }
    }

    @PriorityAnnotation
    public void onDisplay(RenderContextEvent liiliilliillililiiliilillililil2) {
        if (!this.showMarkers.getValue().booleanValue() || !this.joined || this.markers.isEmpty()) {
            return;
        }
        if (PartyManager.mc.player == null || PartyManager.mc.level == null) {
            return;
        }
        if (PartyManager.mc.gui.hud.isHidden()) {
            return;
        }
        String string = PartyManager.mc.level.dimension().identifier().toString();
        FontHelper FontHelper2 = FontRegistry.sf_bold;
        FontHelper FontHelper3 = FontRegistry.sf_regular;
        float f = 8.0f;
        float f2 = 7.0f;
        Vec3 vec3d = PartyManager.mc.gameRenderer.mainCamera().position();
        float f3 = Math.max(64, (Integer)PartyManager.mc.options.renderDistance().get() * 16 - 16);
        long l = System.currentTimeMillis();
        for (ru.white.module.impl.utils.PartyManager.MoluchClient MoluchClient2 : this.markers.values()) {
            boolean bl;
            boolean bl2;
            Entity entity;
            long l2 = PartyManager.lifetimeOf(MoluchClient2);
            long l3 = l - MoluchClient2.createdAt();
            if (l3 > l2 || !MoluchClient2.dim().equals(string)) continue;
            float f4 = Math.min(1.0f, (float)l3 / 250.0f);
            float f5 = Math.min(1.0f, Math.max(0.0f, (float)(l2 - l3) / 2500.0f));
            float f6 = (f4 = 1.0f - (1.0f - f4) * (1.0f - f4)) * f5;
            if (f6 <= 0.01f) continue;
            int n = PartyManager.memberColor(MoluchClient2.nick());
            int n2 = ColorUtils.replAlpha(n, f6);
            int n3 = ColorUtils.replAlpha(ColorUtils.multBright(n, 0.65f), f6);
            Vec3 vec3d2 = MoluchClient2.pos();
            if (MoluchClient2.isEntity() && (entity = this.findEntityByUuid(MoluchClient2.entityUuid())) != null) {
                vec3d2 = entity.position().add(0.0, (double)entity.getBbHeight() + 0.6, 0.0);
            }
            float f7 = (float)vec3d.distanceTo(vec3d2);
            Vec3 vec3d3 = vec3d2;
            boolean bl3 = bl2 = f7 > f3;
            if (bl2) {
                vec3d3 = vec3d.add(MoluchClient2.pos().subtract(vec3d).normalize().scale((double)f3));
            }
            Vec3 vec3d4 = ProjectionUtils.worldSpaceToScreenSpace(vec3d3);
            if (vec3d4.z <= 0.0 || vec3d4.z >= 1.0) continue;
            float f8 = (float)vec3d4.x;
            float f9 = (float)vec3d4.y;
            if (!bl2) {
                float f10 = 2.75f;
                float f11 = (float)(l % 1400L) / 1400.0f;
                float f12 = (1.0f - f11) * f6 * 0.8f;
                if (f12 > 0.02f) {
                    DrawUtils.Shape.roundedCircleProgress(liiliilliillililiiliilillililil2.getDrawContext(), f8, f9, f10 + 2.0f + 14.0f * f11, 1.2f, 1.0f, ColorUtils.replAlpha(n, 0), ColorUtils.replAlpha(n, f12), ColorUtils.replAlpha(ColorUtils.multBright(n, 0.75f), f12));
                }
                float f13 = Math.max(0.0f, 1.0f - (float)l3 / (float)l2);
                DrawUtils.Shape.roundedCircleProgress(liiliilliillililiiliilillililil2.getDrawContext(), f8, f9, f10 + 1.5f, 1.1f, f13, ColorUtils.replAlpha(n, 0.25f * f6), n2, n3);
                DrawUtils.Shape.rect(f8 - f10, f9 - f10, 5.5f, 5.5f, n2, f10);
            }
            String string2 = (int)f7 + "\u043c";
            long l4 = Math.round(Math.ceil((double)(l2 - l3) / 1000.0));
            boolean bl4 = bl = l4 <= 5L;
            if (bl) {
                string2 = string2 + " \u00b7 " + l4 + "\u0441";
            }
            boolean bl5 = MoluchClient2.isEntity();
            float f14 = FontHelper2.getWidth(MoluchClient2.nick(), f);
            float f15 = FontHelper3.getWidth(string2, f2);
            float f16 = bl5 ? FontHelper3.getWidth(" \u00bb ", f2) : 0.0f;
            float f17 = bl5 ? FontHelper2.getWidth(MoluchClient2.targetName(), f) : 0.0f;
            float f18 = 5.0f;
            float f19 = f18 + 13.0f + 3.0f + f14 + f16 + f17 + 4.0f + f15 + f18;
            float f20 = 14.0f;
            float f21 = f8 - f19 / 2.0f;
            float f22 = f9 - 2.75f - f20 - 2.0f;
            DrawUtils.Blur.blur(f21, f22, f19, f20, f6, f20 / 2.0f, ColorUtils.getRectColor(0.6f));
            DrawUtils.Texture.texture(MARKER_ICON, f21 + f18, f22 + (f20 - 13.0f) / 2.0f, 13.0f, 13.0f, n2);
            float f23 = f22 + f20 / 2.0f - FontHelper2.getHeight(f) / 2.0f;
            float f24 = f22 + f20 / 2.0f - FontHelper3.getHeight(f2) / 2.0f;
            float f25 = f21 + f18 + 13.0f + 3.0f;
            FontHelper2.draw(MoluchClient2.nick(), f25, f23, f, n2);
            f25 += f14;
            if (bl5) {
                FontHelper3.draw(" \u00bb ", f25, f24, f2, ColorUtils.replAlpha(ThemeColors.getDarkTextColor(), f6));
                FontHelper2.draw(MoluchClient2.targetName(), f25 += f16, f23, f, ColorUtils.replAlpha(-1, f6));
            }
            FontHelper3.draw(string2, f21 + f19 - f18 - f15, f24, f2, ColorUtils.replAlpha(bl ? -25782 : ThemeColors.getDarkTextColor(), f6));
        }
    }

    @Override
    protected void onEnable() {
    }

    @Override
    protected void onDisable() {
        if (this.code != null) {
            if (this.owner) {
                this.send("DISBAND");
            } else {
                this.send("LEAVE " + this.selfNick());
            }
            this.resetParty();
            this.disconnect();
        }
    }

    private void handleProtocol(String string, String string2) {
        if (this.code == null) {
            return;
        }
        if (!string2.startsWith(PROTO)) {
            return;
        }
        String string3 = string2.substring(PROTO.length());
        String[] stringArray = string3.split(" ", 2);
        String string4 = stringArray[0];
        String string5 = stringArray.length > 1 ? stringArray[1] : "";
        switch (string4) {
            case "HELLO": {
                this.onHello(string5);
                break;
            }
            case "MEMBERS": {
                this.onMembers(string5);
                break;
            }
            case "FULL": {
                this.onFull(string5);
                break;
            }
            case "LEAVE": {
                this.onLeave(string5);
                break;
            }
            case "DISBAND": {
                this.onDisband();
                break;
            }
            case "MSG": {
                this.onMsg(string5);
                break;
            }
            case "MARKER": {
                this.onMarker(string5);
                break;
            }
            case "WHO": {
                this.onWho();
                break;
            }
            case "STATUS": {
                this.onStatus(string5);
            }
        }
    }

    private void onHello(String string) {
        if ((string = string.trim()).isEmpty()) {
            return;
        }
        if (this.containsMember(string)) {
            if (this.owner && this.joined) {
                this.broadcastMembers();
            }
            return;
        }
        if (!this.owner || !this.joined) {
            return;
        }
        if (this.members.size() >= 10) {
            this.send("FULL " + string);
            PartyManager.partyMsg("\u00a77" + string + " \u043f\u044b\u0442\u0430\u043b\u0441\u044f \u0432\u043e\u0439\u0442\u0438 \u0432 \u043a\u043e\u043c\u0430\u043d\u0434\u0443, \u043d\u043e \u043e\u043d\u0430 \u0437\u0430\u043f\u043e\u043b\u043d\u0435\u043d\u0430 \u00a78(10/10)");
            return;
        }
        this.members.add(string);
        PartyManager.partyMsg(TextFormatUtils.getColor(PartyManager.memberColor(string)) + string + " \u00a77\u0437\u0430\u0448\u0451\u043b \u0432 \u043a\u043e\u043c\u0430\u043d\u0434\u0443 \u00a78(" + this.members.size() + "/10)");
        this.playSound("tone_enable", 0.7f);
        this.autoFriend(string);
        this.broadcastMembers();
    }

    private void onMembers(String string2) {
        String string3;
        String[] stringArray = string2.split(",");
        String string4 = string3 = stringArray.length > 0 ? stringArray[0].trim() : "";
        if (this.owner) {
            if (string3.equalsIgnoreCase(this.selfNick())) {
                return;
            }
            if (this.selfNick().toLowerCase(Locale.ROOT).compareTo(string3.toLowerCase(Locale.ROOT)) < 0) {
                return;
            }
            this.owner = false;
        }
        String string5 = this.selfNick();
        boolean bl = false;
        for (String string6 : stringArray) {
            if (string6.isBlank() || !string6.trim().equalsIgnoreCase(string5)) continue;
            bl = true;
            break;
        }
        if (!bl) {
            return;
        }
        if (!this.joined) {
            int n;
            this.joined = true;
            this.pendingJoin = false;
            this.members.clear();
            String[] stringArray2 = stringArray;
            int n2 = stringArray2.length;
            for (n = 0; n < n2; ++n) {
                String string6;
                string6 = stringArray2[n];
                if (string6.isBlank()) continue;
                this.members.add(string6.trim());
            }
            String string7 = this.members.isEmpty() ? "?" : this.members.get(0);
            StringBuilder stringBuilder = new StringBuilder();
            for (n = 0; n < this.members.size(); ++n) {
                if (n > 0) {
                    stringBuilder.append("\u00a77, ");
                }
                stringBuilder.append(TextFormatUtils.getColor(PartyManager.memberColor(this.members.get(n)))).append(this.members.get(n));
                if (n != 0) continue;
                stringBuilder.append(" \u00a78[\u0432\u043b\u0430\u0434\u0435\u043b\u0435\u0446]");
            }
            PartyManager.partyMsg("\u00a7a\u0422\u044b \u0432\u043e\u0448\u0451\u043b \u0432 \u043a\u043e\u043c\u0430\u043d\u0434\u0443 \u00a7f" + this.code + "\u00a7a! \u00a77\u0412\u043b\u0430\u0434\u0435\u043b\u0435\u0446: \u00a7f" + string7 + " \u00a78| \u00a77\u0423\u0447\u0430\u0441\u0442\u043d\u0438\u043a\u0438 \u00a78[" + this.members.size() + "/10]\u00a77: " + String.valueOf(stringBuilder));
            this.playSound("tone_enable", 0.7f);
            for (String string6 : this.members) {
                this.autoFriend(string6);
            }
        } else {
            for (String string6 : stringArray) {
                if ((string6 = string6.trim()).isEmpty() || string6.equalsIgnoreCase(string5) || this.containsMember(string6)) continue;
                this.members.add(string6);
                PartyManager.partyMsg(TextFormatUtils.getColor(PartyManager.memberColor(string6)) + string6 + " \u00a77\u0437\u0430\u0448\u0451\u043b \u0432 \u043a\u043e\u043c\u0430\u043d\u0434\u0443 \u00a78(" + this.members.size() + "/10)");
                this.playSound("tone_enable", 0.7f);
                this.autoFriend(string6);
            }
            this.members.removeIf(string -> {
                for (String strMember : stringArray) {
                    if (!string2.trim().equalsIgnoreCase((String)string)) continue;
                    return false;
                }
                return true;
            });
        }
    }

    private void onFull(String string) {
        if (!string.trim().equalsIgnoreCase(this.selfNick())) {
            return;
        }
        this.pendingJoin = false;
        PartyManager.partyMsg("\u00a7c\u041a\u043e\u043c\u0430\u043d\u0434\u0430 \u0437\u0430\u043f\u043e\u043b\u043d\u0435\u043d\u0430 \u00a78(\u043c\u0430\u043a\u0441\u0438\u043c\u0443\u043c 10 \u0447\u0435\u043b\u043e\u0432\u0435\u043a)");
        this.playSound("tone_disable", 0.7f);
        this.resetParty();
        this.disconnect();
    }

    private void onLeave(String string) {
        if ((string = string.trim()).equalsIgnoreCase(this.selfNick())) {
            return;
        }
        if (!this.containsMember(string)) {
            return;
        }
        boolean bl = this.indexOfMember(string) == 0;
        this.removeMember(string);
        PartyManager.partyMsg(TextFormatUtils.getColor(PartyManager.memberColor(string)) + string + " \u00a77\u043f\u043e\u043a\u0438\u043d\u0443\u043b \u043a\u043e\u043c\u0430\u043d\u0434\u0443 \u00a78(" + this.members.size() + "/10)");
        if (bl) {
            this.electNewOwner();
        } else if (this.owner && this.joined) {
            this.broadcastMembers();
        }
    }

    private void electNewOwner() {
        if (this.members.isEmpty()) {
            PartyManager.partyMsg("\u00a7c\u0412\u0441\u0435 \u0432\u044b\u0448\u043b\u0438 \u2014 \u043a\u043e\u043c\u0430\u043d\u0434\u0430 \u0440\u0430\u0441\u043f\u0443\u0449\u0435\u043d\u0430");
            this.playSound("tone_disable", 0.7f);
            this.resetParty();
            this.disconnect();
            return;
        }
        String string = this.members.get(0);
        if (string.equalsIgnoreCase(this.selfNick())) {
            this.owner = true;
            this.joined = true;
            this.lastMembersSync = 0L;
            PartyManager.partyMsg("\u00a77\u0412\u043b\u0430\u0434\u0435\u043b\u0435\u0446 \u0432\u044b\u0448\u0435\u043b \u2014 \u0442\u0435\u043f\u0435\u0440\u044c \u0432\u043b\u0430\u0434\u0435\u043b\u0435\u0446 \u043a\u043e\u043c\u0430\u043d\u0434\u044b \u00a7f\u0442\u044b");
            this.playSound("tone_enable", 0.7f);
            this.broadcastMembers();
        } else {
            PartyManager.partyMsg("\u00a77\u0412\u043b\u0430\u0434\u0435\u043b\u0435\u0446 \u0432\u044b\u0448\u0435\u043b \u2014 \u043d\u043e\u0432\u044b\u0439 \u0432\u043b\u0430\u0434\u0435\u043b\u0435\u0446 \u043a\u043e\u043c\u0430\u043d\u0434\u044b: " + TextFormatUtils.getColor(PartyManager.memberColor(string)) + string);
        }
    }

    private void onDisband() {
        PartyManager.partyMsg("\u00a7c\u041a\u043e\u043c\u0430\u043d\u0434\u0430 \u0440\u0430\u0441\u043f\u0443\u0449\u0435\u043d\u0430 \u0432\u043b\u0430\u0434\u0435\u043b\u044c\u0446\u0435\u043c");
        this.playSound("tone_disable", 0.7f);
        this.resetParty();
        this.disconnect();
    }

    private void onMsg(String string) {
        int n = string.indexOf(32);
        if (n <= 0) {
            return;
        }
        String string2 = string.substring(0, n);
        String string3 = string.substring(n + 1);
        if (string2.equalsIgnoreCase(this.selfNick())) {
            return;
        }
        PartyManager.printChatLine(string2, string3, false);
    }

    private void onMarker(String string) {
        String[] stringArray = string.split(" ");
        if (stringArray.length < 5) {
            return;
        }
        String string2 = stringArray[0];
        if (string2.equalsIgnoreCase(this.selfNick())) {
            return;
        }
        try {
            Vec3 vec3d = new Vec3(Double.parseDouble(stringArray[1]), Double.parseDouble(stringArray[2]), Double.parseDouble(stringArray[3]));
            String string3 = stringArray[4];
            String string4 = null;
            String string5 = null;
            if (stringArray.length >= 7) {
                try {
                    UUID.fromString(stringArray[5]);
                    string4 = stringArray[5];
                    string5 = String.join((CharSequence)" ", Arrays.copyOfRange(stringArray, 6, stringArray.length));
                }
                catch (IllegalArgumentException illegalArgumentException) {
                    // empty catch block
                }
            }
            this.markers.put(string2.toLowerCase(), new ru.white.module.impl.utils.PartyManager.MoluchClient(string2, vec3d, string3, System.currentTimeMillis(), string4, string5));
            String string6 = string5 != null ? " \u00a77\u043f\u043e\u0441\u0442\u0430\u0432\u0438\u043b \u043c\u0435\u0442\u043a\u0443 \u00a7f\u043d\u0430 " + string5 : " \u00a77\u043f\u043e\u0441\u0442\u0430\u0432\u0438\u043b \u043c\u0435\u0442\u043a\u0443: \u00a7f" + (int)vec3d.x + ", " + (int)vec3d.y + ", " + (int)vec3d.z;
            PartyManager.partyMsg(TextFormatUtils.getColor(PartyManager.memberColor(string2)) + string2 + string6);
            this.playSound("notify_enable", 0.9f, 1.5f);
        }
        catch (NumberFormatException numberFormatException) {
            // empty catch block
        }
    }

    private void onWho() {
        if (!this.shareInfo.getValue().booleanValue()) {
            return;
        }
        this.sendStatus();
    }

    private void onStatus(String string) {
        String[] stringArray = string.split(" ");
        if (stringArray.length < 6) {
            return;
        }
        String string2 = stringArray[0];
        if (string2.equalsIgnoreCase(this.selfNick())) {
            return;
        }
        try {
            this.statuses.put(string2.toLowerCase(), new iiliilliliilliliilliliillilliililliililiililli(string2, stringArray[1], stringArray[2], (int)Math.round(Double.parseDouble(stringArray[3])), (int)Math.round(Double.parseDouble(stringArray[4])), (int)Math.round(Double.parseDouble(stringArray[5])), System.currentTimeMillis()));
        }
        catch (NumberFormatException numberFormatException) {
            // empty catch block
        }
    }

    private void connect() {
        if (this.connecting || this.running) {
            return;
        }
        this.connecting = true;
        this.lastAttempt = System.currentTimeMillis();
        this.ircNick = PartyManager.expectedIrcNick(this.selfNick());
        Thread thread = new Thread(this::doConnect, "Party-Connect");
        thread.setDaemon(true);
        thread.start();
    }

    private void doConnect() {
        try {
            this.socket = new Socket(SERVER_HOST, 6667);
            this.socket.setTcpNoDelay(true);
            this.reader = new BufferedReader(new InputStreamReader(this.socket.getInputStream(), "UTF-8"));
            this.writer = new BufferedWriter(new OutputStreamWriter(this.socket.getOutputStream(), "UTF-8"));
            this.running = true;
            this.sendRaw("NICK " + this.ircNick);
            this.sendRaw("USER moluchp 0 * :MoluchClient Party " + this.ircNick);
            this.listenLoop();
        }
        catch (IOException iOException) {
            if (this.running) {
                PartyManager.partyMsg("\u00a7c\u0421\u043e\u0435\u0434\u0438\u043d\u0435\u043d\u0438\u0435 \u0441 \u043a\u043e\u043c\u0430\u043d\u0434\u043e\u0439 \u0440\u0430\u0437\u043e\u0440\u0432\u0430\u043d\u043e, \u043f\u0435\u0440\u0435\u043f\u043e\u0434\u043a\u043b\u044e\u0447\u0430\u044e\u0441\u044c...");
            }
            this.connected = false;
        }
        finally {
            this.connecting = false;
            this.lastAttempt = System.currentTimeMillis();
        }
    }

    private void disconnect() {
        this.running = false;
        this.connected = false;
        try {
            if (this.writer != null) {
                this.writer.write("QUIT :MoluchClient Party\r\n");
                this.writer.flush();
            }
        }
        catch (IOException iOException) {
            // empty catch block
        }
        try {
            if (this.socket != null) {
                this.socket.close();
            }
        }
        catch (IOException iOException) {
            // empty catch block
        }
        this.socket = null;
        this.reader = null;
        this.writer = null;
    }

    private synchronized void sendRaw(String string) throws IOException {
        if (this.writer == null) {
            return;
        }
        this.writer.write(string + "\r\n");
        this.writer.flush();
    }

    private boolean send(String string) {
        if (!this.connected) {
            return false;
        }
        try {
            this.sendRaw("PRIVMSG " + this.channel() + " :[MP] " + string);
            return true;
        }
        catch (IOException iOException) {
            return false;
        }
    }

    private void broadcastMembers() {
        this.send("MEMBERS " + String.join((CharSequence)",", this.members));
    }

    private String channel() {
        return CHANNEL_PREFIX + this.code;
    }

    private void listenLoop() {
        try {
            String string;
            while (this.running && (string = this.reader.readLine()) != null) {
                String string2;
                if (string.startsWith("PING")) {
                    string2 = string.contains(" ") ? string.substring(string.indexOf(32) + 1) : "";
                    this.sendRaw("PONG " + string2);
                    continue;
                }
                string2 = this.numericReply(string);
                if ("001".equals(string2)) {
                    this.connected = true;
                    this.sendRaw("JOIN " + this.channel());
                    if (this.owner && this.joined) {
                        this.broadcastMembers();
                        continue;
                    }
                    this.send("HELLO " + this.selfNick());
                    continue;
                }
                if ("433".equals(string2)) {
                    this.ircNick = this.ircNick + "`";
                    if (this.ircNick.length() > 16) {
                        this.ircNick = this.ircNick.substring(0, 15) + "`";
                    }
                    this.sendRaw("NICK " + this.ircNick);
                    continue;
                }
                if (string.contains("PRIVMSG")) {
                    this.parsePrivmsg(string);
                    continue;
                }
                this.handleQuitPart(string);
            }
        }
        catch (IOException iOException) {
            if (this.running) {
                PartyManager.partyMsg("\u00a7c\u0421\u043e\u0435\u0434\u0438\u043d\u0435\u043d\u0438\u0435 \u0441 \u043a\u043e\u043c\u0430\u043d\u0434\u043e\u0439 \u0440\u0430\u0437\u043e\u0440\u0432\u0430\u043d\u043e, \u043f\u0435\u0440\u0435\u043f\u043e\u0434\u043a\u043b\u044e\u0447\u0430\u044e\u0441\u044c...");
            }
        }
        finally {
            this.connected = false;
            this.running = false;
        }
    }

    private String numericReply(String string) {
        if (!string.startsWith(":")) {
            return null;
        }
        String[] stringArray = string.split(" ", 3);
        if (stringArray.length >= 2 && stringArray[1].matches("\\d{3}")) {
            return stringArray[1];
        }
        return null;
    }

    private void parsePrivmsg(String string) {
        try {
            String string2 = string.substring(1, string.indexOf(33));
            if (string2.equalsIgnoreCase(this.ircNick)) {
                return;
            }
            int n = string.indexOf("PRIVMSG ");
            String string3 = string.substring(n + "PRIVMSG ".length());
            int n2 = string3.indexOf(58);
            if (n2 < 0) {
                return;
            }
            String string4 = string3.substring(0, n2).trim();
            String string5 = string3.substring(n2 + 1);
            if (string4.equalsIgnoreCase(this.channel())) {
                this.handleProtocol(string2, string5);
            }
        }
        catch (Exception exception) {
            // empty catch block
        }
    }

    private void handleQuitPart(String string) {
        if (!string.startsWith(":")) {
            return;
        }
        String[] stringArray = string.split(" ", 3);
        if (stringArray.length < 2) {
            return;
        }
        String string2 = stringArray[1];
        if (!string2.equals("QUIT") && !string2.equals("PART")) {
            return;
        }
        String string3 = stringArray[0].substring(1);
        int n = string3.indexOf(33);
        if (n > 0) {
            string3 = string3.substring(0, n);
        }
        for (String string4 : this.members) {
            if (!PartyManager.expectedIrcNick(string4).equalsIgnoreCase(string3)) continue;
            boolean bl = this.indexOfMember(string4) == 0;
            this.removeMember(string4);
            PartyManager.partyMsg(TextFormatUtils.getColor(PartyManager.memberColor(string4)) + string4 + " \u00a77\u043f\u043e\u043a\u0438\u043d\u0443\u043b \u043a\u043e\u043c\u0430\u043d\u0434\u0443 \u00a78(" + this.members.size() + "/10)");
            if (bl) {
                this.electNewOwner();
            } else if (this.owner && this.joined) {
                this.broadcastMembers();
            }
            return;
        }
    }

    private void ensureEnabled() {
        if (!this.isEnabled()) {
            this.setEnabled(true, false);
        }
    }

    private void resetParty() {
        this.code = null;
        this.owner = false;
        this.joined = false;
        this.pendingJoin = false;
        this.members.clear();
        this.markers.clear();
        this.statuses.clear();
    }

    private void removeMember(String string) {
        this.members.removeIf(string2 -> string2.equalsIgnoreCase(string));
        this.markers.remove(string.toLowerCase());
        this.statuses.remove(string.toLowerCase());
    }

    private Entity findEntityByUuid(String string) {
        UUID uUID;
        if (PartyManager.mc.level == null) {
            return null;
        }
        try {
            uUID = UUID.fromString(string);
        }
        catch (IllegalArgumentException illegalArgumentException) {
            return null;
        }
        for (Entity entity : PartyManager.mc.level.entitiesForRendering()) {
            if (!entity.getUUID().equals(uUID)) continue;
            return entity;
        }
        return null;
    }

    private boolean containsMember(String string) {
        return this.members.stream().anyMatch(string2 -> string2.equalsIgnoreCase(string));
    }

    private int indexOfMember(String string) {
        for (int i = 0; i < this.members.size(); ++i) {
            if (!this.members.get(i).equalsIgnoreCase(string)) continue;
            return i;
        }
        return -1;
    }

    private String selfNick() {
        if (this.mcNick == null) {
            try {
                String string = mc.getUser().getName();
                this.mcNick = string != null && !string.isEmpty() ? string : "Player" + ThreadLocalRandom.current().nextInt(10000);
            }
            catch (Throwable throwable) {
                this.mcNick = "Player" + ThreadLocalRandom.current().nextInt(10000);
            }
        }
        return this.mcNick;
    }

    private static String expectedIrcNick(String string) {
        return (string.length() >= 16 ? string.substring(0, 15) : string) + "`";
    }

    private void playSound(String string, float f) {
        if (this.sound.getValue().booleanValue()) {
            SoundPlayer.playSound_wav(string, f);
        }
    }

    private void playSound(String string, float f, float f2) {
        if (this.sound.getValue().booleanValue()) {
            SoundPlayer.playSound_wav(string, f, f2);
        }
    }

    private void autoFriend(String string) {
        if (!this.autoFriends.getValue().booleanValue()) {
            return;
        }
        if (string.equalsIgnoreCase(this.selfNick())) {
            return;
        }
        Minecraft minecraftClient = Minecraft.getInstance();
        minecraftClient.execute(() -> {
            if (ru.white.MoluchClient.get().friendManager().add(string)) {
                ChatMessageUtils.addChatMessage("\u00a7a" + string + " \u00a77\u0434\u043e\u0431\u0430\u0432\u043b\u0435\u043d \u0432 \u0434\u0440\u0443\u0437\u044c\u044f");
            }
        });
    }

    private static String sanitize(String string) {
        String string2 = string.replaceAll("[\\r\\n\\t]", " ").trim();
        if (string2.length() > 200) {
            string2 = string2.substring(0, 200);
        }
        return string2;
    }

    private static Component prefix() {
        return ChatMessageUtils.gradientText("Party", new Color(ColorUtils.fade(90)), new Color(ColorUtils.fade(180)));
    }

    private static void sendToChat(Component text) {
        Minecraft minecraftClient = Minecraft.getInstance();
        minecraftClient.execute(() -> {
            if (minecraftClient.player != null) {
                minecraftClient.player.sendSystemMessage(text);
            } else {
                System.out.println("[Party] " + text.getString());
            }
        });
    }

    private static void partyMsg(String string) {
        PartyManager.sendToChat((Component)Component.literal((String)"").append((Component)Component.literal((String)LocalTime.now().format(TIME)).withStyle(ChatFormatting.DARK_GRAY)).append((Component)Component.literal((String)" \u2502 ").withStyle(ChatFormatting.DARK_GRAY)).append(PartyManager.prefix()).append((Component)Component.literal((String)(" " + string)).withStyle(ChatFormatting.WHITE)));
    }

    private static void printChatLine(String string, String string2, boolean bl) {
        MutableComponent mutableText = Component.literal((String)string).withStyle(style -> style.withColor(TextColor.fromRgb((int)PartyManager.nickColor(string))).withBold(Boolean.valueOf(bl)));
        PartyManager.sendToChat((Component)Component.literal((String)"").append((Component)Component.literal((String)LocalTime.now().format(TIME)).withStyle(ChatFormatting.DARK_GRAY)).append((Component)Component.literal((String)" \u2502 ").withStyle(ChatFormatting.DARK_GRAY)).append(PartyManager.prefix()).append((Component)Component.literal((String)" ").withStyle(ChatFormatting.GRAY)).append((Component)mutableText).append((Component)Component.literal((String)" \u2500 ").withStyle(ChatFormatting.DARK_GRAY)).append((Component)Component.literal((String)PartyManager.clean(string2)).withStyle(ChatFormatting.WHITE)));
    }

    private static int memberColor(String string) {
        float f = (float)Math.floorMod(string.toLowerCase(Locale.ROOT).hashCode(), 360) / 360.0f;
        return Color.HSBtoRGB(f, 0.72f, 1.0f);
    }

    private static int nickColor(String string) {
        return PartyManager.memberColor(string);
    }

    private static String clean(String string) {
        return string.replaceAll("\\x03\\d{1,2}(,\\d{1,2})?", "").replaceAll("[\\x00-\\x1F]", "").trim();
    }

    @Environment(value=EnvType.CLIENT)
    public record MoluchClient(String nick, Vec3 pos, String dim, long createdAt, String entityUuid, String targetName) {
        public boolean isEntity() {
            return this.entityUuid != null;}
    }

    @Environment(value=EnvType.CLIENT)
    public record iiliilliliilliliilliliillilliililliililiililli(String nick, String server, String dim, int x, int y, int z, long updatedAt) {}
}


