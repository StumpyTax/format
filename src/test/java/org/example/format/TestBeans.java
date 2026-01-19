package org.example.format;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;

import javax.sql.DataSource;

@TestConfiguration
public class TestBeans {

    @Bean(initMethod = "start", destroyMethod = "stop")
    public PostgreSQLContainer postgresContainer() {
        return new PostgreSQLContainer("postgres:15");
    }

    @Bean
    public DataSource dataSource(PostgreSQLContainer postgresContainer) {
        var dataSource = new HikariDataSource();
        dataSource.setDriverClassName(postgresContainer.getDriverClassName());
        dataSource.setJdbcUrl(postgresContainer.getJdbcUrl());
        dataSource.setUsername(postgresContainer.getUsername());
        dataSource.setPassword(postgresContainer.getPassword());

        return dataSource;
    }

}
