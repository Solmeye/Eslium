package net.solmey.eslium.mixin.system;

import java.util.ArrayList;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundPickItemFromBlockPacket;
import net.minecraft.network.protocol.game.ServerboundPickItemFromEntityPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.util.Util;
import net.solmey.eslium.Eslium;
import net.solmey.eslium.config.ConfigManager;
import net.solmey.eslium.data.Data;
import net.solmey.eslium.data.PacketPrediction;
import net.solmey.eslium.server.InventoryServer;
import net.solmey.eslium.server.LevelServer;
import net.solmey.eslium.server.PlayerServer;
import net.solmey.eslium.server.ServerGamePacketListenerImplServer;
import net.solmey.eslium.util.InteractionManager;

@Mixin(Minecraft.class)
public class MinecraftMixin {

    @Inject(method = "tick", at = @At("HEAD")) // Start of the client tick
    private void eslium$tickHEAD(CallbackInfo callback) {
        if (!Eslium.shouldWork()) return;

        LocalPlayer player = Minecraft.getInstance().player;
        PlayerServer.player = player;

        PlayerServer.saveServerAttackStrengthTicker();
        InventoryServer.saveServerInventory(player);
    }

    @Inject(method = "tick", at = @At("TAIL")) // End of the client tick, start of the server tick
    private void eslium$tickTAIL(CallbackInfo callback) {
        if (!Eslium.shouldWork()) return;

        LocalPlayer player = Minecraft.getInstance().player;
        ClientLevel clientLevel = (ClientLevel) player.level();
        PlayerServer.player = player;

        // Prepare the game to apply the predictions
        Data.mixinMode = true;
        InteractionManager.blockthread();
        InteractionManager.addAllPredictions();



        // Save the real states
        PlayerServer.saveAttackStrengthTicker();
        InventoryServer.saveRealInventory(player);

        // Restore the state that the simulated server can see
        PlayerServer.restoreServerAttackStrengthTicker();
        InventoryServer.restoreServerInventory(player);

        // Server handling packet tick or whatever I should call that
        ServerGamePacketListenerImplServer.player = player;
        synchronized (Data.sentPackets) {
            for (Packet<?> packet : Data.sentPackets) {
                if(packet instanceof ServerboundUseItemOnPacket serverboundUseItemOnPacket)
                    ServerGamePacketListenerImplServer.handleUseItemOn(serverboundUseItemOnPacket);
                else if(packet instanceof ServerboundAttackPacket serverboundAttackPacket)
                    ServerGamePacketListenerImplServer.handleAttack(serverboundAttackPacket);
                else if(packet instanceof ServerboundPickItemFromEntityPacket serverboundPickItemFromEntityPacket)
                    ServerGamePacketListenerImplServer.handlePickItemFromEntity(serverboundPickItemFromEntityPacket);
                else if(packet instanceof ServerboundPickItemFromBlockPacket serverboundPickItemFromBlockPacket)
                    ServerGamePacketListenerImplServer.handlePickItemFromBlock(serverboundPickItemFromBlockPacket);
            }
            Data.sentPackets.clear();
        }

        // Restore the real states
        PlayerServer.restoreAttackStrengthTicker();
        InventoryServer.restoreRealInventory(player);

        // Server tick
        LevelServer.tick(clientLevel);

        // End of the simulation
        InteractionManager.unblockthread();
        Data.mixinMode = false;



        // We need to keep track of the simulated packets to link them to the predictions (to detect rollbacks with packets)
        Data.extractPackets(Data.predictedPackets); // Extract all packets from predictedPackets
        InteractionManager.blockthread();
        for (var packet : Data.predictedPackets) {
            Data.predictions.add(new PacketPrediction(packet, Util.getNanos(), null, null, false));
        }
        InteractionManager.unblockthread();
        Data.predictedPackets.clear();
    }

    @Inject(method = "runTick", at = @At("HEAD")) // Each frame
    private void eslium$runTick(boolean advanceGameTime, CallbackInfo ci) {
        if (!Eslium.shouldWork()) return;

        long NSPT = Minecraft.getInstance()
            .level.tickRateManager()
            .nanosecondsPerTick();

        // Handle packets
        ClientPacketListener clientPacketListener = Minecraft.getInstance().getConnection();
        if(clientPacketListener != null) {
            Connection connection = clientPacketListener.getConnection();
            PacketListener packetListener = connection.getPacketListener();

            // Calculate the desync / delay before applying a prediction
            long delay = NSPT * Math.max(0, ConfigManager.getConfig().simulatedDesync) / 100;

            InteractionManager.blockthread();
            for (PacketPrediction packetPrediction : Data.predictions) {
                if(!packetPrediction.isHandled() &&
                    Util.getNanos() >= packetPrediction.getTimestamp() + delay
                ) {
                    Connection.genericsFtw(packetPrediction.getPacket(), packetListener); // Handle the packet
                }
            }
            InteractionManager.unblockthread();
        }

        // Timeout check
        long maxNSPT = NSPT * Math.max(0, ConfigManager.getConfig().tickTimeTolerance) / 100;
        long margin = NSPT + maxNSPT;

        InteractionManager.blockthread();
        for (PacketPrediction packetPrediction : new ArrayList<>(Data.predictions)) {

            if(Data.lastTimestampNano > packetPrediction.getTimestamp() + margin) {
                InteractionManager.rollback(packetPrediction);
            }
        }
        InteractionManager.unblockthread();
    }

    @Inject(
            method = "disconnect(Lnet/minecraft/client/gui/screens/Screen;ZZ)V",
            at = @At("HEAD")
    ) // When the client is disconnected from the server
    private void eslium$disconnect(Screen screen, boolean keepResourcePacks, boolean stopSound, CallbackInfo ci) {
        Data.sentPackets.clear();
        Data.predictedPackets.clear();
        Data.predictions.clear();
    }
}
