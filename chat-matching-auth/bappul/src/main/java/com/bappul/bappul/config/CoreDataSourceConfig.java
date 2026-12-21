package com.bappul.bappul.config;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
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
    // ★★★ 수정: aimatch 패키지 및 상위 패키지(com.bappul.bappul) 대신 하위 핵심 패키지만 명시적으로 나열하여 충돌 방지 ★★★
    basePackages = {
        "com.bappul.bappul.user", 
        "com.bappul.bappul.chat", 
        "com.bappul.bappul.order", 
        "com.bappul.bappul.cart", 
        "com.bappul.bappul.menu", 
        "com.bappul.bappul.store", 
        "com.bappul.bappul.cartItem", 
        "com.bappul.bappul.orderItem",
        "com.bappul.bappul.payment"
    }, 
    entityManagerFactoryRef = "coreEntityManagerFactory",
    transactionManagerRef = "coreTransactionManager"
)
public class CoreDataSourceConfig {

    // @Primary: 이 데이터소스를 기본값으로 사용하도록 지정합니다. (기존 코드 호환성 유지)
    @Bean
    @Primary
    @ConfigurationProperties("spring.datasource") // 접두사 없는 표준 설정 사용
    public DataSourceProperties coreDataSourceProperties() {
        return new DataSourceProperties();
    }

    @Bean
    @Primary
    @ConfigurationProperties("spring.datasource.hikari")
    public DataSource coreDataSource(@Qualifier("coreDataSourceProperties") DataSourceProperties properties) {
        // H2 드라이버를 위한 설정이 application.properties에 없다면 여기에 명시할 수도 있지만,
        // 현재는 properties 파일에 정의된 spring.datasource.* 설정을 따르도록 합니다.
        return properties.initializeDataSourceBuilder().type(HikariDataSource.class).build();
    }

    @Primary
    @Bean
    public LocalContainerEntityManagerFactoryBean coreEntityManagerFactory(
            @Qualifier("coreDataSource") DataSource coreDataSource) {
        
        LocalContainerEntityManagerFactoryBean em = new LocalContainerEntityManagerFactoryBean();
        em.setDataSource(coreDataSource);
        // ★★★ 수정: 스캔 패키지 목록을 @EnableJpaRepositories와 동일하게 유지 ★★★
        em.setPackagesToScan(
            "com.bappul.bappul.user", 
            "com.bappul.bappul.chat", 
            "com.bappul.bappul.order", 
            "com.bappul.bappul.cart", 
            "com.bappul.bappul.menu", 
            "com.bappul.bappul.store", 
            "com.bappul.bappul.cartItem", 
            "com.bappul.bappul.orderItem",
            "com.bappul.bappul.payment"
        ); 
        em.setPersistenceUnitName("corePersistenceUnit");

        JpaVendorAdapter vendorAdapter = new HibernateJpaVendorAdapter();
        em.setJpaVendorAdapter(vendorAdapter);

        // Core DB는 로컬 MySQL을 사용하므로 H2 Dialect 대신 MySQL8Dialect를 사용해야 합니다.
        Map<String, Object> properties = new HashMap<>();
        properties.put("hibernate.hbm2ddl.auto", "update"); 
        properties.put("hibernate.dialect", "org.hibernate.dialect.MySQL8Dialect"); // ★ 수정: application.properties에 맞게 변경
        properties.put("hibernate.show_sql", true); 
        em.setJpaPropertyMap(properties);
        
        return em;
    }

    @Primary
    @Bean
    public PlatformTransactionManager coreTransactionManager(
            @Qualifier("coreEntityManagerFactory") EntityManagerFactory coreEntityManagerFactory) {
        return new JpaTransactionManager(coreEntityManagerFactory);
    }
}