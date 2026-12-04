package com.osaamisenhallinta.employee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.osaamisenhallinta.competency.Competency;
import com.osaamisenhallinta.competency.CompetencyType;
import com.osaamisenhallinta.qualification.Qualification;
import com.osaamisenhallinta.user.User;
import com.osaamisenhallinta.user.UserRole;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import java.util.Set;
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
class EmployeeQualificationRepositoryTest {
  @Autowired private EmployeeQualificationRepository employeeQualificationRepository;

  @Autowired private TestEntityManager entityManager;

  private User employee =
      new User("John", "Employee", "test_EMPLOYEE@email.com", UserRole.EMPLOYEE);

  private Competency competency =
      new Competency("First Aid Certificate", CompetencyType.CERTIFICATION, null);

  private Qualification qualification =
      new Qualification("First Aid Responder", Set.of(competency));

  private EmployeeQualification employeeQualification =
      new EmployeeQualification(employee, qualification, true);

  private final Long nonExistingId = 999L;

  @Container @ServiceConnection
  static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16-alpine");

  @Test
  void deleteByQualificationId_ShouldDeleteEmployeeQualification() {
    entityManager.persist(employee);
    entityManager.persist(competency);
    entityManager.persist(qualification);
    entityManager.persist(employeeQualification);

    entityManager.flush(); // sends pending changes to the database
    entityManager.clear(); // removes entitites from the persistence context

    employeeQualificationRepository.deleteByQualificationId(qualification.getId());

    entityManager.flush();
    entityManager.clear();

    List<EmployeeQualification> remaining =
        entityManager
            .getEntityManager()
            .createQuery(
                "SELECT e FROM EmployeeQualification e WHERE e.qualification.id = :id",
                EmployeeQualification.class)
            .setParameter("id", qualification.getId())
            .getResultList();

    assertTrue(remaining.isEmpty());
  }

  @Test
  void deleteByQualificationId_ShouldNotDeleteWhenNoMatchingRecordsExist() {
    entityManager.persist(employee);
    entityManager.persist(competency);
    entityManager.persist(qualification);
    entityManager.persist(employeeQualification);

    entityManager.flush(); // sends pending changes to the database
    entityManager.clear(); // removes entitites from the persistence context

    employeeQualificationRepository.deleteByQualificationId(nonExistingId);

    entityManager.flush();
    entityManager.clear();

    List<EmployeeQualification> remaining =
        entityManager
            .getEntityManager()
            .createQuery(
                "SELECT e FROM EmployeeQualification e WHERE e.qualification.id = :id",
                EmployeeQualification.class)
            .setParameter("id", qualification.getId())
            .getResultList();

    assertEquals(1, remaining.size());
  }

  @Test
  void getByEmployeeIdAndEmployeeQualificationIdOrThrow_ShouldReturnQualificationWhenExist() {
    entityManager.persist(employee);
    entityManager.persist(competency);
    entityManager.persist(qualification);
    entityManager.persist(employeeQualification);

    entityManager.flush(); // sends pending changes to the database
    entityManager.clear(); // removes entitites from the persistence context

    EmployeeQualification result =
        employeeQualificationRepository.getByEmployeeIdAndEmployeeQualificationIdOrThrow(
            employee.getId(), employeeQualification.getId());

    assertNotNull(result);
    assertEquals(employeeQualification.getId(), result.getId());
    assertEquals(employee.getId(), result.getEmployee().getId());
    assertEquals(qualification.getId(), result.getQualification().getId());
  }

  @Test
  void getByEmployeeIdAndEmployeeQualificationIdOrThrow_ShouldThrowWhenQualificationDoesNotExist() {
    entityManager.persist(employee);
    entityManager.persist(competency);
    entityManager.persist(qualification);
    entityManager.persist(employeeQualification);

    entityManager.flush(); // sends pending changes to the database
    entityManager.clear(); // removes entitites from the persistence context

    JpaObjectRetrievalFailureException exception =
        assertThrows(
            JpaObjectRetrievalFailureException.class,
            () ->
                employeeQualificationRepository.getByEmployeeIdAndEmployeeQualificationIdOrThrow(
                    employee.getId(), nonExistingId));

    assertInstanceOf(EntityNotFoundException.class, exception.getCause());
  }

  @Test
  void getByEmployeeIdAndEmployeeQualificationIdOrThrow_ShouldThrowWhenEmployeeDoesNotExist() {
    entityManager.persist(employee);
    entityManager.persist(competency);
    entityManager.persist(qualification);
    entityManager.persist(employeeQualification);

    entityManager.flush(); // sends pending changes to the database
    entityManager.clear(); // removes entitites from the persistence context

    JpaObjectRetrievalFailureException exception =
        assertThrows(
            JpaObjectRetrievalFailureException.class,
            () ->
                employeeQualificationRepository.getByEmployeeIdAndEmployeeQualificationIdOrThrow(
                    nonExistingId, employeeQualification.getId()));

    assertInstanceOf(EntityNotFoundException.class, exception.getCause());
  }
}
