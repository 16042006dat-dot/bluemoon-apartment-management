package com.bluemoon.backend.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tự động bổ sung các cột mở rộng của nhánh td vào DB cũ (ví dụ DB tạo sẵn từ nhánh main)
 * trước khi Hibernate chạy ddl-auto=validate.
 *
 * - An toàn khi chuyển từ main -> td: tự thêm các cột còn thiếu mà không mất dữ liệu cũ.
 * - An toàn khi chuyển ngược td -> main: các cột thêm mới đều cho phép NULL nên main bỏ qua bình thường.
 * - Tương thích cả MySQL 8 và H2 (test).
 */
@Configuration
public class SchemaCompatibilityConfig {

    private static final String MIGRATOR_BEAN_NAME = "schemaCompatibilityMigrator";
    private static final String SQL_INIT_BEAN_NAME = "dataSourceScriptDatabaseInitializer";
    private static final String EMF_BEAN_NAME = "entityManagerFactory";

    @Bean
    public static BeanFactoryPostProcessor schemaCompatibilityDependsOnPostProcessor() {
        return beanFactory -> {
            if (beanFactory.containsBeanDefinition(EMF_BEAN_NAME)
                    && beanFactory.containsBeanDefinition(MIGRATOR_BEAN_NAME)) {
                addDependency(beanFactory.getBeanDefinition(EMF_BEAN_NAME), MIGRATOR_BEAN_NAME);
            }
            if (beanFactory.containsBeanDefinition(SQL_INIT_BEAN_NAME)
                    && beanFactory.containsBeanDefinition(MIGRATOR_BEAN_NAME)) {
                addDependency(beanFactory.getBeanDefinition(MIGRATOR_BEAN_NAME), SQL_INIT_BEAN_NAME);
            }
        };
    }

    private static void addDependency(BeanDefinition definition, String dependencyBeanName) {
        Set<String> deps = new LinkedHashSet<>();
        if (definition.getDependsOn() != null) {
            deps.addAll(Arrays.asList(definition.getDependsOn()));
        }
        deps.add(dependencyBeanName);
        definition.setDependsOn(deps.toArray(String[]::new));
    }

    @Bean(name = MIGRATOR_BEAN_NAME)
    public SchemaCompatibilityMigrator schemaCompatibilityMigrator(DataSource dataSource) {
        return new SchemaCompatibilityMigrator(dataSource);
    }

    public static class SchemaCompatibilityMigrator implements InitializingBean {

        private static final Logger log = LoggerFactory.getLogger(SchemaCompatibilityMigrator.class);

        private static final Map<String, String> RESIDENT_EXTRA_COLUMNS = new LinkedHashMap<>();
        private static final Map<String, String> USER_EXTRA_COLUMNS = new LinkedHashMap<>();
        private static final Map<String, String> BILL_EXTRA_COLUMNS = new LinkedHashMap<>();
        private static final Map<String, String> PERIOD_EXTRA_COLUMNS = new LinkedHashMap<>();
        private static final Map<String, String> VEHICLE_EXTRA_COLUMNS = new LinkedHashMap<>();
        static {
            RESIDENT_EXTRA_COLUMNS.put("gender", "VARCHAR(10) NULL");
            RESIDENT_EXTRA_COLUMNS.put("temp_start_date", "DATE NULL");
            RESIDENT_EXTRA_COLUMNS.put("temp_end_date", "DATE NULL");
            RESIDENT_EXTRA_COLUMNS.put("temp_note", "VARCHAR(255) NULL");

            USER_EXTRA_COLUMNS.put("id_card", "VARCHAR(20) NULL");
            USER_EXTRA_COLUMNS.put("gender", "VARCHAR(10) NULL");
            USER_EXTRA_COLUMNS.put("avatar_url", "VARCHAR(255) NULL");

            BILL_EXTRA_COLUMNS.put("note", "VARCHAR(500) NULL");
            BILL_EXTRA_COLUMNS.put("payment_proof_url", "VARCHAR(255) NULL");
            BILL_EXTRA_COLUMNS.put("payment_proof_uploaded_at", "DATETIME NULL");

            // Xóa mềm (deleted_key = 0: dòng đang dùng)
            for (Map<String, String> columns : java.util.List.of(BILL_EXTRA_COLUMNS, PERIOD_EXTRA_COLUMNS, VEHICLE_EXTRA_COLUMNS)) {
                columns.put("deleted_at", "DATETIME NULL");
                columns.put("deleted_by", "BIGINT NULL");
                columns.put("deleted_key", "BIGINT NOT NULL DEFAULT 0");
            }
            VEHICLE_EXTRA_COLUMNS.put("covering_bill_id", "BIGINT NULL");
        }

        private final DataSource dataSource;

        public SchemaCompatibilityMigrator(DataSource dataSource) {
            this.dataSource = dataSource;
        }

        @Override
        public void afterPropertiesSet() throws Exception {
            migrate();
        }

        public void migrate() throws SQLException {
            try (Connection conn = dataSource.getConnection()) {
                DatabaseMetaData meta = conn.getMetaData();
                String catalog = conn.getCatalog();
                String schema = conn.getSchema();

                ensureColumns(conn, meta, catalog, schema, "residents", RESIDENT_EXTRA_COLUMNS);
                ensureColumns(conn, meta, catalog, schema, "users", USER_EXTRA_COLUMNS);
                ensureColumns(conn, meta, catalog, schema, "bills", BILL_EXTRA_COLUMNS);
                ensureColumns(conn, meta, catalog, schema, "fee_periods", PERIOD_EXTRA_COLUMNS);
                ensureColumns(conn, meta, catalog, schema, "vehicles", VEHICLE_EXTRA_COLUMNS);
            }
        }

        private static void ensureColumns(
                Connection conn, DatabaseMetaData meta, String catalog, String schema,
                String targetTable, Map<String, String> extraColumns) throws SQLException {
            String actualTable = findExistingTableName(meta, catalog, schema, targetTable);
            if (actualTable == null) {
                return;
            }
            Set<String> existingColumns = getExistingColumnsLowerCase(meta, catalog, schema, actualTable);
            for (Map.Entry<String, String> entry : extraColumns.entrySet()) {
                String columnName = entry.getKey();
                String columnDef = entry.getValue();
                if (!existingColumns.contains(columnName)) {
                    String ddl = "ALTER TABLE " + actualTable + " ADD COLUMN " + columnName + " " + columnDef;
                    try (Statement stmt = conn.createStatement()) {
                        stmt.execute(ddl);
                    }
                    log.info("SchemaCompatibilityMigrator: Đã tự động bổ sung cột {}.{} ({})",
                            actualTable, columnName, columnDef);
                }
            }
        }

        private static String findExistingTableName(DatabaseMetaData meta, String catalog, String schema, String target)
                throws SQLException {
            try (ResultSet rs = meta.getTables(catalog, schema, "%", new String[]{"TABLE"})) {
                while (rs.next()) {
                    String tableName = rs.getString("TABLE_NAME");
                    if (tableName != null && tableName.equalsIgnoreCase(target)) {
                        return tableName;
                    }
                }
            }
            return null;
        }

        private static Set<String> getExistingColumnsLowerCase(
                DatabaseMetaData meta, String catalog, String schema, String tableName) throws SQLException {
            Set<String> cols = new HashSet<>();
            try (ResultSet rs = meta.getColumns(catalog, schema, tableName, null)) {
                while (rs.next()) {
                    String colName = rs.getString("COLUMN_NAME");
                    if (colName != null) {
                        cols.add(colName.toLowerCase(Locale.ROOT));
                    }
                }
            }
            return cols;
        }
    }
}
