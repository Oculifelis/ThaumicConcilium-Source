package com.thaumaturgicconcilium.boss;

import com.mojang.authlib.GameProfile;
import com.thaumaturgicconcilium.TCDamage;
import com.thaumaturgicconcilium.crimson.CrimsonSelfTest;
import com.thaumaturgicconcilium.entity.ShardPowderEntity;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;

/** Dev-server checks of who can hurt an ethereal player and what touching the world costs, below and at six Protolimbs. */
public final class EtherealSelfTest {
    private static final int FULL = 6;

    private EtherealSelfTest() {
    }

    public static void run(ServerLevel level, CrimsonSelfTest.Check check) {
        Body victim = new Body(level, "ethereal", true);
        Body other = new Body(level, "other", true);
        Body peaceful = new Body(level, "peaceful", false);
        Zombie zombie = new Zombie(level);
        DamageSources sources = level.damageSources();

        DamageSource fist = sources.playerAttack(other);
        DamageSource arrow = sources.arrow(arrow(level, other), other);
        DamageSource looseArrow = sources.source(DamageTypes.ARROW, arrow(level, other), null);
        DamageSource spell = TCDamage.source(level, TCDamage.THAUMATURGY, other, other);
        DamageSource bite = sources.mobAttack(wolf(level, other));
        DamageSource petArrow = sources.source(DamageTypes.ARROW, arrow(level, wolf(level, other)), null);

        DamageSource bolt = sources.source(DamageTypes.LIGHTNING_BOLT, other, other);

        Ethereal.setEthereal(victim, true);
        Ethereal.setProtolimbs(victim, FULL);
        String hits = "fist " + lands(victim, fist) + ", arrow " + lands(victim, arrow) + ", loose arrow " + lands(victim, looseArrow) + ", spell "
                + lands(victim, spell) + ", pet " + lands(victim, bite) + ", pet's arrow " + lands(victim, petArrow) + ", mote lightning " + lands(victim, bolt);
        check.check("whole_ethereal_hurt_by_players", !hits.contains("false") && Ethereal.fleshLost(victim) == 0,
                hits + ", flesh lost " + Ethereal.fleshLost(victim));

        String others = "mob " + lands(victim, sources.mobAttack(zombie)) + ", mob arrow " + lands(victim, sources.arrow(arrow(level, zombie), zombie))
                + ", mob magic " + lands(victim, TCDamage.source(level, TCDamage.VOID_TOUCH, zombie, zombie)) + ", wild wolf "
                + lands(victim, sources.mobAttack(wolf(level, null))) + ", lava " + lands(victim, sources.lava()) + ", lightning " + lands(victim, sources.lightningBolt()) + ", magic "
                + lands(victim, sources.magic()) + ", void " + lands(victim, sources.fellOutOfWorld()) + ", own arrow "
                + lands(victim, sources.arrow(arrow(level, victim), victim)) + ", own pet " + lands(victim, sources.mobAttack(wolf(level, victim)))
                + ", no-PvP fist " + lands(victim, sources.playerAttack(peaceful)) + ", no-PvP pet "
                + lands(victim, sources.mobAttack(wolf(level, peaceful)));
        check.check("whole_ethereal_ignores_the_rest", !others.contains("true") && Ethereal.fleshLost(victim) == 0,
                others + ", flesh lost " + Ethereal.fleshLost(victim));

        victim.tickCount++;
        Ethereal.attack(new AttackEntityEvent(victim, zombie));
        Ethereal.attack(new AttackEntityEvent(victim, zombie));
        int once = Ethereal.fleshLost(victim);
        victim.tickCount++;
        Ethereal.attack(new AttackEntityEvent(victim, zombie));
        int twice = Ethereal.fleshLost(victim);
        check.check("whole_ethereal_pays_to_touch", once == 1 && twice == 2, "one tick " + once + ", two ticks " + twice);

        Ethereal.setProtolimbs(victim, FULL - 1);
        Ethereal.setFleshLost(victim, 0);
        boolean hurt = lands(victim, fist) || lands(victim, arrow) || lands(victim, bite) || lands(victim, bolt);
        int untouched = Ethereal.fleshLost(victim);
        boolean magic = lands(victim, spell);
        int dispelled = Ethereal.fleshLost(victim);
        check.check("five_limbs_stay_unhurt", !hurt && untouched == 0 && !magic && dispelled == 1,
                "hurt " + hurt + ", flesh lost " + untouched + ", by magic " + magic + " and " + dispelled);

        Ethereal.setEthereal(victim, false);
        check.check("solid_players_take_damage", lands(victim, sources.lava()) && lands(victim, fist), "");

        Zombie hit = new Zombie(level);
        ShardPowderEntity.creditIfHurt(hit, other, () -> hit.hurt(sources.lightningBolt(), 1.0F));
        Zombie blocked = new Zombie(level);
        blocked.setInvulnerable(true);
        ShardPowderEntity.creditIfHurt(blocked, other, () -> blocked.hurt(sources.lightningBolt(), 1.0F));
        check.check("mote_lightning_credits_real_hits", hit.getKillCredit() == other && blocked.getKillCredit() == null,
                "hit " + hit.getKillCredit() + ", blocked " + blocked.getKillCredit());
    }

    private static boolean lands(Player victim, DamageSource source) {
        LivingIncomingDamageEvent event = new LivingIncomingDamageEvent(victim, new DamageContainer(source, 4.0F));
        Ethereal.damage(event);
        return !event.isCanceled();
    }

    private static Arrow arrow(ServerLevel level, LivingEntity shooter) {
        return new Arrow(level, shooter, new ItemStack(Items.ARROW), null);
    }

    private static Wolf wolf(ServerLevel level, LivingEntity owner) {
        return new Wolf(EntityType.WOLF, level) {
            @Override
            public LivingEntity getOwner() {
                return owner;
            }
        };
    }

    /** A survival player that never joins the world and has no connection to send its state to. */
    private static final class Body extends Player {
        private final boolean pvp;

        private Body(ServerLevel level, String name, boolean pvp) {
            super(level, BlockPos.ZERO, 0.0F, new GameProfile(UUID.nameUUIDFromBytes(("thaumaturgicconcilium:ethereal_test_" + name).getBytes()), "tc_" + name));
            this.pvp = pvp;
        }

        @Override
        public boolean canHarmPlayer(Player target) {
            return pvp;
        }

        @Override
        public boolean isSpectator() {
            return false;
        }

        @Override
        public boolean isCreative() {
            return false;
        }
    }
}
