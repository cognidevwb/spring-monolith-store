package com.acme.store.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/**
 * One persistence unit for the whole app. Every repository, across every
 * domain, is scanned here and shares the single datasource configured in
 * application.yml — which is exactly why a checkout can wrap customer,
 * catalog, order and payment writes in one @Transactional method today.
 */
@Configuration
@EnableTransactionManagement
@EnableJpaRepositories(basePackages = "com.acme.store.repository")
public class PersistenceConfig {
}
