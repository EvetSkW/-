package ru.white.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import com.mojang.blaze3d.platform.InputConstants;

import ru.white.module.impl.utils.UnHookModule;
import ru.white.utils.animation.Animator;
import ru.white.utils.animation.EasingFunctions;
import ru.white.utils.MouseButtonConverter;
import ru.white.utils.math.RenderMathUtils;
import ru.white.utils.render.DrawUtils;
import ru.white.utils.render.Render2D;
import ru.white.utils.render.font.FontRegistry;

public class UnHookConfirmScreen extends Screen {

    private static final String[] WARNINGS = {
            "UnHook останется активным после перезапуска клиента.",
            "ClickGUI нельзя будет открыть, пока включен Ghost-режим.",
            "Глубокий режим: модули выключены, бинды очищены.",
            "Вернуться можно будет 5-символьным кодом в чат."
    };

    private static final int CLIENT_COLOR = 0x3B82F6;

    private final Screen parent;
    private final Animator alpha = new Animator();
    private final Animator confirmHover = new Animator();
    private final Animator cancelHover = new Animator();
    private final Animator toggleAnim = new Animator();

    private boolean deep = false;
    private float scaleFix = 1F;

    private float panelX, panelY, panelW, panelH;
    private float toggleX, toggleY, toggleW, toggleH;
    private float okX, okY, okW, okH;
    private float cancelX, cancelY, cancelW, cancelH;

    public UnHookConfirmScreen(Screen parent) {
        super(Component.literal("UnHookConfirm"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        alpha.set(0);
        alpha.run(1, 0.22F, EasingFunctions.BACK_OUT);
        toggleAnim.set(deep ? 1 : 0);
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

        DrawUtils.Shape.rect(0, 0, sw, sh, argb(0, 0, 0, 150 * a));

        panelW = 360F;
        panelH = 208F;
        panelX = sw / 2F - panelW / 2F;
        panelY = sh / 2F - panelH / 2F + (1F - a) * 16F;
        float rad = 12F;

        DrawUtils.Blur.blur(panelX, panelY, panelW, panelH, rad, argb(12, 14, 18, 160 * a));
        DrawUtils.Shape.rect(panelX, panelY, panelW, panelH, argb(18, 20, 26, 228 * a), rad);
        DrawUtils.Shape.outline(panelX, panelY, panelW, panelH, 1F, argb(255, 255, 255, 30 * a), rad);

        float badgeW = 60F, badgeH = 13F;
        float badgeX = sw / 2F - badgeW / 2F;
        float badgeY = panelY + 13F;
        DrawUtils.Shape.rect(badgeX, badgeY, badgeW, badgeH, withAlpha(CLIENT_COLOR, 40 * a), 6.5F);
        DrawUtils.Shape.outline(badgeX, badgeY, badgeW, badgeH, 1F, withAlpha(CLIENT_COLOR, 130 * a), 6.5F);
        FontRegistry.sf_medium.drawCentered("UNHOOK", sw / 2F, badgeY + 3F, 6.5F, withAlpha(CLIENT_COLOR, 245 * a));

        FontRegistry.sf_bold.drawCentered("Подтверждение UnHook", sw / 2F, panelY + 33F, 11F, argb(255, 255, 255, 245 * a));

        float lineY = panelY + 54F;
        for (String warning : WARNINGS) {
            FontRegistry.sf_regular.drawCentered(warning, sw / 2F, lineY, 7.5F, argb(150, 155, 165, 190 * a));
            lineY += 12F;
        }

        FontRegistry.sf_bold.drawCentered("ОБЯЗАТЕЛЬНО ЗАПОМНИТЕ КОД!", sw / 2F, lineY + 4F, 8.5F, argb(255, 80, 80, 235 * a));

        // --- переключатель глубокого режима ---
        toggleW = 250F;
        toggleH = 20F;
        toggleX = sw / 2F - toggleW / 2F;
        toggleY = panelY + 122F;

        boolean toggleHovered = RenderMathUtils.isHovered(mx, my, toggleX, toggleY, toggleW, toggleH);
        toggleAnim.update();
        toggleAnim.run(deep ? 1 : 0, 0.16F, EasingFunctions.QUAD_OUT);
        float t = toggleAnim.get();

        DrawUtils.Shape.rect(toggleX, toggleY, toggleW, toggleH,
                argb(24, 27, 34, (toggleHovered ? 235 : 205) * a), 7F);
        DrawUtils.Shape.outline(toggleX, toggleY, toggleW, toggleH, 1F,
                withAlpha(CLIENT_COLOR, (deep ? 150 : 45) * a), 7F);

        float boxSize = 10F;
        float boxX = toggleX + 9F;
        float boxY = toggleY + (toggleH - boxSize) / 2F;
        DrawUtils.Shape.rect(boxX, boxY, boxSize, boxSize, argb(12, 14, 18, 220 * a), 3F);
        DrawUtils.Shape.outline(boxX, boxY, boxSize, boxSize, 1F, argb(255, 255, 255, (40 + 60 * t) * a), 3F);
        if (t > 0.01F) {
            DrawUtils.Shape.rect(boxX + 2F, boxY + 2F, boxSize - 4F, boxSize - 4F, withAlpha(CLIENT_COLOR, 255 * t * a), 2F);
        }

        FontRegistry.sf_medium.drawCentered("Глубокий режим (бинды + конфиг в ноль)",
                sw / 2F + 8F, toggleY + 6.5F, 8F, argb(225, 228, 235, 235 * a));

        // --- кнопки ---
        okW = 150F;
        okH = 22F;
        okX = sw / 2F - okW - 5F;
        okY = panelY + panelH - 34F;

        cancelW = 150F;
        cancelH = 22F;
        cancelX = sw / 2F + 5F;
        cancelY = okY;

        boolean okHover = RenderMathUtils.isHovered(mx, my, okX, okY, okW, okH);
        boolean cancelHovered = RenderMathUtils.isHovered(mx, my, cancelX, cancelY, cancelW, cancelH); // ИСПРАВЛЕНО

        confirmHover.update();
        confirmHover.run(okHover ? 1 : 0, 0.16F, EasingFunctions.QUAD_OUT);
        cancelHover.update();
        cancelHover.run(cancelHovered ? 1 : 0, 0.16F, EasingFunctions.QUAD_OUT); // ИСПРАВЛЕНО

        float oh = confirmHover.get();
        float ch = cancelHover.get();

        DrawUtils.Shape.rect(okX, okY, okW, okH, withAlpha(CLIENT_COLOR, (110 + 90 * oh) * a), 7F);
        DrawUtils.Shape.outline(okX, okY, okW, okH, 1F, withAlpha(CLIENT_COLOR, (170 + 60 * oh) * a), 7F);
        FontRegistry.sf_medium.drawCentered("Включить", okX + okW / 2F, okY + 6.5F, 8.5F, argb(255, 255, 255, 250 * a));

        DrawUtils.Shape.rect(cancelX, cancelY, cancelW, cancelH,
                argb((int) (28 + 18 * ch), (int) (32 + 22 * ch), (int) (42 + 30 * ch), (200 + ch * 40) * a), 7F);
        DrawUtils.Shape.outline(cancelX, cancelY, cancelW, cancelH, 1F, argb(255, 255, 255, (30 + ch * 60) * a), 7F);
        FontRegistry.sf_medium.drawCentered("Отмена", cancelX + cancelW / 2F, cancelY + 6.5F, 8.5F, argb(235, 238, 245, 240 * a));

        context.pose().popMatrix();
        Render2D.endOverlay();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        float mx = (float) (click.x() / scaleFix);
        float my = (float) (click.y() / scaleFix);

        if (MouseButtonConverter.fromSdl(click.button()) == 0) {
            if (RenderMathUtils.isHovered(mx, my, toggleX, toggleY, toggleW, toggleH)) {
                deep = !deep;
                return true;
            }
            if (RenderMathUtils.isHovered(mx, my, okX, okY, okW, okH)) {
                UnHookModule.confirmEnable(deep);
                return true;
            }
            if (RenderMathUtils.isHovered(mx, my, cancelX, cancelY, cancelW, cancelH)) {
                back();
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        int key = input.input();
        if (key == InputConstants.KEY_ESCAPE) {
            back();
            return true;
        }
        if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER) {
            UnHookModule.confirmEnable(deep);
            return true;
        }
        return super.keyPressed(input);
    }

    private void back() {
        Minecraft.getInstance().gui.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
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