package com.figurapanicexempt.client;

import com.mojang.blaze3d.systems.RenderSystem;
import org.figuramc.figura.avatar.AvatarManager;

import java.util.UUID;

/**
 * Decides what Figura's Panic Mode checks see for each avatar owner.
 * Only the mixins use this class, and they only apply when Figura is installed,
 * so it may use Figura and client classes.
 */
public final class PanicExemption {
    // Panic Mode as the player set it. A lift never changes it, so every thread can trust it.
    private static volatile boolean panicOn;
    // True while Figura renders a name for one exempt player with AvatarManager.panic set to false. Render thread only.
    private static boolean lifted;

    private PanicExemption() {}

    /** Copies Figura's panic flag. Called after Figura toggles it, and every client tick. */
    public static void sync() {
        if (!lifted)
            panicOn = AvatarManager.panic;
    }

    /** Whether Panic Mode is on, even while a lift has set Figura's flag to false. */
    public static boolean isOn() {
        return AvatarManager.panic || panicOn;
    }

    /** The value Figura's "if (panic)" check should see for this owner: false for exempt players. */
    public static boolean hides(boolean figuraPanic, UUID owner) {
        return (figuraPanic || panicOn) && !ExemptList.contains(owner);
    }

    /**
     * Some Figura panic checks sit inside Figura's own renderer mixins (name tag, tab list name) and read
     * AvatarManager.panic directly. To let them run for an exempt player, Figura's flag is set to false
     * around that one call. The avatar getters keep hiding everyone else meanwhile, because hides() and
     * isOn() also read panicOn. Returns true if the caller must call endLift() in a finally block.
     */
    public static boolean beginLift(UUID owner) {
        if (!AvatarManager.panic || lifted || !ExemptList.contains(owner) || !RenderSystem.isOnRenderThread())
            return false;
        lifted = true;
        AvatarManager.panic = false;
        return true;
    }

    public static void endLift() {
        AvatarManager.panic = true;
        lifted = false;
    }
}
