package com.osaamisenhallinta.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.osaamisenhallinta.competency.Competency;
import com.osaamisenhallinta.competency.CompetencyStatus;
import com.osaamisenhallinta.competency.CompetencyType;
import com.osaamisenhallinta.employee.EmployeeQualification;
import com.osaamisenhallinta.employee.dto.EmployeeCompetencyDto;
import com.osaamisenhallinta.qualification.Qualification;
import com.osaamisenhallinta.qualification.QualificationEvaluationResult;
import com.osaamisenhallinta.qualification.QualificationEvaluator;
import com.osaamisenhallinta.qualification.QualificationStatus;
import com.osaamisenhallinta.renewal.dto.RenewalPlanDto;
import com.osaamisenhallinta.supervisor.dto.SupervisorSummaryDto;
import com.osaamisenhallinta.testsupport.TestDataFactory;
import com.osaamisenhallinta.unit.dto.AtRiskItemDto;
import com.osaamisenhallinta.unit.dto.UnitEmployeeSummaryDto;
import com.osaamisenhallinta.unit.dto.UnitOverviewDto;
import com.osaamisenhallinta.user.User;
import com.osaamisenhallinta.user.UserRepository;
import com.osaamisenhallinta.user.UserRole;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class UnitServiceTest {

  @Mock private UnitRepository unitRepository;

  @Mock private UserRepository userRepository;

  @Mock private QualificationEvaluator qualificationEvaluator;

  @InjectMocks private UnitService unitService;

  private final Unit unit = TestDataFactory.unitWithId(1L, "Test unit");

  private final Competency competency =
      TestDataFactory.competencyWithId(
          10L, "First Aid Certificate", CompetencyType.CERTIFICATION, null);

  private final Competency secondaryCompetency =
      TestDataFactory.competencyWithId(11L, "Fire Safety Training", CompetencyType.TRAINING, 12);

  private final Qualification qualification =
      TestDataFactory.qualificationWithId(20L, "First Aid Responder", Set.of(competency));

  private final Long employeeCompetencyId = 100L;

  private User createEmployee(Long id, String firstName, String lastName, String email, Unit unit) {
    User employee =
        TestDataFactory.userWithId(id, firstName, lastName, email, UserRole.EMPLOYEE, unit);
    employee.getUnits().add(unit);
    return employee;
  }

  private User createSupervisor(
      Long id, String firstName, String lastName, String email, Unit unit) {
    User supervisor =
        TestDataFactory.userWithId(id, firstName, lastName, email, UserRole.SUPERVISOR, unit);
    supervisor.getUnits().add(unit);
    ReflectionTestUtils.setField(supervisor, "supervisedUnit", unit);
    return supervisor;
  }

  // getAtRiskCriticalQualificationItems

  @Test
  void getAtRiskCriticalQualificationItems_ShouldReturnEmptyWhenUnitHasNoEmployees() {
    when(unitRepository.getByIdOrThrow(unit.getId())).thenReturn(unit);
    when(userRepository.findAllByUnitIdWithDetails(unit.getId())).thenReturn(List.of());

    List<AtRiskItemDto> result = unitService.getAtRiskCriticalQualificationItems(unit.getId());

    assertTrue(result.isEmpty());
    verifyNoInteractions(qualificationEvaluator);
  }

  @Test
  void getAtRiskCriticalQualificationItems_ShouldReturnEmptyWhenEmployeeHasNoQualifications() {
    User employee = createEmployee(2L, "John", "Employee", "one@employee.com", unit);

    when(unitRepository.getByIdOrThrow(unit.getId())).thenReturn(unit);
    when(userRepository.findAllByUnitIdWithDetails(unit.getId())).thenReturn(List.of(employee));

    List<AtRiskItemDto> result = unitService.getAtRiskCriticalQualificationItems(unit.getId());

    assertTrue(result.isEmpty());
    verify(qualificationEvaluator, never()).evaluateQualification(any(), anySet());
  }

  @Test
  void
      getAtRiskCriticalQualificationItems_ShouldReturnEmptyWhenEmployeeHasNoCriticalQualifications() {
    User employee = createEmployee(2L, "John", "Employee", "one@employee.com", unit);
    employee
        .getEmployeeQualifications()
        .add(new EmployeeQualification(employee, qualification, false));

    when(unitRepository.getByIdOrThrow(unit.getId())).thenReturn(unit);
    when(userRepository.findAllByUnitIdWithDetails(unit.getId())).thenReturn(List.of(employee));

    List<AtRiskItemDto> result = unitService.getAtRiskCriticalQualificationItems(unit.getId());

    assertTrue(result.isEmpty());
    verify(qualificationEvaluator, never()).evaluateQualification(any(), anySet());
  }

  @Test
  void getAtRiskCriticalQualificationItems_ShouldReturnEmptyWhenQualificationsQualified() {
    User employee = createEmployee(2L, "John", "Employee", "one@employee.com", unit);
    employee
        .getEmployeeQualifications()
        .add(new EmployeeQualification(employee, qualification, true));

    QualificationEvaluationResult evaluationResult =
        new QualificationEvaluationResult(QualificationStatus.QUALIFIED, null, 1, 1, List.of());

    when(unitRepository.getByIdOrThrow(unit.getId())).thenReturn(unit);
    when(userRepository.findAllByUnitIdWithDetails(unit.getId())).thenReturn(List.of(employee));
    when(qualificationEvaluator.evaluateQualification(eq(qualification), anySet()))
        .thenReturn(evaluationResult);

    List<AtRiskItemDto> result = unitService.getAtRiskCriticalQualificationItems(unit.getId());

    assertTrue(result.isEmpty());
  }

  @Test
  void getAtRiskCriticalQualificationItems_ShouldReturnEmptyWhenExpirationDateNull() {
    User employee = createEmployee(2L, "John", "Employee", "one@employee.com", unit);
    employee
        .getEmployeeQualifications()
        .add(new EmployeeQualification(employee, qualification, true));

    EmployeeCompetencyDto requirement =
        new EmployeeCompetencyDto(
            employeeCompetencyId,
            competency.getId(),
            competency.getName(),
            competency.getType(),
            null,
            null,
            CompetencyStatus.EXPIRING_SOON,
            null);

    QualificationEvaluationResult evaluationResult =
        new QualificationEvaluationResult(
            QualificationStatus.NOT_QUALIFIED, null, 1, 1, List.of(requirement));

    when(unitRepository.getByIdOrThrow(unit.getId())).thenReturn(unit);
    when(userRepository.findAllByUnitIdWithDetails(unit.getId())).thenReturn(List.of(employee));
    when(qualificationEvaluator.evaluateQualification(eq(qualification), anySet()))
        .thenReturn(evaluationResult);

    List<AtRiskItemDto> result = unitService.getAtRiskCriticalQualificationItems(unit.getId());

    assertTrue(result.isEmpty());
  }

  @Test
  void getAtRiskCriticalQualificationItems_ShouldReturnEmptyWhenExpirationDateAfterWarningDate() {
    User employee = createEmployee(2L, "John", "Employee", "one@employee.com", unit);
    employee
        .getEmployeeQualifications()
        .add(new EmployeeQualification(employee, qualification, true));

    LocalDate expirationDate =
        LocalDate.now().plusDays(QualificationEvaluator.WARNING_DAYS_THRESHOLD + 1);

    EmployeeCompetencyDto requirement =
        new EmployeeCompetencyDto(
            employeeCompetencyId,
            competency.getId(),
            competency.getName(),
            competency.getType(),
            null,
            expirationDate,
            CompetencyStatus.VALID,
            null);

    QualificationEvaluationResult evaluationResult =
        new QualificationEvaluationResult(
            QualificationStatus.NOT_QUALIFIED, null, 1, 1, List.of(requirement));

    when(unitRepository.getByIdOrThrow(unit.getId())).thenReturn(unit);
    when(userRepository.findAllByUnitIdWithDetails(unit.getId())).thenReturn(List.of(employee));
    when(qualificationEvaluator.evaluateQualification(eq(qualification), anySet()))
        .thenReturn(evaluationResult);

    List<AtRiskItemDto> result = unitService.getAtRiskCriticalQualificationItems(unit.getId());

    assertTrue(result.isEmpty());
  }

  @Test
  void getAtRiskCriticalQualificationItems_ShouldReturnRiskWhenCompetencyMissing() {
    User employee = createEmployee(2L, "John", "Employee", "one@employee.com", unit);
    employee
        .getEmployeeQualifications()
        .add(new EmployeeQualification(employee, qualification, true));

    EmployeeCompetencyDto requirement =
        new EmployeeCompetencyDto(
            null,
            competency.getId(),
            competency.getName(),
            competency.getType(),
            null,
            null,
            CompetencyStatus.MISSING,
            null);

    QualificationEvaluationResult evaluationResult =
        new QualificationEvaluationResult(
            QualificationStatus.NOT_QUALIFIED, null, 1, 0, List.of(requirement));

    when(unitRepository.getByIdOrThrow(unit.getId())).thenReturn(unit);
    when(userRepository.findAllByUnitIdWithDetails(unit.getId())).thenReturn(List.of(employee));
    when(qualificationEvaluator.evaluateQualification(eq(qualification), anySet()))
        .thenReturn(evaluationResult);

    List<AtRiskItemDto> result = unitService.getAtRiskCriticalQualificationItems(unit.getId());

    assertEquals(1, result.size());
    AtRiskItemDto item = result.get(0);
    assertEquals(2L, item.employeeId());
    assertEquals("John", item.employeeFirstName());
    assertEquals("Employee", item.employeeLastName());
    assertEquals(20L, item.qualificationId());
    assertEquals("First Aid Responder", item.qualificationName());
    assertEquals(10L, item.competencyId());
    assertEquals("First Aid Certificate", item.competencyName());
    assertNull(item.expirationDate());
    assertEquals(CompetencyStatus.MISSING, item.competencyStatus());
    assertNull(item.renewalDate());
  }

  @Test
  void getAtRiskCriticalQualificationItems_ShouldReturnRiskWhenCompetencyExpired() {
    User employee = createEmployee(2L, "John", "Employee", "one@employee.com", unit);
    employee
        .getEmployeeQualifications()
        .add(new EmployeeQualification(employee, qualification, true));

    LocalDate expiredDate = LocalDate.now().minusDays(5);
    EmployeeCompetencyDto requirement =
        new EmployeeCompetencyDto(
            employeeCompetencyId,
            competency.getId(),
            competency.getName(),
            competency.getType(),
            LocalDate.now().minusYears(1),
            expiredDate,
            CompetencyStatus.EXPIRED,
            null);

    QualificationEvaluationResult evaluationResult =
        new QualificationEvaluationResult(
            QualificationStatus.NOT_QUALIFIED, null, 1, 0, List.of(requirement));

    when(unitRepository.getByIdOrThrow(unit.getId())).thenReturn(unit);
    when(userRepository.findAllByUnitIdWithDetails(unit.getId())).thenReturn(List.of(employee));
    when(qualificationEvaluator.evaluateQualification(eq(qualification), anySet()))
        .thenReturn(evaluationResult);

    List<AtRiskItemDto> result = unitService.getAtRiskCriticalQualificationItems(unit.getId());

    assertEquals(1, result.size());
    AtRiskItemDto item = result.get(0);
    assertEquals(2L, item.employeeId());
    assertEquals(20L, item.qualificationId());
    assertEquals(10L, item.competencyId());
    assertEquals(expiredDate, item.expirationDate());
    assertEquals(CompetencyStatus.EXPIRED, item.competencyStatus());
    assertNull(item.renewalDate());
  }

  @Test
  void getAtRiskCriticalQualificationItems_ShouldReturnRiskWhenExpirationDateWithinWarningPeriod() {
    User employee = createEmployee(2L, "John", "Employee", "one@employee.com", unit);
    employee
        .getEmployeeQualifications()
        .add(new EmployeeQualification(employee, qualification, true));

    LocalDate expirationDate =
        LocalDate.now().plusDays(QualificationEvaluator.WARNING_DAYS_THRESHOLD - 1);

    EmployeeCompetencyDto requirement =
        new EmployeeCompetencyDto(
            employeeCompetencyId,
            competency.getId(),
            competency.getName(),
            competency.getType(),
            null,
            expirationDate,
            CompetencyStatus.EXPIRING_SOON,
            null);

    QualificationEvaluationResult evaluationResult =
        new QualificationEvaluationResult(
            QualificationStatus.EXPIRING_SOON, expirationDate, 1, 1, List.of(requirement));

    when(unitRepository.getByIdOrThrow(unit.getId())).thenReturn(unit);
    when(userRepository.findAllByUnitIdWithDetails(unit.getId())).thenReturn(List.of(employee));
    when(qualificationEvaluator.evaluateQualification(eq(qualification), anySet()))
        .thenReturn(evaluationResult);

    List<AtRiskItemDto> result = unitService.getAtRiskCriticalQualificationItems(unit.getId());

    assertEquals(1, result.size());
    assertEquals(2L, result.get(0).employeeId());
    assertEquals(20L, result.get(0).qualificationId());
    assertEquals(10L, result.get(0).competencyId());
    assertEquals(expirationDate, result.get(0).expirationDate());
    assertEquals(CompetencyStatus.EXPIRING_SOON, result.get(0).competencyStatus());
  }

  @Test
  void getAtRiskCriticalQualificationItems_ShouldReturnRiskWhenExpirationDateIsWarningDate() {
    User employee = createEmployee(2L, "John", "Employee", "one@employee.com", unit);
    employee
        .getEmployeeQualifications()
        .add(new EmployeeQualification(employee, qualification, true));

    LocalDate expirationDate =
        LocalDate.now().plusDays(QualificationEvaluator.WARNING_DAYS_THRESHOLD);

    EmployeeCompetencyDto requirement =
        new EmployeeCompetencyDto(
            employeeCompetencyId,
            competency.getId(),
            competency.getName(),
            competency.getType(),
            null,
            expirationDate,
            CompetencyStatus.EXPIRING_SOON,
            null);

    QualificationEvaluationResult evaluationResult =
        new QualificationEvaluationResult(
            QualificationStatus.EXPIRING_SOON, expirationDate, 1, 1, List.of(requirement));

    when(unitRepository.getByIdOrThrow(unit.getId())).thenReturn(unit);
    when(userRepository.findAllByUnitIdWithDetails(unit.getId())).thenReturn(List.of(employee));
    when(qualificationEvaluator.evaluateQualification(eq(qualification), anySet()))
        .thenReturn(evaluationResult);

    List<AtRiskItemDto> result = unitService.getAtRiskCriticalQualificationItems(unit.getId());

    assertEquals(1, result.size());
    assertEquals(expirationDate, result.get(0).expirationDate());
    assertEquals(CompetencyStatus.EXPIRING_SOON, result.get(0).competencyStatus());
  }

  @Test
  void getAtRiskCriticalQualificationItems_ShouldReturnRiskWithRenewalDateWhenRenewalPlanExists() {
    User employee = createEmployee(2L, "John", "Employee", "one@employee.com", unit);
    employee
        .getEmployeeQualifications()
        .add(new EmployeeQualification(employee, qualification, true));

    LocalDate expirationDate =
        LocalDate.now().plusDays(QualificationEvaluator.WARNING_DAYS_THRESHOLD - 1);
    LocalDate scheduledRenewalDate = LocalDate.now().plusDays(30);

    RenewalPlanDto renewalPlanDto =
        new RenewalPlanDto(1L, employeeCompetencyId, scheduledRenewalDate, "Renew");

    EmployeeCompetencyDto requirement =
        new EmployeeCompetencyDto(
            employeeCompetencyId,
            competency.getId(),
            competency.getName(),
            competency.getType(),
            null,
            expirationDate,
            CompetencyStatus.EXPIRING_SOON,
            renewalPlanDto);

    QualificationEvaluationResult evaluationResult =
        new QualificationEvaluationResult(
            QualificationStatus.EXPIRING_SOON, expirationDate, 1, 1, List.of(requirement));

    when(unitRepository.getByIdOrThrow(unit.getId())).thenReturn(unit);
    when(userRepository.findAllByUnitIdWithDetails(unit.getId())).thenReturn(List.of(employee));
    when(qualificationEvaluator.evaluateQualification(eq(qualification), anySet()))
        .thenReturn(evaluationResult);

    List<AtRiskItemDto> result = unitService.getAtRiskCriticalQualificationItems(unit.getId());

    assertEquals(1, result.size());
    assertEquals(scheduledRenewalDate, result.get(0).renewalDate());
  }

  @Test
  void getAtRiskCriticalQualificationItems_ShouldExcludeValidRequirementsInMixedQualification() {
    Qualification multiReqQualification =
        TestDataFactory.qualificationWithId(
            21L, "Safety Lead", Set.of(competency, secondaryCompetency));

    User employee = createEmployee(2L, "John", "Employee", "one@employee.com", unit);
    employee
        .getEmployeeQualifications()
        .add(new EmployeeQualification(employee, multiReqQualification, true));

    EmployeeCompetencyDto validRequirement =
        new EmployeeCompetencyDto(
            101L,
            secondaryCompetency.getId(),
            secondaryCompetency.getName(),
            secondaryCompetency.getType(),
            LocalDate.now(),
            LocalDate.now().plusDays(QualificationEvaluator.WARNING_DAYS_THRESHOLD + 30),
            CompetencyStatus.VALID,
            null);

    EmployeeCompetencyDto missingRequirement =
        new EmployeeCompetencyDto(
            null,
            competency.getId(),
            competency.getName(),
            competency.getType(),
            null,
            null,
            CompetencyStatus.MISSING,
            null);

    QualificationEvaluationResult evaluationResult =
        new QualificationEvaluationResult(
            QualificationStatus.NOT_QUALIFIED,
            null,
            2,
            1,
            List.of(validRequirement, missingRequirement));

    when(unitRepository.getByIdOrThrow(unit.getId())).thenReturn(unit);
    when(userRepository.findAllByUnitIdWithDetails(unit.getId())).thenReturn(List.of(employee));
    when(qualificationEvaluator.evaluateQualification(eq(multiReqQualification), anySet()))
        .thenReturn(evaluationResult);

    List<AtRiskItemDto> result = unitService.getAtRiskCriticalQualificationItems(unit.getId());

    assertEquals(1, result.size());
    assertEquals(competency.getId(), result.get(0).competencyId());
    assertEquals(CompetencyStatus.MISSING, result.get(0).competencyStatus());
  }

  @Test
  void getAtRiskCriticalQualificationItems_ShouldAggregateRisksAcrossMultipleEmployees() {
    User employee1 = createEmployee(2L, "John", "Employee", "one@employee.com", unit);
    User employee2 = createEmployee(3L, "Jane", "Worker", "two@employee.com", unit);
    employee1
        .getEmployeeQualifications()
        .add(new EmployeeQualification(employee1, qualification, true));
    employee2
        .getEmployeeQualifications()
        .add(new EmployeeQualification(employee2, qualification, true));

    EmployeeCompetencyDto missingRequirement =
        new EmployeeCompetencyDto(
            null,
            competency.getId(),
            competency.getName(),
            competency.getType(),
            null,
            null,
            CompetencyStatus.MISSING,
            null);

    QualificationEvaluationResult evaluationResult =
        new QualificationEvaluationResult(
            QualificationStatus.NOT_QUALIFIED, null, 1, 0, List.of(missingRequirement));

    when(unitRepository.getByIdOrThrow(unit.getId())).thenReturn(unit);
    when(userRepository.findAllByUnitIdWithDetails(unit.getId()))
        .thenReturn(List.of(employee1, employee2));
    when(qualificationEvaluator.evaluateQualification(eq(qualification), anySet()))
        .thenReturn(evaluationResult);

    List<AtRiskItemDto> result = unitService.getAtRiskCriticalQualificationItems(unit.getId());

    assertThat(result).extracting(AtRiskItemDto::employeeId).containsExactly(2L, 3L);
  }

  @Test
  void getAtRiskCriticalQualificationItems_ShouldBubbleUpWhenUnitNotFound() {
    when(unitRepository.getByIdOrThrow(unit.getId()))
        .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));

    ResponseStatusException result =
        assertThrows(
            ResponseStatusException.class,
            () -> unitService.getAtRiskCriticalQualificationItems(unit.getId()));

    assertEquals(HttpStatus.NOT_FOUND, result.getStatusCode());
    verifyNoInteractions(userRepository, qualificationEvaluator);
  }

  // getUnitOverview

  @Test
  void getUnitOverview_ShouldReturnDtoWhenUnitHasEmployeeAndSupervisor() {
    User employee = createEmployee(2L, "John", "Employee", "one@employee.com", unit);
    User supervisor = createSupervisor(5L, "Anna", "Supervisor", "one@supervisor.com", unit);

    when(unitRepository.getByIdOrThrow(unit.getId())).thenReturn(unit);
    when(userRepository.findAllByUnitId(unit.getId())).thenReturn(List.of(employee));
    when(userRepository.findSupervisorsByUnitId(unit.getId())).thenReturn(List.of(supervisor));

    UnitOverviewDto result = unitService.getUnitOverview(unit.getId());

    assertNotNull(result);
    assertEquals(1L, result.unitId());
    assertEquals("Test unit", result.unitName());
    assertThat(result.employees())
        .containsExactly(new UnitEmployeeSummaryDto(2L, "John", "Employee"));
    assertThat(result.supervisors())
        .containsExactly(new SupervisorSummaryDto(5L, "Anna", "Supervisor"));
  }

  @Test
  void getUnitOverview_ShouldReturnDtoWhenUnitHasEmployeesAndSupervisors() {
    User employee1 = createEmployee(2L, "John", "Employee", "one@employee.com", unit);
    User employee2 = createEmployee(3L, "Jane", "Worker", "two@employee.com", unit);
    User supervisor1 = createSupervisor(5L, "Anna", "Supervisor", "one@supervisor.com", unit);
    User supervisor2 = createSupervisor(6L, "Mikko", "Lead", "two@supervisor.com", unit);

    when(unitRepository.getByIdOrThrow(unit.getId())).thenReturn(unit);
    when(userRepository.findAllByUnitId(unit.getId())).thenReturn(List.of(employee1, employee2));
    when(userRepository.findSupervisorsByUnitId(unit.getId()))
        .thenReturn(List.of(supervisor1, supervisor2));

    UnitOverviewDto result = unitService.getUnitOverview(unit.getId());

    assertNotNull(result);
    assertEquals(1L, result.unitId());
    assertEquals("Test unit", result.unitName());
    assertThat(result.employees())
        .containsExactlyInAnyOrder(
            new UnitEmployeeSummaryDto(2L, "John", "Employee"),
            new UnitEmployeeSummaryDto(3L, "Jane", "Worker"));
    assertThat(result.supervisors())
        .containsExactlyInAnyOrder(
            new SupervisorSummaryDto(5L, "Anna", "Supervisor"),
            new SupervisorSummaryDto(6L, "Mikko", "Lead"));
  }

  @Test
  void getUnitOverview_ShouldReturnEmptyWhenUnitHasNoEmployeesOrSupervisors() {
    when(unitRepository.getByIdOrThrow(unit.getId())).thenReturn(unit);
    when(userRepository.findAllByUnitId(unit.getId())).thenReturn(List.of());
    when(userRepository.findSupervisorsByUnitId(unit.getId())).thenReturn(List.of());

    UnitOverviewDto result = unitService.getUnitOverview(unit.getId());

    assertNotNull(result);
    assertEquals(1L, result.unitId());
    assertEquals("Test unit", result.unitName());
    assertTrue(result.employees().isEmpty());
    assertTrue(result.supervisors().isEmpty());
  }

  @Test
  void getUnitOverview_ShouldBubbleUpWhenUnitNotFound() {
    when(unitRepository.getByIdOrThrow(unit.getId()))
        .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));

    ResponseStatusException result =
        assertThrows(
            ResponseStatusException.class, () -> unitService.getUnitOverview(unit.getId()));

    assertEquals(HttpStatus.NOT_FOUND, result.getStatusCode());
    verifyNoInteractions(userRepository, qualificationEvaluator);
  }
}
