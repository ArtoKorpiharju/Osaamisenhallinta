package com.osaamisenhallinta.testsupport;

import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Shared PostgreSQL Testcontainer for all @DataJpaTest suites. */
public abstract class AbstractRepositoryTest {

  @ServiceConnection
  static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16-alpine");

  static {
    postgres.start();
  }
}
