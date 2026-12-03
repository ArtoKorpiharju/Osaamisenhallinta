package com.osaamisenhallinta.qualification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.osaamisenhallinta.competency.Competency;
import com.osaamisenhallinta.competency.CompetencyStatus;
import com.osaamisenhallinta.competency.CompetencyType;
import com.osaamisenhallinta.employee.EmployeeCompetency;
import com.osaamisenhallinta.testsupport.TestDataFactory;
import com.osaamisenhallinta.user.User;
import com.osaamisenhallinta.user.UserRole;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class QualificationEvaluatorTest {
  @InjectMocks private QualificationEvaluator qualificationEvaluator;

  private User employee = TestDataFactory.userWithId(
        1L, "Test", "Employee", "test@email.com", UserRole.EMPLOYEE);

  private Competency competency1 = TestDataFactory.competencyWithId(
        1L, "Fire Safety", CompetencyType.TRAINING, 12);

  private Competency competency2 = TestDataFactory.competencyWithId(
        2L, "First Aid", CompetencyType.TRAINING, 12);

  @Test 
  void evaluateQualification_ShouldReturnQualifiedWhenRequirementsNull() {
    Qualification qualification = TestDataFactory.qualificationWithId(
        1L, "Test", Set.of());

    ReflectionTestUtils.setField(qualification, "requiredCompetencies", null);

    QualificationEvaluationResult result =
        qualificationEvaluator.evaluateQualification(qualification, null);

    assertEquals(QualificationStatus.QUALIFIED, result.status());
    assertEquals(0, result.totalRequirementsCount());
    assertEquals(0, result.metRequirementsCount());
    assertTrue(result.requirementStatuses().isEmpty());
  }

  @Test 
  void evaluateQualification_ShouldReturnQualifiedWhenRequirementsEmpty() {
    Qualification qualification = TestDataFactory.qualificationWithId(
        1L, "Test", Set.of());

    QualificationEvaluationResult result =
        qualificationEvaluator.evaluateQualification(qualification, List.of());

    assertEquals(QualificationStatus.QUALIFIED, result.status());
    assertEquals(0, result.totalRequirementsCount());
    assertTrue(result.requirementStatuses().isEmpty());
  }

  @Test
  void evaluateQualification_ShouldReturnNotQualifiedWhenCompetencyIsMissing() {
    Qualification qualification = TestDataFactory.qualificationWithId(
        1L, "Test", Set.of(competency1));

    QualificationEvaluationResult result =
        qualificationEvaluator.evaluateQualification(qualification, List.of());

    assertEquals(QualificationStatus.NOT_QUALIFIED, result.status());
    assertEquals(CompetencyStatus.MISSING,
        result.requirementStatuses().get(0).status());
  }

  @Test
  void evaluateQualification_ShouldReturnNotQualifiedWhenCompetencyIsExpired() {
    Qualification qualification = TestDataFactory.qualificationWithId(
        1L, "Test", Set.of(competency1));

    EmployeeCompetency ec =
        TestDataFactory.employeeCompetencyWithId(
            1L,
            employee,
            competency1,
            LocalDate.now().minusMonths(12),
            LocalDate.now().minusDays(1));

    QualificationEvaluationResult result =
        qualificationEvaluator.evaluateQualification(qualification, List.of(ec));

    assertEquals(QualificationStatus.NOT_QUALIFIED, result.status());
    assertEquals(0, result.metRequirementsCount());
  }

  @Test
  void evaluateQualification_ShouldReturnQualifiedWhenExpirationIsNull() {
    Qualification qualification = TestDataFactory.qualificationWithId(
        1L, "Test", Set.of(competency1));

    EmployeeCompetency ec = TestDataFactory.employeeCompetencyWithId(
        1L, employee, competency1, LocalDate.now(), null);

    QualificationEvaluationResult result =
        qualificationEvaluator.evaluateQualification(qualification, List.of(ec));

    assertEquals(QualificationStatus.QUALIFIED, result.status());
    assertNull(result.validUntil());
  }

  @Test
  void evaluateQualification_ShouldReturnQualifiedWhenExpirationIsOutsideWarningPeriod() {
    Qualification qualification = TestDataFactory.qualificationWithId(
        1L, "Test", Set.of(competency1));

    LocalDate expiration = LocalDate.now()
        .plusDays(QualificationEvaluator.WARNING_DAYS_THRESHOLD + 1);

    EmployeeCompetency ec = TestDataFactory.employeeCompetencyWithId(
        1L, employee, competency1, LocalDate.now(), expiration);

    QualificationEvaluationResult result =
        qualificationEvaluator.evaluateQualification(qualification, List.of(ec));

    assertEquals(QualificationStatus.QUALIFIED, result.status());
  }

  @Test
  void evaluateQualification_ShouldReturnExpiringSoonWhenExpirationIsWithinWarningPeriod() {
    Qualification qualification = TestDataFactory.qualificationWithId(
        1L, "Test", Set.of(competency1));

    LocalDate expiration = LocalDate.now()
        .plusDays(QualificationEvaluator.WARNING_DAYS_THRESHOLD - 1);

    EmployeeCompetency ec = TestDataFactory.employeeCompetencyWithId(
        1L, employee, competency1, LocalDate.now(), expiration);

    QualificationEvaluationResult result =
        qualificationEvaluator.evaluateQualification(qualification, List.of(ec));

    assertEquals(QualificationStatus.EXPIRING_SOON, result.status());
    assertEquals(expiration, result.validUntil());
  }

  @Test
  void evaluateQualification_ShouldReturnExpiringSoonWhenExpirationEqualsWarningDate() {
    Qualification qualification = TestDataFactory.qualificationWithId(
        1L, "Test", Set.of(competency1));

    LocalDate expiration = LocalDate.now()
        .plusDays(QualificationEvaluator.WARNING_DAYS_THRESHOLD);

    EmployeeCompetency ec = TestDataFactory.employeeCompetencyWithId(
        1L, employee, competency1, LocalDate.now(), expiration);

    QualificationEvaluationResult result =
        qualificationEvaluator.evaluateQualification(qualification, List.of(ec));

    assertEquals(QualificationStatus.EXPIRING_SOON, result.status());
  }

  @Test
  void evaluateQualification_ShouldSetEarliestExpirationForFirstCompetency() {
    Competency competency =
        TestDataFactory.competencyWithId(1L, "Test", CompetencyType.SKILL, 12);

    Qualification qualification =
        TestDataFactory.qualificationWithId(1L, "Test", Set.of(competency));

    EmployeeCompetency employeeCompetency =
        TestDataFactory.employeeCompetencyWithId(
            1L,
            employee,
            competency,
            LocalDate.now().minusMonths(1),
            LocalDate.now().plusMonths(6));

    QualificationEvaluationResult result =
        qualificationEvaluator.evaluateQualification(
            qualification, List.of(employeeCompetency));

    assertEquals(
        employeeCompetency.getExpirationDate(),
        result.validUntil());
  }

  @Test
  void evaluateQualification_ShouldUseEarliestExpirationDate() {
    Qualification qualification = TestDataFactory.qualificationWithId(
        1L, "Test", Set.of(competency1, competency2));

    LocalDate later = LocalDate.now().plusDays(100);
    LocalDate earlier = LocalDate.now().plusDays(80);

    EmployeeCompetency ec1 = TestDataFactory.employeeCompetencyWithId(
        1L, employee, competency1, LocalDate.now(), later);

    EmployeeCompetency ec2 = TestDataFactory.employeeCompetencyWithId(
        2L, employee, competency2, LocalDate.now(), earlier);

    QualificationEvaluationResult result =
        qualificationEvaluator.evaluateQualification(qualification, List.of(ec1, ec2));

    assertEquals(earlier, result.validUntil());
  }

  @Test
  void evaluateQualification_ShouldReturnNotQualifiedWhenOnlySomeRequirementsAreMet() {
    Qualification qualification = TestDataFactory.qualificationWithId(
        1L, "Test", Set.of(competency1, competency2));

    EmployeeCompetency ec = TestDataFactory.employeeCompetencyWithId(
        1L, employee, competency1, LocalDate.now(), null);

    QualificationEvaluationResult result =
        qualificationEvaluator.evaluateQualification(qualification, List.of(ec));

    assertEquals(QualificationStatus.NOT_QUALIFIED, result.status());
    assertEquals(1, result.metRequirementsCount());
    assertEquals(2, result.totalRequirementsCount());
  }
}
