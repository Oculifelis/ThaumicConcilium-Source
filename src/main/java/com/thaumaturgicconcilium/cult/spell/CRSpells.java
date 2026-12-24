package com.thaumaturgicconcilium.cult.spell;

import com.thaumaturgicconcilium.Guard;
import com.thaumaturgicconcilium.cult.CultContent;
import com.leclowndu93150.thaumaturge.api.spell.behavior.AbstractEffectBehavior;
import com.leclowndu93150.thaumaturge.api.spell.behavior.SpellBehaviorType;
import com.leclowndu93150.thaumaturge.api.spell.cast.CastContext;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellTarget;
import com.leclowndu93150.thaumaturge.api.spell.part.SpellPartKind;
import com.leclowndu93150.thaumaturge.registry.TTMobEffects;
import com.mojang.serialization.MapCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * NCR's three focus effects (Dark Auromancy), as Thaumaturge spell effect parts. Their numbers, settings and research
 * live in {@code data/thaumaturgicconcilium/thaumaturge/spell_part/*.json}; the behaviour of each is here. In every one
 * {@code power} is the spell's final power and the part's own settings are read from the cast.
 */
public final class CRSpells {
    public static final DeferredRegister<SpellBehaviorType<?>> BEHAVIORS = DeferredRegister.create(SpellBehaviorType.REGISTRY_KEY,
            CultContent.MODID);

    public static final DeferredHolder<SpellBehaviorType<?>, SpellBehaviorType<BlindingFlash>> BLINDING_FLASH = BEHAVIORS.register("blinding_flash",
            () -> new SpellBehaviorType<>(SpellPartKind.EFFECT, MapCodec.unit(BlindingFlash::new)));
    public static final DeferredHolder<SpellBehaviorType<?>, SpellBehaviorType<Hex>> HEX = BEHAVIORS.register("hex",
            () -> new SpellBehaviorType<>(SpellPartKind.EFFECT, MapCodec.unit(Hex::new)));
    public static final DeferredHolder<SpellBehaviorType<?>, SpellBehaviorType<Punch>> PUNCH = BEHAVIORS.register("punch",
            () -> new SpellBehaviorType<>(SpellPartKind.EFFECT, MapCodec.unit(Punch::new)));

    public static final DeferredHolder<SpellBehaviorType<?>, SpellBehaviorType<TaintPoison>> TAINT_POISON = BEHAVIORS.register("taint_poison",
            () -> new SpellBehaviorType<>(SpellPartKind.EFFECT, MapCodec.unit(TaintPoison::new)));

    private CRSpells() {
    }

    public static void register(IEventBus bus) {
        BEHAVIORS.register(bus);
    }

    private static Vec3 middle(LivingEntity e) {
        return e.position().add(0, e.getBbHeight() / 2.0, 0);
    }

    /**
     * Blinding Flash (lux): a burst of light that blinds and blurs the target's sight for {@code duration} seconds (and
     * weakens it, unless it is a player). The undead burn in it: {@code 2 x power} damage that ignores armour; anything
     * else takes a quarter of that.
     */
    public static final class BlindingFlash extends AbstractEffectBehavior {
        @Override
        public SpellBehaviorType<?> type() {
            return BLINDING_FLASH.get();
        }

        @Override
        protected void apply(CastContext ctx, SpellTarget target, float power, int index) {
            ServerLevel level = ctx.level();
            Vec3 at = target.position();
            ctx.fx().impact(ctx.part().fx(), at, ctx.color());
            level.playSound(null, at.x, at.y, at.z, SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 0.8F,
                    1.6F + (float) ctx.random().nextGaussian() * 0.05F);
            if (!(target.entity().orElse(null) instanceof LivingEntity victim) || victim == ctx.caster()
                    || !Guard.mayHarm(ctx.caster(), victim)) {
                return;
            }
            int strength = ctx.setting("power");
            int ticks = 20 * ctx.setting("duration");
            int amp = Math.max(0, (int) (1.0F + strength * power / 2.0F) - 1);
            LivingEntity caster = ctx.caster();
            if (victim.is(EntityTypeTags.UNDEAD)) {
                victim.hurtServer(level, level.damageSources().indirectMagic(caster, caster), strength * power * 2.0F);
            } else {
                DamageSource source = caster == null ? level.damageSources().magic() : level.damageSources().thrown(caster, caster);
                victim.hurtServer(level, source, strength * power * 0.5F);
            }
            victim.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, ticks, amp), caster);
            victim.addEffect(new MobEffectInstance(TTMobEffects.BLURRED_VISION, ticks, amp), caster);
            if (!(victim instanceof Player)) {
                victim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, amp), caster);
            }
        }
    }

    /**
     * Hex (mortuus): Curse's harsher sibling. {@code (2 + power setting) x power} magic damage and poison, then slowness,
     * weakness and bad luck each likelier to miss than the last (85%, 70%, 55%); with {@code nightshade} on, all of them
     * at once. Bad luck lasts three times as long.
     */
    public static final class Hex extends AbstractEffectBehavior {
        @Override
        public SpellBehaviorType<?> type() {
            return HEX.get();
        }

        @Override
        protected void apply(CastContext ctx, SpellTarget target, float power, int index) {
            ServerLevel level = ctx.level();
            ctx.fx().impact(ctx.part().fx(), target.position(), ctx.color());
            if (!(target.entity().orElse(null) instanceof LivingEntity victim) || victim == ctx.caster()
                    || !Guard.mayHarm(ctx.caster(), victim)) {
                return;
            }
            int strength = ctx.setting("power");
            int ticks = 20 * ctx.setting("duration");
            int amp = Math.max(0, Math.round(strength * power / 2.0F));
            LivingEntity caster = ctx.caster();
            victim.hurtServer(level, level.damageSources().indirectMagic(caster, caster), (2.0F + strength) * power);
            victim.addEffect(new MobEffectInstance(MobEffects.POISON, ticks, amp), caster);
            boolean all = ctx.setting("nightshade") > 0;
            float chance = 0.85F;
            if (all || ctx.random().nextFloat() < chance) {
                victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, amp), caster);
                chance -= 0.15F;
            }
            if (all || ctx.random().nextFloat() < chance) {
                victim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, amp), caster);
                chance -= 0.15F;
            }
            if (all || ctx.random().nextFloat() < chance) {
                victim.addEffect(new MobEffectInstance(MobEffects.UNLUCK, ticks * 3, amp), caster);
            }
        }
    }

    /** Punch (humanus): no damage, only a shove of {@code 0.8 x knockback} along the spell's path. */
    public static final class Punch extends AbstractEffectBehavior {
        @Override
        public SpellBehaviorType<?> type() {
            return PUNCH.get();
        }

        @Override
        protected void apply(CastContext ctx, SpellTarget target, float power, int index) {
            ServerLevel level = ctx.level();
            Vec3 at = target.position();
            ctx.fx().impact(ctx.part().fx(), at, ctx.color());
            level.playSound(null, at.x, at.y, at.z, SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.PLAYERS, 0.6F,
                    1.0F + ctx.random().nextFloat() * 0.1F);
            if (!(target.entity().orElse(null) instanceof LivingEntity victim) || victim == ctx.caster()
                    || !Guard.mayHarm(ctx.caster(), victim)) {
                return;
            }
            Vec3 dir = target.direction();
            if (dir.horizontalDistanceSqr() < 1.0E-6 && ctx.caster() != null) {
                dir = victim.position().subtract(ctx.caster().position());
            }
            victim.knockback(ctx.setting("knockback") * 0.8F, -dir.x, -dir.z);
            victim.hurtMarked = true;
            ctx.fx().impact(ctx.part().fx(), middle(victim), ctx.color());
        }
    }

    /**
     * Taint Poison (vitium; NCR's taint focus, learned from the Overgrown Taintacle):
     * {@code (4 + power setting) x power} damage that ignores armour, then flux taint for
     * {@code 2 x duration} seconds at amplifier {@code power setting x power / 4}.
     */
    public static final class TaintPoison extends AbstractEffectBehavior {
        @Override
        public SpellBehaviorType<?> type() {
            return TAINT_POISON.get();
        }

        @Override
        protected void apply(CastContext ctx, SpellTarget target, float power, int index) {
            ServerLevel level = ctx.level();
            Vec3 at = target.position();
            ctx.fx().impact(ctx.part().fx(), at, ctx.color());
            level.playSound(null, at.x, at.y, at.z, SoundEvents.BUBBLE_POP, SoundSource.PLAYERS, 0.5F,
                    0.65F + (float) ctx.random().nextGaussian() * 0.05F);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.ENDERMAN_SCREAM, SoundSource.PLAYERS, 0.2F,
                    1.5F + (float) ctx.random().nextGaussian() * 0.1F);
            if (!(target.entity().orElse(null) instanceof LivingEntity victim) || victim == ctx.caster()
                    || !Guard.mayHarm(ctx.caster(), victim)) {
                return;
            }
            int strength = ctx.setting("power");
            LivingEntity caster = ctx.caster();
            DamageSource source = caster == null ? level.damageSources().magic() : level.damageSources().indirectMagic(caster, caster);
            victim.hurtServer(level, source, (4.0F + strength) * power);
            victim.addEffect(new MobEffectInstance(TTMobEffects.FLUX_TAINT, 40 * ctx.setting("duration"),
                    Math.max(0, (int) (1.0F + strength * power / 4.0F) - 1)), caster);
        }
    }
}
