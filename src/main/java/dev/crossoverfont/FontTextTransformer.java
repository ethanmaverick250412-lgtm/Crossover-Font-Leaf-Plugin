package dev.crossoverfont;

import com.github.retrooper.packetevents.protocol.component.ComponentType;
import com.github.retrooper.packetevents.protocol.component.ComponentTypes;
import com.github.retrooper.packetevents.protocol.item.ItemStack;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class ItemFontTransformer {

    private ItemFontTransformer() {}

    public static boolean apply(ItemStack item, FontStyle style) {
        if (item == null || item.isEmpty()
                || style == null || style == FontStyle.VANILLA) {
            return false;
        }

        boolean changed = transformName(item, ComponentTypes.CUSTOM_NAME, style);
        changed |= transformName(item, ComponentTypes.ITEM_NAME, style);
        return changed;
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

    private static Component mapComponent(Component component, FontStyle style) {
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
            List<Component> mappedChildren = new ArrayList<>(children.size());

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
