package org.example.taskmanager

import org.example.taskmanager.TaskManagerApplication
import org.example.taskmanager.config.DatabaseConfig
import org.flywaydb.core.Flyway
import org.junit.jupiter.api.BeforeAll
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.context.TestPropertySource
import org.testcontainers.containers.PostgreSQLContainer
import org.testcontainers.junit.jupiter.Testcontainers

@SpringBootTest(classes = [TaskManagerApplication::class])
@Testcontainers
abstract class AbstractIntegrationTest {

    companion object {
        private val postgresContainer = PostgreSQLContainer("postgres:16-alpine").apply {
            withDatabaseName("testdb")
            withUsername("test")
            withPassword("test")
            start()
        }

        @JvmStatic
        @DynamicPropertySource
        fun properties(registry: DynamicPropertyRegistry) {
            registry.add("spring.datasource.url", postgresContainer::getJdbcUrl)
            registry.add("spring.datasource.username", postgresContainer::getUsername)
            registry.add("spring.datasource.password", postgresContainer::getPassword)
        }

        @JvmStatic
        @BeforeAll
        fun migrate() {
            Flyway.configure()
                .dataSource(
                    postgresContainer.jdbcUrl,
                    postgresContainer.username,
                    postgresContainer.password
                )
                .locations("classpath:db/migrations")
                .load()
                .migrate()
        }
    }
}