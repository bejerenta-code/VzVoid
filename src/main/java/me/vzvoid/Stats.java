package me.vzvoid;

import org.bukkit.Bukkit;
import org.bukkit.Statistic;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;

import java.lang.reflect.Method;
import java.util.Locale;

/** Obtiene dinero, kills, horas y renacer del jugador (Vault / PlaceholderAPI / estadisticas). */
public final class Stats {

    private final VzVoid plugin;
    private Object economy;
    private Method getBalance;
    private boolean vaultTried;
    private Method papiSet;
    private boolean papiTried;
    private Statistic playStat;

    public Stats(VzVoid plugin) {
        this.plugin = plugin;
        for (String n : new String[]{"PLAY_TIME", "PLAY_ONE_MINUTE"}) {
            try {
                playStat = Statistic.valueOf(n);
                break;
            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    public void reset() {
        vaultTried = false;
        economy = null;
        papiTried = false;
        papiSet = null;
    }

    // ---------------- valores ----------------

    public double money(Player p) {
        String ph = plugin.getConfig().getString("requirements.money.placeholder", "");
        if (!ph.isEmpty()) return parse(papi(p, ph));
        initVault();
        if (economy == null) return 0;
        try {
            return ((Number) getBalance.invoke(economy, p)).doubleValue();
        } catch (Exception e) {
            return 0;
        }
    }

    public int kills(Player p) {
        String ph = plugin.getConfig().getString("requirements.kills.placeholder", "");
        if (!ph.isEmpty()) return (int) parse(papi(p, ph));
        try {
            return p.getStatistic(Statistic.PLAYER_KILLS);
        } catch (Exception e) {
            return 0;
        }
    }

    public double hours(Player p) {
        String ph = plugin.getConfig().getString("requirements.hours.placeholder", "");
        if (!ph.isEmpty()) {
            double v = parse(papi(p, ph));
            String unit = plugin.getConfig().getString("requirements.hours.placeholder-unit", "HOURS")
                    .toUpperCase(Locale.ROOT);
            switch (unit) {
                case "TICKS": return v / 20.0 / 3600.0;
                case "SECONDS": return v / 3600.0;
                case "MINUTES": return v / 60.0;
                default: return v;
            }
        }
        if (playStat == null) return 0;
        try {
            return p.getStatistic(playStat) / 20.0 / 3600.0;
        } catch (Exception e) {
            return 0;
        }
    }

    public int renacer(Player p) {
        String ph = plugin.getConfig().getString("renacer.placeholder", "");
        if (ph.isEmpty()) return 0;
        return (int) parse(papi(p, ph));
    }

    // ---------------- requisitos ----------------

    public boolean moneyOk(Player p) {
        return !plugin.getConfig().getBoolean("requirements.money.enabled", true)
                || money(p) >= plugin.getConfig().getDouble("requirements.money.amount");
    }

    public boolean killsOk(Player p) {
        return !plugin.getConfig().getBoolean("requirements.kills.enabled", true)
                || kills(p) >= plugin.getConfig().getInt("requirements.kills.amount");
    }

    public boolean hoursOk(Player p) {
        return !plugin.getConfig().getBoolean("requirements.hours.enabled", true)
                || hours(p) >= plugin.getConfig().getDouble("requirements.hours.amount");
    }

    public boolean renacerOk(Player p) {
        return renacer(p) >= plugin.getConfig().getInt("renacer.eye-required", 2);
    }

    /** Cumple todos los requisitos para entrar / renacer. */
    public boolean allOk(Player p) {
        boolean ok = moneyOk(p) && killsOk(p) && hoursOk(p);
        if (ok && plugin.getConfig().getBoolean("renacer.require-to-enter", false)) ok = renacerOk(p);
        return ok;
    }

    // ---------------- utilidades ----------------

    private void initVault() {
        if (vaultTried) return;
        vaultTried = true;
        try {
            if (Bukkit.getPluginManager().getPlugin("Vault") == null) return;
            Class<?> eco = Class.forName("net.milkbowl.vault.economy.Economy");
            @SuppressWarnings({"unchecked", "rawtypes"})
            RegisteredServiceProvider<?> rsp = Bukkit.getServicesManager().getRegistration((Class) eco);
            if (rsp == null) return;
            economy = rsp.getProvider();
            getBalance = eco.getMethod("getBalance", org.bukkit.OfflinePlayer.class);
        } catch (Exception e) {
            economy = null;
        }
    }

    private String papi(Player p, String text) {
        if (!papiTried) {
            papiTried = true;
            try {
                if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
                    papiSet = Class.forName("me.clip.placeholderapi.PlaceholderAPI")
                            .getMethod("setPlaceholders", org.bukkit.OfflinePlayer.class, String.class);
                }
            } catch (Exception e) {
                papiSet = null;
            }
        }
        if (papiSet == null) return text;
        try {
            return (String) papiSet.invoke(null, p, text);
        } catch (Exception e) {
            return text;
        }
    }

    /** Convierte "2.81K", "1,500", "250k", "1.2M" a numero. */
    static double parse(String s) {
        if (s == null) return 0;
        s = org.bukkit.ChatColor.stripColor(s).trim().toLowerCase(Locale.ROOT).replace(",", "");
        if (s.isEmpty()) return 0;
        double mult = 1;
        char last = s.charAt(s.length() - 1);
        if (last == 'k') mult = 1_000d;
        else if (last == 'm') mult = 1_000_000d;
        else if (last == 'b') mult = 1_000_000_000d;
        if (mult != 1) s = s.substring(0, s.length() - 1);
        try {
            return Double.parseDouble(s.replaceAll("[^0-9.\\-]", "")) * mult;
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** 250000 -> 250K, 2810 -> 2.81K */
    static String compact(double v) {
        String suffix = "";
        double d = v;
        if (v >= 1_000_000_000d) { d = v / 1_000_000_000d; suffix = "B"; }
        else if (v >= 1_000_000d) { d = v / 1_000_000d; suffix = "M"; }
        else if (v >= 1_000d) { d = v / 1_000d; suffix = "K"; }
        String n = String.format(Locale.US, "%.2f", d);
        if (n.contains(".")) n = n.replaceAll("0+$", "").replaceAll("\\.$", "");
        return n + suffix;
    }

    static String oneDecimal(double v) {
        String n = String.format(Locale.US, "%.1f", v);
        return n.endsWith(".0") ? n.substring(0, n.length() - 2) : n;
    }
}
