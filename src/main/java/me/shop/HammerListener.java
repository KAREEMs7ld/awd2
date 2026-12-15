package me.shop;

import org.bukkit.GameMode;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.TileState;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.RayTraceResult;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Tools with the "hammer" mark (Crystal Axe / Pickaxe) break a 3x3 area facing the side you mine. */
public class HammerListener implements Listener {

    private final Set<UUID> working = new HashSet<>();

    private static boolean isHammer(ItemStack item) {
        return item != null && item.hasItemMeta()
                && item.getItemMeta().getPersistentDataContainer().has(ShopItem.HAMMER, PersistentDataType.BYTE);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        Player p = e.getPlayer();
        if (working.contains(p.getUniqueId())) return;   // the extra blocks we break ourselves
        ItemStack tool = p.getInventory().getItemInMainHand();
        if (!isHammer(tool) || ExpiryManager.expired(tool) || p.isSneaking()) return;   // sneak = normal 1x1

        RayTraceResult ray = p.rayTraceBlocks(7);
        if (ray == null || ray.getHitBlockFace() == null) return;
        BlockFace face = ray.getHitBlockFace();
        Block center = e.getBlock();

        working.add(p.getUniqueId());
        try {
            for (int a = -1; a <= 1; a++) {
                for (int b = -1; b <= 1; b++) {
                    if (a == 0 && b == 0) continue;
                    Block target = switch (face) {
                        case UP, DOWN -> center.getRelative(a, 0, b);
                        case NORTH, SOUTH -> center.getRelative(a, b, 0);
                        default -> center.getRelative(0, b, a);
                    };
                    if (!canBreak(target, tool)) continue;
                    BlockBreakEvent extra = new BlockBreakEvent(target, p);   // lets protection plugins say no
                    if (!extra.callEvent()) continue;
                    if (p.getGameMode() == GameMode.CREATIVE) target.setType(org.bukkit.Material.AIR);
                    else {
                        target.breakNaturally(tool, true);
                        tool.damage(1, p);
                    }
                    if (tool.getAmount() <= 0) return;   // the tool broke
                }
            }
        } finally {
            working.remove(p.getUniqueId());
        }
    }

    /** Only blocks this tool is meant for (stone for the pickaxe, wood for the axe), never chests/spawners/bedrock. */
    private boolean canBreak(Block b, ItemStack tool) {
        if (b.isEmpty() || b.isLiquid() || b.getType().getHardness() < 0) return false;
        if (b.getState() instanceof TileState) return false;
        return b.isPreferredTool(tool);
    }
}
