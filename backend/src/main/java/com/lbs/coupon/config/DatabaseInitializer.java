package com.lbs.coupon.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;

/**
 * Initializes DDL tables/indexes for either SQLite or MySQL without auto-seeding rows.
 */
@Component
@Order(1)
public class DatabaseInitializer implements ApplicationRunner {

    private final DataSource dataSource;
    private final JdbcTemplate jdbcTemplate;
    private final String dbPath;

    public DatabaseInitializer(
            DataSource dataSource,
            JdbcTemplate jdbcTemplate,
            @Value("${app.db.path:./data/lbs_coupon.db}") String dbPath) {
        this.dataSource = dataSource;
        this.jdbcTemplate = jdbcTemplate;
        this.dbPath = dbPath;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        String dbProduct;
        try (Connection conn = dataSource.getConnection()) {
            dbProduct = conn.getMetaData().getDatabaseProductName();
        }
        boolean isMySql = dbProduct != null && dbProduct.toLowerCase().contains("mysql");

        if (isMySql) {
            executeSchema("schema-mysql.sql");
        } else {
            ensureDbParentDirectory();
            // WAL mode must be set outside an active transaction in SQLite
            jdbcTemplate.execute("PRAGMA journal_mode = WAL");
            executeSchema("schema-sqlite.sql");
        }
        ensureVersionColumns(isMySql);
    }

    private void ensureVersionColumns(boolean isMySql) {
        for (String tableName : java.util.List.of("stores", "products")) {
            if (isMySql) {
                Integer count = jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM information_schema.columns "
                                + "WHERE table_schema = DATABASE() AND table_name = ? AND column_name = 'version'",
                        Integer.class,
                        tableName);
                if (count == null || count == 0) {
                    jdbcTemplate.execute("ALTER TABLE " + tableName + " ADD COLUMN version INT NOT NULL DEFAULT 0");
                }
            } else {
                java.util.List<String> columns = jdbcTemplate.query(
                        "PRAGMA table_info(" + tableName + ")",
                        (rs, rowNum) -> rs.getString("name"));
                if (!columns.contains("version")) {
                    jdbcTemplate.execute("ALTER TABLE " + tableName + " ADD COLUMN version INTEGER NOT NULL DEFAULT 0");
                }
            }
        }
    }

    private void ensureDbParentDirectory() throws IOException {
        Path parent = Path.of(dbPath).toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
    }

    private void executeSchema(String resourceName) throws IOException {
        ClassPathResource resource = new ClassPathResource(resourceName);
        String sql = resource.getContentAsString(StandardCharsets.UTF_8);
        String[] statements = sql.split(";");
        for (String statement : statements) {
            String trimmed = statement.trim();
            if (!trimmed.isEmpty()) {
                jdbcTemplate.execute(trimmed);
            }
        }
    }
}
