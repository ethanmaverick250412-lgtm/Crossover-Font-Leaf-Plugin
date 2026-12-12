
package dev.crossoverfont;

import com.github.retrooper.packetevents.protocol.component.ComponentTypes;
import com.github.retrooper.packetevents.protocol.item.ItemStack;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.TextDecoration;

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

        String itemPath = getItemPath(item);
        if (!isSupported(itemPath)) {
            return false;
        }

        Optional<Component> customName =
            item.getComponent(ComponentTypes.CUSTOM_NAME);

        if (customName.isPresent()) {
            return setTransformedName(
                item,
                ComponentTypes.CUSTOM_NAME,
                customName.get(),
                style
            );
        }

        Optional<Component> itemName =
            item.getComponent(ComponentTypes.ITEM_NAME);

        Component sourceName = itemName
            .filter(name -> name instanceof TextComponent)
            .orElseGet(() -> Component.text(toDisplayName(itemPath)));

        Component transformed = transform(sourceName, style)
            .decoration(TextDecoration.ITALIC, false);

        Component currentName = itemName.orElse(null);

        if (transformed.equals(currentName)) {
            return false;
        }

        item.setComponent(ComponentTypes.ITEM_NAME, transformed);
        return true;
    }

    private static boolean setTransformedName(
        ItemStack item,
        com.github.retrooper.packetevents.protocol.component.ComponentType<Component> type,
        Component original,
        FontStyle style
    ) {
        Component transformed = transform(original, style);

        if (transformed.equals(original)) {
            return false;
        }

        item.setComponent(type, transformed);
        return true;
    }

    private static String getItemPath(ItemStack item) {
        String registryName = item.getType()
            .getName()
            .toString()
            .toLowerCase(Locale.ROOT);

        int namespaceSeparator = registryName.indexOf(':');

        return namespaceSeparator >= 0
            ? registryName.substring(namespaceSeparator + 1)
            : registryName;
    }

    private static boolean isSupported(String itemPath) {
        return itemPath.equals("bow")
            || itemPath.equals("crossbow")
            || itemPath.equals("mace")
            || itemPath.equals("trident")
            || itemPath.endsWith("_sword")
            || itemPath.endsWith("_axe")
            || itemPath.endsWith("_pickaxe")
            || itemPath.endsWith("_spear")
            || itemPath.endsWith("_trident")
            || itemPath.endsWith("_bow")
            || itemPath.endsWith("_crossbow");
    }

    private static String toDisplayName(String itemPath) {
        String[] words = itemPath.replace('_', ' ').split(" ");
        StringBuilder result = new StringBuilder();

        for (String word : words) {
            if (word.isEmpty()) continue;

            if (!result.isEmpty()) {
                result.append(' ');
            }

            result.append(Character.toUpperCase(word.charAt(0)));

            if (word.length() > 1) {
                result.append(word.substring(1));
            }
        }

        return result.toString();
    }

    static Component transform(Component component, FontStyle style) {
        Component mapped = mapComponent(component, style);

        if (style != FontStyle.CYBER || mapped.equals(component)) {
            return mapped;
        }

        return Component.empty()
            .append(Component.text(">> ").style(component.style()))
            .append(mapped)
            .append(Component.text(" <<").style(component.style()));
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

    private static String mapText(String content, FontStyle style) {
        String mapped = FontTextTransformer.transform(content, style);

        if (style == FontStyle.CYBER && !content.isEmpty()) {
            return mapped.substring(3, mapped.length() - 3);
        }

        return mapped;
    }
}
