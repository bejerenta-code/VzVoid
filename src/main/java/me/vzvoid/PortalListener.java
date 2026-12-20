package me.vzvoid;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class PortalListener implements Listener {

    private final VzVoid plugin;
    private final Map<UUID, Long> cooldown = new HashMap<>();

    public PortalListener(VzVoid plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent e) {
        Location to = e.getTo();
        Location from = e.getFrom();
        if (to == null) return;
        if (from.getBlockX() == to.getBlockX() && from.getBlockY() == to.getBlockY()
                && from.getBlockZ() == to.getBlockZ()) return;

        Player p = e.getPlayer();
        if (!inPortal(to)) return;

        long now = System.currentTimeMillis();
        long cd = plugin.getConfig().getLong("portal.cooldown-seconds", 3) * 1000L;
        Long last = cooldown.get(p.getUniqueId());
        if (last != null && now - last < cd) return;
        cooldown.put(p.getUniqueId(), now);

        if (p.hasPermission("vzvoid.bypass") || plugin.stats().allOk(p)) {
            plugin.sendToVoid(p);
            return;
        }

        // No cumple: empujar hacia atras y abrir panel
        double kb = plugin.getConfig().getDouble("portal.knockback", 0.6);
        if (kb > 0) {
            Vector v = from.toVector().subtract(to.toVector()).setY(0);
            if (v.lengthSquared() > 0) {
                p.setVelocity(v.normalize().multiply(kb).setY(0.2));
            }
        }
        p.sendMessage(plugin.msg("not-met"));
        plugin.sound(p, "deny");
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (p.isOnline()) {
                plugin.sound(p, "open");
                new Menu(plugin).open(p);
            }
        });
    }

    /** Evita que el portal te lleve al Nether real. */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPortal(PlayerPortalEvent e) {
        if (!plugin.getConfig().getBoolean("portal.block-vanilla-teleport", true)) return;
        if (e.getCause() != PlayerTeleportEvent.TeleportCause.NETHER_PORTAL) return;
        if (!inArea(e.getFrom())) return;
        e.setCancelled(true);
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getInventory().getHolder() instanceof Menu menu)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (e.getClickedInventory() == null || e.getClickedInventory() != e.getInventory()) return;
        int slot = e.getSlot();
        if (slot == menu.slotRenacer()) {
            plugin.doRenacer(p);
        } else if (slot == menu.slotClose()
                && plugin.getConfig().getBoolean("menu.close.enabled", true)) {
            p.closeInventory();
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getInventory().getHolder() instanceof Menu) e.setCancelled(true);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        cooldown.remove(e.getPlayer().getUniqueId());
    }

    // ---------------- deteccion ----------------

    private boolean inPortal(Location l) {
        Block feet = l.getBlock();
        boolean touching = feet.getType() == Material.NETHER_PORTAL
                || feet.getRelative(0, 1, 0).getType() == Material.NETHER_PORTAL;
        return touching && inArea(l);
    }

    private boolean inArea(Location l) {
        var cfg = plugin.getConfig();
        List<String> worlds = cfg.getStringList("portal.worlds");
        if (!worlds.isEmpty() && (l.getWorld() == null || !worlds.contains(l.getWorld().getName()))) return false;
        if (cfg.getBoolean("portal.region.enabled", false)) {
            if (l.getWorld() == null || !l.getWorld().getName().equals(cfg.getString("portal.region.world"))) return false;
            int x1 = cfg.getInt("portal.region.min.x"), y1 = cfg.getInt("portal.region.min.y"), z1 = cfg.getInt("portal.region.min.z");
            int x2 = cfg.getInt("portal.region.max.x"), y2 = cfg.getInt("portal.region.max.y"), z2 = cfg.getInt("portal.region.max.z");
            int bx = l.getBlockX(), by = l.getBlockY(), bz = l.getBlockZ();
            return bx >= Math.min(x1, x2) && bx <= Math.max(x1, x2)
                    && by >= Math.min(y1, y2) && by <= Math.max(y1, y2)
                    && bz >= Math.min(z1, z2) && bz <= Math.max(z1, z2);
        }
        return true;
    }
}
