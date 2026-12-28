package net.solmey.eslium.handler;

import java.util.ArrayList;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import net.solmey.eslium.data.Data;
import net.solmey.eslium.data.PacketPrediction;
import net.solmey.eslium.util.InteractionManager;

public class PacketHandler {

    public static void head(Packet<?> packet) {
        if (!Minecraft.getInstance().isSameThread())
            return;

        InteractionManager.blockthread();

        PacketPrediction packetPrediction = Data.predictions.stream()
            .filter(prediction -> prediction.getPacket().equals(packet) && !prediction.isHandled())
            .findFirst()
            .orElse(null);

        // If the packet is simulated
        if(packetPrediction != null) {

            // Assign the real state before it gets potentially overwritten by the packet
            if(packet instanceof ClientboundAddEntityPacket rPacket) {
                Minecraft mc = Minecraft.getInstance();
                ClientLevel clientLevel = mc.level;

                Entity entity = clientLevel.getEntity(rPacket.getId());

                packetPrediction.setRealState(entity);
            }
            else if (packet instanceof ClientboundRemoveEntitiesPacket rPacket) {
                Minecraft mc = Minecraft.getInstance();
                ClientLevel clientLevel = mc.level;

                ArrayList<Entity> list = new ArrayList<>();

                rPacket.entityIds().forEach(entityId -> {
                    Entity entity = clientLevel.getEntity(entityId);
                    if (entity != null && !entity.isRemoved()) {
                        list.add(entity);
                    }
                });

                packetPrediction.setPrediction(list);
                packetPrediction.setRealState(list);
            }
            else if (packet instanceof ClientboundSetHeldSlotPacket rPacket) {
                Minecraft mc = Minecraft.getInstance();
                Player player = mc.player;

                if(player == null)
                    return;

                int slot = player.getInventory().getSelectedSlot();

                packetPrediction.setPrediction(rPacket.slot());
                packetPrediction.setRealState(slot);
            }

            InteractionManager.addAllPredictions();
        }
    }

    public static void tail(Packet<?> packet) {
        if (!Minecraft.getInstance().isSameThread())
            return;

        PacketPrediction packetPrediction = Data.predictions.stream()
            .filter(prediction -> prediction.getPacket().equals(packet) && !prediction.isHandled())
            .findFirst()
            .orElse(null);

        // If the packet is simulated
        if(packetPrediction != null) {
            if(packet instanceof ClientboundAddEntityPacket rPacket) {
                Minecraft mc = Minecraft.getInstance();
                ClientLevel clientLevel = mc.level;
                Entity entity = clientLevel.getEntity(rPacket.getId());
                packetPrediction.setPrediction(entity);  // Assign the predicted packet behavior to the PacketPrediction object
            }

            packetPrediction.setHandled(true);
        }
        else {
            PacketPrediction matchingPrediction = null;

            // Try to find a matching prediction
            for (PacketPrediction prediction : Data.predictions) {
                if (
                    packet                  instanceof ClientboundAddEntityPacket rPacket &&
                    prediction.getPacket()  instanceof ClientboundAddEntityPacket pPacket &&

                    rPacket.getType().equals(pPacket.getType()) &&
                    rPacket.getX() == pPacket.getX() &&
                    rPacket.getY() == pPacket.getY() &&
                    rPacket.getZ() == pPacket.getZ() &&
                    rPacket.getXRot() == pPacket.getXRot() &&
                    rPacket.getYRot() == pPacket.getYRot() &&
                    rPacket.getYHeadRot() == pPacket.getYHeadRot()
                ) {
                    // Keep some predicted state / data to avoid any visual issue
                    Minecraft mc = Minecraft.getInstance();
                    ClientLevel clientLevel = mc.level;
                    Entity entity = clientLevel.getEntity(rPacket.getId());
                    if(
                        prediction.getPrediction()  instanceof EndCrystal realEntity &&
                        entity                      instanceof EndCrystal endCrystal
                    ) {
                        endCrystal.time = realEntity.time;
                    }

                    matchingPrediction = prediction;
                    break;
                }

                else if (
                    packet                  instanceof ClientboundRemoveEntitiesPacket rPacket &&
                    prediction.getPacket()  instanceof ClientboundRemoveEntitiesPacket pPacket
                ) {
                    if(
                        rPacket.entityIds().equals( pPacket.entityIds() )
                    ) {
                        matchingPrediction = prediction;
                        break;
                    }
                }

                else if (
                    packet                  instanceof ClientboundSetHeldSlotPacket rPacket &&
                    prediction.getPacket()  instanceof ClientboundSetHeldSlotPacket pPacket
                ) {
                    if(
                        rPacket.slot() == pPacket.slot()
                    ) {
                        matchingPrediction = prediction;
                        break;
                    }
                }
            }

            if(matchingPrediction != null) {
                InteractionManager.rollback(matchingPrediction);
            }
        }

        InteractionManager.unblockthread();
    }
}
