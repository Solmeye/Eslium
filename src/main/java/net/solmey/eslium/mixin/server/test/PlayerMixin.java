package net.solmey.eslium.mixin.server.test;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.solmey.eslium.Eslium;

@Mixin(Player.class)
public class PlayerMixin {

    @Inject(
        method = "attack",
        at = @At("HEAD"),
        cancellable = true
    )
    private void onAttack(
        Entity entity,
        CallbackInfo ci
    ) {

        if(!Eslium.debug)
            return;

        Player player = (Player) (Object) this;

        System.out.println("\n\n\n-ATTACK DEBUG SERVER-");

        System.out.println("Entity/Target:" + entity);






        System.out.println("#1 player.cannotAttack(entity)" + player.cannotAttack(entity));
        if (player.cannotAttack(entity)) {
            return;
        }

        System.out.println("#2 player.isAutoSpinAttack()" + player.isAutoSpinAttack());
        System.out.println("#3 player.autoSpinAttackDmg" + player.autoSpinAttackDmg);
        System.out.println("#4 player.getAttributeValue(Attributes.ATTACK_DAMAGE)" + player.getAttributeValue(Attributes.ATTACK_DAMAGE));
        float baseDamage = player.isAutoSpinAttack() ? player.autoSpinAttackDmg : (float)player.getAttributeValue(Attributes.ATTACK_DAMAGE);


        System.out.println("#5 player.getWeaponItem()" + player.getWeaponItem());
        ItemStack attackingItemStack = player.getWeaponItem();

        System.out.println("#6 player.createAttackSource(attackingItemStack)" + player.createAttackSource(attackingItemStack));
        DamageSource damageSource = player.createAttackSource(attackingItemStack);

        System.out.println("#7 player.getAttackStrengthScale(0.5f)" + player.getAttackStrengthScale(0.5f));
        System.out.println("#7.5 player.attackStrengthTicker" + player.attackStrengthTicker);

        float attackStrengthScale = player.getAttackStrengthScale(0.5f);



        System.out.println("#8 player.getEnchantedDamage(entity, baseDamage, damageSource)" + player.getEnchantedDamage(entity, baseDamage, damageSource));
        float magicBoost = attackStrengthScale * (player.getEnchantedDamage(entity, baseDamage, damageSource) - baseDamage);

        baseDamage *= player.baseDamageScaleFactor();
        player.onAttack();

        System.out.println("#9 player.deflectProjectile(entity)" + player.deflectProjectile(entity));
        if (player.deflectProjectile(entity)) {
            return;
        }
        if (baseDamage > 0.0f || magicBoost > 0.0f) {
            boolean criticalAttack;
            boolean knockbackAttack;
            boolean fullStrengthAttack;
            boolean bl = fullStrengthAttack = attackStrengthScale > 0.9f;
            System.out.println("#10 player.isSprinting()" + player.isSprinting());
            if (player.isSprinting() && fullStrengthAttack) {
                player.playServerSideSound(SoundEvents.PLAYER_ATTACK_KNOCKBACK);
                knockbackAttack = true;
            } else {
                knockbackAttack = false;
            }
            System.out.println("#11 attackingItemStack.getItem().getAttackDamageBonus(entity, baseDamage, damageSource)" + attackingItemStack.getItem().getAttackDamageBonus(entity, baseDamage, damageSource));
            baseDamage += attackingItemStack.getItem().getAttackDamageBonus(entity, baseDamage, damageSource);
            System.out.println("#12 player.canCriticalAttack(entity)" + player.canCriticalAttack(entity));
            boolean bl2 = criticalAttack = fullStrengthAttack && player.canCriticalAttack(entity);
            if (criticalAttack) {
                baseDamage *= 1.5f;
            }
            float totalDamage = baseDamage + magicBoost;
            System.out.println("#13 player.isSweepAttack(fullStrengthAttack, criticalAttack, knockbackAttack)" + player.isSweepAttack(fullStrengthAttack, criticalAttack, knockbackAttack));
            boolean sweepAttack = player.isSweepAttack(fullStrengthAttack, criticalAttack, knockbackAttack);
            float oldLivingEntityHealth = 0.0f;
            if (entity instanceof LivingEntity) {
                LivingEntity livingTarget = (LivingEntity)entity;
                oldLivingEntityHealth = livingTarget.getHealth();
            }
            Vec3 oldMovement = entity.getDeltaMovement();
            boolean wasHurt = entity.hurtOrSimulate(damageSource, totalDamage);
            if (wasHurt) {
                player.causeExtraKnockback(entity, player.getKnockback(entity, damageSource) + (knockbackAttack ? 0.5f : 0.0f), oldMovement, damageSource, totalDamage, true);
                if (sweepAttack) {
                    player.doSweepAttack(entity, baseDamage, damageSource, attackStrengthScale);
                }
                player.attackVisualEffects(entity, criticalAttack, sweepAttack, fullStrengthAttack, false, magicBoost);
                player.setLastHurtMob(entity);
                player.itemAttackInteraction(entity, attackingItemStack, damageSource, true);
                player.damageStatsAndHearts(entity, oldLivingEntityHealth);
                player.causeFoodExhaustion(0.1f);
            } else {
                player.playServerSideSound(SoundEvents.PLAYER_ATTACK_NODAMAGE);
            }
        }
        player.postPiercingAttack();

        ci.cancel();
    }
}
