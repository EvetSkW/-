package ru.white.module.impl.render;

import ru.white.MoluchClient;
import ru.white.manager.event_impl.RenderContextEvent;
import ru.white.manager.event_impl.KeyPressEvent;
import ru.white.manager.event_impl.MouseButtonEvent;
import ru.white.manager.events.orbit.PriorityAnnotation;
import ru.white.module.api.ModuleCategory;
import ru.white.module.api.Module;
import ru.white.module.api.ModuleInfoAnnotation;
import ru.white.module.api.settings.KeybindSetting;
import ru.white.module.api.settings.BoolSetting;
import ru.white.module.api.settings.FloatSetting;
import ru.white.party.PartyManager;
import ru.white.theme.ThemeColors;
import ru.white.utils.math.TextFormatUtils;
import ru.white.utils.math.ColorUtils;
import ru.white.utils.math.ProjectionUtils;
import ru.white.utils.render.DrawUtils;
import ru.white.utils.render.font.FontHelper;
import ru.white.utils.render.font.FontRegistry;
import net.minecraft.client.option.Perspective;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

import java.util.List;

@ModuleInfoAnnotation(
        name = "Party",
        desc = "Отображение участников пати, стрелок и меток на карте",
        category = ModuleCategory.RENDER
)
public class Party extends Module {

    public static Party INSTANCE;
    private long lastMarkerPlacement;

    public final BoolSetting markers = new BoolSetting(this, "Метки", true);
    public final KeybindSetting markerBind = new KeybindSetting(this, "Бинд метки", GLFW.GLFW_KEY_M);
    public final FloatSetting markerDuration = new FloatSetting(this, "Время жизни метки (сек)", 15, 3, 60, 1);
    public final BoolSetting partyArrows = new BoolSetting(this, "Стрелки участников", true);
    public final FloatSetting arrowRadius = new FloatSetting(this, "Радиус стрелок", 55, 20, 80, 1);
    public final BoolSetting worldMarks = new BoolSetting(this, "Метки в мире", true);

    private static final Identifier ARROW_TEX = Identifier.of("client", "textures/arrow.png");
    private static final int PURPLE_COLOR = 0xFFD042FF;
    private static final int MEMBER_COLOR = 0xFFA855F7;

    public Party() {
        INSTANCE = this;
    }

    @PriorityAnnotation
    public void onKey(KeyPressEvent event) {
        if (mc.player == null || mc.currentScreen != null) return;
        if (!markers.getValue()) return;
        if (markerBind.getValue() > 0 && event.getKey() == markerBind.getValue()) {
            triggerMarkerPlacement();
        }
    }

    @PriorityAnnotation
    public void onMouse(MouseButtonEvent event) {
        if (mc.player == null || mc.currentScreen != null) return;
        if (!markers.getValue()) return;
        if (markerBind.allowMouse && markerBind.getValue() > 0 && event.getButton() == markerBind.getValue()) {
            triggerMarkerPlacement();
        }
    }

    private void triggerMarkerPlacement() {
        if (mc.player == null || mc.world == null) return;
        long now = System.currentTimeMillis();
        if (now - lastMarkerPlacement < 500L) return;
        lastMarkerPlacement = now;

        Vec3d targetPos;
        HitResult hit = mc.crosshairTarget;
        if (hit != null && hit.getType() == HitResult.Type.BLOCK && hit instanceof BlockHitResult bhr) {
            targetPos = bhr.getPos();
        } else {
            HitResult ray = mc.player.raycast(120.0, 1.0F, false);
            if (ray != null && ray.getType() != HitResult.Type.MISS) {
                targetPos = ray.getPos();
            } else {
                Vec3d eye = mc.player.getEyePos();
                Vec3d rot = mc.player.getRotationVec(1.0F);
                targetPos = eye.add(rot.multiply(25.0));
            }
        }

        PartyManager.getInstance().placeMarker(
                targetPos.x,
                targetPos.y,
                targetPos.z,
                (long) (float) markerDuration.getValue()
        );
    }

    @PriorityAnnotation(priority = -450)
    public void onDisplay(RenderContextEvent e) {
        if (mc.player == null || mc.world == null) return;
        if (mc.options.hudHidden) return;

        PartyManager pm = PartyManager.getInstance();
        List<PartyManager.PartyMarker> activeMarkers = pm.getMarkers();
        List<PartyManager.PartyMember> members = pm.getMembers();

        float targetScale = 2F;
        float currentScale = (float) mc.getWindow().getScaleFactor();
        float scaleFix = targetScale / currentScale;

        int screenWidth = (int) (mc.getWindow().getScaledWidth() / scaleFix);
        int screenHeight = (int) (mc.getWindow().getScaledHeight() / scaleFix);
        float middleW = screenWidth / 2f;
        float middleH = screenHeight / 2f;

        Vec3d camPos = mc.gameRenderer.getCamera().getCameraPos();
        String currentDim = mc.world.getRegistryKey().getValue().getPath();

        // 1. RENDER PURPLE MARKER ARROWS (drawn slightly higher than normal arrows, first-person only)
        if (markers.getValue() && !activeMarkers.isEmpty() && mc.options.getPerspective().equals(Perspective.FIRST_PERSON)) {
            float markerMiddleH = middleH - 35F; // Slightly higher than normal arrows
            float markerRadius = arrowRadius.getValue();
            float markerSize = 22F;
            float posY = markerMiddleH - markerRadius;
            float offset = posY + markerSize / 2f - markerMiddleH;

            for (PartyManager.PartyMarker marker : activeMarkers) {
                if (marker.isExpired()) continue;
                if (!PartyManager.isSameDimension(currentDim, marker.dimension)) continue;

                double dx = marker.x - mc.player.getX();
                double dz = marker.z - mc.player.getZ();
                double dist = Math.sqrt(dx * dx + dz * dz);

                float angleToTarget = (float) -(Math.atan2(dx, dz) * (180.0 / Math.PI));
                float realYaw = angleToTarget - mc.gameRenderer.getCamera().getYaw();
                float rad = (float) Math.toRadians(realYaw);

                float cx = middleW - offset * (float) Math.sin(rad);
                float cy = markerMiddleH + offset * (float) Math.cos(rad);

                MoluchClient.get().render2D().getTexturePipeline().drawGlowTexture(
                        ARROW_TEX,
                        cx - markerSize / 2f, cy - markerSize / 2f, markerSize, markerSize,
                        0f, 0f, 1f, 1f,
                        new int[]{PURPLE_COLOR, PURPLE_COLOR, PURPLE_COLOR, PURPLE_COLOR},
                        new float[]{0f, 0f, 0f, 0f},
                        1f,
                        realYaw
                );

                FontRegistry.sf_medium.drawCentered(
                        (int) dist + "м",
                        cx,
                        cy + markerSize / 2f + 3.5f,
                        6.0f,
                        0xFFE0E0E0
                );
            }
        }

        // 2. RENDER 3D WORLD MARKERS (Exact WayCommand Style: Background Plate with UID and Username)
        if (worldMarks.getValue() && markers.getValue() && !activeMarkers.isEmpty()) {
            FontHelper font = FontRegistry.sf_medium;
            float fontSize = 8.0F;
            float maxRenderDist = Math.max(64, mc.options.getViewDistance().getValue() * 16 - 16);

            for (PartyManager.PartyMarker marker : activeMarkers) {
                if (marker.isExpired()) continue;
                if (!PartyManager.isSameDimension(currentDim, marker.dimension)) continue;

                Vec3d markerPos = new Vec3d(marker.x, marker.y, marker.z);
                float dist = (float) camPos.distanceTo(markerPos);

                Vec3d renderPos = markerPos;
                boolean clamped = dist > maxRenderDist;
                if (clamped) {
                    renderPos = camPos.add(markerPos.subtract(camPos).normalize().multiply(maxRenderDist));
                }

                Vec3d screen = ProjectionUtils.worldSpaceToScreenSpace(renderPos);
                if (screen.z <= 0 || screen.z >= 1) continue;

                String text = marker.creatorUsername + " " + TextFormatUtils.getColor(ThemeColors.getDarkTextColor(1)) + (int) dist + "м";

                float wr = font.getWidth(text, fontSize) + 10F;
                float h = 13F;
                float x = (float) screen.x - wr / 2F;
                float y = (float) screen.y - h - 6F;

                DrawUtils.Blur.blur(x, y, wr, h, 1, 4, ColorUtils.getRectColor(1));
                DrawUtils.Shape.outline(x, y, wr, h, 0.5F, ThemeColors.getOutlineColor(1), 4);

                font.drawCentered(text, x + wr / 2F, y + 1.8F, fontSize, ThemeColors.getTextColor(1));

                if (!clamped) {
                    DrawUtils.Shape.rect((float) screen.x - 1.5F, (float) screen.y - 1.5F, 3F, 3F,
                            PURPLE_COLOR, 1.5F);
                }
            }
        }

        // 3. RENDER PARTY MEMBERS ARROWS (slightly smaller than standard arrows, with small username on top)
        if (partyArrows.getValue() && !members.isEmpty() && mc.options.getPerspective().equals(Perspective.FIRST_PERSON)) {
            String myUsername = pm.getUsername();

            float memberArrowSize = 14F; // slightly smaller than standard arrows
            float memberRadius = arrowRadius.getValue();
            float posY = middleH - memberRadius;
            float offset = posY + memberArrowSize / 2f - middleH;

            for (PartyManager.PartyMember member : members) {
                if (member.username.equalsIgnoreCase(myUsername)) continue;
                if (member.x == 0 && member.y == 0 && member.z == 0) continue;
                if (!PartyManager.isSameDimension(currentDim, member.dimension)) continue;

                double dx = member.x - mc.player.getX();
                double dz = member.z - mc.player.getZ();
                double dist = Math.sqrt(dx * dx + dz * dz);

                float angleToTarget = (float) -(Math.atan2(dx, dz) * (180.0 / Math.PI));
                float realYaw = angleToTarget - mc.gameRenderer.getCamera().getYaw();
                float rad = (float) Math.toRadians(realYaw);

                float cx = middleW - offset * (float) Math.sin(rad);
                float cy = middleH + offset * (float) Math.cos(rad);

                MoluchClient.get().render2D().getTexturePipeline().drawGlowTexture(
                        ARROW_TEX,
                        cx - memberArrowSize / 2f, cy - memberArrowSize / 2f, memberArrowSize, memberArrowSize,
                        0f, 0f, 1f, 1f,
                        new int[]{MEMBER_COLOR, MEMBER_COLOR, MEMBER_COLOR, MEMBER_COLOR},
                        new float[]{0f, 0f, 0f, 0f},
                        1f,
                        realYaw
                );

                // Small username written on top of arrow
                FontRegistry.sf_medium.drawCentered(
                        member.username,
                        cx,
                        cy - memberArrowSize / 2f - 7.5f,
                        6.0f,
                        0xFFFFFFFF
                );

                // Distance below arrow
                FontRegistry.sf_medium.drawCentered(
                        (int) dist + "м",
                        cx,
                        cy + memberArrowSize / 2f + 2.5f,
                        5.5f,
                        ColorUtils.fade(1)
                );
            }
        }
    }
}
