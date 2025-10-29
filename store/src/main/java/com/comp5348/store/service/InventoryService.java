// service/InventoryService.java
package com.comp5348.store.service;

import com.comp5348.store.dto.WarehouseAllocation;
import com.comp5348.store.model.WarehouseStock;
import com.comp5348.store.repository.WarehouseStockRepository;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class InventoryService {
    private static final Logger log = LoggerFactory.getLogger(InventoryService.class);
    private final WarehouseStockRepository stocks;
    
    public InventoryService(WarehouseStockRepository stocks) { 
        this.stocks = stocks; 
    }

    /**
     * 智能库存分配：优先单仓库，不足时多仓库组合
     * @return 仓库分配列表
     */
    @Transactional
    public List<WarehouseAllocation> reserveStock(Long productId, int totalQty) {
        log.info("=== Smart Stock Allocation ===");
        log.info("Product: {}, Required: {}", productId, totalQty);
        
        // 1. 尝试单仓库满足
        var singleWarehouse = stocks
                .findFirstByProductIdAndQuantityGreaterThanEqualOrderByQuantityDesc(productId, totalQty);
        
        if (singleWarehouse.isPresent()) {
            log.info("✓ Single warehouse can fulfill: {}", 
                singleWarehouse.get().getWarehouse().getName());
            return reserveFromSingle(singleWarehouse.get(), totalQty);
        }
        
        // 2. 单仓库不足，使用多仓库组合
        log.info("× Single warehouse insufficient, trying multiple warehouses");
        return reserveFromMultiple(productId, totalQty);
    }

    /**
     * 从单个仓库预留库存
     */
    private List<WarehouseAllocation> reserveFromSingle(WarehouseStock stock, int qty) {
        stock.setQuantity(stock.getQuantity() - qty);
        stocks.save(stock);
        
        var allocation = new WarehouseAllocation(
            stock.getWarehouse().getId(),
            stock.getId(),
            stock.getWarehouse().getName(),
            qty
        );
        
        log.info("Reserved {} units from warehouse: {}", qty, stock.getWarehouse().getName());
        return List.of(allocation);
    }

    /**
     * 从多个仓库预留库存
     */
    private List<WarehouseAllocation> reserveFromMultiple(Long productId, int totalQty) {
        // 获取所有有库存的仓库，按库存量从大到小排序
        List<WarehouseStock> availableStocks = stocks.findAll().stream()
                .filter(s -> s.getProduct().getId().equals(productId))
                .filter(s -> s.getQuantity() > 0)
                .sorted(Comparator.comparing(WarehouseStock::getQuantity).reversed())
                .toList();
        
        if (availableStocks.isEmpty()) {
            log.error("No stock available for product: {}", productId);
            throw new IllegalStateException("No stock available");
        }
        
        // 计算总可用库存
        int totalAvailable = availableStocks.stream()
                .mapToInt(WarehouseStock::getQuantity)
                .sum();
        
        if (totalAvailable < totalQty) {
            log.error("Insufficient total stock. Required: {}, Available: {}", 
                totalQty, totalAvailable);
            throw new IllegalStateException(
                String.format("Insufficient stock. Required: %d, Available: %d", 
                    totalQty, totalAvailable)
            );
        }
        
        // 分配库存
        List<WarehouseAllocation> allocations = new ArrayList<>();
        int remaining = totalQty;
        
        for (WarehouseStock stock : availableStocks) {
            if (remaining <= 0) break;
            
            int toAllocate = Math.min(remaining, stock.getQuantity());
            stock.setQuantity(stock.getQuantity() - toAllocate);
            stocks.save(stock);
            
            allocations.add(new WarehouseAllocation(
                stock.getWarehouse().getId(),
                stock.getId(),
                stock.getWarehouse().getName(),
                toAllocate
            ));
            
            remaining -= toAllocate;
            log.info("✓ Allocated {} units from warehouse: {}", 
                toAllocate, stock.getWarehouse().getName());
        }
        
        log.info("=== Multi-warehouse allocation completed: {} warehouses used ===", 
            allocations.size());
        return allocations;
    }

    /** 向后兼容的单仓库方法 */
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
    
    @Transactional
    public void restockMultiple(List<WarehouseAllocation> allocations) {
        log.info("Restocking {} warehouses", allocations.size());
        for (var allocation : allocations) {
            restock(allocation.warehouseStockId(), allocation.quantity());
        }
    }

    public List<WarehouseStock> findStocksByProduct(Long productId) {
        return stocks.findAll().stream()
            .filter(s -> s.getProduct().getId().equals(productId))
            .collect(java.util.stream.Collectors.toList());
    }
}
