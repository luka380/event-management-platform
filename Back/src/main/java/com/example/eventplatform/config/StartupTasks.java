package com.example.eventplatform.config;

import com.example.eventplatform.migration.V3__HashLegacyPasswords;
import com.example.eventplatform.services.DemoData;
import com.example.eventplatform.services.UserService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;
import jakarta.ejb.TransactionManagement;
import jakarta.ejb.TransactionManagementType;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.PersistenceUnit;
import org.flywaydb.core.Flyway;

import javax.sql.DataSource;

/** Gets the application ready before the first request. If any step fails, the deployment fails. */
@Singleton
@Startup
@TransactionManagement(TransactionManagementType.BEAN)
public class StartupTasks {
    @Resource(lookup = "java:jboss/datasources/PostgresDS")
    DataSource dataSource;
    @PersistenceUnit
    EntityManagerFactory entityManagerFactory;
    @Inject
    AppConfig config;
    @Inject
    UserService userService;
    @Inject
    DemoData demoData;

    @PostConstruct
    void run() {
        config.validate();
        migrateDatabase();
        userService.ensureAdminCanLogIn();
        userService.reportRenamedDuplicates();
        if (config.isDemoData()) {
            demoData.createIfEmpty();
        }
    }

    private void migrateDatabase() {
        Flyway.configure(getClass().getClassLoader())
                .dataSource(dataSource)
                .javaMigrations(new V3__HashLegacyPasswords())
                // A database from the first version has tables but no history. It matches migration 1.
                .baselineOnMigrate(true)
                .baselineVersion("1")
                .load()
                .migrate();
        try {
            entityManagerFactory.getSchemaManager().validate();
        } catch (Exception e) {
            throw new IllegalStateException("The database does not match the entities", e);
        }
    }
}
