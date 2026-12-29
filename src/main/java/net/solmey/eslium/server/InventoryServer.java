package net.solmey.eslium.server;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class InventoryServer {

    public static List<ItemStack> serverInventory = new ArrayList<>();
    public static int serverSelectedSlot;
    private static List<ItemStack> realInventory = new ArrayList<>();
    public static int realSelectedSlot;

    public static void saveRealInventory(Player player) {
        realInventory.clear();
        for (ItemStack itemStack : player.getInventory().getNonEquipmentItems()) {
            realInventory.add(itemStack);
        }
        realSelectedSlot = player.getInventory().getSelectedSlot();
    }

    public static void restoreRealInventory(Player player) {
        for (int i = 0; i < realInventory.size(); i++) {
            player.getInventory().getNonEquipmentItems().set(i, realInventory.get(i));
        }
        player.getInventory().setSelectedSlot(realSelectedSlot);
    }

    public static void saveServerInventory(Player player) {
        serverInventory.clear();
        for (ItemStack itemStack : player.getInventory().getNonEquipmentItems()) {
            serverInventory.add(itemStack.copy());
        }
        serverSelectedSlot = player.getInventory().getSelectedSlot();
    }

    public static void restoreServerInventory(Player player) {
        for (int i = 0; i < serverInventory.size(); i++) {
            player.getInventory().getNonEquipmentItems().set(i, serverInventory.get(i));
        }
        player.getInventory().setSelectedSlot(serverSelectedSlot);
    }
}
