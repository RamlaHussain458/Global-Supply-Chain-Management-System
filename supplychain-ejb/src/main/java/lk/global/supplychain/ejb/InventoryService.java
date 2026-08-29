package lk.global.supplychain.ejb;

import jakarta.ejb.Local;
import lk.global.supplychain.entity.InventoryItem;
import lk.global.supplychain.exception.InsufficientInventoryException;

import java.util.List;

@Local
public interface InventoryService {
    InventoryItem addItem(InventoryItem item);
    void adjustStock(String sku, int delta) throws InsufficientInventoryException;
    List<InventoryItem> findLowStock();
    List<InventoryItem> listAll();
    void updatePrice(String sku, double newUnitPrice);
}