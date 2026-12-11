package dev.crossoverfont;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.event.PacketListener;
import com.github.retrooper.packetevents.event.PacketListenerAbstract;
import com.github.retrooper.packetevents.event.PacketSendEvent;

public final class ItemFontPacketListener extends PacketListenerAbstract {

    private final CrossoverFontPlugin plugin;

    public ItemFontPacketListener(CrossoverFontPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void onPacketSend(PacketSendEvent event) {
        // 1. Identify the receiving player.
        // 2. Read their selected font.
        // 3. Inspect outgoing item data.
        // 4. Identify supported item types.
        // 5. Transform the displayed name.
        // 6. Send the modified item data without changing
        //    the original server-side item.
    }
}
