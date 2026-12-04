package com.osaamisenhallinta.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.osaamisenhallinta.competency.Competency;
import com.osaamisenhallinta.competency.CompetencyType;
import com.osaamisenhallinta.employee.EmployeeCompetency;
import com.osaamisenhallinta.employee.EmployeeQualification;
import com.osaamisenhallinta.qualification.Qualification;
import com.osaamisenhallinta.testsupport.AbstractRepositoryTest;
import com.osaamisenhallinta.testsupport.TestDataFactory;
import com.osaamisenhallinta.unit.Unit;
import jakarta.persistence.EntityNotFoundException;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.orm.jpa.JpaObjectRetrievalFailureException;
import org.springframework.test.util.ReflectionTestUtils;

@DataJpaTest
class UserRepositoryTest extends AbstractRepositoryTest {

  @Autowired private UserRepository userRepository;

  @Autowired private TestEntityManager entityManager;

  private Unit unit;
  private Competency competency;
  private Competency secondCompetency;
  private Qualification qualification;
  private Qualification secondQualification;

  private final Long nonExistentId = 999L;

  @BeforeEach
  void setUp() {
    unit = TestDataFactory.createUnit("Test Unit");
    competency = new Competency("First Aid Certificate", CompetencyType.CERTIFICATION, null);
    secondCompetency = new Competency("Fire Safety Training", CompetencyType.TRAINING, 12);
    qualification = new Qualification("First Aid Responder", Set.of(competency));
    secondQualification = new Qualification("Fire Warden", Set.of(secondCompetency));

    entityManager.persist(unit);
    entityManager.persist(competency);
    entityManager.persist(secondCompetency);
    entityManager.persist(qualification);
    entityManager.persist(secondQualification);
    entityManager.flush();
    entityManager.clear();
  }

  private User createEmployee(String email, Unit targetUnit) {
    User employee = TestDataFactory.createUser("Test", "Employee", email, UserRole.EMPLOYEE);
    employee.getUnits().add(targetUnit);

    EmployeeCompetency employeeCompetency =
        new EmployeeCompetency(employee, competency, LocalDate.of(2026, 6, 2), null);
    EmployeeQualification employeeQualification =
        new EmployeeQualification(employee, qualification, true);

    employee.getEmployeeCompetencies().add(employeeCompetency);
    employee.getEmployeeQualifications().add(employeeQualification);

    entityManager.persist(employee);
    entityManager.persist(employeeCompetency);
    entityManager.persist(employeeQualification);

    return employee;
  }

  private User createSupervisor(String email, Unit supervisedUnit, Unit memberUnit) {
    User supervisor = TestDataFactory.createUser("Test", "Supervisor", email, UserRole.SUPERVISOR);
    if (memberUnit != null) {
      supervisor.getUnits().add(memberUnit);
    }
    ReflectionTestUtils.setField(supervisor, "supervisedUnit", supervisedUnit);
    entityManager.persist(supervisor);
    return supervisor;
  }

  @Test
  void findAllByUnitIdWithDetails_ShouldDeduplicateCartesianProductAndIgnoreOtherUnits() {
    Unit otherUnit = TestDataFactory.createUnit("Other Unit");
    entityManager.persist(otherUnit);

    User employee = createEmployee("one@employee.com", unit);
    EmployeeCompetency extraCompetency =
        new EmployeeCompetency(employee, secondCompetency, LocalDate.of(2026, 6, 2), null);
    EmployeeQualification extraQualification =
        new EmployeeQualification(employee, secondQualification, false);
    employee.getEmployeeCompetencies().add(extraCompetency);
    employee.getEmployeeQualifications().add(extraQualification);
    entityManager.persist(extraCompetency);
    entityManager.persist(extraQualification);

    createEmployee("other@employee.com", otherUnit);

    entityManager.flush();
    entityManager.clear();

    List<User> result = userRepository.findAllByUnitIdWithDetails(unit.getId());

    assertThat(result).hasSize(1);
    User fetched = result.get(0);
    assertEquals(employee.getId(), fetched.getId());
    assertTrue(Hibernate.isInitialized(fetched.getEmployeeCompetencies()));
    assertTrue(Hibernate.isInitialized(fetched.getEmployeeQualifications()));
    assertThat(fetched.getEmployeeCompetencies()).hasSize(2);
    assertThat(fetched.getEmployeeQualifications()).hasSize(2);
  }

  @Test
  void findAllByUnitIdWithDetails_ShouldReturnUserWithEmptyCollectionsDueToLeftJoinFetch() {
    User employeeWithoutDetails =
        TestDataFactory.createUser(
            "empty@employee.com", "Empty", "empty@employee.com", UserRole.EMPLOYEE);
    employeeWithoutDetails.getUnits().add(unit);
    entityManager.persist(employeeWithoutDetails);

    entityManager.flush();
    entityManager.clear();

    List<User> result = userRepository.findAllByUnitIdWithDetails(unit.getId());

    assertThat(result).hasSize(1);
    User fetched = result.get(0);
    assertEquals(employeeWithoutDetails.getId(), fetched.getId());
    assertTrue(Hibernate.isInitialized(fetched.getEmployeeCompetencies()));
    assertTrue(Hibernate.isInitialized(fetched.getEmployeeQualifications()));
    assertThat(fetched.getEmployeeCompetencies()).isEmpty();
    assertThat(fetched.getEmployeeQualifications()).isEmpty();
  }

  @Test
  void findAllByUnitIdWithDetails_ShouldReturnListWithMultipleUsers() {
    User employee1 = createEmployee("one@employee.com", unit);
    User employee2 = createEmployee("two@employee.com", unit);

    entityManager.flush();
    entityManager.clear();

    List<User> result = userRepository.findAllByUnitIdWithDetails(unit.getId());

    assertThat(result)
        .hasSize(2)
        .extracting(User::getId)
        .containsExactlyInAnyOrder(employee1.getId(), employee2.getId());

    for (User user : result) {
      assertThat(user.getEmployeeCompetencies()).hasSize(1);
      assertThat(user.getEmployeeQualifications()).hasSize(1);
    }
  }

  @Test
  void findAllByUnitIdWithDetails_ShouldReturnEmptyWhenNoUsersExist() {
    assertThat(userRepository.findAllByUnitIdWithDetails(unit.getId())).isEmpty();
  }

  @Test
  void findAllByUnitIdWithDetails_ShouldReturnEmptyWhenUnitDoesNotExist() {
    assertThat(userRepository.findAllByUnitIdWithDetails(nonExistentId)).isEmpty();
  }

  @Test
  void findAllByUnitId_ShouldReturnListWithOnlyOneUserAndIgnoreOtherUnits() {
    Unit otherUnit = TestDataFactory.createUnit("Other Unit");
    entityManager.persist(otherUnit);

    User employee = createEmployee("one@employee.com", unit);
    createEmployee("other@employee.com", otherUnit);

    entityManager.flush();
    entityManager.clear();

    List<User> result = userRepository.findAllByUnitId(unit.getId());

    assertThat(result).hasSize(1);
    assertEquals(employee.getId(), result.get(0).getId());
  }

  @Test
  void findAllByUnitId_ShouldReturnListWithMultipleUsers() {
    User employee = createEmployee("one@employee.com", unit);
    User supervisor = createSupervisor("one@supervisor.com", unit, unit);

    entityManager.flush();
    entityManager.clear();

    List<User> result = userRepository.findAllByUnitId(unit.getId());

    assertThat(result)
        .hasSize(2)
        .extracting(User::getId)
        .containsExactlyInAnyOrder(employee.getId(), supervisor.getId());
  }

  @Test
  void findAllByUnitId_ShouldReturnEmptyWhenNoUsersExist() {
    assertThat(userRepository.findAllByUnitId(unit.getId())).isEmpty();
  }

  @Test
  void findAllByUnitId_ShouldReturnEmptyWhenUnitDoesNotExist() {
    assertThat(userRepository.findAllByUnitId(nonExistentId)).isEmpty();
  }

  @Test
  void
      findSupervisorsByUnitId_ShouldMatchBySupervisedUnitAndExcludeUnitMembersSupervisingElsewhere() {
    Unit otherUnit = TestDataFactory.createUnit("Other Unit");
    entityManager.persist(otherUnit);

    User supervisorOfTargetUnit = createSupervisor("target@supervisor.com", unit, null);
    createSupervisor("other@supervisor.com", otherUnit, unit);
    createEmployee("one@employee.com", unit);

    entityManager.flush();
    entityManager.clear();

    List<User> result = userRepository.findSupervisorsByUnitId(unit.getId());

    assertThat(result).hasSize(1);
    assertEquals(supervisorOfTargetUnit.getId(), result.get(0).getId());
  }

  @Test
  void findSupervisorsByUnitId_ShouldReturnListWithMultipleSupervisors() {
    User supervisor1 = createSupervisor("one@supervisor.com", unit, unit);
    User supervisor2 = createSupervisor("two@supervisor.com", unit, null);

    entityManager.flush();
    entityManager.clear();

    List<User> result = userRepository.findSupervisorsByUnitId(unit.getId());

    assertThat(result)
        .hasSize(2)
        .extracting(User::getId)
        .containsExactlyInAnyOrder(supervisor1.getId(), supervisor2.getId());
  }

  @Test
  void findSupervisorsByUnitId_ShouldReturnEmptyWhenNoSupervisorsExist() {
    assertThat(userRepository.findSupervisorsByUnitId(unit.getId())).isEmpty();
  }

  @Test
  void findSupervisorsByUnitId_ShouldReturnEmptyWhenUnitDoesNotExist() {
    assertThat(userRepository.findSupervisorsByUnitId(nonExistentId)).isEmpty();
  }

  @Test
  void getEmployeeByIdOrThrow_ShouldReturnUser() {
    User employee = createEmployee("one@employee.com", unit);

    entityManager.flush();
    entityManager.clear();

    User result = userRepository.getEmployeeByIdOrThrow(employee.getId());

    assertNotNull(result);
    assertEquals(employee.getId(), result.getId());
    assertEquals(UserRole.EMPLOYEE, result.getRole());
  }

  @Test
  void getEmployeeByIdOrThrow_ShouldThrowWhenEmployeeDoesNotExist() {
    JpaObjectRetrievalFailureException exception =
        assertThrows(
            JpaObjectRetrievalFailureException.class,
            () -> userRepository.getEmployeeByIdOrThrow(nonExistentId));

    assertInstanceOf(EntityNotFoundException.class, exception.getCause());
  }

  @Test
  void getEmployeeByIdOrThrow_ShouldThrowWhenUserIsNotEmployee() {
    User supervisor = createSupervisor("one@supervisor.com", unit, unit);

    entityManager.flush();
    entityManager.clear();

    JpaObjectRetrievalFailureException exception =
        assertThrows(
            JpaObjectRetrievalFailureException.class,
            () -> userRepository.getEmployeeByIdOrThrow(supervisor.getId()));

    assertInstanceOf(EntityNotFoundException.class, exception.getCause());
  }
}
