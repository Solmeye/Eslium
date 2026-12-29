package net.solmey.eslium.server;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundPickItemFromBlockPacket;
import net.minecraft.network.protocol.game.ServerboundPickItemFromEntityPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.solmey.eslium.config.ConfigManager;
import net.solmey.eslium.data.Data;

public class ServerGamePacketListenerImplServer extends ServerCommonPacketListenerImplServer{

    public static Player player;

    private static @Nullable Vec3 awaitingPositionFromClient;

    private static int ackBlockChangesUpTo = -1;

    public static void handleUseItemOn(ServerboundUseItemOnPacket packet) {
        //PacketUtils.ensureRunningOnSameThread(packet, this, player.level());
        if (!hasClientLoaded()) {
            return;
        }
        ackBlockChangesUpTo(packet.sequence());
        Level level = player.level(); // ServerLevel level = player.level();
        InteractionHand hand = packet.hand();
        ItemStack itemStack = player.getItemInHand(hand);
        if (!itemStack.isItemEnabled(level.enabledFeatures())) {
            return;
        }
        BlockHitResult blockHit = packet.hitResult();
        Vec3 location = blockHit.getLocation();
        BlockPos pos = blockHit.getBlockPos();
        if (!player.isWithinBlockInteractionRange(pos, 1.0)) {
            return;
        }
        Vec3 distance = location.subtract(Vec3.atCenterOf(pos));
        double limit = 1.0000001;
        if (!(Math.abs(distance.x()) < 1.0000001 && Math.abs(distance.y()) < 1.0000001 && Math.abs(distance.z()) < 1.0000001)) {
            //LOGGER.warn("Rejecting UseItemOnPacket from {}: Location {} too far away from hit block {}.", new Object[]{player.getGameProfile().name(), location, pos});
            return;
        }
        Direction direction = blockHit.getDirection();
        //player.resetLastActionTime();
        int maxY = level.getMaxY();
        int minY = level.getMinY();
        if (pos.getY() > maxY) {
            //player.sendBuildLimitMessage(true, maxY);
            return;
        }
        if (pos.getY() < minY) {
            //player.sendBuildLimitMessage(false, minY);
            return;
        }
        SwingAnimation swingAnimation = itemStack.getInteractAnimation();
        if(false) { // if (server.isUnderSpawnProtection(level, pos, player)) {
            //player.sendSpawnProtectionMessage(pos);
        } else if (awaitingPositionFromClient == null && level.mayInteract(player, pos)) {
            InteractionResult.Success success;
            InteractionResult interactionResult = ServerPlayerGameModeServer.useItemOn(player, level, itemStack, hand, blockHit); // InteractionResult interactionResult = player.gameMode.useItemOn(player, level, itemStack, hand, blockHit);
            /*if (interactionResult.consumesAction()) {
                CriteriaTriggers.ANY_BLOCK_USE.trigger(player, blockHit.getBlockPos(), itemStack);
            }
            if (direction == Direction.UP && !interactionResult.consumesAction() && pos.getY() >= maxY && ServerGamePacketListenerImpl.wasBlockPlacementAttempt(this.player, itemStack)) {
                player.sendBuildLimitMessage(true, maxY);
            } else if (interactionResult instanceof InteractionResult.Success && (success = (InteractionResult.Success)interactionResult).shouldSwing()) {
                player.swingAndResetAttackStrength(hand, swingAnimation, success.swingSource() != InteractionResult.SwingSource.PREDICTED);
            }
            if (!interactionResult.consumesAction() && ServerGamePacketListenerImpl.wasBlockPlacementAttempt(player, itemStack)) {
                if (direction == Direction.UP && pos.getY() >= maxY) {
                    player.sendBuildLimitMessage(true, maxY);
                } else if (direction == Direction.DOWN && pos.getY() <= minY) {
                    player.sendBuildLimitMessage(false, minY);
                }
            } else if (interactionResult instanceof InteractionResult.Success && (success = (InteractionResult.Success)interactionResult).shouldSwing()) {
                player.swingAndResetAttackStrength(hand, swingAnimation, success.swingSource() != InteractionResult.SwingSource.PREDICTED);
            }*/
        } else {
            //player.sendBuildLimitMessage(true, maxY);
        }
        //send(new ClientboundBlockUpdatePacket(level, pos));
        //send(new ClientboundBlockUpdatePacket(level, pos.relative(direction)));
    }

    public static void handleAttack(ServerboundAttackPacket packet) {
        AbstractArrow abstractArrow;
        //PacketUtils.ensureRunningOnSameThread(packet, this, this.player.level());
        if (!hasClientLoaded() || player.isSpectator()) {
            return;
        }
        Level level = player.level();// ServerLevel level = player.level();
        Entity target = level.getEntity(packet.entityId());
        //player.resetLastActionTime();
        if (target == null || !level.getWorldBorder().isWithinBounds(target.blockPosition())) {
            return;
        }
        AABB targetBounds = target.getBoundingBox();
        ItemStack mainHandItem = player.getMainHandItem();
        if (!player.isWithinAttackRange(mainHandItem, targetBounds, 3.0)) {
            return;
        }
        if (mainHandItem.has(DataComponents.PIERCING_WEAPON)) {
            return;
        }
        if (target instanceof ItemEntity || target instanceof ExperienceOrb || target == player || target instanceof AbstractArrow && !(abstractArrow = (AbstractArrow)target).isAttackable()) {
            //disconnect(Component.translatable("multiplayer.disconnect.invalid_entity_attacked"));
            //LOGGER.warn("Player {} tried to attack an invalid entity", (Object)player.getPlainTextName());
            return;
        }
        if (!mainHandItem.isItemEnabled(level.enabledFeatures())) {
            return;
        }
        if (player.cannotAttackWithItem(mainHandItem, 5)) {
            return;
        }
        PlayerServer.player = player;
        PlayerServer.attack(target);
    }

    public static void handlePickItemFromBlock(ServerboundPickItemFromBlockPacket packet) {
        if(!ConfigManager.getConfig().pick.enabled)
            return;

        boolean includeData;
        Level level = player.level();
        //PacketUtils.ensureRunningOnSameThread(packet, this, level);
        BlockPos pos = packet.pos();
        if (!player.isWithinBlockInteractionRange(pos, 1.0)) {
            return;
        }
        if (!level.isLoaded(pos)) {
            return;
        }

        BlockState blockState = level.getBlockState(pos);
        ItemStack itemStack = blockState.getCloneItemStack(level, pos, includeData = player.hasInfiniteMaterials() && packet.includeData());
        if (itemStack.isEmpty()) {
            return;
        }
        if (includeData) {
            //ServerGamePacketListenerImpl.addBlockDataToItem(blockState, level, pos, itemStack);
        }
        tryPickItem(itemStack);
    }

    public static void handlePickItemFromEntity(ServerboundPickItemFromEntityPacket packet) {
        if(!ConfigManager.getConfig().pick.enabled)
            return;

        Level level = player.level();
        //PacketUtils.ensureRunningOnSameThread(packet, this, level);
        Entity entity = level.getEntity(packet.id());
        if (entity == null || !player.isWithinEntityInteractionRange(entity, 3.0)) {
            return;
        }

        ItemStack itemStack = entity.getPickResult();

        if (itemStack != null && !itemStack.isEmpty()) {
            tryPickItem(itemStack);
        }
        /*if (packet.includeData() && player.canUseGameMasterBlocks() && entity instanceof Avatar) {
            Avatar avatar = (Avatar)entity;
            FetchProfileCommand.printForAvatar(player.createCommandSourceStack(), avatar);
        }*/
    }

    private static void tryPickItem(ItemStack itemStack) {
        if (!itemStack.isItemEnabled(player.level().enabledFeatures())) {
            return;
        }
        Inventory inventory = player.getInventory();
        int slotWithExistingItem = inventory.findSlotMatchingItem(itemStack);
        if (slotWithExistingItem != -1) {
            if (Inventory.isHotbarSlot(slotWithExistingItem)) {
                inventory.setSelectedSlot(slotWithExistingItem);
            } else {
                inventory.pickSlot(slotWithExistingItem);
            }
        } else if (player.hasInfiniteMaterials()) {
            inventory.addAndPickItem(itemStack);
        }
        Data.predictedPackets.add(new ClientboundSetHeldSlotPacket(inventory.getSelectedSlot()));
        //player.inventoryMenu.broadcastChanges();
    }

    private static boolean hasClientLoaded() {
        return true; // We ARE the client lol
    }

    public static void ackBlockChangesUpTo(int packetSequenceNr) {
        if (packetSequenceNr < 0) {
            throw new IllegalArgumentException("Expected packet sequence nr >= 0");
        }
        ackBlockChangesUpTo = Math.max(packetSequenceNr, ackBlockChangesUpTo);
    }
}
