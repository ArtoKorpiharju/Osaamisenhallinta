package com.osaamisenhallinta.unit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.orm.jpa.JpaObjectRetrievalFailureException;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@DataJpaTest
@Testcontainers
class UnitRepositoryTest {
    
  @Autowired private UnitRepository unitRepository;

  @Autowired private TestEntityManager entityManager;

  private Unit unit = new Unit("Test unit");

  private Long nonExistentId = 999L;

  @Container
  @ServiceConnection
   static PostgreSQLContainer postgres =
        new PostgreSQLContainer("postgres:16-alpine");

  @Test 
  void getByIdOrThrow_ShouldReturnUnit() {
    entityManager.persist(unit);

    entityManager.flush(); // sends pending changes to the database
    entityManager.clear(); // removes entitites from the persistence

    Unit result = unitRepository.getByIdOrThrow(unit.getId());

    assertNotNull(result);
    assertEquals(result.getId(), unit.getId());
    assertEquals(result.getName(), unit.getName());
  }

  @Test 
  void getByIdOrThrow_ShouldThrowWhenUnitDoesNotExist() {
    JpaObjectRetrievalFailureException exception = assertThrows(
        JpaObjectRetrievalFailureException.class,
        () -> unitRepository.getByIdOrThrow(nonExistentId));

    assertInstanceOf(EntityNotFoundException.class, exception.getCause());
  }
}
