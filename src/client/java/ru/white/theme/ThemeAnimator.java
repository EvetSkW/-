package ru.white.theme;

import ru.white.utils.animation.Animator;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class ThemeAnimator {
   Theme theme;
   final Animator anim = new Animator();
}
