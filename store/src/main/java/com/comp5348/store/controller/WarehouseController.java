package com.comp5348.store.controller;

import com.comp5348.store.dto.StockView;
import com.comp5348.store.dto.WarehouseView;
import com.comp5348.store.model.Warehouse;
import com.comp5348.store.model.WarehouseStock;
import com.comp5348.store.repository.WarehouseRepository;
import com.comp5348.store.repository.WarehouseStockRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/warehouses")
@CrossOrigin(origins = {"http://localhost:3000", "http://localhost:3001"})
public class WarehouseController {

    private final WarehouseRepository warehouseRepository;
    private final WarehouseStockRepository stockRepository;

    public WarehouseController(WarehouseRepository warehouseRepository, 
                              WarehouseStockRepository stockRepository) {
        this.warehouseRepository = warehouseRepository;
        this.stockRepository = stockRepository;
    }

    @GetMapping
    public ResponseEntity<List<WarehouseView>> getAllWarehouses() {
        List<WarehouseView> warehouses = warehouseRepository.findAll()
            .stream()
            .map(this::toView)
            .collect(Collectors.toList());
        return ResponseEntity.ok(warehouses);
    }

    @GetMapping("/{id}")
    public ResponseEntity<WarehouseView> getWarehouse(@PathVariable Long id) {
        return warehouseRepository.findById(id)
            .map(this::toView)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<WarehouseView> createWarehouse(@RequestBody Warehouse warehouse) {
        Warehouse saved = warehouseRepository.save(warehouse);
        return ResponseEntity.ok(toView(saved));
    }

    @PutMapping("/{id}")
    public ResponseEntity<WarehouseView> updateWarehouse(@PathVariable Long id, @RequestBody Warehouse warehouse) {
        return warehouseRepository.findById(id)
            .map(existing -> {
                existing.setName(warehouse.getName());
                existing.setLocation(warehouse.getLocation());
                return ResponseEntity.ok(toView(warehouseRepository.save(existing)));
            })
            .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteWarehouse(@PathVariable Long id) {
        if (warehouseRepository.existsById(id)) {
            warehouseRepository.deleteById(id);
            return ResponseEntity.ok().build();
        }
        return ResponseEntity.notFound().build();
    }

    @GetMapping("/stocks")
    public ResponseEntity<List<StockView>> getAllStocks() {
        List<StockView> stocks = stockRepository.findAll()
            .stream()
            .map(this::toStockView)
            .collect(Collectors.toList());
        return ResponseEntity.ok(stocks);
    }

    @GetMapping("/{warehouseId}/stocks")
    public ResponseEntity<List<StockView>> getWarehouseStocks(@PathVariable Long warehouseId) {
        List<StockView> stocks = stockRepository.findAll()
            .stream()
            .filter(s -> s.getWarehouse().getId().equals(warehouseId))
            .map(this::toStockView)
            .collect(Collectors.toList());
        return ResponseEntity.ok(stocks);
    }

    private WarehouseView toView(Warehouse w) {
        return new WarehouseView(w.getId(), w.getName(), w.getLocation());
    }

    private StockView toStockView(WarehouseStock s) {
        return new StockView(
            s.getId(),
            s.getWarehouse().getId(),
            s.getWarehouse().getName(),
            s.getProduct().getId(),
            s.getProduct().getName(),
            s.getQuantity()
        );
    }
}




