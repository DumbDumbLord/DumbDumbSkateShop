package com.comp5348.store.service;

import com.comp5348.store.dto.ProductRequest;
import com.comp5348.store.dto.ProductResponse;
import com.comp5348.store.dto.WarehouseResponse;
import com.comp5348.store.model.Product;
import com.comp5348.store.repository.ProductRepository;
import lombok.AllArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@AllArgsConstructor
public class ProductService {


    private final ProductRepository productRepository;



    public void addProduct(ProductRequest request) {
        Product product = new Product();
        //TODO 自动生成Sku
        product.setSku(request.getSku());
        product.setName(request.getName());
        product.setPrice(request.getPrice());

        productRepository.save(product);
    }

    public List<ProductResponse> listAllProduct() {
        List<Product> products = productRepository.findAll();

        return products.stream()
                .map(warehouse -> {
                    ProductResponse response = new ProductResponse();
                    BeanUtils.copyProperties(warehouse, response);
                    return response;
                })
                .collect(Collectors.toList());
    }


    public void updateProduct(Long id, ProductRequest request) {
        Product product = productRepository.findById(id).orElseThrow();
        product.setSku(request.getSku());
        product.setName(request.getName());
        product.setPrice(request.getPrice());
        productRepository.save(product);
    }
}
