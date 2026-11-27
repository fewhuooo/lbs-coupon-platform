package com.lbs.coupon.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Ensures SQLite database file, WAL mode, and schema DDL exist on startup without auto-seeding rows.
 */
@Component
public class DatabaseInitializer implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;
    private final String dbPath;

    public DatabaseInitializer(
            JdbcTemplate jdbcTemplate,
            @Value("${app.db.path:./data/lbs_coupon.db}") String dbPath) {
        this.jdbcTemplate = jdbcTemplate;
        this.dbPath = dbPath;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        ensureDbParentDirectory();
        // WAL mode must be set outside an active transaction in SQLite
        jdbcTemplate.execute("PRAGMA journal_mode = WAL");
        executeSchema();
    }

    private void ensureDbParentDirectory() throws IOException {
        Path parent = Path.of(dbPath).toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
    }

    private void executeSchema() throws IOException {
        ClassPathResource resource = new ClassPathResource("schema.sql");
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
