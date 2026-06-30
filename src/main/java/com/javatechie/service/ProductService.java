package com.javatechie.service;

import com.javatechie.dto.ProductFilter;
import com.javatechie.dto.ProductInput;
import com.javatechie.dto.ProductPage;
import com.javatechie.dto.StockStatus;
import com.javatechie.entity.Product;
import com.javatechie.exception.ProductNotFoundException;
import com.javatechie.repository.ProductRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

import java.util.List;

@Service
public class ProductService {

    private static final int LOW_STOCK_THRESHOLD = 5;

    private final Sinks.Many<Product> stockUpdates = Sinks.many().multicast().onBackpressureBuffer();

    @Autowired
    private ProductRepository repository;

    public List<Product> getProducts() {
        return repository.findAll();
    }

    public Product getProductById(int id) {
        return findProductOrThrow(id);
    }

    public List<Product> getProductsByCategory(String category) {
        return repository.findByCategory(category);
    }

    public List<Product> searchProducts(ProductFilter filter) {
        ProductFilter safeFilter = filter != null ? filter : new ProductFilter(null, null, null);
        return repository.search(safeFilter.category(), safeFilter.minPrice(), safeFilter.maxPrice());
    }

    public ProductPage getProductsPage(int page, int size, ProductFilter filter) {
        int safePage = Math.max(page, 0);
        int safeSize = size > 0 ? size : 5;
        ProductFilter safeFilter = filter != null ? filter : new ProductFilter(null, null, null);

        Page<Product> result = repository.search(
                safeFilter.category(),
                safeFilter.minPrice(),
                safeFilter.maxPrice(),
                PageRequest.of(safePage, safeSize)
        );

        return new ProductPage(
                result.getContent(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages()
        );
    }

    public Product createProduct(ProductInput input) {
        if (input.stock() < 0) {
            throw new IllegalArgumentException("Stock cannot be negative");
        }
        Product product = new Product(input.name(), input.category(), input.price(), input.stock());
        return repository.save(product);
    }

    public Product updateStock(int id, int stock) {
        if (stock < 0) {
            throw new IllegalArgumentException("Stock cannot be negative");
        }
        Product existingProduct = findProductOrThrow(id);
        existingProduct.setStock(stock);
        Product saved = repository.save(existingProduct);
        publishStockUpdate(saved);
        return saved;
    }

    public Product receiveNewShipment(int id, int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Shipment quantity must be positive");
        }
        Product existingProduct = findProductOrThrow(id);
        existingProduct.setStock(existingProduct.getStock() + quantity);
        Product saved = repository.save(existingProduct);
        publishStockUpdate(saved);
        return saved;
    }

    public boolean deleteProduct(int id) {
        Product existingProduct = findProductOrThrow(id);
        repository.delete(existingProduct);
        return true;
    }

    public StockStatus resolveStockStatus(Product product) {
        if (product.getStock() == null || product.getStock() == 0) {
            return StockStatus.OUT_OF_STOCK;
        }
        if (product.getStock() <= LOW_STOCK_THRESHOLD) {
            return StockStatus.LOW_STOCK;
        }
        return StockStatus.IN_STOCK;
    }

    public Flux<Product> stockUpdates() {
        return stockUpdates.asFlux();
    }

    private Product findProductOrThrow(int id) {
        return repository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));
    }

    private void publishStockUpdate(Product product) {
        stockUpdates.tryEmitNext(product);
    }
}
