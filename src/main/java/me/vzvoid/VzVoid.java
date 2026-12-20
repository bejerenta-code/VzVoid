package me.vzvoid;

import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.Map;

public final class VzVoid extends JavaPlugin {

    private Stats stats;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        stats = new Stats(this);
        getServer().getPluginManager().registerEvents(new PortalListener(this), this);
        getLogger().info("VzVoid activado.");
    }

    public Stats stats() {
        return stats;
    }

    public String msg(String key) {
        return Menu.color(getConfig().getString("messages.prefix", "") + getConfig().getString("messages." + key, key));
    }

    public void sound(Player p, String key) {
        String name = getConfig().getString("sounds." + key, "");
        if (name == null || name.isEmpty()) return;
        try {
            p.playSound(p.getLocation(), Sound.valueOf(name.toUpperCase()), 1f, 1f);
        } catch (IllegalArgumentException ignored) {
        }
    }

    /** Teletransporta al warp configurado. */
    public void sendToVoid(Player p) {
        String cmd = getConfig().getString("teleport.command", "warp void {player}").replace("{player}", p.getName());
        boolean asPlayer = getConfig().getString("teleport.run-as", "CONSOLE").equalsIgnoreCase("PLAYER");
        long delay = Math.max(0, getConfig().getLong("teleport.delay-ticks", 1));
        p.sendMessage(msg("teleporting"));
        sound(p, "success");
        Bukkit.getScheduler().runTaskLater(this, () -> {
            if (!p.isOnline()) return;
            if (asPlayer) Bukkit.dispatchCommand(p, cmd);
            else Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
        }, delay);
    }

    /** Ejecuta los comandos de renacer. */
    public void doRenacer(Player p) {
        if (!stats.allOk(p)) {
            p.sendMessage(msg("renacer-not-met"));
            sound(p, "deny");
            return;
        }
        List<String> cmds = getConfig().getStringList("renacer.commands");
        for (String c : cmds) {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), c.replace("{player}", p.getName()));
        }
        p.sendMessage(msg("renacer-done"));
        sound(p, "success");
        if (getConfig().getBoolean("renacer.close-on-success", true)) p.closeInventory();
    }

    @Override
    public boolean onCommand(CommandSender s, Command c, String label, String[] a) {
        if (a.length == 0) {
            s.sendMessage(msg("usage"));
            return true;
        }
        if (a[0].equalsIgnoreCase("reload")) {
            if (!s.hasPermission("vzvoid.admin")) {
                s.sendMessage(msg("no-permission"));
                return true;
            }
            reloadConfig();
            stats.reset();
            s.sendMessage(msg("reload"));
            return true;
        }
        if (a[0].equalsIgnoreCase("menu")) {
            if (!(s instanceof Player p)) {
                s.sendMessage(getConfig().getString("messages.only-players", "Solo jugadores."));
                return true;
            }
            if (!p.hasPermission("vzvoid.menu")) {
                p.sendMessage(msg("no-permission"));
                return true;
            }
            new Menu(this).open(p);
            return true;
        }
        s.sendMessage(msg("usage"));
        return true;
    }
}
