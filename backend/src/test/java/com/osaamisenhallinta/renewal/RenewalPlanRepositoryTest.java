package com.osaamisenhallinta.renewal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.osaamisenhallinta.competency.Competency;
import com.osaamisenhallinta.competency.CompetencyType;
import com.osaamisenhallinta.employee.EmployeeCompetency;
import com.osaamisenhallinta.user.User;
import com.osaamisenhallinta.user.UserRole;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@DataJpaTest
@Testcontainers
class RenewalPlanRepositoryTest {
    
  @Autowired private RenewalPlanRepository renewalPlanRepository;

  @Autowired private TestEntityManager entityManager;

  private User employee = new User(
      "John",
      "Employee",
      "test_EMPLOYEE@email.com",
      UserRole.EMPLOYEE
  );

  private Competency competency = new Competency(
      "First Aid Certificate", 
      CompetencyType.CERTIFICATION, 
      null
  );

  private EmployeeCompetency employeeCompetency = new EmployeeCompetency(
      employee,
      competency,
      LocalDate.of(2026, 06, 02),
      null
  );

  private RenewalPlan renewalPlan = new RenewalPlan(
      LocalDate.of(2026, 06, 16),
      "Please renew this"
  );

  private final Long nonExistingId = 999L;

  @Container
  @ServiceConnection
   static PostgreSQLContainer postgres =
        new PostgreSQLContainer("postgres:16-alpine");

  @Test 
  void deleteByCompetencyId_ShouldDeleteRenewalPlan() {
    entityManager.persist(employee);
    entityManager.persist(competency);
    entityManager.persist(employeeCompetency);

    employeeCompetency.setRenewalPlan(renewalPlan);
    renewalPlan.setEmployeeCompetency(employeeCompetency);

    entityManager.persist(renewalPlan);

    entityManager.flush(); // sends pending changes to the database
    entityManager.clear(); // removes entitites from the persistence context

    renewalPlanRepository.deleteByCompetencyId(competency.getId());

    entityManager.flush();
    entityManager.clear();

    List<RenewalPlan> remaining = entityManager.getEntityManager()
        .createQuery(
            "SELECT rp FROM RenewalPlan rp WHERE rp.employeeCompetency.competency.id = :id",
            RenewalPlan.class)
        .setParameter("id", competency.getId())
        .getResultList();
      
    assertTrue(remaining.isEmpty());
  }

  @Test 
  void deleteByCompetencyId_ShouldNotDeleteWhenNoMatchingRecordsExist() {
    entityManager.persist(employee);
    entityManager.persist(competency);
    entityManager.persist(employeeCompetency);

    employeeCompetency.setRenewalPlan(renewalPlan);
    renewalPlan.setEmployeeCompetency(employeeCompetency);

    entityManager.persist(renewalPlan);

    entityManager.flush(); // sends pending changes to the database
    entityManager.clear(); // removes entitites from the persistence context

    renewalPlanRepository.deleteByCompetencyId(nonExistingId);

    entityManager.flush();
    entityManager.clear();

    List<RenewalPlan> remaining = entityManager.getEntityManager()
        .createQuery(
            "SELECT rp FROM RenewalPlan rp WHERE rp.employeeCompetency.competency.id = :id",
            RenewalPlan.class)
        .setParameter("id", competency.getId())
        .getResultList();
      
    assertEquals(1, remaining.size());
  }
}


