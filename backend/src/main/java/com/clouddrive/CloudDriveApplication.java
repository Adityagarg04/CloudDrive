package com.clouddrive;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * CloudDrive Application — Entry Point.
 *
 * This is the single class that starts the entire Spring Boot application.
 *
 * @SpringBootApplication is a convenience meta-annotation that combines:
 *
 *   1. @Configuration
 *      Marks this class as a source of Spring bean definitions.
 *      We can define @Bean methods here if needed.
 *
 *   2. @EnableAutoConfiguration
 *      Tells Spring Boot to automatically configure the application
 *      based on the libraries found on the classpath.
 *      Examples:
 *        - Finds mysql-connector-j    → auto-configures a DataSource
 *        - Finds spring-boot-security → enables security with default settings
 *        - Finds springdoc-openapi    → enables Swagger UI at /swagger-ui.html
 *        - Finds flyway-core          → runs migrations on startup (Phase 3+)
 *      We override these defaults in Phase 4 with our own @Configuration classes.
 *
 *   3. @ComponentScan
 *      Scans the "com.clouddrive" package and ALL sub-packages for:
 *        @Component, @Service, @Repository, @Controller, @RestController, etc.
 *      Every annotated class is automatically registered as a Spring Bean.
 *
 * @EnableJpaAuditing
 *   Activates Spring Data JPA's auditing infrastructure.
 *   Without this, @CreatedDate and @LastModifiedDate in BaseEntity are IGNORED.
 *   With this, Spring automatically sets those timestamps on every entity save.
 *   Think of it as a global "ON switch" for audit fields across the whole application.
 *
 * This pattern is called Inversion of Control (IoC) — Spring manages
 * object creation and wiring, not your code.
 */
@SpringBootApplication
@EnableJpaAuditing
public class CloudDriveApplication {

    public static void main(String[] args) {
        SpringApplication.run(CloudDriveApplication.class, args);
    }
}
