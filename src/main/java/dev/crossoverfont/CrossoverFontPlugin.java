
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
        Inventory inventory = Bukkit.createInventory(holder, 45, "§0✦ §5Crossover Font §0✦");
        holder.setInventory(inventory);

        // Subtle frame: dark glass with a few purple accents.
        ItemStack frame = menuItem(Material.BLACK_STAINED_GLASS_PANE, "§0 ", java.util.List.of());
        ItemStack accent = menuItem(Material.PURPLE_STAINED_GLASS_PANE, "§5 ", java.util.List.of());

        for (int slot = 0; slot < 45; slot++) {
            if (slot < 9 || slot >= 36 || slot % 9 == 0 || slot % 9 == 8) {
                inventory.setItem(slot, frame);
            }
        }

        for (int slot : new int[]{4, 13, 31, 40}) {
            inventory.setItem(slot, accent);
        }

        FontStyle selected = getFont(player.getUniqueId());

        inventory.setItem(4, menuItem(
            Material.NETHER_STAR,
            "§d§lCROSSOVER FONT",
            java.util.List.of(
                "§7Choose the name style shown on your items.",
                "§8Cosmetic only • No gameplay changes"
            )
        ));

        int[] slots = {10, 11, 12, 14, 15, 16, 22, 24};

        for (int i = 0; i < FONTS.length; i++) {
            FontStyle font = FONTS[i];
            boolean isSelected = font == selected;
            String preview = FontTextTransformer.transform(PREVIEW, font);

            ItemStack item = menuItem(
                iconFor(font),
                (isSelected ? "§d§l✓ " : "§f§l") + font.getDisplayName(),
                java.util.List.of(
                    "§8STYLE PREVIEW",
                    "§f" + preview,
                    "",
                    isSelected
                        ? "§d§lSELECTED"
                        : "§7Click to apply this style"
                )
            );

            if (isSelected) {
                ItemMeta meta = item.getItemMeta();

                if (meta != null) {
                    meta.addEnchant(
                        org.bukkit.enchantments.Enchantment.UNBREAKING,
                        1,
                        true
                    );
                    meta.addItemFlags(
                        org.bukkit.inventory.ItemFlag.HIDE_ENCHANTS
                    );
                    item.setItemMeta(meta);
                }
            }

            inventory.setItem(slots[i], item);
            holder.fontSlots.put(slots[i], font);
        }

        inventory.setItem(31, menuItem(
            Material.WRITABLE_BOOK,
            "§d§lYOUR CURRENT STYLE",
            java.util.List.of(
                "§7Selected: §f" + selected.getDisplayName(),
                "§7Preview: §f" +
                    FontTextTransformer.transform(PREVIEW, selected)
            )
        ));

        inventory.setItem(40, menuItem(
            Material.BARRIER,
            "§cClose",
            java.util.List.of("§7Close this menu")
        ));

        player.openInventory(inventory);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof FontMenuHolder)) return;

        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (event.getClickedInventory() != event.getInventory()) return;

        int slot = event.getRawSlot();

        if (slot == 40) {
            player.closeInventory();
            return;
        }

        FontStyle selectedFont =
            ((FontMenuHolder) event.getInventory().getHolder())
                .fontSlots.get(slot);

        if (selectedFont == null) return;

        UUID uuid = player.getUniqueId();

        fonts.put(uuid, selectedFont);
        getConfig().set(
            "players." + uuid,
            selectedFont.getDisplayName()
        );
        saveConfig();

        player.sendMessage(
            "§dCrossover Font §8» §fSelected: §d" +
                selectedFont.getDisplayName()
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

    private ItemStack menuItem(
        Material material,
        String name,
        java.util.List<String> lore
    ) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();

        if (meta != null) {
            meta.setDisplayName(name);
            meta.setLore(lore);
            item.setItemMeta(meta);
        }

        return item;
    }

    private Material iconFor(FontStyle font) {
        return switch (font) {
            case VANILLA -> Material.NAME_TAG;
            case RANKED -> Material.GOLDEN_SWORD;
            case ROYAL -> Material.GOLD_INGOT;
            case INFERNO -> Material.BLAZE_POWDER;
            case FROSTBITE -> Material.PACKED_ICE;
            case RUNIC -> Material.AMETHYST_SHARD;
            case CYBER -> Material.REDSTONE;
            case GOTHIC -> Material.WITHER_SKELETON_SKULL;
        };
    }

    private static class FontMenuHolder implements InventoryHolder {

        private final Map<Integer, FontStyle> fontSlots =
            new ConcurrentHashMap<>();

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
