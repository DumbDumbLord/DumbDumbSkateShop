package com.comp5348.store.controller;

import com.comp5348.store.dto.WarehouseRequest;
import com.comp5348.store.dto.WarehouseResponse;
import com.comp5348.store.service.WarehouseService;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/warehouse")
@AllArgsConstructor
public class WarehouseController {
    private final WarehouseService warehouseService;

    @PostMapping
    public ResponseEntity<Void> addWarehouse(@RequestBody WarehouseRequest request) {
        warehouseService.addWarehouse(request);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/list")
    public ResponseEntity<List<WarehouseResponse>> listWarehouse() {
        return ResponseEntity.ok(warehouseService.listWarehouse());
    }
}
