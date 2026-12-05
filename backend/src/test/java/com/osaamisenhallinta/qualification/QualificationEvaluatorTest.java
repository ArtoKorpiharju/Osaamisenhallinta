package com.osaamisenhallinta.qualification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.osaamisenhallinta.competency.Competency;
import com.osaamisenhallinta.competency.CompetencyStatus;
import com.osaamisenhallinta.competency.CompetencyType;
import com.osaamisenhallinta.employee.EmployeeCompetency;
import com.osaamisenhallinta.employee.dto.EmployeeCompetencyDto;
import com.osaamisenhallinta.testsupport.TestDataFactory;
import com.osaamisenhallinta.user.User;
import com.osaamisenhallinta.user.UserRole;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class QualificationEvaluatorTest {

  private final QualificationEvaluator qualificationEvaluator = new QualificationEvaluator();

  private final User employee =
      TestDataFactory.userWithId(1L, "Test", "Employee", "test@email.com", UserRole.EMPLOYEE, null);

  private final Competency competency1 =
      TestDataFactory.competencyWithId(1L, "Fire Safety", CompetencyType.TRAINING, 12);

  private final Competency competency2 =
      TestDataFactory.competencyWithId(2L, "First Aid", CompetencyType.TRAINING, 12);

  @Test
  void evaluateQualification_ShouldReturnQualifiedWhenRequirementsNull() {
    Qualification qualification = TestDataFactory.qualificationWithId(1L, "Test", Set.of());
    ReflectionTestUtils.setField(qualification, "requiredCompetencies", null);

    QualificationEvaluationResult result =
        qualificationEvaluator.evaluateQualification(qualification, null);

    assertEquals(QualificationStatus.QUALIFIED, result.status());
    assertNull(result.validUntil());
    assertEquals(0, result.totalRequirementsCount());
    assertEquals(0, result.metRequirementsCount());
    assertTrue(result.requirementStatuses().isEmpty());
  }

  @Test
  void evaluateQualification_ShouldReturnQualifiedWhenRequirementsEmpty() {
    Qualification qualification = TestDataFactory.qualificationWithId(1L, "Test", Set.of());

    QualificationEvaluationResult result =
        qualificationEvaluator.evaluateQualification(qualification, List.of());

    assertEquals(QualificationStatus.QUALIFIED, result.status());
    assertNull(result.validUntil());
    assertEquals(0, result.totalRequirementsCount());
    assertEquals(0, result.metRequirementsCount());
    assertTrue(result.requirementStatuses().isEmpty());
  }

  @Test
  void evaluateQualification_ShouldReturnNotQualifiedAndMapMissingDtoWhenCompetencyIsMissing() {
    Qualification qualification =
        TestDataFactory.qualificationWithId(1L, "Test", Set.of(competency1));

    QualificationEvaluationResult result =
        qualificationEvaluator.evaluateQualification(qualification, List.of());

    assertEquals(QualificationStatus.NOT_QUALIFIED, result.status());
    assertNull(result.validUntil());
    assertEquals(0, result.metRequirementsCount());
    assertEquals(1, result.totalRequirementsCount());

    EmployeeCompetencyDto missingDto = result.requirementStatuses().get(0);
    assertNull(missingDto.employeeCompetencyId());
    assertEquals(1L, missingDto.competencyId());
    assertEquals("Fire Safety", missingDto.competencyName());
    assertEquals(CompetencyType.TRAINING, missingDto.competencyType());
    assertNull(missingDto.issueDate());
    assertNull(missingDto.expirationDate());
    assertEquals(CompetencyStatus.MISSING, missingDto.status());
    assertNull(missingDto.renewalPlan());
  }

  @Test
  void evaluateQualification_ShouldReturnNotQualifiedAndNullValidUntilWhenCompetencyIsExpired() {
    Qualification qualification =
        TestDataFactory.qualificationWithId(1L, "Test", Set.of(competency1));

    LocalDate issueDate = LocalDate.now().minusMonths(12);
    LocalDate expiredDate = LocalDate.now().minusDays(1);
    EmployeeCompetency ec =
        TestDataFactory.employeeCompetencyWithId(
            10L, employee, competency1, issueDate, expiredDate);

    QualificationEvaluationResult result =
        qualificationEvaluator.evaluateQualification(qualification, List.of(ec));

    assertEquals(QualificationStatus.NOT_QUALIFIED, result.status());
    assertNull(result.validUntil());
    assertEquals(0, result.metRequirementsCount());

    EmployeeCompetencyDto statusDto = result.requirementStatuses().get(0);
    assertEquals(10L, statusDto.employeeCompetencyId());
    assertEquals(issueDate, statusDto.issueDate());
    assertEquals(expiredDate, statusDto.expirationDate());
    assertEquals(CompetencyStatus.EXPIRED, statusDto.status());
    assertNull(statusDto.renewalPlan());
  }

  @Test
  void evaluateQualification_ShouldReturnQualifiedWhenExpirationIsNull() {
    Qualification qualification =
        TestDataFactory.qualificationWithId(1L, "Test", Set.of(competency1));

    EmployeeCompetency ec =
        TestDataFactory.employeeCompetencyWithId(1L, employee, competency1, LocalDate.now(), null);

    QualificationEvaluationResult result =
        qualificationEvaluator.evaluateQualification(qualification, List.of(ec));

    assertEquals(QualificationStatus.QUALIFIED, result.status());
    assertNull(result.validUntil());
    assertEquals(1, result.metRequirementsCount());
    assertEquals(CompetencyStatus.VALID, result.requirementStatuses().get(0).status());
  }

  @Test
  void evaluateQualification_ShouldReturnQualifiedWhenExpirationIsOutsideWarningPeriod() {
    Qualification qualification =
        TestDataFactory.qualificationWithId(1L, "Test", Set.of(competency1));

    LocalDate expiration =
        LocalDate.now().plusDays(QualificationEvaluator.WARNING_DAYS_THRESHOLD + 1);

    EmployeeCompetency ec =
        TestDataFactory.employeeCompetencyWithId(
            1L, employee, competency1, LocalDate.now(), expiration);

    QualificationEvaluationResult result =
        qualificationEvaluator.evaluateQualification(qualification, List.of(ec));

    assertEquals(QualificationStatus.QUALIFIED, result.status());
    assertEquals(expiration, result.validUntil());
    assertEquals(CompetencyStatus.VALID, result.requirementStatuses().get(0).status());
  }

  @Test
  void evaluateQualification_ShouldReturnExpiringSoonWhenExpirationIsWithinWarningPeriod() {
    Qualification qualification =
        TestDataFactory.qualificationWithId(1L, "Test", Set.of(competency1));

    LocalDate expiration =
        LocalDate.now().plusDays(QualificationEvaluator.WARNING_DAYS_THRESHOLD - 1);

    EmployeeCompetency ec =
        TestDataFactory.employeeCompetencyWithId(
            1L, employee, competency1, LocalDate.now(), expiration);

    QualificationEvaluationResult result =
        qualificationEvaluator.evaluateQualification(qualification, List.of(ec));

    assertEquals(QualificationStatus.EXPIRING_SOON, result.status());
    assertEquals(expiration, result.validUntil());
    assertEquals(CompetencyStatus.EXPIRING_SOON, result.requirementStatuses().get(0).status());
  }

  @Test
  void evaluateQualification_ShouldReturnExpiringSoonWhenExpirationEqualsWarningDate() {
    Qualification qualification =
        TestDataFactory.qualificationWithId(1L, "Test", Set.of(competency1));

    LocalDate expiration = LocalDate.now().plusDays(QualificationEvaluator.WARNING_DAYS_THRESHOLD);

    EmployeeCompetency ec =
        TestDataFactory.employeeCompetencyWithId(
            1L, employee, competency1, LocalDate.now(), expiration);

    QualificationEvaluationResult result =
        qualificationEvaluator.evaluateQualification(qualification, List.of(ec));

    assertEquals(QualificationStatus.EXPIRING_SOON, result.status());
    assertEquals(expiration, result.validUntil());
    assertEquals(CompetencyStatus.EXPIRING_SOON, result.requirementStatuses().get(0).status());
  }

  @Test
  void evaluateQualification_ShouldReturnExpiringSoonWhenExpirationIsToday() {
    Qualification qualification =
        TestDataFactory.qualificationWithId(1L, "Test", Set.of(competency1));

    LocalDate today = LocalDate.now();
    EmployeeCompetency ec =
        TestDataFactory.employeeCompetencyWithId(
            1L, employee, competency1, today.minusMonths(12), today);

    QualificationEvaluationResult result =
        qualificationEvaluator.evaluateQualification(qualification, List.of(ec));

    assertEquals(QualificationStatus.EXPIRING_SOON, result.status());
    assertEquals(today, result.validUntil());
    assertEquals(CompetencyStatus.EXPIRING_SOON, result.requirementStatuses().get(0).status());
  }

  @Test
  void evaluateQualification_ShouldUseEarliestExpirationDateRegardlessOfOrder() {
    Qualification qualification =
        TestDataFactory.qualificationWithId(1L, "Test", Set.of(competency1, competency2));

    LocalDate earlier = LocalDate.now().plusDays(80);
    LocalDate later = LocalDate.now().plusDays(100);

    EmployeeCompetency earlierEc =
        TestDataFactory.employeeCompetencyWithId(
            1L, employee, competency1, LocalDate.now(), earlier);
    EmployeeCompetency laterEc =
        TestDataFactory.employeeCompetencyWithId(2L, employee, competency2, LocalDate.now(), later);

    QualificationEvaluationResult earlierFirstResult =
        qualificationEvaluator.evaluateQualification(qualification, List.of(earlierEc, laterEc));
    QualificationEvaluationResult laterFirstResult =
        qualificationEvaluator.evaluateQualification(qualification, List.of(laterEc, earlierEc));

    assertEquals(earlier, earlierFirstResult.validUntil());
    assertEquals(earlier, laterFirstResult.validUntil());
  }

  @Test
  void evaluateQualification_ShouldUseFiniteExpirationWhenCombinedWithPermanentCompetency() {
    Qualification qualification =
        TestDataFactory.qualificationWithId(1L, "Test", Set.of(competency1, competency2));

    LocalDate expiration =
        LocalDate.now().plusDays(QualificationEvaluator.WARNING_DAYS_THRESHOLD + 1);
    EmployeeCompetency permanentEc =
        TestDataFactory.employeeCompetencyWithId(1L, employee, competency1, LocalDate.now(), null);
    EmployeeCompetency finiteEc =
        TestDataFactory.employeeCompetencyWithId(
            2L, employee, competency2, LocalDate.now(), expiration);

    QualificationEvaluationResult result =
        qualificationEvaluator.evaluateQualification(qualification, List.of(permanentEc, finiteEc));

    assertEquals(QualificationStatus.QUALIFIED, result.status());
    assertEquals(expiration, result.validUntil());
    assertEquals(2, result.metRequirementsCount());
  }

  @Test
  void
      evaluateQualification_ShouldReturnNotQualifiedAndNullValidUntilWhenOnlySomeRequirementsMet() {
    Qualification qualification =
        TestDataFactory.qualificationWithId(1L, "Test", Set.of(competency1, competency2));

    EmployeeCompetency expiringSoonEc =
        TestDataFactory.employeeCompetencyWithId(
            1L, employee, competency1, LocalDate.now(), LocalDate.now().plusDays(10));

    QualificationEvaluationResult result =
        qualificationEvaluator.evaluateQualification(qualification, List.of(expiringSoonEc));

    assertEquals(QualificationStatus.NOT_QUALIFIED, result.status());
    assertNull(result.validUntil());
    assertEquals(1, result.metRequirementsCount());
    assertEquals(2, result.totalRequirementsCount());
  }

  @Test
  void evaluateQualification_ShouldIgnoreUnrelatedEmployeeCompetencies() {
    Qualification qualification =
        TestDataFactory.qualificationWithId(1L, "Test", Set.of(competency1));

    EmployeeCompetency unrelatedEc =
        TestDataFactory.employeeCompetencyWithId(2L, employee, competency2, LocalDate.now(), null);

    QualificationEvaluationResult result =
        qualificationEvaluator.evaluateQualification(qualification, List.of(unrelatedEc));

    assertEquals(QualificationStatus.NOT_QUALIFIED, result.status());
    assertNull(result.validUntil());
    assertEquals(0, result.metRequirementsCount());
    assertEquals(1, result.totalRequirementsCount());
  }
}
