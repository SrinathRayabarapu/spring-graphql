package com.javatechie.dto;

import com.javatechie.entity.Product;

import java.util.List;

public record ProductPage(List<Product> content, int page, int size, long totalElements, int totalPages) {
}
