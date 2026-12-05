package com.osaamisenhallinta.employee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.osaamisenhallinta.competency.Competency;
import com.osaamisenhallinta.competency.CompetencyType;
import com.osaamisenhallinta.testsupport.AbstractRepositoryTest;
import com.osaamisenhallinta.testsupport.TestDataFactory;
import com.osaamisenhallinta.user.User;
import com.osaamisenhallinta.user.UserRole;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@DataJpaTest
class EmployeeCompetencyRepositoryTest extends AbstractRepositoryTest {

  @Autowired private EmployeeCompetencyRepository employeeCompetencyRepository;

  @Autowired private TestEntityManager entityManager;

  private User employee;
  private Competency competency;
  private EmployeeCompetency employeeCompetency;

  private final Long nonExistingId = 999L;

  @BeforeEach
  void setUp() {
    employee =
        TestDataFactory.createUser(
            "John", "Employee", "test_EMPLOYEE@email.com", UserRole.EMPLOYEE);
    competency = new Competency("First Aid Certificate", CompetencyType.CERTIFICATION, null);
    employeeCompetency =
        new EmployeeCompetency(employee, competency, LocalDate.of(2026, 6, 2), null);

    entityManager.persist(employee);
    entityManager.persist(competency);
    entityManager.persist(employeeCompetency);
    entityManager.flush();
    entityManager.clear();
  }

  @Test
  void deleteByCompetencyId_ShouldDeleteMatchingRecordsAndKeepOtherCompetencies() {
    User secondEmployee =
        TestDataFactory.createUser("Jane", "Worker", "jane_WORKER@email.com", UserRole.EMPLOYEE);
    Competency otherCompetency =
        new Competency("Fire Safety Training", CompetencyType.TRAINING, 12);
    EmployeeCompetency secondEmployeeSameCompetency =
        new EmployeeCompetency(secondEmployee, competency, LocalDate.of(2026, 6, 2), null);
    EmployeeCompetency unrelatedCompetencyRecord =
        new EmployeeCompetency(
            employee, otherCompetency, LocalDate.of(2026, 6, 2), LocalDate.of(2027, 6, 2));

    entityManager.persist(secondEmployee);
    entityManager.persist(otherCompetency);
    entityManager.persist(secondEmployeeSameCompetency);
    entityManager.persist(unrelatedCompetencyRecord);
    entityManager.flush();
    entityManager.clear();

    employeeCompetencyRepository.deleteByCompetencyId(competency.getId());
    entityManager.flush();
    entityManager.clear();

    List<EmployeeCompetency> deletedCompetencyRecords =
        entityManager
            .getEntityManager()
            .createQuery(
                "SELECT e FROM EmployeeCompetency e WHERE e.competency.id = :id",
                EmployeeCompetency.class)
            .setParameter("id", competency.getId())
            .getResultList();

    List<EmployeeCompetency> otherCompetencyRecords =
        entityManager
            .getEntityManager()
            .createQuery(
                "SELECT e FROM EmployeeCompetency e WHERE e.competency.id = :id",
                EmployeeCompetency.class)
            .setParameter("id", otherCompetency.getId())
            .getResultList();

    assertTrue(deletedCompetencyRecords.isEmpty());
    assertEquals(1, otherCompetencyRecords.size());
  }

  @Test
  void deleteByCompetencyId_ShouldNotDeleteWhenNoMatchingRecordsExist() {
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
    EmployeeCompetency result =
        employeeCompetencyRepository.getEmployeeCompetencyOrThrow(
            employeeCompetency.getId(), employee.getId());

    assertNotNull(result);
    assertEquals(employeeCompetency.getId(), result.getId());
    assertEquals(employee.getId(), result.getEmployee().getId());
    assertEquals(competency.getId(), result.getCompetency().getId());
  }

  @Test
  void getEmployeeCompetencyOrThrow_ShouldThrowNotFoundWhenEmployeeCompetencyDoesNotExist() {
    ResponseStatusException exception =
        assertThrows(
            ResponseStatusException.class,
            () ->
                employeeCompetencyRepository.getEmployeeCompetencyOrThrow(
                    nonExistingId, employee.getId()));

    assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
  }

  @Test
  void getEmployeeCompetencyOrThrow_ShouldThrowNotFoundWhenEmployeeDoesNotExist() {
    ResponseStatusException exception =
        assertThrows(
            ResponseStatusException.class,
            () ->
                employeeCompetencyRepository.getEmployeeCompetencyOrThrow(
                    employeeCompetency.getId(), nonExistingId));

    assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
  }

  @Test
  void getEmployeeCompetencyOrThrow_ShouldThrowNotFoundWhenCompetencyBelongsToAnotherEmployee() {
    User otherEmployee =
        TestDataFactory.createUser("Jane", "Worker", "jane_WORKER@email.com", UserRole.EMPLOYEE);
    entityManager.persist(otherEmployee);
    entityManager.flush();
    entityManager.clear();

    ResponseStatusException exception =
        assertThrows(
            ResponseStatusException.class,
            () ->
                employeeCompetencyRepository.getEmployeeCompetencyOrThrow(
                    employeeCompetency.getId(), otherEmployee.getId()));

    assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
  }
}
