package net.solmey.eslium.server;

import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.end.EnderDragonFight;

public class EndCrystalServer {

    public static EndCrystal endCrystal;

    public static Level level;

    public static boolean hurtServer(Level level, DamageSource source, float damage) {
		if (endCrystal.isInvulnerableToBase(source)) {
			return false;
		}

		if (source.getEntity() instanceof EnderDragon) {
			return false;
		}

		if (!endCrystal.isRemoved()) {
			LevelServer.removeEntity(endCrystal); // endCrystal.remove(Entity.RemovalReason.KILLED);
			if (!source.is(DamageTypeTags.IS_EXPLOSION)) {
				DamageSource damageSource = source.getEntity() != null ? endCrystal.damageSources().explosion(endCrystal, source.getEntity()) : null;
				level.explode(endCrystal, damageSource, null, endCrystal.getX(), endCrystal.getY(), endCrystal.getZ(), 6.0F, false, Level.ExplosionInteraction.BLOCK);
			}

			onDestroyedBy(level, source);
		}

		return true;
	}

	public static void onDestroyedBy(Level level, DamageSource source) {
		/*EnderDragonFight fight = level.getDragonFight();
		if (fight != null) {
			fight.onCrystalDestroyed(this, source);
		}*/
	}
}
