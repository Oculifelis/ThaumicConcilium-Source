package com.thaumaturgicconcilium.crimson.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/**
 * A Crimson Shade's render state: the living one plus how far it has faded (1 solid, down to 0.3 as it leaves) and how
 * high it floats over the ground (blocks), which squashes its flame tail.
 */
public class CrimsonShadeRenderState extends LivingEntityRenderState {
    public float fade = 1.0F;
    public float groundGap = 6.0F;
}
