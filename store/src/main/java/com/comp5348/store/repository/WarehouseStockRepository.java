// repository/WarehouseStockRepository.java
package com.comp5348.store.repository;
import com.comp5348.store.model.Product;
import com.comp5348.store.model.WarehouseStock;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface WarehouseStockRepository extends JpaRepository<WarehouseStock, Long> {
    // 选一个能满足数量的仓
    Optional<WarehouseStock> findFirstByProductIdAndQuantityGreaterThanEqualOrderByQuantityDesc(Long productId, Integer qty);

    Optional<WarehouseStock> findByWarehouseIdAndProductId(Long warehouseId, Long productId);

}
