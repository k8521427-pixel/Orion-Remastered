package com.orion;

public final class Inventory {
    public static final int HOTBAR_SIZE = 9;
    public static final int SIZE = 45;
    public static final int MAX_STACK = 64;

    public static final class Slot {
        public Block block;
        public String itemTexture;
        public String itemName;
        public int count;

        public boolean isEmpty() {
            return count == 0 || (block == null && itemTexture == null);
        }

        void clear() {
            block = null;
            itemTexture = null;
            itemName = null;
            count = 0;
        }
    }

    public final Slot[] slots = new Slot[SIZE];
    public int selected;

    public Inventory() {
        for (int i = 0; i < SIZE; i++) {
            slots[i] = new Slot();
        }
    }

    public boolean canAdd(Block block) {
        if (block == null || block.id == 0) {
            return false;
        }
        for (Slot slot : slots) {
            if (slot.isEmpty()) {
                return true;
            }
            if (slot.block == block && slot.itemTexture == null && slot.count < MAX_STACK) {
                return true;
            }
        }
        return false;
    }

    public boolean canAddItem(String itemTexture) {
        if (itemTexture == null) {
            return false;
        }
        for (Slot slot : slots) {
            if (slot.isEmpty()) {
                return true;
            }
            if (slot.block == null && itemTexture.equals(slot.itemTexture) && slot.count < MAX_STACK) {
                return true;
            }
        }
        return false;
    }

    public boolean add(Block block) {
        if (block == null || block.id == 0) {
            return false;
        }
        for (Slot slot : slots) {
            if (slot.block == block && slot.itemTexture == null && slot.count < MAX_STACK) {
                slot.count++;
                return true;
            }
        }
        for (Slot slot : slots) {
            if (slot.isEmpty()) {
                slot.block = block;
                slot.itemTexture = null;
                slot.itemName = null;
                slot.count = 1;
                return true;
            }
        }
        return false;
    }

    public boolean addItem(String itemTexture, String itemName) {
        if (itemTexture == null) {
            return false;
        }
        for (Slot slot : slots) {
            if (slot.block == null && itemTexture.equals(slot.itemTexture) && slot.count < MAX_STACK) {
                slot.count++;
                return true;
            }
        }
        for (Slot slot : slots) {
            if (slot.isEmpty()) {
                slot.block = null;
                slot.itemTexture = itemTexture;
                slot.itemName = itemName;
                slot.count = 1;
                return true;
            }
        }
        return false;
    }

    public int addStack(Block block, int amount) {
        int added = 0;
        for (int i = 0; i < amount; i++) {
            if (!add(block)) {
                break;
            }
            added++;
        }
        return added;
    }

    public int addItemStack(String itemTexture, String itemName, int amount) {
        int added = 0;
        for (int i = 0; i < amount; i++) {
            if (!addItem(itemTexture, itemName)) {
                break;
            }
            added++;
        }
        return added;
    }

    public Block selectedBlock() {
        Slot slot = slots[selected];
        return slot.count > 0 ? slot.block : null;
    }

    public int count(Block block) {
        int total = 0;
        for (Slot slot : slots) {
            if (slot.count > 0 && slot.block == block && slot.itemTexture == null) {
                total += slot.count;
            }
        }
        return total;
    }

    public int countItem(String itemTexture) {
        int total = 0;
        for (Slot slot : slots) {
            if (slot.count > 0 && slot.block == null && itemTexture.equals(slot.itemTexture)) {
                total += slot.count;
            }
        }
        return total;
    }

    public void remove(Block block, int amount) {
        int left = amount;
        for (Slot slot : slots) {
            if (left <= 0) {
                return;
            }
            if (slot.count > 0 && slot.block == block && slot.itemTexture == null) {
                int take = Math.min(left, slot.count);
                slot.count -= take;
                left -= take;
                if (slot.count == 0) {
                    slot.clear();
                }
            }
        }
    }

    public void removeItem(String itemTexture, int amount) {
        int left = amount;
        for (Slot slot : slots) {
            if (left <= 0) {
                return;
            }
            if (slot.count > 0 && slot.block == null && itemTexture.equals(slot.itemTexture)) {
                int take = Math.min(left, slot.count);
                slot.count -= take;
                left -= take;
                if (slot.count == 0) {
                    slot.clear();
                }
            }
        }
    }

    public boolean canAddAmount(Block block, int amount) {
        if (block == null || block.id == 0) {
            return false;
        }
        int space = 0;
        for (Slot slot : slots) {
            if (slot.isEmpty()) {
                space += MAX_STACK;
            } else if (slot.block == block && slot.itemTexture == null) {
                space += MAX_STACK - slot.count;
            }
        }
        return space >= amount;
    }

    public boolean canAddItemAmount(String itemTexture, int amount) {
        if (itemTexture == null) {
            return false;
        }
        int space = 0;
        for (Slot slot : slots) {
            if (slot.isEmpty()) {
                space += MAX_STACK;
            } else if (slot.block == null && itemTexture.equals(slot.itemTexture)) {
                space += MAX_STACK - slot.count;
            }
        }
        return space >= amount;
    }

    public void removeSelectedOne() {
        Slot slot = slots[selected];
        if (slot.count == 0) {
            return;
        }
        slot.count--;
        if (slot.count == 0) {
            slot.clear();
        }
    }

    public void selectByScroll(int amount) {
        selected = (selected - amount % HOTBAR_SIZE + HOTBAR_SIZE) % HOTBAR_SIZE;
    }

    public void swapWithSelected(int index) {
        if (index < 0 || index >= SIZE || index == selected) {
            return;
        }
        Slot a = slots[index];
        Slot b = slots[selected];
        Block block = a.block;
        String texture = a.itemTexture;
        String name = a.itemName;
        int count = a.count;
        a.block = b.block;
        a.itemTexture = b.itemTexture;
        a.itemName = b.itemName;
        a.count = b.count;
        b.block = block;
        b.itemTexture = texture;
        b.itemName = name;
        b.count = count;
    }
}
