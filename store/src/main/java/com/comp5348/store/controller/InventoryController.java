package com.comp5348.store.controller;

import com.comp5348.store.dto.InventoryRequest;
import com.comp5348.store.dto.InventoryResponse;
import com.comp5348.store.service.InventoryService;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/inventory")
@AllArgsConstructor
public class InventoryController {
    private final InventoryService inventoryService;

    @PostMapping
    public ResponseEntity<Void> addStock(@RequestBody InventoryRequest request) {
        inventoryService.addStock(request);
        return ResponseEntity.ok().build();
    }

    //action: 0:decrease 1:increase
    @PutMapping("/{productId}/{warehouseId}")
    public ResponseEntity<Void> updateStock(
            @PathVariable Long productId,
            @PathVariable Long warehouseId,
            @RequestParam Integer quantity,
            @RequestParam Integer action
    ) {
        inventoryService.updateStock(productId, warehouseId, quantity, action);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/list")
    public ResponseEntity<List<InventoryResponse>> listStock() {
        return ResponseEntity.ok(inventoryService.listStock());

    }
}
