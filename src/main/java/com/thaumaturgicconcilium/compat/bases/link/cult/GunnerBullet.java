package com.thaumaturgicconcilium.compat.bases.link.cult;

import com.thaumaturgicbases.revolver.RevolverBullet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** A gun cultist's shot. It tells the shooter whether it hurt what it hit, or that it hit nothing that lives. */
final class GunnerBullet extends RevolverBullet {
    private final float damage;
    private boolean reported;

    GunnerBullet(ServerLevel level, CrimsonGunner shooter, Vec3 from, Vec3 mark, float damage) {
        super(level, shooter, from, mark, damage);
        this.damage = damage;
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        if (!(level() instanceof ServerLevel server) || !(hit.getEntity() instanceof LivingEntity target)) return;
        boolean hurt = target.hurtServer(server, damageSources().thrown(this, getOwner()), damage);
        reported = true;
        if (getOwner() instanceof CrimsonGunner gunner) gunner.shotLanded(target, hurt);
        discard();
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!reported && reason == RemovalReason.DISCARDED && !level().isClientSide() && getOwner() instanceof CrimsonGunner gunner) {
            reported = true;
            gunner.shotMissed();
        }
        super.remove(reason);
    }
}
