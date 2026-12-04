package com.osaamisenhallinta.employee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.osaamisenhallinta.competency.Competency;
import com.osaamisenhallinta.competency.CompetencyType;
import com.osaamisenhallinta.user.User;
import com.osaamisenhallinta.user.UserRole;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@DataJpaTest
@Testcontainers
class EmployeeCompetencyRepositoryTest {
  @Autowired private EmployeeCompetencyRepository employeeCompetencyRepository;

  @Autowired private TestEntityManager entityManager;

  private User employee =
      new User("John", "Employee", "test_EMPLOYEE@email.com", UserRole.EMPLOYEE);
  private Competency competency =
      new Competency("First Aid Certificate", CompetencyType.CERTIFICATION, null);

  private EmployeeCompetency employeeCompetency =
      new EmployeeCompetency(employee, competency, LocalDate.of(2026, 06, 02), null);

  private final Long nonExistingId = 999L;

  @Container @ServiceConnection
  static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16-alpine");

  @Test
  void deleteByCompetencyId_ShouldDeleteEmployeeCompetency() {
    entityManager.persist(employee);
    entityManager.persist(competency);
    entityManager.persist(employeeCompetency);

    entityManager.flush(); // sends pending changes to the database
    entityManager.clear(); // removes entitites from the persistence context

    employeeCompetencyRepository.deleteByCompetencyId(competency.getId());

    entityManager.flush();
    entityManager.clear();

    List<EmployeeCompetency> remaining =
        entityManager
            .getEntityManager()
            .createQuery(
                "SELECT e FROM EmployeeCompetency e WHERE e.competency.id = :id",
                EmployeeCompetency.class)
            .setParameter("id", competency.getId())
            .getResultList();

    assertTrue(remaining.isEmpty());
  }

  @Test
  void deleteByCompetencyId_ShouldNotDeleteWhenNoMatchingRecordsExist() {
    entityManager.persist(employee);
    entityManager.persist(competency);
    entityManager.persist(employeeCompetency);

    entityManager.flush(); // sends pending changes to the database
    entityManager.clear(); // removes entitites from the persistence context

    employeeCompetencyRepository.deleteByCompetencyId(nonExistingId);

    entityManager.flush();
    entityManager.clear();

    List<EmployeeCompetency> remaining =
        entityManager
            .getEntityManager()
            .createQuery(
                "SELECT e FROM EmployeeCompetency e WHERE e.competency.id = :id",
                EmployeeCompetency.class)
            .setParameter("id", competency.getId())
            .getResultList();

    assertEquals(1, remaining.size());
  }

  @Test
  void getEmployeeCompetencyOrThrow_ShouldReturnEmployeeCompetencyWhenExists() {
    entityManager.persist(employee);
    entityManager.persist(competency);
    entityManager.persist(employeeCompetency);

    entityManager.flush(); // sends pending changes to the database
    entityManager.clear(); // removes entitites from the persistence context

    EmployeeCompetency result =
        employeeCompetencyRepository.getEmployeeCompetencyOrThrow(
            employeeCompetency.getId(), employee.getId());

    assertNotNull(result);
    assertEquals(employeeCompetency.getId(), result.getId());
    assertEquals(employee.getId(), result.getEmployee().getId());
    assertEquals(competency.getId(), result.getCompetency().getId());
  }

  @Test
  void getEmployeeCompetencyOrThrow_ShouldBubbleUpWhenEmployeeCompetencyDoesNotExist() {
    entityManager.persist(employee);
    entityManager.persist(competency);
    entityManager.persist(employeeCompetency);

    entityManager.flush(); // sends pending changes to the database
    entityManager.clear(); // removes entitites from the persistence context

    ResponseStatusException exception =
        assertThrows(
            ResponseStatusException.class,
            () ->
                employeeCompetencyRepository.getEmployeeCompetencyOrThrow(
                    nonExistingId, employee.getId()));

    assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
  }

  @Test
  void getEmployeeCompetencyOrThrow_ShouldBubbleUpWhenEmployeeDoesNotExist() {
    entityManager.persist(employee);
    entityManager.persist(competency);
    entityManager.persist(employeeCompetency);

    entityManager.flush(); // sends pending changes to the database
    entityManager.clear(); // removes entitites from the persistence context

    ResponseStatusException exception =
        assertThrows(
            ResponseStatusException.class,
            () ->
                employeeCompetencyRepository.getEmployeeCompetencyOrThrow(
                    employeeCompetency.getId(), nonExistingId));

    assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
  }
}
