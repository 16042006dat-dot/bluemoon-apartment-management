package com.bluemoon.backend.config;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertTrue;

class SchemaCompatibilityConfigTest {

    @Test
    void addsMissingResidentColumnsOnLegacyMainDatabaseAndIsIdempotent() throws Exception {
        DriverManagerDataSource dataSource = new DriverManagerDataSource(
                "jdbc:h2:mem:legacy_main_test;MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");

        try (Connection conn = dataSource.getConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute("""
                    CREATE TABLE residents (
                        id BIGINT AUTO_INCREMENT PRIMARY KEY,
                        apartment_id BIGINT NOT NULL,
                        full_name VARCHAR(100) NOT NULL,
                        dob DATE NULL,
                        id_card VARCHAR(20) NULL,
                        relation VARCHAR(30) NOT NULL,
                        status VARCHAR(20) NOT NULL DEFAULT 'RESIDENT',
                        created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
                    )
                    """);
        }

        SchemaCompatibilityConfig.SchemaCompatibilityMigrator migrator =
                new SchemaCompatibilityConfig.SchemaCompatibilityMigrator(dataSource);

        // Chạy lần 1: tự bổ sung 4 cột thiếu từ nhánh main
        migrator.migrate();
        // Chạy lần 2: idempotent, không báo lỗi khi cột đã tồn tại
        migrator.migrate();

        Set<String> columns = new HashSet<>();
        try (Connection conn = dataSource.getConnection()) {
            DatabaseMetaData meta = conn.getMetaData();
            try (ResultSet rs = meta.getColumns(conn.getCatalog(), conn.getSchema(), "RESIDENTS", null)) {
                while (rs.next()) {
                    columns.add(rs.getString("COLUMN_NAME").toLowerCase(Locale.ROOT));
                }
            }
        }

        assertTrue(columns.contains("gender"));
        assertTrue(columns.contains("temp_start_date"));
        assertTrue(columns.contains("temp_end_date"));
        assertTrue(columns.contains("temp_note"));
    }
}
