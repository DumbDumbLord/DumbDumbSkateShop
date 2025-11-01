package com.comp5348.store.controller;

import com.comp5348.store.dto.ProductView;
import com.comp5348.store.model.Product;
import com.comp5348.store.repository.ProductRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/products")
@CrossOrigin(origins = {"http://localhost:3000", "http://localhost:3001"})
public class ProductController {

    private final ProductRepository productRepository;

    public ProductController(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @GetMapping
    public ResponseEntity<List<ProductView>> getAllProducts() {
        List<ProductView> products = productRepository.findAll()
            .stream()
            .map(this::toView)
            .collect(Collectors.toList());
        return ResponseEntity.ok(products);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductView> getProduct(@PathVariable Long id) {
        return productRepository.findById(id)
            .map(this::toView)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<ProductView> createProduct(@RequestBody Product product) {
        Product saved = productRepository.save(product);
        return ResponseEntity.ok(toView(saved));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProductView> updateProduct(@PathVariable Long id, @RequestBody Product product) {
        return productRepository.findById(id)
            .map(existing -> {
                existing.setSku(product.getSku());
                existing.setName(product.getName());
                existing.setPrice(product.getPrice());
                return ResponseEntity.ok(toView(productRepository.save(existing)));
            })
            .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProduct(@PathVariable Long id) {
        if (productRepository.existsById(id)) {
            productRepository.deleteById(id);
            return ResponseEntity.ok().build();
        }
        return ResponseEntity.notFound().build();
    }

    private ProductView toView(Product p) {
        return new ProductView(p.getId(), p.getSku(), p.getName(), p.getPrice());
    }
}




