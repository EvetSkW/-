package ru.white.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import com.mojang.blaze3d.platform.InputConstants;

import ru.white.utils.animation.Animator;
import ru.white.utils.animation.EasingFunctions;
import ru.white.utils.MouseButtonConverter;
import ru.white.utils.math.RenderMathUtils;
import ru.white.utils.render.DrawUtils;
import ru.white.utils.render.Render2D;
import ru.white.utils.render.font.FontRegistry;

public class UnHookAlertScreen extends Screen {

    private final String code;
    private final Animator alpha = new Animator();
    private final Animator btnHover = new Animator();
    private float scaleFix = 1F;

    private float panelX, panelY, panelW, panelH;
    private float btnX, btnY, btnW, btnH;

    private static final int CLIENT_COLOR = 0x3B82F6;

    public UnHookAlertScreen(String code) {
        super(Component.literal("UnHook"));
        this.code = code;
    }

    @Override
    protected void init() {
        alpha.set(0);
        alpha.run(1, 0.22F, EasingFunctions.BACK_OUT);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        scaleFix = 2F / (float) Minecraft.getInstance().getWindow().getGuiScale();
    }

    public void renderOverlay(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        Minecraft mc = Minecraft.getInstance();
        float currentScale = (float) mc.getWindow().getGuiScale();
        scaleFix = 2F / currentScale;
        int sw = (int) (mc.getWindow().getGuiScaledWidth() / scaleFix);
        int sh = (int) (mc.getWindow().getGuiScaledHeight() / scaleFix);
        float mx = (float) (mouseX / scaleFix);
        float my = (float) (mouseY / scaleFix);

        alpha.update();
        float a = alpha.get();

        Render2D.beginOverlay();
        context.pose().pushMatrix();

        DrawUtils.Shape.rect(0, 0, sw, sh, argb(0, 0, 0, 140 * a));

        panelW = 310F;
        panelH = 160F;
        panelX = sw / 2F - panelW / 2F;
        panelY = sh / 2F - panelH / 2F + (1F - a) * 16F;
        float rad = 12F;

        DrawUtils.Blur.blur(panelX, panelY, panelW, panelH, rad, argb(12, 14, 18, 160 * a));
        DrawUtils.Shape.rect(panelX, panelY, panelW, panelH, argb(18, 20, 26, 225 * a), rad);
        DrawUtils.Shape.outline(panelX, panelY, panelW, panelH, 1F, argb(255, 255, 255, 30 * a), rad);

        float badgeW = 60F, badgeH = 13F;
        float badgeX = sw / 2F - badgeW / 2F;
        float badgeY = panelY + 13F;
        DrawUtils.Shape.rect(badgeX, badgeY, badgeW, badgeH, withAlpha(CLIENT_COLOR, 40 * a), 6.5F);
        DrawUtils.Shape.outline(badgeX, badgeY, badgeW, badgeH, 1F, withAlpha(CLIENT_COLOR, 130 * a), 6.5F);
        FontRegistry.sf_medium.drawCentered("UNHOOK", sw / 2F, badgeY + 3F, 6.5F, withAlpha(CLIENT_COLOR, 245 * a));

        FontRegistry.sf_bold.drawCentered("Ваш код для восстановления клиента", sw / 2F, panelY + 32F, 10F, argb(255, 255, 255, 245 * a));

        float boxW = 160F, boxH = 34F;
        float boxX = sw / 2F - boxW / 2F;
        float boxY = panelY + 50F;
        DrawUtils.Shape.rect(boxX, boxY, boxW, boxH, argb(10, 12, 16, 210 * a), 8F);
        DrawUtils.Shape.outline(boxX, boxY, boxW, boxH, 1F, withAlpha(CLIENT_COLOR, 130 * a), 8F);
        FontRegistry.sf_bold.drawCentered(code, sw / 2F, boxY + 8F, 17F, argb(255, 255, 255, 255 * a));

        FontRegistry.sf_regular.drawCentered("Запомните его. Для возврата клиента напишите его в чат", sw / 2F, panelY + 93F, 7.5F, argb(170, 175, 185, 190 * a));

        btnW = 130F;
        btnH = 22F;
        btnX = sw / 2F - btnW / 2F;
        btnY = panelY + 118F;
        boolean hovered = RenderMathUtils.isHovered(mx, my, btnX, btnY, btnW, btnH);
        btnHover.update();
        btnHover.run(hovered ? 1 : 0, 0.16F, EasingFunctions.QUAD_OUT);
        float bhv = btnHover.get();

        int btnBg = argb((int)(28 + 18 * bhv), (int)(32 + 22 * bhv), (int)(42 + 30 * bhv), (200 + bhv * 40) * a);
        DrawUtils.Shape.rect(btnX, btnY, btnW, btnH, btnBg, 7F);
        DrawUtils.Shape.outline(btnX, btnY, btnW, btnH, 1F, argb(255, 255, 255, (30 + bhv * 60) * a), 7F);
        FontRegistry.sf_medium.drawCentered("Скрыть", sw / 2F, btnY + 6.5F, 8.5F, argb(255, 255, 255, 245 * a));

        context.pose().popMatrix();
        Render2D.endOverlay();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        float mx = (float) (click.x() / scaleFix);
        float my = (float) (click.y() / scaleFix);
        if (MouseButtonConverter.fromSdl(click.button()) == 0) {
            if (RenderMathUtils.isHovered(mx, my, btnX, btnY, btnW, btnH)) {
                this.onClose();
                return true;
            }
            if (mx < panelX || mx > panelX + panelW || my < panelY || my > panelY + panelH) {
                this.onClose();
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        if (input.input() == InputConstants.KEY_ESCAPE
                || input.input() == InputConstants.KEY_RETURN
                || input.input() == InputConstants.KEY_SPACE) {
            this.onClose();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().gui.setScreen(null);
    }

    private int argb(int r, int g, int b, float a) {
        int alpha = (int) Mth.clamp(a, 0, 255);
        return (alpha << 24) | ((r & 0xFF) << 16) | ((g & 0xFF) << 8) | (b & 0xFF);
    }

    private int withAlpha(int rgb, float a) {
        int alpha = (int) Mth.clamp(a, 0, 255);
        return (alpha << 24) | (rgb & 0x00FFFFFF);
    }
}