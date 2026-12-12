package net.solmey.eslium.server;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.level.Level;

public class EntityServer {

    public static Entity entity;

    public static Level level;

    public static boolean hurtOrSimulate(DamageSource source, float damage) {
        //		return this.level instanceof ServerLevel serverLevel ? this.hurtServer(serverLevel, source, damage) : this.hurtClient(source);
        if(entity instanceof EndCrystal endCrystal) {
            EndCrystalServer.endCrystal = endCrystal;
            return EndCrystalServer.hurtServer(level, source, damage);
        }
        else {
            return false;
        }
	}
}
