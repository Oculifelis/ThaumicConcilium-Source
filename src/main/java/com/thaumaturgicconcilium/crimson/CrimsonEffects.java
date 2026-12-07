package com.thaumaturgicconcilium.crimson;

import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * The two effects the crimson support cultists hand out.
 *
 * <ul>
 * <li>Crimson Banner, from a Standard-Bearer's banner: +25% attack damage and 20% less damage taken. The bearer
 * refreshes it every half second for two seconds, so it falls off soon after the banner goes down.</li>
 * <li>Crimson Ward, from a Ritualist: an absorption shield of 4 health per level that ends when it is used up or
 * when the Ritualist who cast it dies.</li>
 * </ul>
 */
public final class CrimsonEffects {
    /** Damage taken under the banner. */
    static final float BANNER_DAMAGE_TAKEN = 0.8F;
    static final DustParticleOptions WARD_DUST = new DustParticleOptions(Vec3.fromRGB24(0xC01818).toVector3f(), 1.0F);

    private CrimsonEffects() {
    }

    static MobEffect banner() {
        return new BannerEffect().addAttributeModifier(Attributes.ATTACK_DAMAGE, ThaumaturgicConcilium.id("effect.crimson_banner"), 0.25,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    static MobEffect ward() {
        return new WardEffect().addAttributeModifier(Attributes.MAX_ABSORPTION, ThaumaturgicConcilium.id("effect.crimson_ward"), 4.0,
                AttributeModifier.Operation.ADD_VALUE);
    }

    static void register(IEventBus bus) {
        bus.addListener(LivingIncomingDamageEvent.class, CrimsonEffects::damage);
    }

    private static void damage(LivingIncomingDamageEvent event) {
        if (event.getEntity().hasEffect(TCCrimson.CRIMSON_BANNER)) {
            event.setAmount(event.getAmount() * BANNER_DAMAGE_TAKEN);
        }
    }

    private static final class BannerEffect extends MobEffect {
        BannerEffect() {
            super(MobEffectCategory.BENEFICIAL, 0xAA1111);
        }
    }

    private static final class WardEffect extends MobEffect {
        WardEffect() {
            super(MobEffectCategory.BENEFICIAL, 0xD03030);
        }

        @Override
        public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
            return true;
        }

        @Override
        public boolean applyEffectTick(LivingEntity entity, int amplifier) {
            if (entity.level() instanceof ServerLevel level && entity.tickCount % 10 == 0) {
                for (int i = 0; i < 8; i++) {
                    float a = i * Mth.TWO_PI / 8.0F + entity.tickCount * 0.1F;
                    level.sendParticles(WARD_DUST, entity.getX() + Mth.cos(a) * entity.getBbWidth(), entity.getY() + entity.getBbHeight() * 0.5,
                            entity.getZ() + Mth.sin(a) * entity.getBbWidth(), 1, 0.0, 0.0, 0.0, 0.0);
                }
            }
            return entity.getAbsorptionAmount() > 0.0F || entity.level().isClientSide;
        }

        @Override
        public void onEffectStarted(LivingEntity entity, int amplifier) {
            super.onEffectStarted(entity, amplifier);
            entity.setAbsorptionAmount(Math.max(entity.getAbsorptionAmount(), 4.0F * (1 + amplifier)));
        }
    }
}
