package com.osaamisenhallinta.employee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.osaamisenhallinta.competency.Competency;
import com.osaamisenhallinta.competency.CompetencyType;
import com.osaamisenhallinta.qualification.Qualification;
import com.osaamisenhallinta.testsupport.AbstractRepositoryTest;
import com.osaamisenhallinta.testsupport.TestDataFactory;
import com.osaamisenhallinta.user.User;
import com.osaamisenhallinta.user.UserRole;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.orm.jpa.JpaObjectRetrievalFailureException;

@DataJpaTest
class EmployeeQualificationRepositoryTest extends AbstractRepositoryTest {

  @Autowired private EmployeeQualificationRepository employeeQualificationRepository;

  @Autowired private TestEntityManager entityManager;

  private User employee;
  private Competency competency;
  private Qualification qualification;
  private EmployeeQualification employeeQualification;

  private final Long nonExistingId = 999L;

  @BeforeEach
  void setUp() {
    employee =
        TestDataFactory.createUser(
            "John", "Employee", "test_EMPLOYEE@email.com", UserRole.EMPLOYEE);
    competency = new Competency("First Aid Certificate", CompetencyType.CERTIFICATION, null);
    qualification = new Qualification("First Aid Responder", Set.of(competency));
    employeeQualification = new EmployeeQualification(employee, qualification, true);

    entityManager.persist(employee);
    entityManager.persist(competency);
    entityManager.persist(qualification);
    entityManager.persist(employeeQualification);
    entityManager.flush();
    entityManager.clear();
  }

  @Test
  void deleteByQualificationId_ShouldDeleteMatchingRecordsAndKeepOtherQualifications() {
    User secondEmployee =
        TestDataFactory.createUser("Jane", "Worker", "jane_WORKER@email.com", UserRole.EMPLOYEE);
    Qualification otherQualification = new Qualification("Fire Safety Officer", Set.of(competency));
    EmployeeQualification secondEmployeeSameQualification =
        new EmployeeQualification(secondEmployee, qualification, false);
    EmployeeQualification unrelatedQualificationRecord =
        new EmployeeQualification(employee, otherQualification, true);

    entityManager.persist(secondEmployee);
    entityManager.persist(otherQualification);
    entityManager.persist(secondEmployeeSameQualification);
    entityManager.persist(unrelatedQualificationRecord);
    entityManager.flush();
    entityManager.clear();

    employeeQualificationRepository.deleteByQualificationId(qualification.getId());
    entityManager.flush();
    entityManager.clear();

    List<EmployeeQualification> deletedQualificationRecords =
        entityManager
            .getEntityManager()
            .createQuery(
                "SELECT e FROM EmployeeQualification e WHERE e.qualification.id = :id",
                EmployeeQualification.class)
            .setParameter("id", qualification.getId())
            .getResultList();

    List<EmployeeQualification> otherQualificationRecords =
        entityManager
            .getEntityManager()
            .createQuery(
                "SELECT e FROM EmployeeQualification e WHERE e.qualification.id = :id",
                EmployeeQualification.class)
            .setParameter("id", otherQualification.getId())
            .getResultList();

    assertTrue(deletedQualificationRecords.isEmpty());
    assertEquals(1, otherQualificationRecords.size());
  }

  @Test
  void deleteByQualificationId_ShouldNotDeleteWhenNoMatchingRecordsExist() {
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
  void getByEmployeeIdAndEmployeeQualificationIdOrThrow_ShouldReturnQualificationWhenExists() {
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
    JpaObjectRetrievalFailureException exception =
        assertThrows(
            JpaObjectRetrievalFailureException.class,
            () ->
                employeeQualificationRepository.getByEmployeeIdAndEmployeeQualificationIdOrThrow(
                    nonExistingId, employeeQualification.getId()));

    assertInstanceOf(EntityNotFoundException.class, exception.getCause());
  }

  @Test
  void
      getByEmployeeIdAndEmployeeQualificationIdOrThrow_ShouldThrowWhenQualificationBelongsToAnotherEmployee() {
    User otherEmployee =
        TestDataFactory.createUser("Jane", "Worker", "jane_WORKER@email.com", UserRole.EMPLOYEE);
    entityManager.persist(otherEmployee);
    entityManager.flush();
    entityManager.clear();

    JpaObjectRetrievalFailureException exception =
        assertThrows(
            JpaObjectRetrievalFailureException.class,
            () ->
                employeeQualificationRepository.getByEmployeeIdAndEmployeeQualificationIdOrThrow(
                    otherEmployee.getId(), employeeQualification.getId()));

    assertInstanceOf(EntityNotFoundException.class, exception.getCause());
  }
}
