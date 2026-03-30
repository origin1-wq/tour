package com.tour.service;

import com.tour.entity.ProductEntity;
import com.tour.repository.ProductRepository;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

@Service
public class ProductReadService {

  private final ProductRepository productRepository;

  public ProductReadService(ProductRepository productRepository) {
    this.productRepository = productRepository;
  }

  @Cacheable(cacheNames = "products", key = "#id", unless = "#result == null")
  public ProductEntity findByIdCached(Long id) {
    return productRepository.findById(id).orElse(null);
  }
}
