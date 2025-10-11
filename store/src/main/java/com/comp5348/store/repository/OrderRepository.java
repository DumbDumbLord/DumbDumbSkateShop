// repository/OrderRepository.java
package com.comp5348.store.repository;
import com.comp5348.store.model.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface OrderRepository extends JpaRepository<Order, Long> {
    Optional<Order> findByIdempotencyKey(String key);
}
