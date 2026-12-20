package me.vzvoid;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Construye el panel de requisitos. */
public final class Menu implements InventoryHolder {

    private final VzVoid plugin;
    private Inventory inv;

    public Menu(VzVoid plugin) {
        this.plugin = plugin;
    }

    @Override
    public Inventory getInventory() {
        return inv;
    }

    public void open(Player p) {
        var cfg = plugin.getConfig();
        int rows = Math.max(1, Math.min(6, cfg.getInt("menu.rows", 6)));
        inv = Bukkit.createInventory(this, rows * 9, color(cfg.getString("menu.title", "&5Void")));
        Map<String, String> ph = placeholders(p);

        // borde y relleno
        ItemStack border = simple(cfg.getConfigurationSection("menu.border"), Material.GRAY_STAINED_GLASS_PANE);
        ItemStack filler = simple(cfg.getConfigurationSection("menu.filler"), Material.BROWN_STAINED_GLASS_PANE);
        int fr = cfg.getInt("menu.filler.from-row", 1), tr = cfg.getInt("menu.filler.to-row", 3);
        int fc = cfg.getInt("menu.filler.from-col", 1), tc = cfg.getInt("menu.filler.to-col", 7);
        for (int i = 0; i < inv.getSize(); i++) {
            int r = i / 9, c = i % 9;
            boolean inner = r >= fr && r <= tr && c >= fc && c <= tc;
            inv.setItem(i, inner ? filler.clone() : border.clone());
        }

        // faro: progreso
        set("menu.progress", ph, null);

        // flecha: renacer
        Map<String, String> ph2 = new HashMap<>(ph);
        boolean ok = plugin.stats().allOk(p);
        ph2.put("{click_line}", color(cfg.getString(ok ? "menu.renacer-item.click-ok" : "menu.renacer-item.click-fail", "")));
        set("menu.renacer-item", ph2, null);

        // ojo de ender
        boolean eyeOk = plugin.stats().renacerOk(p);
        String key = eyeOk ? "ok" : "fail";
        ConfigurationSection eye = cfg.getConfigurationSection("menu.eye");
        if (eye != null) {
            ItemStack it = build(Material.matchMaterial(eye.getString("material", "ENDER_EYE")),
                    eye.getString("name-" + key, ""), eye.getStringList("lore-" + key), ph);
            setSlot(eye.getInt("slot", 23), it);
        }

        // cerrar
        if (cfg.getBoolean("menu.close.enabled", true)) set("menu.close", ph, null);

        p.openInventory(inv);
    }

    public int slotProgress() { return plugin.getConfig().getInt("menu.progress.slot", 19); }
    public int slotRenacer() { return plugin.getConfig().getInt("menu.renacer-item.slot", 31); }
    public int slotEye() { return plugin.getConfig().getInt("menu.eye.slot", 23); }
    public int slotClose() { return plugin.getConfig().getInt("menu.close.slot", 53); }

    // ---------------- helpers ----------------

    private void set(String path, Map<String, String> ph, Material def) {
        ConfigurationSection s = plugin.getConfig().getConfigurationSection(path);
        if (s == null) return;
        Material m = Material.matchMaterial(s.getString("material", "STONE"));
        ItemStack it = build(m, s.getString("name", ""), s.getStringList("lore"), ph);
        setSlot(s.getInt("slot", 0), it);
    }

    private void setSlot(int slot, ItemStack it) {
        if (slot >= 0 && slot < inv.getSize()) inv.setItem(slot, it);
    }

    private ItemStack simple(ConfigurationSection s, Material def) {
        Material m = def;
        String name = " ";
        if (s != null) {
            Material mm = Material.matchMaterial(s.getString("material", def.name()));
            if (mm != null) m = mm;
            name = s.getString("name", " ");
        }
        return build(m, name, new ArrayList<>(), new HashMap<>());
    }

    private ItemStack build(Material m, String name, List<String> lore, Map<String, String> ph) {
        ItemStack it = new ItemStack(m == null ? Material.STONE : m);
        ItemMeta meta = it.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(color(replace(name, ph)));
            List<String> l = new ArrayList<>();
            for (String line : lore) l.add(color(replace(line, ph)));
            if (!l.isEmpty()) meta.setLore(l);
            it.setItemMeta(meta);
        }
        return it;
    }

    static String replace(String s, Map<String, String> ph) {
        for (Map.Entry<String, String> e : ph.entrySet()) s = s.replace(e.getKey(), e.getValue());
        return s;
    }

    static String color(String s) {
        return ChatColor.translateAlternateColorCodes('&', s == null ? "" : s);
    }

    /** Placeholders generales para un jugador. */
    public Map<String, String> placeholders(Player p) {
        var cfg = plugin.getConfig();
        Stats st = plugin.stats();
        Map<String, String> ph = new HashMap<>();
        ph.put("{player}", p.getName());
        ph.put("{money}", Stats.compact(st.money(p)));
        ph.put("{kills}", String.valueOf(st.kills(p)));
        ph.put("{hours}", Stats.oneDecimal(st.hours(p)));
        ph.put("{renacer}", String.valueOf(st.renacer(p)));
        ph.put("{req_money}", Stats.compact(cfg.getDouble("requirements.money.amount")));
        ph.put("{req_kills}", String.valueOf(cfg.getInt("requirements.kills.amount")));
        ph.put("{req_hours}", Stats.oneDecimal(cfg.getDouble("requirements.hours.amount")));
        ph.put("{req_renacer}", String.valueOf(cfg.getInt("renacer.eye-required", 2)));
        ph.put("{money_line}", line(p, "money", st.moneyOk(p), ph));
        ph.put("{kills_line}", line(p, "kills", st.killsOk(p), ph));
        ph.put("{hours_line}", line(p, "hours", st.hoursOk(p), ph));
        return ph;
    }

    private String line(Player p, String key, boolean ok, Map<String, String> ph) {
        var cfg = plugin.getConfig();
        String text = replace(cfg.getString("lines." + key, key), ph);
        String fmt = cfg.getString(ok ? "format.ok" : "format.fail", "{text}");
        return fmt.replace("{text}", text);
    }
}
