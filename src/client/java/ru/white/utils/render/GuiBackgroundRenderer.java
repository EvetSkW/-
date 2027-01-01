package ru.white.utils.render;

import net.minecraft.util.Identifier;
import ru.white.MoluchClient;
import ru.white.module.impl.render.ClickGuiModule;
import ru.white.utils.math.ColorUtils;

public class GuiBackgroundRenderer {
    private final GrayscaleRenderer grayscalePipeline = new GrayscaleRenderer();
    private final MenuRaysShader raysPipeline = new MenuRaysShader();

    private boolean effect(String name) {
        if (MoluchClient.get() == null || MoluchClient.get().moduleManager() == null) return false;
        ClickGuiModule gui = MoluchClient.get().moduleManager().get(ClickGuiModule.class);
        return gui != null && gui.effect.getValue(name);
    }

    public void render(float mouseX, float mouseY, int screenWidth, int screenHeight, float globalAnim, float scale, boolean exit) {
        if (globalAnim <= 0.001f) return;

        if (effect("Серый фон")) {
            grayscalePipeline.draw(globalAnim);
        }

        if (effect("Размывать фон")) {
            if (!ScreenBlur.isReady()) {
                ScreenBlur.capture(1);
            }
            RenderUtil.Blur.blur(0, 0, screenWidth, screenHeight, globalAnim, 0,
                    ColorUtils.replAlpha(ColorUtils.background(), 0.55f * globalAnim));
        }

        if (effect("Затемнять фон")) {
            DrawUtils.Texture.texture(
                    Identifier.of("client", "textures/frame/background.png"),
                    0, 0, screenWidth, screenHeight,
                    ColorUtils.multAlpha(ColorUtils.client(), globalAnim * 0.22f));
        }

        if (effect("Шейдер")) {
            int base = ColorUtils.client();
            raysPipeline.draw(globalAnim,
                    ColorUtils.replAlpha(ColorUtils.multDark(base, 0.5f), 0.9f * globalAnim),
                    ColorUtils.replAlpha(base, 0.9f * globalAnim),
                    0.1f, 0.08f, 0.26f);
        }
    }
}
