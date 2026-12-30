package net.solmey.eslium.util;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.concurrent.locks.ReentrantLock;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.solmey.eslium.data.Data;
import net.solmey.eslium.data.PacketPrediction;

public class InteractionManager {

    private static final ReentrantLock lock = new ReentrantLock();
    // When the game interact with the world you may need to add or remove every predictions, then allow it to do whatever he wants
    // But between the time it adds or removes predictions another thread may modify the world
    // That's why ReentrantLock is here : to block the a thread until it gets the authorization to run its code

    private static boolean predictionApplied;

    public static void blockthread() {
        removeAllPredictions();
        lock.lock();
    }


    public static void unblockthread() {
        if (lock.isHeldByCurrentThread()) {
            removeAllPredictions(); // To ensure the game cannot interact with any prediction
            lock.unlock();
        }
    }

	// Remove the prediction linked to the packet and the packet itself
    public static void rollback(PacketPrediction packetPrediction) {
        boolean temp = predictionApplied;

        removeAllPredictions();
        Data.predictions.remove(packetPrediction); // If we rollback only 1 prediction, it may overwrite another prediction, so here is the fix (up and down):
        if(temp) {
            addAllPredictions();
        }
    }

    public static void addAllPredictions() {

        if(predictionApplied)
            return;

        predictionApplied = true;

        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel clientLevel = minecraft.level;

        for (PacketPrediction packetPrediction : Data.predictions) {
            if(packetPrediction.isHandled()) {

                Object prediction = packetPrediction.getPrediction();
                Object realState = packetPrediction.getRealState();

                if(packetPrediction.getPacket() instanceof ClientboundAddEntityPacket) {
                    if(prediction instanceof Entity entity) {
                        // Save real state
                        Entity realEntity = clientLevel.getEntity(entity.getId());
                        packetPrediction.setRealState(realEntity);

                        // Apply the prediction
                        clientLevel.addEntity(entity);
                        entity.removalReason = null; // entity.unsetRemoved();
                    }
                }
                else if(packetPrediction.getPacket() instanceof ClientboundRemoveEntitiesPacket) {
                    if (prediction instanceof ArrayList<?> list) {

                        ArrayList<Entity> realStateList = new ArrayList<>();

                        for (Entity entity : (ArrayList<Entity>) list) {

                            if (entity != null && !entity.isRemoved()) {
                                int entityId = entity.getId();
                                clientLevel.removeEntity(entityId, Entity.RemovalReason.DISCARDED);
                                realStateList.add(entity);
                            }
                        }

                        packetPrediction.setRealState(realStateList);
                    }
                }
                else if(packetPrediction.getPacket() instanceof ClientboundSetHeldSlotPacket) {
                    if (prediction instanceof Integer slot) {

                        Minecraft mc = Minecraft.getInstance();
                        Player player = mc.player;
                        if(player == null)
                            return;
                        Inventory inventory = player.getInventory();
                        int realSlot = inventory.getSelectedSlot();

                        inventory.setSelectedSlot(slot);
                        packetPrediction.setRealState(realSlot);

                    }
                }
            }
        }
    }

    // Remove all predictions from the client game
    public static void removeAllPredictions() {

        if(!predictionApplied)
            return;

        predictionApplied = false;

        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel clientLevel = minecraft.level;

        for (int i = Data.predictions.size() - 1; i >= 0; i--) {
            PacketPrediction packetPrediction = Data.predictions.get(i);

            if(packetPrediction.isHandled()) {

                Object prediction = packetPrediction.getPrediction();
                Object realState = packetPrediction.getRealState();

                if(packetPrediction.getPacket() instanceof ClientboundAddEntityPacket) {
                    // Remove the prediction
                    if(prediction instanceof Entity entity) {
                        entity.remove(Entity.RemovalReason.DISCARDED);
                    }

                    // Apply and clear the realState
                    if(realState instanceof Entity realEntity) {
                        clientLevel.addEntity(realEntity);
                        realEntity.removalReason = null;

                        packetPrediction.setRealState(null);
                    }
                }
                else if(packetPrediction.getPacket() instanceof ClientboundRemoveEntitiesPacket) {
                    if (realState instanceof ArrayList<?> list) {

                        for (Entity entity : (ArrayList<Entity>) list) {
                            clientLevel.addEntity(entity);
                            entity.removalReason = null;
                        }

                        packetPrediction.setRealState(null);
                    }
                }
                else if(packetPrediction.getPacket() instanceof ClientboundSetHeldSlotPacket) {
                    if (realState instanceof Integer realSlot) {

                        Minecraft mc = Minecraft.getInstance();
                        Player player = mc.player;
                        if(player == null)
                            return;
                        Inventory inventory = player.getInventory();

                        inventory.setSelectedSlot(realSlot);

                        packetPrediction.setRealState(null);
                    }
                }
            }
        }
    }

    public static void cancelSlotPredictions() {

        blockthread();
        Iterator<PacketPrediction> iterator = Data.predictions.iterator();
        while (iterator.hasNext()) {
            PacketPrediction packetPrediction = iterator.next();
            if (packetPrediction.isHandled()) {
                if(packetPrediction.getPacket() instanceof ClientboundSetHeldSlotPacket) {
                    iterator.remove();
                }
            }
        }
        unblockthread();
    }
}
