package com.lbs.coupon.config;

import org.apache.ibatis.mapping.DatabaseIdProvider;
import org.apache.ibatis.mapping.VendorDatabaseIdProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Properties;

/**
 * Registers MyBatis databaseId mapping so XML mappers support both SQLite and MySQL seamlessly.
 */
@Configuration
public class MyBatisConfig {

    @Bean
    public DatabaseIdProvider databaseIdProvider() {
        VendorDatabaseIdProvider provider = new VendorDatabaseIdProvider();
        Properties props = new Properties();
        props.setProperty("SQLite", "sqlite");
        props.setProperty("MySQL", "mysql");
        provider.setProperties(props);
        return provider;
    }
}
