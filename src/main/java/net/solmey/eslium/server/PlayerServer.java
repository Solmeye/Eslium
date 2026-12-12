package net.solmey.eslium.server;

import java.util.Optional;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public class PlayerServer {

    public static Player player;

    public static int serverAttackStrengthTicker;
    public static int realAttackStrengthTicker;

    public static void saveAttackStrengthTicker() {
        realAttackStrengthTicker = player.attackStrengthTicker;
    }

    public static void restoreAttackStrengthTicker() {
        player.attackStrengthTicker = realAttackStrengthTicker;
    }

    public static void saveServerAttackStrengthTicker() {
        serverAttackStrengthTicker = player.attackStrengthTicker;
    }

    public static void restoreServerAttackStrengthTicker() {
        player.attackStrengthTicker = serverAttackStrengthTicker;
    }

    public static void attack(Entity entity) {
        if (entity.isAttackable()) {
            if (!entity.skipAttackInteraction(player)) {
                float f = player.isAutoSpinAttack() ? player.autoSpinAttackDmg : (float)player.getAttributeValue(Attributes.ATTACK_DAMAGE);
                ItemStack itemStack = player.getWeaponItem();
                DamageSource damageSource = Optional.ofNullable(itemStack.getItem().getDamageSource(player)).orElse(player.damageSources().playerAttack(player));
                float g = player.getEnchantedDamage(entity, f, damageSource) - f;
                float h = player.getAttackStrengthScale(0.5F);
                f *= 0.2F + h * h * 0.8F;
                g *= h;
                player.resetAttackStrengthTicker();
                if (entity.getType().is(EntityTypeTags.REDIRECTABLE_PROJECTILE)
                    && entity instanceof Projectile projectile
                    && projectile.deflect(ProjectileDeflection.AIM_DEFLECT, player, player, true)) {
                    //player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_NODAMAGE, player.getSoundSource());
                } else {
                    if (f > 0.0F || g > 0.0F) {
                        boolean bl = h > 0.9F;
                        boolean bl2;
                        if (player.isSprinting() && bl) {
                            /*player.level()
                                .playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, player.getSoundSource(), 1.0F, 1.0F); */
                            bl2 = true;
                        } else {
                            bl2 = false;
                        }

                        f += itemStack.getItem().getAttackDamageBonus(entity, f, damageSource);
                        boolean bl3 = bl
                            && player.fallDistance > 0.0
                            && !player.onGround()
                            && !player.onClimbable()
                            && !player.isInWater()
                            && !player.hasEffect(MobEffects.BLINDNESS)
                            && !player.isPassenger()
                            && entity instanceof LivingEntity
                            && !player.isSprinting();
                        if (bl3) {
                            f *= 1.5F;
                        }

                        float i = f + g;
                        boolean bl4 = false;
                        if (bl && !bl3 && !bl2 && player.onGround()) {
                            double d = player.getKnownMovement().horizontalDistanceSqr();
                            double e = player.getSpeed() * 2.5;
                            if (d < Mth.square(e) && player.getItemInHand(InteractionHand.MAIN_HAND).is(ItemTags.SWORDS)) {
                                bl4 = true;
                            }
                        }

                        float j = 0.0F;
                        if (entity instanceof LivingEntity livingEntity) {
                            j = livingEntity.getHealth();
                        }

                        Vec3 vec3 = entity.getDeltaMovement();
                        EntityServer.entity = entity;
                        boolean bl5 = EntityServer.hurtOrSimulate(damageSource, i);
                        /*if (bl5) {
                            float k = player.getKnockback(entity, damageSource) + (bl2 ? 1.0F : 0.0F);
                            if (k > 0.0F) {
                                if (entity instanceof LivingEntity livingEntity2) {
                                livingEntity2.knockback(
                                    k * 0.5F, Mth.sin(player.getYRot() * (float) (Math.PI / 180.0)), -Mth.cos(player.getYRot() * (float) (Math.PI / 180.0))
                                );
                                } else {
                                entity.push(
                                    -Mth.sin(player.getYRot() * (float) (Math.PI / 180.0)) * k * 0.5F,
                                    0.1,
                                    Mth.cos(player.getYRot() * (float) (Math.PI / 180.0)) * k * 0.5F
                                );
                                }

                                player.setDeltaMovement(player.getDeltaMovement().multiply(0.6, 1.0, 0.6));
                                player.setSprinting(false);
                            }

                            if (bl4) {
                                float l = 1.0F + (float)player.getAttributeValue(Attributes.SWEEPING_DAMAGE_RATIO) * f;

                                for (LivingEntity livingEntity3 : player.level().getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(1.0, 0.25, 1.0))) {
                                if (livingEntity3 != player
                                    && livingEntity3 != entity
                                    && !player.isAlliedTo(livingEntity3)
                                    && !(livingEntity3 instanceof ArmorStand armorStand && armorStand.isMarker())
                                    && player.distanceToSqr(livingEntity3) < 9.0) {
                                    float m = player.getEnchantedDamage(livingEntity3, l, damageSource) * h;
                                    if (player.level() instanceof ServerLevel serverLevel && livingEntity3.hurtServer(serverLevel, damageSource, m)) {
                                        livingEntity3.knockback(
                                            0.4F, Mth.sin(player.getYRot() * (float) (Math.PI / 180.0)), -Mth.cos(player.getYRot() * (float) (Math.PI / 180.0))
                                        );
                                        EnchantmentHelper.doPostAttackEffects(serverLevel, livingEntity3, damageSource);
                                    }
                                }
                                }

                                player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, player.getSoundSource(), 1.0F, 1.0F);
                                player.sweepAttack();
                            }

                            if (entity instanceof ServerPlayer && entity.hurtMarked) {
                                ((ServerPlayer)entity).connection.send(new ClientboundSetEntityMotionPacket(entity));
                                entity.hurtMarked = false;
                                entity.setDeltaMovement(vec3);
                            }

                            if (bl3) {
                                player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_CRIT, player.getSoundSource(), 1.0F, 1.0F);
                                player.crit(entity);
                            }

                            if (!bl3 && !bl4) {
                                if (bl) {
                                player.level()
                                    .playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_STRONG, player.getSoundSource(), 1.0F, 1.0F);
                                } else {
                                player.level()
                                    .playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_WEAK, player.getSoundSource(), 1.0F, 1.0F);
                                }
                            }

                            if (g > 0.0F) {
                                player.magicCrit(entity);
                            }

                            player.setLastHurtMob(entity);
                            Entity entity2 = entity;
                            if (entity instanceof EnderDragonPart) {
                                entity2 = ((EnderDragonPart)entity).parentMob;
                            }

                            boolean bl6 = false;
                            if (player.level() instanceof ServerLevel serverLevel2) {
                                if (entity2 instanceof LivingEntity livingEntity3) {
                                bl6 = itemStack.hurtEnemy(livingEntity3, player);
                                }

                                EnchantmentHelper.doPostAttackEffects(serverLevel2, entity, damageSource);
                            }

                            if (!player.level().isClientSide() && !itemStack.isEmpty() && entity2 instanceof LivingEntity) {
                                if (bl6) {
                                itemStack.postHurtEnemy((LivingEntity)entity2, player);
                                }

                                if (itemStack.isEmpty()) {
                                if (itemStack == player.getMainHandItem()) {
                                    player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                                } else {
                                    player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
                                }
                                }
                            }

                            if (entity instanceof LivingEntity) {
                                float n = j - ((LivingEntity)entity).getHealth();
                                player.awardStat(Stats.DAMAGE_DEALT, Math.round(n * 10.0F));
                                if (player.level() instanceof ServerLevel && n > 2.0F) {
                                int o = (int)(n * 0.5);
                                ((ServerLevel)player.level())
                                    .sendParticles(ParticleTypes.DAMAGE_INDICATOR, entity.getX(), entity.getY(0.5), entity.getZ(), o, 0.1, 0.0, 0.1, 0.2);
                                }
                            }

                            player.causeFoodExhaustion(0.1F);
                        } else {
                            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_NODAMAGE, player.getSoundSource(), 1.0F, 1.0F);
                        }*/
                    }
                }
            }
        }
    }
}
