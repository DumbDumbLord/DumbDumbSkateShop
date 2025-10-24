package com.comp5348.store.service;

import com.comp5348.store.dto.WarehouseRequest;
import com.comp5348.store.dto.WarehouseResponse;
import com.comp5348.store.model.Warehouse;
import com.comp5348.store.repository.WarehouseRepository;
import lombok.AllArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@AllArgsConstructor
public class WarehouseService {

    private final WarehouseRepository warehouseRepository;

    public void addWarehouse(WarehouseRequest request) {
        //TODO 优化ID生成逻辑
        String name = request.getName();
        if (Objects.isNull(name)) {
            throw new RuntimeException("Warehouse name is null");
        }
        Warehouse warehouse = new Warehouse();
        warehouse.setName(request.getName());
        warehouse.setLocation(request.getLocation());
        warehouseRepository.save(warehouse);
    }

    public List<WarehouseResponse> listWarehouse() {
        List<Warehouse> result = warehouseRepository.findAll();

        return result.stream()
                .map(warehouse -> {
                    WarehouseResponse response = new WarehouseResponse();
                    BeanUtils.copyProperties(warehouse, response, "id");
                    return response;
                })
                .collect(Collectors.toList());
    }
}
