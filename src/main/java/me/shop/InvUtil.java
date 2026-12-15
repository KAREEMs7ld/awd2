package me.shop;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class InvUtil {

    private InvUtil() {}

    /** True if 'amount' of this item fits in the player's main inventory (free slots + room in similar stacks). */
    public static boolean canFit(Player player, ItemStack sample, int amount) {
        int max = sample.getMaxStackSize();
        int room = 0;
        for (ItemStack s : player.getInventory().getStorageContents()) {
            if (s == null || s.getType().isAir()) room += max;
            else if (s.isSimilar(sample)) room += Math.max(0, max - s.getAmount());
            if (room >= amount) return true;
        }
        return room >= amount;
    }
}
