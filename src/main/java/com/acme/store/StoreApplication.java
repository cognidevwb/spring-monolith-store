package com.acme.store;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * The whole store ships as one deployable. Customer accounts, product
 * catalog + inventory, ordering, payments and notifications are all
 * compiled into this single jar and share one database connection.
 */
@SpringBootApplication
public class StoreApplication {
    public static void main(String[] args) {
        SpringApplication.run(StoreApplication.class, args);
    }
}
