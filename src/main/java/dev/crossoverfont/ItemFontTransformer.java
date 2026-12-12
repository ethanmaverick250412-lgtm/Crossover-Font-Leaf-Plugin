
package dev.crossoverfont;

import com.github.retrooper.packetevents.protocol.component.ComponentType;
import com.github.retrooper.packetevents.protocol.component.ComponentTypes;
import com.github.retrooper.packetevents.protocol.item.ItemStack;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public final class ItemFontTransformer {

    private ItemFontTransformer() {}

    public static boolean apply(ItemStack item, FontStyle style) {
        if (item == null || item.isEmpty()
                || style == null || style == FontStyle.VANILLA) {
            return false;
        }

        // Get the Minecraft item identifier.
        String itemId = item.getType().getName().toString();

        // Only transform supported item categories.
        if (!isSupported(itemId)) return false;

        boolean hasCustomName =
            item.hasComponent(ComponentTypes.CUSTOM_NAME);

        boolean hasItemName =
            item.hasComponent(ComponentTypes.ITEM_NAME);

        boolean changed = false;

        if (hasCustomName) {
            changed |= transformName(
                item, ComponentTypes.CUSTOM_NAME, style
            );
        }

        if (hasItemName) {
            changed |= transformName(
                item, ComponentTypes.ITEM_NAME, style
            );
        }

        // Generate a name for ordinary vanilla items.
        if (!hasCustomName && !hasItemName) {
            String defaultName = toDisplayName(itemId);

            String transformed =
                FontTextTransformer.transform(defaultName, style);

            Component name = Component.text(transformed);

            if (style == FontStyle.CYBER) {
                name = Component.text(">> " + transformed + " <<");
            }

            item.setComponent(ComponentTypes.ITEM_NAME, name);
            changed = true;
        }

        return changed;
    }

    // Check the eight supported item categories.
    private static boolean isSupported(String itemId) {
        if (itemId == null) return false;

        String path = itemId.toLowerCase(Locale.ROOT);

        int namespace = path.indexOf(':');

        if (namespace >= 0) {
            path = path.substring(namespace + 1);
        }

        return path.endsWith("_sword")
            || path.endsWith("_axe")
            || path.endsWith("_pickaxe")
            || path.endsWith("_spear")
            || path.equals("mace")
            || path.equals("trident")
            || path.equals("bow")
            || path.equals("crossbow");
    }

    // Convert identifiers into readable names.
    private static String toDisplayName(String itemId) {
        String path = itemId;

        int namespace = path.indexOf(':');

        if (namespace >= 0) {
            path = path.substring(namespace + 1);
        }

        String[] words = path.replace('_', ' ').split(" ");

        StringBuilder result = new StringBuilder();

        for (String word : words) {
            if (word.isEmpty()) continue;

            if (result.length() > 0) {
                result.append(' ');
            }

            result.append(Character.toUpperCase(word.charAt(0)));

            if (word.length() > 1) {
                result.append(word.substring(1));
            }
        }

        return result.toString();
    }

    private static boolean transformName(
        ItemStack item,
        ComponentType<Component> type,
        FontStyle style
    ) {
        Optional<Component> current = item.getComponent(type);

        if (current.isEmpty()) return false;

        Component original = current.get();

        Component transformed = transform(original, style);

        if (transformed.equals(original)) return false;

        item.setComponent(type, transformed);

        return true;
    }

    static Component transform(
        Component component,
        FontStyle style
    ) {
        Component mapped = mapComponent(component, style);

        if (style != FontStyle.CYBER || mapped.equals(component)) {
            return mapped;
        }

        return Component.empty()
            .append(
                Component.text(">> ").style(component.style())
            )
            .append(mapped)
            .append(
                Component.text(" <<").style(component.style())
            );
    }

    private static Component mapComponent(
        Component component,
        FontStyle style
    ) {
        Component result = component;

        if (result instanceof TextComponent text) {
            String content = text.content();

            String mapped = mapText(content, style);

            if (!content.equals(mapped)) {
                result = text.content(mapped);
            }
        }

        List<Component> children = result.children();

        if (!children.isEmpty()) {
            List<Component> mappedChildren =
                new ArrayList<>(children.size());

            for (Component child : children) {
                mappedChildren.add(mapComponent(child, style));
            }

            result = result.children(mappedChildren);
        }

        return result;
    }

    private static String mapText(
        String content,
        FontStyle style
    ) {
        String mapped =
            FontTextTransformer.transform(content, style);

        if (style == FontStyle.CYBER && !content.isEmpty()) {
            return mapped.substring(3, mapped.length() - 3);
        }

        return mapped;
    }
}
