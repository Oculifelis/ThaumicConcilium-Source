package com.thaumaturgicconcilium.crimson.client;

import net.minecraft.client.renderer.entity.state.HumanoidRenderState;

/**
 * A crimson biped's render state: the humanoid one plus whether the Standard-Bearer's banner is down and whether a
 * Summoner is chanting (or the Bulwark casting), and how far the Bulwark's cast has risen (0 to 1). For the Bulwark
 * also how much of its hand flame is left as it pours out, ticks since the cast landed (-1 for none) and where each
 * empowered member is, in the model pixels of its render layer (x, y, z per member).
 */
public class CultRenderState extends HumanoidRenderState {
    public boolean bannerDown;
    public boolean chanting;
    public float castProgress;
    public float flameLeft = 1.0F;
    public float trailAge = -1.0F;
    public float[] trailPoints = new float[0];
    public int[] trailSeeds = new int[0];
    /** The Crimson King's form (0 robed, 1 eldritch, 2 enraged); -1 for every other cultist. */
    public int kingForm = -1;
    /** The Crimson King's tentacle wave clock ({@link CrimsonKingRig}). */
    public float kingClock;
}
