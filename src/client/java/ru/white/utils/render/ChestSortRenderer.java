package ru.white.utils.render;

import ru.white.MoluchClient;
import ru.white.alt.AccountData;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.world.inventory.ChestMenu;
import ru.white.mixin.HandledScreenAccessor;
import ru.white.utils.render.font.FontHelper;
import ru.white.utils.render.font.FontRegistry;
import ru.white.utils.render.DrawUtils;
import ru.white.utils.render.Render2D;
import ru.white.utils.math.ColorUtils;
import ru.white.manager.ChestSortManager;

@Environment(value=EnvType.CLIENT)
public final class ChestSortRenderer {
    private static final float TEXT_SIZE = 6.5f;
    private static final float ROW_H = 13.0f;
    private static final float ROW_GAP = 2.0f;
    private static final float PAD_X = 7.0f;
    private static final float RADIUS = 6.0f;
    private static final ChestSortManager.MoluchClient[] BUTTONS = new ChestSortManager.MoluchClient[]{ChestSortManager.MoluchClient.TAKE, ChestSortManager.MoluchClient.STASH, ChestSortManager.MoluchClient.DROP, ChestSortManager.MoluchClient.SORT};

    private ChestSortRenderer() {
    }

    public static void render(GuiGraphicsExtractor drawContext, AbstractContainerScreen<?> handledScreen, int n, int n2) {
        Minecraft minecraftClient = Minecraft.getInstance();
        if (ru.white.MoluchClient.get() == null || ru.white.MoluchClient.get().chestSortManager() == null) {
            return;
        }
        if (!(handledScreen instanceof ContainerScreen) && !(handledScreen instanceof ShulkerBoxScreen)) {
            return;
        }
        ChestSortManager ChestSortManager2 = ru.white.MoluchClient.get().chestSortManager();
        float f = 2.0f / (float)minecraftClient.getWindow().getGuiScale();
        ru.white.utils.render.ChestSortRenderer.MoluchClient[] MoluchClientArray = ChestSortRenderer.rowRects(handledScreen, ChestSortManager2, f);
        ru.white.utils.render.ChestSortRenderer.MoluchClient MoluchClient2 = ChestSortRenderer.panelRect(MoluchClientArray);
        float f2 = MoluchClient2.x() / f;
        float f3 = MoluchClient2.y() / f;
        float f4 = MoluchClient2.w() / f;
        float f5 = MoluchClient2.h() / f;
        Render2D.beginOverlay();
        DrawUtils.Shape.glow(f2, f3, f4, f5 - 0.5f, ColorUtils.getColor(0, 0.18f), 8.0f, 15.0f, 1.0f);
        DrawUtils.Blur.blur(f2, f3, f4, f5, 1.0f, 6.0f, ColorUtils.multAlpha(ColorUtils.multDark(ColorUtils.background(), 0.6f), 1.0f));
        DrawUtils.Blur.glass(f2, f3, f4, f5, 0.32f, 6.0f, 155.0f, 24.0f);
        DrawUtils.Shape.outline(f2, f3, f4, f5, 0.5f, ColorUtils.replAlpha(ColorUtils.client(), 0.4f), 6.0f);
        FontHelper FontHelper2 = FontRegistry.sf_regular;
        boolean bl = false;
        for (int i = 0; i < BUTTONS.length; ++i) {
            ru.white.utils.render.ChestSortRenderer.MoluchClient MoluchClient3 = MoluchClientArray[i];
            boolean bl2 = ChestSortRenderer.contains(MoluchClient3, n, n2);
            bl |= bl2;
            boolean bl3 = ChestSortManager2.isButtonActive(BUTTONS[i]);
            float f6 = MoluchClient3.x() / f;
            float f7 = MoluchClient3.y() / f;
            float f8 = MoluchClient3.w() / f;
            float f9 = MoluchClient3.h() / f;
            DrawUtils.Shape.rect(f6, f7, f8, f9, bl3 ? ColorUtils.getColor(200, 60, 60, bl2 ? 0.45f : 0.28f) : (bl2 ? ColorUtils.replAlpha(ColorUtils.client(), 0.3f) : ColorUtils.getColor(255, 0.14f)), 5.0f);
            if (bl2 || bl3) {
                DrawUtils.Shape.outline(f6, f7, f8, f9, 0.5f, bl3 ? ColorUtils.replAlpha(ColorUtils.getColor(200, 60, 60), 1.0f) : ColorUtils.replAlpha(ColorUtils.client(), bl2 ? 1.0f : 0.55f), 5.0f);
            }
            String string = ChestSortManager2.buttonLabel(BUTTONS[i]);
            FontHelper2.drawCentered(string, f6 + f8 / 2.0f, f7 + f9 / 2.0f - 3.2f, 6.5f, bl3 ? ColorUtils.getColor(255, 120, 120, 0.95f) : ColorUtils.getColor(255, bl2 ? 0.95f : 0.75f));
        }
        ChestSortManager2.setHovered(bl);
        Render2D.endOverlay();
    }

    public static boolean mouseClicked(AbstractContainerScreen<?> handledScreen, double d, double d2) {
        if (ru.white.MoluchClient.get() == null || ru.white.MoluchClient.get().chestSortManager() == null) {
            return false;
        }
        if (!(handledScreen instanceof ContainerScreen) && !(handledScreen instanceof ShulkerBoxScreen)) {
            return false;
        }
        ChestSortManager ChestSortManager2 = ru.white.MoluchClient.get().chestSortManager();
        float f = 2.0f / (float)Minecraft.getInstance().getWindow().getGuiScale();
        for (int i = 0; i < BUTTONS.length; ++i) {
            if (!ChestSortRenderer.contains(ChestSortRenderer.rowRects(handledScreen, ChestSortManager2, f)[i], (float)d, (float)d2)) continue;
            ChestSortManager2.click(BUTTONS[i]);
            return true;
        }
        return false;
    }

    private static ru.white.utils.render.ChestSortRenderer.MoluchClient[] rowRects(AbstractContainerScreen<?> handledScreen, ChestSortManager ChestSortManager2, float f) {
        int n;
        HandledScreenAccessor handledScreenAccessor = (HandledScreenAccessor)handledScreen;
        FontHelper FontHelper2 = FontRegistry.sf_regular;
        float f2 = 40.0f;
        for (ChestSortManager.MoluchClient MoluchClient2 : BUTTONS) {
            f2 = Math.max(f2, FontHelper2.getWidth(ChestSortManager2.buttonLabel(MoluchClient2), 6.5f) * f + 14.0f);
        }
        float f3 = (float)handledScreenAccessor.getScreenX() + 176.0f + 6.0f;
        if (handledScreen instanceof ContainerScreen) {
            ContainerScreen genericContainerScreen = (ContainerScreen)handledScreen;
            n = ((ChestMenu)genericContainerScreen.getMenu()).getRowCount();
        } else {
            n = 3;
        }
        int n2 = n;
        float f4 = (float)BUTTONS.length * 13.0f + (float)(BUTTONS.length - 1) * 2.0f;
        float f5 = (float)handledScreenAccessor.getScreenY() + Math.max(6.0f, ((float)n2 * 18.0f - f4) / 2.0f);
        ru.white.utils.render.ChestSortRenderer.MoluchClient[] MoluchClientArray = new ru.white.utils.render.ChestSortRenderer.MoluchClient[BUTTONS.length];
        for (int i = 0; i < BUTTONS.length; ++i) {
            MoluchClientArray[i] = new ru.white.utils.render.ChestSortRenderer.MoluchClient(f3, f5, f2, 13.0f);
            f5 += 15.0f;
        }
        return MoluchClientArray;
    }

    private static ru.white.utils.render.ChestSortRenderer.MoluchClient panelRect(ru.white.utils.render.ChestSortRenderer.MoluchClient[] MoluchClientArray) {
        float f = 3.0f;
        ru.white.utils.render.ChestSortRenderer.MoluchClient MoluchClient2 = MoluchClientArray[0];
        ru.white.utils.render.ChestSortRenderer.MoluchClient MoluchClient3 = MoluchClientArray[MoluchClientArray.length - 1];
        return new ru.white.utils.render.ChestSortRenderer.MoluchClient(MoluchClient2.x() - 3.5f, MoluchClient2.y() - f, MoluchClient2.w() + 7.0f, MoluchClient3.y() + MoluchClient3.h() + f - (MoluchClient2.y() - f));
    }

    private static boolean contains(ru.white.utils.render.ChestSortRenderer.MoluchClient MoluchClient2, double d, double d2) {
        return d >= (double)MoluchClient2.x() && d < (double)(MoluchClient2.x() + MoluchClient2.w()) && d2 >= (double)MoluchClient2.y() && d2 < (double)(MoluchClient2.y() + MoluchClient2.h());
    }

    @Environment(value=EnvType.CLIENT)
    record MoluchClient(float x, float y, float w, float h) {}
}


