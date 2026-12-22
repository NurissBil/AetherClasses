package kz.aether.classes.gui;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

/**
 * Маркер, по которому мы в InventoryClickEvent узнаём, что это именно
 * наше меню выбора класса, а не какой-то другой сундук.
 */
public final class ClassSelectHolder implements InventoryHolder {

    private Inventory inventory;

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }
}
