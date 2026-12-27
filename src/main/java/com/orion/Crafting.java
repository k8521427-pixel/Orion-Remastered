package com.orion;

import java.util.ArrayList;
import java.util.List;

/**
 * Port of orion.worlds.Crafting + Recipe: the original recipe list (the original recipe list, wall items that have no atlas icon are skipped). Recipes whose product/ingredients are blocks use the
 * port Block objects; everything else uses the raw item icon "item_<id>" from the items atlas.
 */
public final class Crafting {
    public static final int CATEGORY_BLOCKS = 0;
    public static final int CATEGORY_DECORS = 1;
    public static final int CATEGORY_TOOLS = 2;
    public static final int CATEGORY_ARMORS = 3;
    public static final int CATEGORY_WEAPONS = 4;
    public static final int CATEGORY_CONSUMABLES = 5;
    public static final int CATEGORY_MACHINERY = 6;

    public static final String[] CATEGORY_NAMES = {
        "BLOCKS", "DECOR", "TOOLS", "ARMOR", "WEAPONS", "CONSUMABLES", "MACHINERY"
    };

    public static final class Ingredient {
        public final Block block;
        public final String itemTexture;
        public final String name;
        public final int count;

        Ingredient(Block block, String itemTexture, String name, int count) {
            this.block = block;
            this.itemTexture = itemTexture;
            this.name = name;
            this.count = count;
        }
    }

    public static final class Recipe {
        public final int category;
        public final int requiredUtility;
        public final Block productBlock;
        public final String productTexture;
        public final String name;
        public final int productCount;
        public final Ingredient[] ingredients;

        Recipe(int category, int requiredUtility, Block productBlock, String productTexture, String name,
               int productCount, Ingredient[] ingredients) {
            this.category = category;
            this.requiredUtility = requiredUtility;
            this.productBlock = productBlock;
            this.productTexture = productTexture;
            this.name = name;
            this.productCount = productCount;
            this.ingredients = ingredients;
        }
    }

    public static final List<Recipe> RECIPES = new ArrayList<>();

    static {
        recipeItem(0, 1, "item_4", "WALL_DIRT", 4, ing(Block.DIRT, "DIRT", 1));
        recipeItem(0, 1, "item_5", "WALL_WOOD", 4, ing(Block.WOOD, "WOOD", 1));
        recipeItem(0, 1, "item_16", "WALL_WOOD_PLANKS", 4, ing(Block.WOOD_PLANKS, "WOOD_PLANKS", 1));
        recipeItem(0, 1, "item_6", "WALL_PLANKED", 4, ing(Block.COBBLESTONE, "COBBLESTONE", 1), ing(Block.WOOD, "WOOD", 1));
        recipeItem(0, 1, "item_7", "WALL_BRICK", 4, ing(Block.BRICK, "BRICK", 1));
        recipeItem(0, 1, "item_8", "WALL_STONE_BRICK", 4, ing(Block.STONE_BRICK, "STONE_BRICK", 1));
        recipeItem(0, 1, "item_15", "WALL_WHITE_BRICK", 4, ing(Block.WHITE_BRICK, "WHITE_BRICK", 1));
        recipeItem(0, 2, "item_17", "WALL_METAL", 4, ing(Block.METAL, "METAL", 1));
        recipeItem(0, 1, "item_12", "WALL_OBSIDIAN", 4, ing(Block.OBSIDIAN_BRICK, "OBSIDIAN_BRICK", 1));
        recipeItem(0, 1, "item_9", "WALL_GLASS", 4, ing(Block.GLASS, "GLASS", 1));
        recipeItem(0, 1, "item_13", "WALL_GLASS_BLUE", 4, ing(Block.GLASS_BLUE, "GLASS_BLUE", 1));
        recipeItem(0, 1, "item_14", "WALL_GLASS_RED", 4, ing(Block.GLASS_RED, "GLASS_RED", 1));
        recipe(0, 1, Block.WOOD_PLANKS, "WOOD_PLANKS", 2, ing(Block.WOOD, "WOOD", 1));
        recipe(0, 1, Block.STONE_BRICK, "STONE_BRICK", 1, ing(Block.COBBLESTONE, "COBBLESTONE", 4));
        recipe(0, 2, Block.METAL, "METAL", 1, ingItem("item_1029", "IRON_BAR", 4));
        recipe(0, 1, Block.OBSIDIAN_BRICK, "OBSIDIAN_BRICK", 1, ing(Block.OBSIDIAN, "OBSIDIAN", 4));
        recipe(0, 1, Block.WOOD_PLATE, "WOOD_PLATE", 2, ing(Block.WOOD, "WOOD", 1));
        recipe(0, 1, Block.STONE_PLATE, "STONE_PLATE", 2, ing(Block.COBBLESTONE, "COBBLESTONE", 1));
        recipe(0, 1, Block.BRICK_PLATE, "BRICK_PLATE", 2, ing(Block.BRICK, "BRICK", 1));
        recipe(0, 1, Block.STONE_BRICK_PLATE, "STONE_BRICK_PLATE", 2, ing(Block.STONE_BRICK, "STONE_BRICK", 1));
        recipe(0, 1, Block.WHITE_BRICK_PLATE, "WHITE_BRICK_PLATE", 2, ing(Block.WHITE_BRICK, "WHITE_BRICK", 1));
        recipe(0, 2, Block.METAL_PLATE, "METAL_PLATE", 2, ing(Block.METAL, "METAL", 1));
        recipe(0, 1, Block.OBSIDIAN_PLATE, "OBSIDIAN_PLATE", 2, ing(Block.OBSIDIAN_BRICK, "OBSIDIAN_BRICK", 1));
        recipe(0, 2, Block.IRON_STORAGE, "IRON_STORAGE", 1, ingItem("item_1029", "IRON_BAR", 4));
        recipe(0, 2, Block.GOLD_STORAGE, "GOLD_STORAGE", 1, ingItem("item_1030", "GOLD_BAR", 4));
        recipe(0, 1, Block.DIAMOND_STORAGE, "DIAMOND_STORAGE", 1, ingItem("item_1027", "DIAMOND", 4));
        recipe(0, 2, Block.FIRE_IRON_STORAGE, "FIRE_IRON_STORAGE", 1, ingItem("item_1031", "FIRE_IRON_BAR", 4));
        recipe(1, 0, Block.LADDER, "LADDER", 4, ing(Block.WOOD, "WOOD", 1));
        recipe(1, 2, Block.IRON_LADDER, "IRON_LADDER", 2, ing(Block.METAL, "METAL", 1));
        recipe(1, 0, Block.WORKBENCH, "WORKBENCH", 1, ing(Block.WOOD, "WOOD", 6));
        recipe(1, 1, Block.FURNACE_OFF, "FURNACE_OFF", 1, ing(Block.COBBLESTONE, "COBBLESTONE", 10));
        recipe(1, 1, Block.ANVIL, "ANVIL", 1, ingItem("item_1029", "IRON_BAR", 8));
        recipe(1, 1, Block.ALCHEMICAL_TABLE, "ALCHEMICAL_TABLE", 1, ing(Block.WOOD, "WOOD", 6), ingItem("item_1042", "BOTTLE_WITH_WATER", 2));
        recipe(1, 1, Block.BURNER, "BURNER", 1, ing(Block.COBBLESTONE, "COBBLESTONE", 10), ingItem("item_1040", "BUCKET_WITH_MAGMA", 1));
        recipe(1, 1, Block.MARKER, "MARKER", 1, ing(Block.WOOD, "WOOD", 2));
        recipe(1, 1, Block.CLOSED_WOOD_DOOR, "CLOSED_WOOD_DOOR", 1, ing(Block.WOOD, "WOOD", 4));
        recipe(1, 2, Block.CLOSED_IRON_DOOR, "CLOSED_IRON_DOOR", 1, ing(Block.METAL, "METAL", 8));
        recipe(1, 1, Block.CLOSED_TRAPDOOR, "CLOSED_TRAPDOOR", 1, ing(Block.WOOD, "WOOD", 2));
        recipe(1, 1, Block.BED, "BED", 1, ing(Block.WOOD, "WOOD", 4), ing(Block.FLEECE, "FLEECE", 8));
        recipe(1, 2, Block.IRON_BED, "IRON_BED", 1, ing(Block.METAL, "METAL", 8), ing(Block.FLEECE, "FLEECE", 8));
        recipe(1, 1, Block.CHEST, "CHEST", 1, ing(Block.WOOD, "WOOD", 5));
        recipe(1, 1, Block.CHAIR, "CHAIR", 1, ing(Block.WOOD, "WOOD", 2));
        recipe(1, 2, Block.IRON_CHAIR, "IRON_CHAIR", 1, ing(Block.METAL, "METAL", 6));
        recipe(1, 1, Block.TABLE, "TABLE", 1, ing(Block.WOOD, "WOOD", 6));
        recipe(1, 2, Block.IRON_TABLE, "IRON_TABLE", 1, ing(Block.METAL, "METAL", 12));
        recipe(1, 1, Block.BOOKCASE, "BOOKCASE", 1, ing(Block.WOOD, "WOOD", 10), ing(Block.FLEECE, "FLEECE", 6));
        recipe(1, 2, Block.CHANDELIER, "CHANDELIER", 1, ingItem("item_1029", "IRON_BAR", 3), ing(Block.TORCH, "TORCH", 3));
        recipe(1, 2, Block.IRON_CHANDELIER_SMALL, "IRON_CHANDELIER_SMALL", 1, ing(Block.METAL, "METAL", 6), ing(Block.TORCH, "TORCH", 3));
        recipe(1, 2, Block.GUEST_PORTAL, "GUEST_PORTAL", 1, ingItem("item_1027", "DIAMOND", 2), ingItem("item_1029", "IRON_BAR", 4));
        recipe(1, 1, Block.BANNER_BLACK, "BANNER_BLACK", 1, ing(Block.SKULLS, "SKULLS", 2), ing(Block.FLEECE, "FLEECE", 2));
        recipe(1, 1, Block.BANNER_GREEN, "BANNER_GREEN", 1, ing(Block.LEAVES, "LEAVES", 2), ing(Block.FLEECE, "FLEECE", 2));
        recipe(1, 1, Block.BANNER_RED, "BANNER_RED", 1, ing(Block.ROSE, "ROSE", 2), ing(Block.FLEECE, "FLEECE", 2));
        recipe(1, 1, Block.BANNER_ORANGE, "BANNER_ORANGE", 1, ing(Block.SLUG, "SLUG", 2), ing(Block.FLEECE, "FLEECE", 2));
        recipe(1, 1, Block.BOUQUET_ROSES, "BOUQUET_ROSES", 1, ing(Block.CLAY, "CLAY", 1), ing(Block.ROSE, "ROSE", 4));
        recipe(1, 2, Block.LOUVER, "LOUVER", 2, ingItem("item_1029", "IRON_BAR", 1));
        recipe(1, 1, Block.SURINOT_HOME, "SURINOT_HOME", 1, ing(Block.WOOD, "WOOD", 6), ing(Block.FLEECE, "FLEECE", 4), ingItem("item_1117", "CAGE_WITH_SURINOT", 1));
        recipeItem(2, 2, "item_1036", "PICKER", 1, ingItem("item_1029", "IRON_BAR", 4), ing(Block.WOOD, "WOOD", 2));
        recipeItem(2, 2, "item_1037", "SHEARS", 1, ingItem("item_1029", "IRON_BAR", 1));
        recipeItem(2, 2, "item_1035", "BAILER", 1, ingItem("item_1029", "IRON_BAR", 6));
        recipeItem(2, 2, "item_1038", "EMPTY_BUCKET", 1, ingItem("item_1029", "IRON_BAR", 4));
        recipeItem(2, 2, "item_1108", "EMPTY_CAGE", 1, ingItem("item_1029", "IRON_BAR", 2), ing(Block.WOOD, "WOOD", 2));
        recipeItem(2, 1, "item_1041", "EMPTY_BOTTLE", 2, ing(Block.GLASS, "GLASS", 1));
        recipeItem(2, 1, "item_1058", "WOOD_PICKAXE", 1, ing(Block.WOOD, "WOOD", 8));
        recipeItem(2, 1, "item_1059", "STONE_PICKAXE", 1, ing(Block.COBBLESTONE, "COBBLESTONE", 6), ing(Block.WOOD, "WOOD", 3));
        recipeItem(2, 2, "item_1060", "IRON_PICKAXE", 1, ingItem("item_1029", "IRON_BAR", 6), ing(Block.WOOD, "WOOD", 3));
        recipeItem(2, 2, "item_1061", "GOLD_PICKAXE", 1, ingItem("item_1030", "GOLD_BAR", 6), ing(Block.WOOD, "WOOD", 3));
        recipeItem(2, 2, "item_1062", "DIAMOND_PICKAXE", 1, ingItem("item_1027", "DIAMOND", 6), ing(Block.WOOD, "WOOD", 3));
        recipeItem(2, 2, "item_1063", "FIRE_IRON_PICKAXE", 1, ingItem("item_1031", "FIRE_IRON_BAR", 6), ing(Block.WOOD, "WOOD", 3));
        recipeItem(2, 1, "item_1043", "STONE_SHOVEL", 1, ing(Block.COBBLESTONE, "COBBLESTONE", 4), ing(Block.WOOD, "WOOD", 3));
        recipeItem(2, 2, "item_1044", "IRON_SHOVEL", 1, ingItem("item_1029", "IRON_BAR", 4), ing(Block.WOOD, "WOOD", 3));
        recipeItem(2, 2, "item_1045", "GOLD_SHOVEL", 1, ingItem("item_1030", "GOLD_BAR", 4), ing(Block.WOOD, "WOOD", 3));
        recipeItem(2, 2, "item_1046", "DIAMOND_SHOVEL", 1, ingItem("item_1027", "DIAMOND", 4), ing(Block.WOOD, "WOOD", 3));
        recipeItem(2, 2, "item_1047", "FIRE_IRON_SHOVEL", 1, ingItem("item_1031", "FIRE_IRON_BAR", 4), ing(Block.WOOD, "WOOD", 3));
        recipeItem(2, 1, "item_1048", "STONE_AXE", 1, ing(Block.COBBLESTONE, "COBBLESTONE", 4), ing(Block.WOOD, "WOOD", 3));
        recipeItem(2, 2, "item_1049", "IRON_AXE", 1, ingItem("item_1029", "IRON_BAR", 4), ing(Block.WOOD, "WOOD", 3));
        recipeItem(2, 2, "item_1050", "GOLD_AXE", 1, ingItem("item_1030", "GOLD_BAR", 4), ing(Block.WOOD, "WOOD", 3));
        recipeItem(2, 2, "item_1051", "DIAMOND_AXE", 1, ingItem("item_1027", "DIAMOND", 4), ing(Block.WOOD, "WOOD", 3));
        recipeItem(2, 2, "item_1052", "FIRE_IRON_AXE", 1, ingItem("item_1031", "FIRE_IRON_BAR", 4), ing(Block.WOOD, "WOOD", 3));
        recipeItem(2, 1, "item_1053", "STONE_HAMMER", 1, ing(Block.COBBLESTONE, "COBBLESTONE", 5), ing(Block.WOOD, "WOOD", 3));
        recipeItem(2, 2, "item_1054", "IRON_HAMMER", 1, ingItem("item_1029", "IRON_BAR", 5), ing(Block.WOOD, "WOOD", 3));
        recipeItem(2, 2, "item_1055", "GOLD_HAMMER", 1, ingItem("item_1030", "GOLD_BAR", 5), ing(Block.WOOD, "WOOD", 3));
        recipeItem(2, 2, "item_1056", "DIAMOND_HAMMER", 1, ingItem("item_1027", "DIAMOND", 5), ing(Block.WOOD, "WOOD", 3));
        recipeItem(2, 2, "item_1057", "FIRE_IRON_HAMMER", 1, ingItem("item_1031", "FIRE_IRON_BAR", 5), ing(Block.WOOD, "WOOD", 3));
        recipeItem(3, 1, "item_1073", "LEATHER_HELMET", 1, ingItem("item_1188", "LEATHER", 4));
        recipeItem(3, 1, "item_1078", "LEATHER_CHAINMAIL", 1, ingItem("item_1188", "LEATHER", 8));
        recipeItem(3, 1, "item_1083", "LEATHER_GREAVES", 1, ingItem("item_1188", "LEATHER", 2));
        recipeItem(3, 2, "item_1074", "IRON_HELMET", 1, ingItem("item_1029", "IRON_BAR", 8));
        recipeItem(3, 2, "item_1079", "IRON_CHAINMAIL", 1, ingItem("item_1029", "IRON_BAR", 12));
        recipeItem(3, 2, "item_1084", "IRON_GREAVES", 1, ingItem("item_1029", "IRON_BAR", 6));
        recipeItem(3, 2, "item_1075", "GOLD_HELMET", 1, ingItem("item_1030", "GOLD_BAR", 8));
        recipeItem(3, 2, "item_1080", "GOLD_CHAINMAIL", 1, ingItem("item_1030", "GOLD_BAR", 12));
        recipeItem(3, 2, "item_1085", "GOLD_GREAVES", 1, ingItem("item_1030", "GOLD_BAR", 6));
        recipeItem(3, 2, "item_1076", "DIAMOND_HELMET", 1, ingItem("item_1027", "DIAMOND", 8));
        recipeItem(3, 2, "item_1081", "DIAMOND_CHAINMAIL", 1, ingItem("item_1027", "DIAMOND", 12));
        recipeItem(3, 2, "item_1086", "DIAMOND_GREAVES", 1, ingItem("item_1027", "DIAMOND", 6));
        recipeItem(3, 2, "item_1077", "FIRE_IRON_HELMET", 1, ingItem("item_1031", "FIRE_IRON_BAR", 8));
        recipeItem(3, 2, "item_1082", "FIRE_IRON_CHAINMAIL", 1, ingItem("item_1031", "FIRE_IRON_BAR", 12));
        recipeItem(3, 2, "item_1087", "FIRE_IRON_GREAVES", 1, ingItem("item_1031", "FIRE_IRON_BAR", 6));
        recipeItem(4, 1, "item_1064", "STONE_SWORD", 1, ing(Block.COBBLESTONE, "COBBLESTONE", 6), ing(Block.WOOD, "WOOD", 2));
        recipeItem(4, 2, "item_1065", "IRON_SWORD", 1, ingItem("item_1029", "IRON_BAR", 6), ing(Block.WOOD, "WOOD", 2));
        recipeItem(4, 2, "item_1066", "GOLD_SWORD", 1, ingItem("item_1030", "GOLD_BAR", 6), ing(Block.WOOD, "WOOD", 2));
        recipeItem(4, 2, "item_1067", "DIAMOND_SWORD", 1, ingItem("item_1027", "DIAMOND", 6), ing(Block.WOOD, "WOOD", 2));
        recipeItem(4, 2, "item_1068", "FIRE_IRON_SWORD", 1, ingItem("item_1031", "FIRE_IRON_BAR", 6), ing(Block.WOOD, "WOOD", 2));
        recipeItem(4, 1, "item_1069", "BOW", 1, ing(Block.WOOD, "WOOD", 6), ing(Block.FLEECE, "FLEECE", 4));
        recipeItem(4, 2, "item_1070", "CROSSBOW", 1, ing(Block.WOOD, "WOOD", 8), ing(Block.FLEECE, "FLEECE", 6), ingItem("item_1029", "IRON_BAR", 2));
        recipe(5, 0, Block.SMALL_TORCH, "SMALL_TORCH", 4, ing(Block.WOOD, "WOOD", 1), ingItem("item_1032", "RESIN", 1));
        recipe(5, 0, Block.TORCH, "TORCH", 4, ing(Block.WOOD, "WOOD", 1), ingItem("item_1024", "COAL", 1));
        recipeItem(5, 1, "item_1071", "ARROW", 10, ing(Block.WOOD, "WOOD", 1), ing(Block.COBBLESTONE, "COBBLESTONE", 1));
        recipeItem(5, 2, "item_1072", "BOLT", 10, ingItem("item_1029", "IRON_BAR", 1));
        recipeItem(5, 1, "item_1176", "FIREWORK", 4, ingItem("item_1024", "COAL", 1), ingItem("item_1103", "INVISIBILITY_POWDER", 1));
        recipeItem(5, 3, "item_1088", "HEALING_POTION", 1, ingItem("item_1042", "BOTTLE_WITH_WATER", 1), ingItem("item_1102", "ESSENCE_LIVE", 1), ing(Block.RED_MUSHROOM, "RED_MUSHROOM", 1));
        recipeItem(5, 3, "item_1089", "INVISIBILITY_POTION", 1, ingItem("item_1042", "BOTTLE_WITH_WATER", 1), ingItem("item_1103", "INVISIBILITY_POWDER", 1), ing(Block.GELINEYA, "GELINEYA", 1));
        recipeItem(5, 3, "item_1090", "GILLS_POTION", 1, ingItem("item_1042", "BOTTLE_WITH_WATER", 1), ingItem("item_1101", "GILLIWEED", 1));
        recipeItem(5, 3, "item_1091", "LEVITATION_POTION", 1, ingItem("item_1042", "BOTTLE_WITH_WATER", 1), ing(Block.LETOCH, "LETOCH", 1));
        recipeItem(5, 3, "item_1092", "ANTIDOTE_POTION", 1, ingItem("item_1042", "BOTTLE_WITH_WATER", 1), ing(Block.WITCHES_MUSHROOM, "WITCHES_MUSHROOM", 1));
        recipe(6, 4, Block.INPUT_PORTAL, "INPUT_PORTAL", 1, ingItem("item_1029", "IRON_BAR", 20), ingItem("item_1166", "GEAR", 3), ingItem("item_1168", "BATTERY", 1));
        recipe(6, 4, Block.OUTPUT_PORTAL, "OUTPUT_PORTAL", 1, ingItem("item_1029", "IRON_BAR", 20), ingItem("item_1166", "GEAR", 3), ingItem("item_1168", "BATTERY", 1));
        recipe(6, 4, Block.SPIKES_TRAP, "SPIKES_TRAP", 1, ingItem("item_1029", "IRON_BAR", 10), ingItem("item_1166", "GEAR", 3));
        recipe(6, 4, Block.SAW_TRAP, "SAW_TRAP", 1, ingItem("item_1029", "IRON_BAR", 30), ingItem("item_1166", "GEAR", 6), ingItem("item_1167", "CIRCULAR_SAW", 1));
        recipe(6, 4, Block.ARROW_TRAP, "ARROW_TRAP", 1, ingItem("item_1029", "IRON_BAR", 10), ingItem("item_1166", "GEAR", 3), ingItem("item_1071", "ARROW", 50));
        recipe(6, 4, Block.SLIDING_PLATE_OFF, "SLIDING_PLATE_OFF", 1, ingItem("item_1029", "IRON_BAR", 5), ingItem("item_1166", "GEAR", 2));
        recipe(6, 4, Block.ENERGY_BEAM, "ENERGY_BEAM", 1, ingItem("item_1029", "IRON_BAR", 10), ingItem("item_1166", "GEAR", 3), ingItem("item_1168", "BATTERY", 1));
        recipeItem(6, 4, "item_1127", "PROT_CRYSTAL_BLUE", 1, ingItem("item_1027", "DIAMOND", 10));
        recipe(6, 4, Block.TOTEMS_0, "TOTEMS_0", 1, ing(Block.WOOD, "WOOD", 10), ingItem("item_1102", "ESSENCE_LIVE", 10), ingItem("item_1111", "SCROLL_TELEPORT", 1));
    }

    private Crafting() {
    }

    private static void recipe(int category, int utility, Block block, String name, int count, Ingredient... ingredients) {
        RECIPES.add(new Recipe(category, utility, block, null, name, count, ingredients));
    }

    private static void recipeItem(int category, int utility, String texture, String name, int count, Ingredient... ingredients) {
        RECIPES.add(new Recipe(category, utility, null, texture, name, count, ingredients));
    }

    private static Ingredient ing(Block block, String name, int count) {
        return new Ingredient(block, null, name, count);
    }

    private static Ingredient ingItem(String texture, String name, int count) {
        return new Ingredient(null, texture, name, count);
    }

    public static int count(Inventory inv, Ingredient ingredient) {
        return ingredient.block != null ? inv.count(ingredient.block) : inv.countItem(ingredient.itemTexture);
    }

    public static boolean canCraft(Inventory inv, Recipe recipe) {
        for (Ingredient ingredient : recipe.ingredients) {
            if (count(inv, ingredient) < ingredient.count) {
                return false;
            }
        }
        if (recipe.productBlock != null) {
            return inv.canAddAmount(recipe.productBlock, recipe.productCount);
        }
        return inv.canAddItemAmount(recipe.productTexture, recipe.productCount);
    }

    public static boolean craft(Inventory inv, Recipe recipe) {
        if (!canCraft(inv, recipe)) {
            return false;
        }
        for (Ingredient ingredient : recipe.ingredients) {
            if (ingredient.block != null) {
                inv.remove(ingredient.block, ingredient.count);
            } else {
                inv.removeItem(ingredient.itemTexture, ingredient.count);
            }
        }
        if (recipe.productBlock != null) {
            inv.addStack(recipe.productBlock, recipe.productCount);
        } else {
            inv.addItemStack(recipe.productTexture, recipe.name.replace('_', ' '), recipe.productCount);
        }
        return true;
    }
    public static String requiredUtilityLabel(int requiredUtility) {
        switch (requiredUtility) {
            case 1: return "REQUIRES WORKBENCH";
            case 2: return "REQUIRES ANVIL";
            case 3: return "REQUIRES ALCHEMICAL TABLE";
            case 4: return "REQUIRES MACHINE";
            default: return "";
        }
    }
}
