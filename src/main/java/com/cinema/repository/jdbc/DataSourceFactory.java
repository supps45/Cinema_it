package com.cinema.repository.jdbc;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import javax.sql.DataSource;

public final class DataSourceFactory {
    public static final String DEFAULT_JDBC_URL = "jdbc:sqlite:cinema.db";

    private DataSourceFactory() {
    }

    public static DataSource create() {
        String jdbcUrl = System.getProperty("DB_URL",
                System.getenv().getOrDefault("DB_URL", DEFAULT_JDBC_URL));
        return create(jdbcUrl);
    }

    public static DataSource create(String jdbcUrl) {
        HikariConfig config = new HikariConfig();
        // Tomcat's webapp classloader is invisible to DriverManager's ServiceLoader lookup.
        config.setDriverClassName("org.sqlite.JDBC");
        config.setJdbcUrl(jdbcUrl);
        config.addDataSourceProperty("foreign_keys", "true");
        config.addDataSourceProperty("busy_timeout", "5000");
        config.setConnectionInitSql("PRAGMA foreign_keys = ON");
        config.setMaximumPoolSize(5);
        return new HikariDataSource(config);
    }
}
