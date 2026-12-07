package com.thaumaturgicconcilium.mixin.client;

import com.mojang.blaze3d.platform.Window;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Test clients only (-Dthaumaturgicconcilium.autotest or -Dthaumaturgicconcilium.cult_autotest set): the game window opens without taking focus or jumping to the
 * front, so a muted test run never interrupts whoever is at the PC. Normal play is untouched.
 */
@Mixin(Window.class)
public class WindowNoFocusMixin {
    @Inject(method = "createGlfwWindow", at = @At(value = "INVOKE", target = "Lorg/lwjgl/glfw/GLFW;glfwCreateWindow(IILjava/lang/CharSequence;JJ)J", remap = false))
    private static void thaumaturgicconcilium$noFocus(CallbackInfoReturnable<Long> cir) {
        if (System.getProperty("thaumaturgicconcilium.autotest") != null
                || System.getProperty("thaumaturgicconcilium.cult_autotest") != null) {
            GLFW.glfwWindowHint(GLFW.GLFW_FOCUSED, GLFW.GLFW_FALSE);
            GLFW.glfwWindowHint(GLFW.GLFW_FOCUS_ON_SHOW, GLFW.GLFW_FALSE);
            thaumaturgicconcilium$singleRun();
        }
    }

    private static java.nio.channels.FileLock thaumaturgicconcilium$runLock;

    /** Only one test client per game folder: a second one stops here, before any sound or world loads. */
    private static void thaumaturgicconcilium$singleRun() {
        if (thaumaturgicconcilium$runLock != null) return;
        try {
            java.nio.channels.FileChannel ch = java.nio.channels.FileChannel.open(java.nio.file.Path.of("tcautotest.lock"),
                    java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.WRITE);
            thaumaturgicconcilium$runLock = ch.tryLock();
        } catch (Exception e) {
            thaumaturgicconcilium$runLock = null;
        }
        if (thaumaturgicconcilium$runLock == null) {
            System.err.println("TCTEST refusing to start: another test client holds tcautotest.lock in this game folder");
            Runtime.getRuntime().halt(3);
        }
    }
}
