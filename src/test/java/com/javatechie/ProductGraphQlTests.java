package com.javatechie;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.graphql.tester.AutoConfigureHttpGraphQlTester;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.graphql.test.tester.HttpGraphQlTester;

@SpringBootTest
@AutoConfigureHttpGraphQlTester
class ProductGraphQlTests {

    @Autowired
    private HttpGraphQlTester graphQlTester;

    @Test
    void getProductById_returnsProduct() {
        graphQlTester.document("""
                        query($id: ID!) {
                          getProductById(id: $id) {
                            id
                            name
                            stockStatus
                          }
                        }
                        """)
                .variable("id", 1)
                .execute()
                .path("getProductById.name")
                .entity(String.class)
                .isEqualTo("Laptop");
    }

    @Test
    void getProductById_notFound_returnsError() {
        graphQlTester.document("""
                        query {
                          getProductById(id: 99999) {
                            id
                          }
                        }
                        """)
                .execute()
                .errors()
                .satisfy(errors -> {
                    org.assertj.core.api.Assertions.assertThat(errors).hasSize(1);
                    org.assertj.core.api.Assertions.assertThat(errors.getFirst().getMessage())
                            .contains("Product not found");
                });
    }

    @Test
    void getProductsPage_returnsPagedResult() {
        graphQlTester.document("""
                        query {
                          getProductsPage(page: 0, size: 2) {
                            page
                            size
                            totalElements
                            content { id name }
                          }
                        }
                        """)
                .execute()
                .path("getProductsPage.size")
                .entity(Integer.class)
                .isEqualTo(2);
    }

    @Test
    void createProduct_withNegativeStock_returnsError() {
        graphQlTester.document("""
                        mutation {
                          createProduct(input: {
                            name: "Test"
                            category: "Test"
                            price: 10.0
                            stock: -1
                          }) {
                            id
                          }
                        }
                        """)
                .execute()
                .errors()
                .satisfy(errors -> org.assertj.core.api.Assertions.assertThat(errors).isNotEmpty());
    }
}
