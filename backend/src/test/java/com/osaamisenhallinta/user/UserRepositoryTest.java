package com.osaamisenhallinta.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.osaamisenhallinta.competency.Competency;
import com.osaamisenhallinta.competency.CompetencyType;
import com.osaamisenhallinta.employee.EmployeeCompetency;
import com.osaamisenhallinta.employee.EmployeeQualification;
import com.osaamisenhallinta.qualification.Qualification;
import com.osaamisenhallinta.unit.Unit;
import jakarta.persistence.EntityNotFoundException;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.orm.jpa.JpaObjectRetrievalFailureException;
import org.springframework.test.util.ReflectionTestUtils;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@DataJpaTest
@Testcontainers
class UserRepositoryTest {
    
  @Autowired private UserRepository userRepository;

  @Autowired private TestEntityManager entityManager;

  private Unit unit = new Unit("Test Unit");

  private Competency competency = new Competency(
      "First Aid Certificate",
      CompetencyType.CERTIFICATION, 
      null
  );

  private Qualification qualification = new Qualification(
      "First Aid Responder",
      Set.of(competency)
  );

  private User createEmployee(String email, Unit unit){
    User employee = new User("Test", "Employee", email, UserRole.EMPLOYEE);
    employee.getUnits().add(unit);

    EmployeeCompetency employeeCompetency = new EmployeeCompetency(
        employee, 
        competency, 
        LocalDate.of(2026, 06, 02),
         null
    );

    EmployeeQualification employeeQualification = new EmployeeQualification(
        employee,
        qualification,
        true
    );

    employee.getEmployeeCompetencies().add(employeeCompetency);
    employee.getEmployeeQualifications().add(employeeQualification);

    entityManager.persist(competency);
    entityManager.persist(qualification);
    entityManager.persist(employee);
    entityManager.persist(employeeCompetency);
    entityManager.persist(employeeQualification);

    return employee;
  }

  private User createSupervisor(String email, Unit unit){
    User supervisor = new User("Test", "Supervisor", email, UserRole.SUPERVISOR);
    supervisor.getUnits().add(unit);
    ReflectionTestUtils.setField(supervisor, "supervisedUnit", unit);
    entityManager.persist(supervisor);
    return supervisor;
  }

  private Long nonExistentId = 999L;

  @Container
  @ServiceConnection
   static PostgreSQLContainer postgres =
        new PostgreSQLContainer("postgres:16-alpine");

  
  @Test 
  void findAllByUnitIdWithDetails_ShouldReturnListWithOnlyOneUser() {
    final User employee = createEmployee("one@employee.com", unit);

    entityManager.persist(unit);

    entityManager.flush(); // sends pending changes to the database
    entityManager.clear(); // removes entitites from the persistence context

    List<User> result = userRepository.findAllByUnitIdWithDetails(unit.getId());

    assertThat(result).hasSize(1);
    assertEquals(result.get(0).getId(), employee.getId());
    assertThat(result.get(0).getEmployeeCompetencies()).hasSize(1);
    assertThat(result.get(0).getEmployeeQualifications()).hasSize(1);
  }

  @Test 
  void findAllByUnitIdWithDetails_ShouldReturnListWithMultipleUsers() {
    final User employee1 = createEmployee("one@employee.com", unit);
    final User employee2 = createEmployee("two@employee.com", unit);

    entityManager.persist(unit);

    entityManager.flush(); // sends pending changes to the database
    entityManager.clear(); // removes entitites from the persistence context

    List<User> result = userRepository.findAllByUnitIdWithDetails(unit.getId());

    assertThat(result).hasSize(2)
        .extracting(User::getId)
        .containsExactlyInAnyOrder(employee1.getId(), employee2.getId());

    for (User user : result) {
      assertThat(user.getEmployeeCompetencies()).hasSize(1);
      assertThat(user.getEmployeeQualifications()).hasSize(1);
    }
  }

  @Test 
  void findAllByUnitIdWithDetails_ShouldReturnEmptyWhenNoUsersExist() {
    entityManager.persist(unit);
    entityManager.flush(); // sends pending changes to the database
    entityManager.clear(); // removes entitites from the persistence context

    assertThat(userRepository.findAllByUnitIdWithDetails(unit.getId())).isEmpty();
  }

  @Test 
  void findAllByUnitIdWithDetails_ShouldReturnEmptyWhenUnitDoesNotExist() {
    assertThat(userRepository.findAllByUnitIdWithDetails(nonExistentId)).isEmpty();
  }

  @Test 
  void findAllByUnitId_ShouldReturnListWithOnlyOneUser() {
    final User employee = createEmployee("one@employee.com", unit);

    entityManager.persist(unit);

    entityManager.flush(); // sends pending changes to the database
    entityManager.clear(); // removes entitites from the persistence context

    List<User> result = userRepository.findAllByUnitId(unit.getId());

    assertThat(result).hasSize(1);
    assertEquals(result.get(0).getId(), employee.getId());
  }

  @Test 
  void findAllByUnitId_ShouldReturnListWithMultipleUsers() {
    final User employee = createEmployee("one@employee.com", unit);
    final User supervisor = createSupervisor("one@supervisor", unit);

    entityManager.persist(unit);

    entityManager.flush(); // sends pending changes to the database
    entityManager.clear(); // removes entitites from the persistence context

    List<User> result = userRepository.findAllByUnitId(unit.getId());

    assertThat(result).hasSize(2)
        .extracting(User::getId)
        .containsExactlyInAnyOrder(employee.getId(), supervisor.getId());
  }

  @Test 
  void findAllByUnitId_ShouldReturnEmptyWhenNoUsersExist() {
    entityManager.persist(unit);
    entityManager.flush(); // sends pending changes to the database
    entityManager.clear(); // removes entitites from the persistence context

    assertThat(userRepository.findAllByUnitId(unit.getId())).isEmpty();
  }

  @Test 
  void findAllByUnitId_ShouldReturnEmptyWhenUnitDoesNotExist() {
    assertThat(userRepository.findAllByUnitId(nonExistentId)).isEmpty();
  }

  @Test 
  void findSupervisorsByUnitId_ShouldReturnListWithOnlyOneSupervisor() {
    final User supervisor = createSupervisor("one@supervisor.com", unit);

    entityManager.persist(unit);

    entityManager.flush(); // sends pending changes to the database
    entityManager.clear(); // removes entitites from the persistence context

    List<User> result = userRepository.findSupervisorsByUnitId(unit.getId());

    assertThat(result).hasSize(1);
    assertEquals(result.get(0).getId(), supervisor.getId());
  }

  @Test 
  void findSupervisorsByUnitId_ShouldReturnListWithMultipleSupervisors() {
    final User supervisor1 = createSupervisor("one@supervisor.com", unit);
    final User supervisor2 = createSupervisor("two@supervisor.com", unit);

    entityManager.persist(unit);

    entityManager.flush(); // sends pending changes to the database
    entityManager.clear(); // removes entitites from the persistence context

    List<User> result = userRepository.findSupervisorsByUnitId(unit.getId());

    assertThat(result).hasSize(2)
        .extracting(User::getId)
        .containsExactlyInAnyOrder(supervisor1.getId(), supervisor2.getId());
  }

  @Test 
  void findSupervisorsByUnitId_ShouldReturnEmptyWhenNoSupervisorsExist() {
    entityManager.persist(unit);
    entityManager.flush(); // sends pending changes to the database
    entityManager.clear(); // removes entitites from the persistence context

    assertThat(userRepository.findSupervisorsByUnitId(unit.getId())).isEmpty();
  }

  @Test 
  void findSupervisorsByUnitId_ShouldReturnEmptyWhenUnitDoesNotExist() {
    assertThat(userRepository.findSupervisorsByUnitId(nonExistentId)).isEmpty();
  }

  @Test 
  void getEmployeeByIdOrThrow_ShouldReturnUser() {
    User employee = createEmployee("one@employee.com", unit);

    entityManager.persist(unit);

    entityManager.flush(); // sends pending changes to the database
    entityManager.clear(); // removes entitites from the persistence context

    User result = userRepository.getEmployeeByIdOrThrow(employee.getId());

    assertNotNull(result);
    assertEquals(result.getId(), employee.getId());
    assertEquals(result.getRole(), employee.getRole());
  }

  @Test 
  void getEmployeeByIdOrThrow_ShouldThrowWhenEmployeeDoesNotExist() {
    JpaObjectRetrievalFailureException exception = assertThrows(
        JpaObjectRetrievalFailureException.class,
        () -> userRepository.getEmployeeByIdOrThrow(nonExistentId));

    assertInstanceOf(EntityNotFoundException.class, exception.getCause());
  }

  @Test 
  void getEmployeeByIdOrThrow_ShouldThrowWhenUserIsNotEmployee() {
    User supervisor = createSupervisor("one@supervisor.com", unit);

    entityManager.persist(unit);

    entityManager.flush(); // sends pending changes to the database
    entityManager.clear(); // removes entitites from the persistence context

    JpaObjectRetrievalFailureException exception = assertThrows(
        JpaObjectRetrievalFailureException.class,
        () -> userRepository.getEmployeeByIdOrThrow(supervisor.getId()));

    assertInstanceOf(EntityNotFoundException.class, exception.getCause());
  }
}