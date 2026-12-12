
package dev.crossoverfont;

import com.github.retrooper.packetevents.event.PacketListenerAbstract;
import com.github.retrooper.packetevents.event.PacketListenerPriority;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.protocol.item.ItemStack;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.protocol.packettype.PacketTypeCommon;
import com.github.retrooper.packetevents.protocol.player.User;
import com.github.retrooper.packetevents.protocol.recipe.data.MerchantOffer;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerMerchantOffers;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSetCursorItem;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSetPlayerInventory;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSetSlot;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerWindowItems;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;

public final class ItemFontPacketListener extends PacketListenerAbstract {

    private final CrossoverFontPlugin plugin;
    private final AtomicBoolean warned = new AtomicBoolean();
    private final AtomicBoolean loggedStyledPacket = new AtomicBoolean();
    private final AtomicBoolean loggedTransformedPacket = new AtomicBoolean();

    public ItemFontPacketListener(CrossoverFontPlugin plugin) {
        super(PacketListenerPriority.NORMAL);
        this.plugin = plugin;
    }

    @Override
    public void onPacketSend(PacketSendEvent event) {
        PacketTypeCommon type = event.getPacketType();

        if (type != PacketType.Play.Server.SET_SLOT
                && type != PacketType.Play.Server.WINDOW_ITEMS
                && type != PacketType.Play.Server.SET_CURSOR_ITEM
                && type != PacketType.Play.Server.SET_PLAYER_INVENTORY
                && type != PacketType.Play.Server.MERCHANT_OFFERS) {
            return;
        }

        User user = event.getUser();
        if (user == null) return;

        UUID uuid = user.getUUID();
        if (uuid == null) return;

        FontStyle style = plugin.getFont(uuid);

        if (style == FontStyle.VANILLA
                || plugin.isTransformSuppressed(uuid)) {
            return;
        }

        if (loggedStyledPacket.compareAndSet(false, true)) {
            plugin.getLogger().info(
                "Packet listener is receiving inventory updates for selected font styles."
            );
        }

        try {
            boolean changed;

            if (type == PacketType.Play.Server.SET_SLOT) {
                changed = handleSetSlot(event, style);
            } else if (type == PacketType.Play.Server.WINDOW_ITEMS) {
                changed = handleWindowItems(event, style);
            } else if (type == PacketType.Play.Server.SET_CURSOR_ITEM) {
                changed = handleCursorItem(event, style);
            } else if (type == PacketType.Play.Server.SET_PLAYER_INVENTORY) {
                changed = handlePlayerInventory(event, style);
            } else {
                changed = handleMerchantOffers(event, style);
            }

            if (changed) {
                event.markForReEncode(true);

                if (loggedTransformedPacket.compareAndSet(false, true)) {
                    plugin.getLogger().info(
                        "Successfully transformed an outgoing item-name component (style: "
                            + style.getDisplayName() + ")."
                    );
                }
            }
        } catch (Exception ex) {
            if (warned.compareAndSet(false, true)) {
                plugin.getLogger().log(
                    Level.WARNING,
                    "Could not apply font to an item packet (" + type
                        + "); leaving it unchanged. Further failures are not logged.",
                    ex
                );
            }
        }
    }

    private boolean handleSetSlot(
        PacketSendEvent event,
        FontStyle style
    ) {
        WrapperPlayServerSetSlot packet =
            new WrapperPlayServerSetSlot(event);

        ItemStack item = packet.getItem();

        if (!ItemFontTransformer.apply(item, style)) return false;

        packet.setItem(item);
        return true;
    }

    private boolean handleWindowItems(
        PacketSendEvent event,
        FontStyle style
    ) {
        WrapperPlayServerWindowItems packet =
            new WrapperPlayServerWindowItems(event);

        boolean changed = false;

        for (ItemStack item : packet.getItems()) {
            changed |= ItemFontTransformer.apply(item, style);
        }

        ItemStack carried = packet.getCarriedItem().orElse(null);

        if (ItemFontTransformer.apply(carried, style)) {
            packet.setCarriedItem(carried);
            changed = true;
        }

        if (changed) {
            packet.setItems(packet.getItems());
        }

        return changed;
    }

    private boolean handleCursorItem(
        PacketSendEvent event,
        FontStyle style
    ) {
        WrapperPlayServerSetCursorItem packet =
            new WrapperPlayServerSetCursorItem(event);

        ItemStack item = packet.getStack();

        if (!ItemFontTransformer.apply(item, style)) return false;

        packet.setStack(item);
        return true;
    }

    private boolean handlePlayerInventory(
        PacketSendEvent event,
        FontStyle style
    ) {
        WrapperPlayServerSetPlayerInventory packet =
            new WrapperPlayServerSetPlayerInventory(event);

        ItemStack item = packet.getStack();

        if (!ItemFontTransformer.apply(item, style)) return false;

        packet.setStack(item);
        return true;
    }

    private boolean handleMerchantOffers(
        PacketSendEvent event,
        FontStyle style
    ) {
        WrapperPlayServerMerchantOffers packet =
            new WrapperPlayServerMerchantOffers(event);

        boolean changed = false;

        for (MerchantOffer offer : packet.getMerchantOffers()) {
            ItemStack output = offer.getOutputItem();

            if (ItemFontTransformer.apply(output, style)) {
                offer.setOutputItem(output);
                changed = true;
            }
        }

        return changed;
    }
}
