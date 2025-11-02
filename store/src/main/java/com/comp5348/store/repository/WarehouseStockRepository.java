// repository/WarehouseStockRepository.java
package com.comp5348.store.repository;
import com.comp5348.store.model.WarehouseStock;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface WarehouseStockRepository extends JpaRepository<WarehouseStock, Long> {
    // Select a warehouse that can satisfy the quantity
    Optional<WarehouseStock> findFirstByProductIdAndQuantityGreaterThanEqualOrderByQuantityDesc(Long productId, Integer qty);
}
