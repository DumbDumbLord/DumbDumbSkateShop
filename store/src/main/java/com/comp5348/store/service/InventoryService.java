// service/InventoryService.java
package com.comp5348.store.service;

import com.comp5348.store.model.WarehouseStock;
import com.comp5348.store.repository.WarehouseStockRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

@Service
public class InventoryService {
    private final WarehouseStockRepository stocks;
    public InventoryService(WarehouseStockRepository stocks) { this.stocks = stocks; }

    /** 选择一个可履约的仓并扣减；并发不足会因 @Version 抛异常回滚 */
    @Transactional
    public WarehouseStock reserveSingle(Long productId, int qty) {
        WarehouseStock s = stocks
                .findFirstByProductIdAndQuantityGreaterThanEqualOrderByQuantityDesc(productId, qty)
                .orElseThrow(() -> new IllegalStateException("No stock available"));
        s.setQuantity(s.getQuantity() - qty);
        return stocks.save(s);
    }

    @Transactional
    public void restock(Long stockId, int qty) {
        WarehouseStock s = stocks.findById(stockId).orElseThrow();
        s.setQuantity(s.getQuantity() + qty);
        stocks.save(s);
    }

    public java.util.List<WarehouseStock> findStocksByProduct(Long productId) {
        return stocks.findAll().stream()
            .filter(s -> s.getProduct().getId().equals(productId))
            .collect(java.util.stream.Collectors.toList());
    }
}
