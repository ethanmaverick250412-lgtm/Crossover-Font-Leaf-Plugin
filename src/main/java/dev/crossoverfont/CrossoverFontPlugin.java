package dev.crossoverfont;

import com.github.retrooper.packetevents.PacketEvents;
import io.github.retrooper.packetevents.factory.spigot.SpigotPacketEventsBuilder;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class CrossoverFontPlugin extends JavaPlugin implements Listener {

    private static final FontStyle[] FONTS = FontStyle.values();
    private static final String PREVIEW = "Diamond Sword 123";

    private final Map<UUID, FontStyle> fonts = new ConcurrentHashMap<>();
    private final Set<UUID> creativePlayers = ConcurrentHashMap.newKeySet();
    private final Set<UUID> rawWindowPlayers = ConcurrentHashMap.newKeySet();

    private ItemFontPacketListener packetListener;

    @Override
    public void onLoad() {
        PacketEvents.setAPI(SpigotPacketEventsBuilder.build(this));

        PacketEvents.getAPI().getSettings()
            .checkForUpdates(false)
            .bStats(false)
            .reEncodeByDefault(false);

        PacketEvents.getAPI().load();
    }

    @Override
    public void onEnable() {
        saveDefaultConfig();
        loadFonts();

        PacketEvents.getAPI().init();

        packetListener = new ItemFontPacketListener(this);
        PacketEvents.getAPI().getEventManager().registerListener(packetListener);

        getServer().getPluginManager().registerEvents(this, this);

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getGameMode() == GameMode.CREATIVE) {
                creativePlayers.add(player.getUniqueId());
            }
        }

        getLogger().info("Crossover Font has been enabled!");
    }

    @Override
    public void onDisable() {
        if (PacketEvents.getAPI() != null) {
            if (packetListener != null) {
                PacketEvents.getAPI().getEventManager().unregisterListener(packetListener);
            }
            PacketEvents.getAPI().terminate();
        }

        creativePlayers.clear();
        rawWindowPlayers.clear();
    }

    private void loadFonts() {
        fonts.clear();

        ConfigurationSection section = getConfig().getConfigurationSection("players");
        if (section == null) return;

        for (String key : section.getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(key);
                fonts.put(uuid, FontStyle.fromName(section.getString(key)));
            } catch (IllegalArgumentException ignored) {
                getLogger().warning("Ignoring invalid UUID in config: " + key);
            }
        }
    }

    public FontStyle getFont(UUID uuid) {
        return fonts.getOrDefault(uuid, FontStyle.VANILLA);
    }

    public boolean isTransformSuppressed(UUID uuid) {
        return creativePlayers.contains(uuid) || rawWindowPlayers.contains(uuid);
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

        Inventory inventory = Bukkit.createInventory(holder, 27, "§8Crossover Font");
        holder.setInventory(inventory);

        FontStyle selected = getFont(player.getUniqueId());

        for (int i = 0; i < FONTS.length; i++) {
            FontStyle font = FONTS[i];
            boolean isSelected = font == selected;

            ItemStack item = new ItemStack(isSelected ? Material.LIME_DYE : Material.PAPER);
            ItemMeta meta = item.getItemMeta();

            if (meta != null) {
                String preview = FontTextTransformer.transform(PREVIEW, font);

                meta.setDisplayName(
                    (isSelected ? "§a✓ " : "§d") + font.getDisplayName()
                );

                meta.setLore(java.util.List.of(
                    "§7Preview:",
                    "§f" + preview,
                    "",
                    isSelected ? "§aCurrently selected" : "§eClick to select"
                ));

                item.setItemMeta(meta);
            }

            inventory.setItem(10 + i, item);
        }

        player.openInventory(inventory);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof FontMenuHolder)) return;

        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (event.getClickedInventory() != event.getInventory()) return;

        int slot = event.getRawSlot();
        if (slot < 10 || slot >= 10 + FONTS.length) return;

        FontStyle selectedFont = FONTS[slot - 10];
        UUID uuid = player.getUniqueId();

        fonts.put(uuid, selectedFont);
        getConfig().set("players." + uuid, selectedFont.getDisplayName());
        saveConfig();

        player.sendMessage(
            "§dCrossover Font §8» §fSelected: §d" + selectedFont.getDisplayName()
        );

        player.closeInventory();
        refreshInventoryLater(player);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInventoryOpen(InventoryOpenEvent event) {
        Inventory inventory = event.getInventory();

        if (inventory.getType() == InventoryType.ANVIL
                || inventory.getHolder() instanceof FontMenuHolder) {
            rawWindowPlayers.add(event.getPlayer().getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInventoryClose(InventoryCloseEvent event) {
        if (rawWindowPlayers.remove(event.getPlayer().getUniqueId())
                && event.getPlayer() instanceof Player player) {
            refreshInventoryLater(player);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onGameModeChange(PlayerGameModeChangeEvent event) {
        Player player = event.getPlayer();

        if (event.getNewGameMode() == GameMode.CREATIVE) {
            creativePlayers.add(player.getUniqueId());
        } else {
            creativePlayers.remove(player.getUniqueId());
        }

        refreshInventoryLater(player);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        if (player.getGameMode() == GameMode.CREATIVE) {
            creativePlayers.add(player.getUniqueId());
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        creativePlayers.remove(uuid);
        rawWindowPlayers.remove(uuid);
    }

    private void refreshInventoryLater(Player player) {
        Bukkit.getScheduler().runTask(this, () -> {
            if (player.isOnline()) {
                player.updateInventory();
            }
        });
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
