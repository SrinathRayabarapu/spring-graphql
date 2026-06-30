package com.javatechie.resource;

import com.javatechie.dto.ProductFilter;
import com.javatechie.dto.ProductInput;
import com.javatechie.dto.ProductPage;
import com.javatechie.dto.StockStatus;
import com.javatechie.entity.Product;
import com.javatechie.service.ProductService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.graphql.data.method.annotation.SubscriptionMapping;
import org.springframework.stereotype.Controller;
import reactor.core.publisher.Flux;

import java.util.List;

@Controller
public class ProductController {

    @Autowired
    private ProductService service;

    @QueryMapping
    public List<Product> getProducts() {
        return service.getProducts();
    }

    @QueryMapping
    public Product getProductById(@Argument int id) {
        return service.getProductById(id);
    }

    @QueryMapping
    public List<Product> getProductsByCategory(@Argument String category) {
        return service.getProductsByCategory(category);
    }

    @QueryMapping
    public List<Product> searchProducts(@Argument ProductFilter filter) {
        return service.searchProducts(filter);
    }

    @QueryMapping
    public ProductPage getProductsPage(@Argument int page,
                                       @Argument int size,
                                       @Argument ProductFilter filter) {
        return service.getProductsPage(page, size, filter);
    }

    @SchemaMapping(typeName = "Product", field = "stockStatus")
    public StockStatus stockStatus(Product product) {
        return service.resolveStockStatus(product);
    }

    @MutationMapping
    public Product createProduct(@Argument ProductInput input) {
        return service.createProduct(input);
    }

    @MutationMapping
    public Product updateStock(@Argument int id, @Argument int stock) {
        return service.updateStock(id, stock);
    }

    @MutationMapping
    public Product receiveNewShipment(@Argument int id, @Argument int quantity) {
        return service.receiveNewShipment(id, quantity);
    }

    @MutationMapping
    public boolean deleteProduct(@Argument int id) {
        return service.deleteProduct(id);
    }

    @SubscriptionMapping
    public Flux<Product> stockUpdated() {
        return service.stockUpdates();
    }
}
