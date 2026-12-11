
package dev.crossoverfont;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.UUID;

public final class CrossoverFontPlugin extends JavaPlugin implements Listener {

    private static final String[] FONTS = {
        "Vanilla",
        "Ranked",
        "Royal",
        "Inferno",
        "Frostbite",
        "Runic",
        "Cyber",
        "Gothic"
    };

    @Override
    public void onEnable() {
        saveDefaultConfig();
        getServer().getPluginManager().registerEvents(this, this);

        getLogger().info("Crossover Font has been enabled!");
    }

    @Override
    public boolean onCommand(
        CommandSender sender,
        Command command,
        String label,
        String[] args
    ) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can use this command.");
            return true;
        }

        if (command.getName().equalsIgnoreCase("font")) {
            openFontMenu(player);
            return true;
        }

        return false;
    }

    private void openFontMenu(Player player) {
        FontMenuHolder holder = new FontMenuHolder();

        Inventory inventory = Bukkit.createInventory(
            holder,
            27,
            "§8Crossover Font"
        );

        holder.setInventory(inventory);

        UUID uuid = player.getUniqueId();
        String selected = getConfig().getString(
            "players." + uuid,
            "Vanilla"
        );

        for (int i = 0; i < FONTS.length; i++) {
            String font = FONTS[i];

            Material material = font.equals(selected)
                ? Material.LIME_DYE
                : Material.PAPER;

            ItemStack item = new ItemStack(material);
            ItemMeta meta = item.getItemMeta();

            if (meta != null) {
                meta.setDisplayName(
                    (font.equals(selected) ? "§a✓ " : "§d")
                        + font
                );

                item.setItemMeta(meta);
            }

            inventory.setItem(10 + i, item);
        }

        player.openInventory(inventory);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder()
                instanceof FontMenuHolder)) {
            return;
        }

        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        int slot = event.getRawSlot();

        if (slot < 10 || slot > 17) {
            return;
        }

        String selectedFont = FONTS[slot - 10];

        getConfig().set(
            "players." + player.getUniqueId(),
            selectedFont
        );

        saveConfig();

        player.sendMessage(
            "§dCrossover Font §8» §fSelected: §d" + selectedFont
        );

        player.closeInventory();
    }

    private static class FontMenuHolder implements InventoryHolder {

        private Inventory inventory;

        public void setInventory(Inventory inventory) {
            this.inventory = inventory;
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }
}
