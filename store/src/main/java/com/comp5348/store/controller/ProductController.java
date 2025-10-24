package com.comp5348.store.controller;

import com.comp5348.store.dto.ProductRequest;
import com.comp5348.store.dto.ProductResponse;
import com.comp5348.store.service.ProductService;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/product")
@AllArgsConstructor
public class ProductController {

    private ProductService productService;



    @PostMapping
    public ResponseEntity<Void> addProduct(@RequestBody ProductRequest request) {
        productService.addProduct(request);
        return ResponseEntity.ok().build();
    }


    @PutMapping("/{productId}")
    public ResponseEntity<Void> updateProduct(@PathVariable Long productId, @RequestBody ProductRequest request) {
        productService.updateProduct(productId, request);
        return ResponseEntity.ok().build();
    }


    @GetMapping("/list")
    public ResponseEntity<List<ProductResponse>> listAllProduct() {
        return ResponseEntity.ok(productService.listAllProduct());
    }
}
