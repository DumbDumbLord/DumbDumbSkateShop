// service/InventoryService.java
package com.comp5348.store.service;

import com.comp5348.store.dto.InventoryRequest;
import com.comp5348.store.dto.InventoryResponse;
import com.comp5348.store.model.Product;
import com.comp5348.store.model.Warehouse;
import com.comp5348.store.model.WarehouseStock;
import com.comp5348.store.repository.ProductRepository;
import com.comp5348.store.repository.WarehouseRepository;
import com.comp5348.store.repository.WarehouseStockRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@AllArgsConstructor
public class InventoryService {
    private final WarehouseStockRepository stocks;
    private final WarehouseRepository warehouses;
    private final ProductRepository products;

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


    @Transactional
    public void updateStock(Long productId, Long warehouseId, Integer quantity, Integer action) {
        WarehouseStock warehouseStock = stocks.findByWarehouseIdAndProductId(warehouseId, productId).orElseThrow();
        Integer productQuantity = warehouseStock.getQuantity();
        if(action == 0) {
            productQuantity -= quantity;
        } else if (action == 1){
            productQuantity += quantity;
        }
        warehouseStock.setQuantity(productQuantity);
        stocks.save(warehouseStock);
    }

    public void addStock(InventoryRequest request) {
        Long productId = request.getProductId();
        Long warehouseId = request.getWarehouseId();
        if (stocks.findByWarehouseIdAndProductId(warehouseId, productId).isPresent()) {
            throw new RuntimeException("Stock already exists");
        }
        Product product = products.findById(productId).orElseThrow();
        Warehouse warehouse = warehouses.findById(warehouseId).orElseThrow();
        WarehouseStock warehouseStock = new WarehouseStock();
        warehouseStock.setProduct(product);
        warehouseStock.setWarehouse(warehouse);
        warehouseStock.setQuantity(request.getQuantity());
        stocks.save(warehouseStock);
    }

    public List<InventoryResponse> listStock() {
        return stocks.findAll()
                .stream()
                .map(this::warehouseStockToResponse)
                .collect(Collectors.toList());
    }

    private InventoryResponse warehouseStockToResponse(WarehouseStock warehouseStock) {
        InventoryResponse response = new InventoryResponse();
        response.setId(warehouseStock.getId());
        response.setWarehouseId(warehouseStock.getWarehouse().getId());
        response.setWarehouseName(warehouseStock.getWarehouse().getName());
        response.setProductId(warehouseStock.getProduct().getId());
        response.setProductName(warehouseStock.getProduct().getName());
        response.setQuantity(warehouseStock.getQuantity());
        return response;
    }
}
