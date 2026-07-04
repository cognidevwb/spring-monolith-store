package com.acme.store;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * The whole store ships as one deployable. Customer accounts, product
 * catalog + inventory, ordering, payments, shipping, notifications,
 * reporting and the nightly batch jobs are all compiled into this
 * single jar and share one database connection.
 */
@SpringBootApplication
@EnableScheduling
public class StoreApplication {
    public static void main(String[] args) {
        SpringApplication.run(StoreApplication.class, args);
    }
}
