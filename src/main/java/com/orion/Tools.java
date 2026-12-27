package com.orion;

import java.util.HashMap;
import java.util.Map;

/**
 * Port of MiningItem / ToolItem / PickaxeItem / AxeItem / ShovelItem / HammerItem:
 * the original tool destroy values, destroySpeed (hand-animation frame time in ms)
 * and the block material rules each tool type applies to.
 */
public final class Tools {
    public static final int KIND_PICKAXE = 0;
    public static final int KIND_SHOVEL = 1;
    public static final int KIND_AXE = 2;
    public static final int KIND_HAMMER = 3;

    public static final class Tool {
        public final int kind;
        public final double destroy;
        public final int destroySpeed;
        public final int material;
        public final String name;

        Tool(int kind, double destroy, int destroySpeed, int material, String name) {
            this.kind = kind;
            this.destroy = destroy;
            this.destroySpeed = destroySpeed;
            this.material = material;
            this.name = name;
        }

        /** Port of PickaxeItem / AxeItem / ShovelItem getBaseDestroy. */
        public double getBaseDestroy(int blockMaterial) {
            if (kind == KIND_PICKAXE) {
                switch (blockMaterial) {
                    case 1:
                    case 2:
                    case 10: return destroy;
                    case 11: return material >= 5 ? destroy : 0;
                    case 12: return material >= 6 ? destroy : 0;
                    case 13: return material >= 7 ? destroy : 0;
                    case 14: return material >= 8 ? destroy : 0;
                    default: return 0;
                }
            }
            if (kind == KIND_SHOVEL) {
                if (blockMaterial == 3 || blockMaterial == 4 || blockMaterial == 5) {
                    return destroy;
                }
                return 0;
            }
            if (kind == KIND_AXE) {
                if (blockMaterial == 7) {
                    return destroy;
                }
                return 0;
            }
            return 0;
        }
    }

    private static final Map<String, Tool> TOOLS = new HashMap<>();

    static {
        TOOLS.put("item_1043", new Tool(1, 2, 18, 5, "STONE_SHOVEL"));
        TOOLS.put("item_1044", new Tool(1, 2.5, 18, 6, "IRON_SHOVEL"));
        TOOLS.put("item_1045", new Tool(1, 3, 18, 7, "GOLD_SHOVEL"));
        TOOLS.put("item_1046", new Tool(1, 3.5, 14, 8, "DIAMOND_SHOVEL"));
        TOOLS.put("item_1047", new Tool(1, 4, 12, 9, "FIRE_IRON_SHOVEL"));
        TOOLS.put("item_1048", new Tool(2, 2.5, 22, 5, "STONE_AXE"));
        TOOLS.put("item_1049", new Tool(2, 3, 22, 6, "IRON_AXE"));
        TOOLS.put("item_1050", new Tool(2, 3.5, 22, 7, "GOLD_AXE"));
        TOOLS.put("item_1051", new Tool(2, 4, 18, 8, "DIAMOND_AXE"));
        TOOLS.put("item_1052", new Tool(2, 4.5, 18, 9, "FIRE_IRON_AXE"));
        TOOLS.put("item_1053", new Tool(3, 0, 28, 5, "STONE_HAMMER"));
        TOOLS.put("item_1054", new Tool(3, 0, 26, 6, "IRON_HAMMER"));
        TOOLS.put("item_1055", new Tool(3, 0, 24, 7, "GOLD_HAMMER"));
        TOOLS.put("item_1056", new Tool(3, 0, 20, 8, "DIAMOND_HAMMER"));
        TOOLS.put("item_1057", new Tool(3, 0, 18, 9, "FIRE_IRON_HAMMER"));
        TOOLS.put("item_1058", new Tool(0, 3, 16, 4, "WOOD_PICKAXE"));
        TOOLS.put("item_1059", new Tool(0, 3.5, 16, 5, "STONE_PICKAXE"));
        TOOLS.put("item_1060", new Tool(0, 4, 16, 6, "IRON_PICKAXE"));
        TOOLS.put("item_1061", new Tool(0, 4.5, 14, 7, "GOLD_PICKAXE"));
        TOOLS.put("item_1062", new Tool(0, 5, 14, 8, "DIAMOND_PICKAXE"));
        TOOLS.put("item_1063", new Tool(0, 5.5, 12, 9, "FIRE_IRON_PICKAXE"));
    }

    private Tools() {
    }

    public static Tool get(String itemTexture) {
        return itemTexture == null ? null : TOOLS.get(itemTexture);
    }
}
