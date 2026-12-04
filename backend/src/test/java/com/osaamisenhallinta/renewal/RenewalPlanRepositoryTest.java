package com.osaamisenhallinta.renewal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.osaamisenhallinta.competency.Competency;
import com.osaamisenhallinta.competency.CompetencyType;
import com.osaamisenhallinta.employee.EmployeeCompetency;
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

@DataJpaTest
class RenewalPlanRepositoryTest extends AbstractRepositoryTest {

  @Autowired private RenewalPlanRepository renewalPlanRepository;

  @Autowired private TestEntityManager entityManager;

  private User employee;
  private Competency competency;
  private EmployeeCompetency employeeCompetency;
  private RenewalPlan renewalPlan;

  private final Long nonExistingId = 999L;

  @BeforeEach
  void setUp() {
    employee =
        TestDataFactory.createUser(
            "John", "Employee", "test_EMPLOYEE@email.com", UserRole.EMPLOYEE);
    competency = new Competency("First Aid Certificate", CompetencyType.CERTIFICATION, null);
    employeeCompetency =
        new EmployeeCompetency(employee, competency, LocalDate.of(2026, 6, 2), null);
    renewalPlan = new RenewalPlan(LocalDate.now().plusDays(14), "Please renew this");

    entityManager.persist(employee);
    entityManager.persist(competency);
    entityManager.persist(employeeCompetency);

    employeeCompetency.setRenewalPlan(renewalPlan);
    renewalPlan.setEmployeeCompetency(employeeCompetency);
    entityManager.persist(renewalPlan);

    entityManager.flush();
    entityManager.clear();
  }

  @Test
  void deleteByCompetencyId_ShouldDeleteMatchingRenewalPlansAndKeepOthers() {
    User secondEmployee =
        TestDataFactory.createUser("Jane", "Worker", "jane_WORKER@email.com", UserRole.EMPLOYEE);
    Competency otherCompetency =
        new Competency("Fire Safety Training", CompetencyType.TRAINING, 12);

    EmployeeCompetency secondEmployeeSameCompetency =
        new EmployeeCompetency(secondEmployee, competency, LocalDate.of(2026, 6, 2), null);
    RenewalPlan secondEmployeeRenewalPlan =
        new RenewalPlan(LocalDate.now().plusDays(21), "Second renewal plan");
    secondEmployeeSameCompetency.setRenewalPlan(secondEmployeeRenewalPlan);
    secondEmployeeRenewalPlan.setEmployeeCompetency(secondEmployeeSameCompetency);

    EmployeeCompetency unrelatedEmployeeCompetency =
        new EmployeeCompetency(
            employee, otherCompetency, LocalDate.of(2026, 6, 2), LocalDate.of(2027, 6, 2));
    RenewalPlan unrelatedRenewalPlan =
        new RenewalPlan(LocalDate.now().plusDays(30), "Keep this renewal plan");
    unrelatedEmployeeCompetency.setRenewalPlan(unrelatedRenewalPlan);
    unrelatedRenewalPlan.setEmployeeCompetency(unrelatedEmployeeCompetency);

    entityManager.persist(secondEmployee);
    entityManager.persist(otherCompetency);
    entityManager.persist(secondEmployeeSameCompetency);
    entityManager.persist(secondEmployeeRenewalPlan);
    entityManager.persist(unrelatedEmployeeCompetency);
    entityManager.persist(unrelatedRenewalPlan);
    entityManager.flush();
    entityManager.clear();

    renewalPlanRepository.deleteByCompetencyId(competency.getId());
    entityManager.flush();
    entityManager.clear();

    List<RenewalPlan> deletedCompetencyPlans =
        entityManager
            .getEntityManager()
            .createQuery(
                "SELECT rp FROM RenewalPlan rp WHERE rp.employeeCompetency.competency.id = :id",
                RenewalPlan.class)
            .setParameter("id", competency.getId())
            .getResultList();

    List<RenewalPlan> otherCompetencyPlans =
        entityManager
            .getEntityManager()
            .createQuery(
                "SELECT rp FROM RenewalPlan rp WHERE rp.employeeCompetency.competency.id = :id",
                RenewalPlan.class)
            .setParameter("id", otherCompetency.getId())
            .getResultList();

    assertTrue(deletedCompetencyPlans.isEmpty());
    assertEquals(1, otherCompetencyPlans.size());
  }

  @Test
  void deleteByCompetencyId_ShouldNotDeleteWhenNoMatchingRecordsExist() {
    renewalPlanRepository.deleteByCompetencyId(nonExistingId);
    entityManager.flush();
    entityManager.clear();

    List<RenewalPlan> remaining =
        entityManager
            .getEntityManager()
            .createQuery(
                "SELECT rp FROM RenewalPlan rp WHERE rp.employeeCompetency.competency.id = :id",
                RenewalPlan.class)
            .setParameter("id", competency.getId())
            .getResultList();

    assertEquals(1, remaining.size());
  }
}
