package net.solmey.eslium.server;

import java.util.Objects;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class ServerPlayerGameModeServer {

    public static InteractionResult useItemOn(Player player, Level level, ItemStack itemStack, InteractionHand hand, BlockHitResult hitResult) {
        Item item = itemStack.getItem();
        if(item != Items.END_CRYSTAL &&
            item != Items.MINECART &&
            item != Items.CHEST_MINECART &&
            item != Items.COMMAND_BLOCK_MINECART &&
            item != Items.HOPPER_MINECART &&
            item != Items.TNT_MINECART &&
            item != Items.FURNACE_MINECART
        ) return InteractionResult.FAIL;

        InteractionResult result;
        BlockPos pos = hitResult.getBlockPos();
        BlockState state = level.getBlockState(pos);
        if (!state.getBlock().isEnabled(level.enabledFeatures())) {
            return InteractionResult.FAIL;
        }
        if (player.gameMode() == GameType.SPECTATOR) { // if (this.gameModeForPlayer == GameType.SPECTATOR) {
            MenuProvider menuProvider = state.getMenuProvider(level, pos);
            if (menuProvider != null) {
                //player.openMenu(menuProvider);
                return InteractionResult.CONSUME;
            }
            Block block = state.getBlock();
            if (block instanceof Portal) {
                /*
                Portal portal = (Portal)((Object)block);
                ServerLevel serverLevel = player.level();
                TeleportTransition teleportTransition = portal.getPortalDestination(serverLevel, player, pos);
                if (teleportTransition != null) {
                    if (player.getCamera() != player) {
                        player.setCamera(player);
                    }
                    player.teleportToPortalDestination(serverLevel, teleportTransition);
                } else {
                    player.sendOverlayMessage(Component.translatable("spectator.cannot_teleport").withStyle(ChatFormatting.RED));
                }
                */
                return InteractionResult.CONSUME;
            }
            return InteractionResult.PASS;
        }
        boolean haveSomethingInOurHands = !player.getMainHandItem().isEmpty() || !player.getOffhandItem().isEmpty();
        boolean suppressUsingBlock = player.isSecondaryUseActive() && haveSomethingInOurHands;
        ItemStack usedItemStack = itemStack.copy();
        if (!suppressUsingBlock) { // Always assume that this part never cancels the prediction
            /*InteractionResult use;
            InteractionResult itemUse = state.useItemOn(player.getItemInHand(hand), level, player, hand, hitResult);
            if (itemUse.consumesAction()) {
                CriteriaTriggers.ITEM_USED_ON_BLOCK.trigger(player, pos, usedItemStack);
                return itemUse;
            }
            if (itemUse instanceof InteractionResult.TryEmptyHandInteraction && hand == InteractionHand.MAIN_HAND && (use = state.useWithoutItem(level, player, hitResult)).consumesAction()) {
                CriteriaTriggers.DEFAULT_BLOCK_USE.trigger(player, pos);
                return use;
            }*/
        }
        if (itemStack.isEmpty() || player.getCooldowns().isOnCooldown(itemStack)) {
            return InteractionResult.PASS;
        }
        UseOnContext context = new UseOnContext(player, hand, hitResult);
        if (player.hasInfiniteMaterials()) {
            int count = itemStack.getCount();
            result = itemStack.useOn(context);
            itemStack.setCount(count);
        } else {
            InteractionResult.Success success;
            ItemStack resultItemStack;
            result = itemStack.useOn(context);
            if (result instanceof InteractionResult.Success && (resultItemStack = Objects.requireNonNullElseGet((success = (InteractionResult.Success)result).heldItemTransformedTo(), () -> player.getItemInHand(hand))) != itemStack) {
                player.setItemInHand(hand, resultItemStack);
            }
        }
        /*if (result.consumesAction()) {
            CriteriaTriggers.ITEM_USED_ON_BLOCK.trigger(player, pos, usedItemStack);
        }*/
        return result;
    }
}
