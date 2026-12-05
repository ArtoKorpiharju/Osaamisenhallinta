package com.osaamisenhallinta.unit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.osaamisenhallinta.testsupport.AbstractRepositoryTest;
import com.osaamisenhallinta.testsupport.TestDataFactory;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.orm.jpa.JpaObjectRetrievalFailureException;

@DataJpaTest
class UnitRepositoryTest extends AbstractRepositoryTest {

  @Autowired private UnitRepository unitRepository;

  @Autowired private TestEntityManager entityManager;

  private final Long nonExistentId = 999L;

  @Test
  void getByIdOrThrow_ShouldReturnMatchingUnitWhenExists() {
    Unit targetUnit = TestDataFactory.createUnit("Test unit");
    Unit otherUnit = TestDataFactory.createUnit("Other unit");
    entityManager.persist(targetUnit);
    entityManager.persist(otherUnit);
    entityManager.flush();
    entityManager.clear();

    Unit result = unitRepository.getByIdOrThrow(targetUnit.getId());

    assertNotNull(result);
    assertEquals(targetUnit.getId(), result.getId());
    assertEquals("Test unit", result.getName());
  }

  @Test
  void getByIdOrThrow_ShouldThrowWhenUnitDoesNotExist() {
    JpaObjectRetrievalFailureException exception =
        assertThrows(
            JpaObjectRetrievalFailureException.class,
            () -> unitRepository.getByIdOrThrow(nonExistentId));

    assertInstanceOf(EntityNotFoundException.class, exception.getCause());
  }
}
