package com.bappul.bappul.config;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.JpaVendorAdapter;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import jakarta.persistence.EntityManagerFactory;

import javax.sql.DataSource;
import java.util.HashMap;
import java.util.Map;

@Configuration
@EnableTransactionManagement
@EnableJpaRepositories(
    basePackages = "com.bappul.bappul.aimatch", // AI Match 엔티티만 관리
    entityManagerFactoryRef = "aiMatchEntityManagerFactory",
    transactionManagerRef = "aiMatchTransactionManager"
)
public class AiMatchDataSourceConfig {

    @Bean
    @ConfigurationProperties("spring.datasource.aimatch") // aimatch 접두사 설정 사용
    public DataSourceProperties aiMatchDataSourceProperties() {
        return new DataSourceProperties();
    }

    @Bean
    @ConfigurationProperties("spring.datasource.aimatch.hikari")
    public DataSource aiMatchDataSource(@Qualifier("aiMatchDataSourceProperties") DataSourceProperties properties) {
        return properties.initializeDataSourceBuilder().type(HikariDataSource.class).build();
    }

    @Bean
    public LocalContainerEntityManagerFactoryBean aiMatchEntityManagerFactory(
            @Qualifier("aiMatchDataSource") DataSource aiMatchDataSource) {

        LocalContainerEntityManagerFactoryBean em = new LocalContainerEntityManagerFactoryBean();
        em.setDataSource(aiMatchDataSource);
        em.setPackagesToScan("com.bappul.bappul.aimatch"); 
        em.setPersistenceUnitName("aiMatchPersistenceUnit");

        JpaVendorAdapter vendorAdapter = new HibernateJpaVendorAdapter();
        em.setJpaVendorAdapter(vendorAdapter);

        Map<String, Object> properties = new HashMap<>();
        // 1. 테이블 재생성을 위해 임시로 'create'로 변경
        properties.put("hibernate.hbm2ddl.auto", "none"); 
        properties.put("hibernate.dialect", "org.hibernate.dialect.MySQLDialect"); 
        properties.put("hibernate.show_sql", true);
        
        // ★★★ 핵심 수정: Naming Strategy 강제 적용 (카멜 케이스 -> 스네이크 케이스) ★★★
        properties.put("hibernate.physical_naming_strategy", 
                       "org.hibernate.boot.model.naming.CamelCaseToUnderscoresNamingStrategy");
        // 이 전략을 사용하면 userId -> user_id, createdAt -> created_at 으로 컬럼이 생성됩니다.

        em.setJpaPropertyMap(properties);
        
        return em;
    }

    @Bean
    public PlatformTransactionManager aiMatchTransactionManager(
            @Qualifier("aiMatchEntityManagerFactory") EntityManagerFactory aiMatchEntityManagerFactory) {
        return new JpaTransactionManager(aiMatchEntityManagerFactory);
    }
}