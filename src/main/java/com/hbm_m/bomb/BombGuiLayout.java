package com.hbm_m.bomb;

import com.hbm_m.lib.RefStrings;
import net.minecraft.resources.ResourceLocation;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Client/menu geometry for the stock placeable bombs.
 *
 * <p>The slot locations reproduce the published 1.7.10 component screens. A
 * definition selects a layout by ID, while unknown datapack layouts safely
 * fall back to the visible generic grid.</p>
 */
public final class BombGuiLayout {
    public record Point(int x, int y) {}

    private static final ResourceLocation GENERIC_ID = id("generic");
    private static final Map<ResourceLocation, BombGuiLayout> LAYOUTS = new LinkedHashMap<>();

    static {
        register("generic", "bomb_generic_large", 176, 222, grid(27, 8, 18, 9), 8, 140, 198);
        register("gadget", "gadget_schematic", 176, 166,
                points(26,35, 8,17, 44,17, 8,53, 44,53, 98,35), 8, 84, 142);
        register("fat_man", "fat_man_schematic", 176, 166,
                points(8,17, 44,17, 8,53, 44,53, 26,35, 98,35), 8, 84, 142);
        register("little_boy", "little_boy_schematic", 176, 222,
                points(26,36, 44,36, 62,36, 80,36, 98,36), 8, 140, 198);
        register("ivy_mike", "ivy_mike_schematic", 176, 217,
                points(26,83, 26,101, 44,83, 44,101, 39,35, 98,91, 116,91, 134,91),
                8, 135, 193);
        register("tsar_bomba", "tsar_bomba_schematic", 256, 233,
                points(48,101, 66,101, 84,101, 102,101, 55,51, 138,101),
                48, 151, 209);
        register("custom_nuke", "custom_nuke_schematic", 176, 222,
                grid(27, 8, 18, 9), 8, 140, 198);
        register("fleija", "fleija_schematic", 176, 222,
                points(8,36, 152,36, 44,18, 44,36, 44,54, 80,18, 98,18, 80,36, 98,36, 80,54, 98,54),
                8, 140, 198);
        register("balefire_bomb", "balefire_schematic", 176, 222,
                points(17,36, 53,36), 8, 140, 198);
        register("n2_mine", "n2_schematic", 176, 222,
                points(98,36, 116,36, 134,36, 98,54, 116,54, 134,54,
                        98,72, 116,72, 134,72, 98,90, 116,90, 134,90),
                8, 140, 198);
        register("prototype", "gui_prototype", 176, 166,
                points(8,35, 26,35, 44,26, 44,44, 62,26, 62,44, 80,26, 80,44,
                        98,26, 98,44, 116,26, 116,44, 134,35, 152,35),
                8, 84, 142);
        register("solinium", "solinium_schematic", 176, 222,
                points(26,18, 53,18, 107,18, 134,18, 80,36, 26,54, 53,54, 107,54, 134,54),
                8, 140, 198);
    }

    private final ResourceLocation id;
    private final ResourceLocation texture;
    private final int width;
    private final int height;
    private final List<Point> componentSlots;
    private final int inventoryX;
    private final int inventoryY;
    private final int hotbarY;

    private BombGuiLayout(ResourceLocation id, ResourceLocation texture, int width, int height,
                          List<Point> componentSlots, int inventoryX, int inventoryY, int hotbarY) {
        this.id = id;
        this.texture = texture;
        this.width = width;
        this.height = height;
        this.componentSlots = List.copyOf(componentSlots);
        this.inventoryX = inventoryX;
        this.inventoryY = inventoryY;
        this.hotbarY = hotbarY;
    }

    private static void register(String name, String texture, int width, int height,
                                 List<Point> slots, int inventoryX, int inventoryY, int hotbarY) {
        ResourceLocation id = id(name);
        LAYOUTS.put(id, new BombGuiLayout(id,
                ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "textures/gui/weapon/" + texture + ".png"),
                width, height, slots, inventoryX, inventoryY, hotbarY));
    }

    private static ResourceLocation id(String name) {
        return ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, name);
    }

    private static List<Point> points(int... coordinates) {
        if ((coordinates.length & 1) != 0) throw new IllegalArgumentException("Unpaired bomb GUI coordinates");
        java.util.ArrayList<Point> result = new java.util.ArrayList<>(coordinates.length / 2);
        for (int i = 0; i < coordinates.length; i += 2) result.add(new Point(coordinates[i], coordinates[i + 1]));
        return result;
    }

    private static List<Point> grid(int count, int x, int y, int columns) {
        java.util.ArrayList<Point> result = new java.util.ArrayList<>(count);
        for (int slot = 0; slot < count; slot++) {
            result.add(new Point(x + (slot % columns) * 18, y + (slot / columns) * 18));
        }
        return result;
    }

    public static BombGuiLayout resolve(ResourceLocation requested, int slotCount) {
        BombGuiLayout layout = LAYOUTS.getOrDefault(requested, LAYOUTS.get(GENERIC_ID));
        if (layout.componentSlots.size() < slotCount) return LAYOUTS.get(GENERIC_ID);
        return layout;
    }

    public static ResourceLocation genericId() { return GENERIC_ID; }
    public ResourceLocation id() { return id; }
    public ResourceLocation texture() { return texture; }
    public int width() { return width; }
    public int height() { return height; }
    public Point componentSlot(int index) { return componentSlots.get(index); }
    public int inventoryX() { return inventoryX; }
    public int inventoryY() { return inventoryY; }
    public int hotbarY() { return hotbarY; }
}
