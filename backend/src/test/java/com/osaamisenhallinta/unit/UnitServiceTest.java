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
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.osaamisenhallinta.competency.Competency;
import com.osaamisenhallinta.competency.CompetencyRepository;
import com.osaamisenhallinta.competency.CompetencyStatus;
import com.osaamisenhallinta.competency.CompetencyType;
import com.osaamisenhallinta.employee.EmployeeCompetency;
import com.osaamisenhallinta.employee.EmployeeCompetencyRepository;
import com.osaamisenhallinta.employee.EmployeeQualification;
import com.osaamisenhallinta.employee.dto.EmployeeCompetencyDto;
import com.osaamisenhallinta.employee.dto.RequiredCompetencyDto;
import com.osaamisenhallinta.qualification.Qualification;
import com.osaamisenhallinta.qualification.QualificationEvaluationResult;
import com.osaamisenhallinta.qualification.QualificationEvaluator;
import com.osaamisenhallinta.qualification.QualificationStatus;
import com.osaamisenhallinta.renewal.RenewalPlan;
import com.osaamisenhallinta.renewal.dto.RenewalPlanDto;
import com.osaamisenhallinta.renewal.dto.RenewalPlanRequestDto;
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
  @InjectMocks private UnitService unitService;

  @Mock private UnitRepository unitRepository;

  @Mock private UserRepository userRepository;

  @Mock private QualificationEvaluator qualificationEvaluator;

  private Unit unit = TestDataFactory.unitWithId(
      1L, "Test unit"
  );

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
    return employee;
  }

  private User createSupervisor(String email, Unit unit){
    User supervisor = new User("Test", "Supervisor", email, UserRole.SUPERVISOR);
    supervisor.getUnits().add(unit);
    ReflectionTestUtils.setField(supervisor, "supervisedUnit", unit);
    return supervisor;
  }

  
  private Long employeeCompetencyId = 1L;

  // getAtRiskCriticalQualificationItems

  @Test 
  void getAtRiskCriticalQualificationItems_ShouldReturnEmptyWhenUnitHasNoEmployees() {
    when(unitRepository.getByIdOrThrow(unit.getId()))
        .thenReturn(unit);

    when(userRepository.findAllByUnitIdWithDetails(unit.getId()))
        .thenReturn(List.of());

    List<AtRiskItemDto> result = unitService.getAtRiskCriticalQualificationItems(unit.getId());

    assertTrue(result.isEmpty());
  }

  @Test 
  void getAtRiskCriticalQualificationItems_ShouldReturnEmptyWhenEmployeeHasNoQualifications() {
    User employee = createEmployee("one@employee.com", unit);
    
    when(unitRepository.getByIdOrThrow(unit.getId()))
        .thenReturn(unit);

    when(userRepository.findAllByUnitIdWithDetails(unit.getId()))
        .thenReturn(List.of(employee));

    List<AtRiskItemDto> result = unitService.getAtRiskCriticalQualificationItems(unit.getId());

    assertTrue(result.isEmpty());
    verify(qualificationEvaluator, never()).evaluateQualification(any(), anySet());
  }

  @Test 
  void getAtRiskCriticalQualificationItems_ShouldReturnEmptyWhenEmployeeHasNoCriticalQualifications() {
    User employee = createEmployee("one@employee.com", unit);
    
    when(unitRepository.getByIdOrThrow(unit.getId()))
        .thenReturn(unit);

    when(userRepository.findAllByUnitIdWithDetails(unit.getId()))
        .thenReturn(List.of(employee));

    EmployeeQualification uncriticalEmployeeQualification = new EmployeeQualification(
        employee, qualification, false
    );

    employee.getEmployeeQualifications().add(uncriticalEmployeeQualification);

    List<AtRiskItemDto> result = unitService.getAtRiskCriticalQualificationItems(unit.getId());

    assertTrue(result.isEmpty());
    verify(qualificationEvaluator, never()).evaluateQualification(any(), anySet());
  }

  @Test 
  void getAtRiskCriticalQualificationItems_ShouldReturnEmptyWhenQualificationsQualified() {
    User employee = createEmployee("one@employee.com", unit);
    
    when(unitRepository.getByIdOrThrow(unit.getId()))
        .thenReturn(unit);

    when(userRepository.findAllByUnitIdWithDetails(unit.getId()))
        .thenReturn(List.of(employee));

    EmployeeQualification criticalEmployeeQualification = new EmployeeQualification(
        employee, qualification, true
    );

    employee.getEmployeeQualifications().add(criticalEmployeeQualification);

    QualificationEvaluationResult evaluationResult = new QualificationEvaluationResult(
        QualificationStatus.QUALIFIED, null, 0, 0, null
    );

    when(qualificationEvaluator.evaluateQualification(eq(qualification), anySet()))
        .thenReturn(evaluationResult);

    List<AtRiskItemDto> result = unitService.getAtRiskCriticalQualificationItems(unit.getId());

    assertTrue(result.isEmpty());
  }
  
  @Test 
  void getAtRiskCriticalQualificationItems_ShouldReturnEmptyWhenExpirationDateNull() {
    User employee = createEmployee("one@employee.com", unit);
    
    when(unitRepository.getByIdOrThrow(unit.getId()))
        .thenReturn(unit);

    when(userRepository.findAllByUnitIdWithDetails(unit.getId()))
        .thenReturn(List.of(employee));

    EmployeeQualification criticalEmployeeQualification = new EmployeeQualification(
        employee, qualification, true
    );

    employee.getEmployeeQualifications().add(criticalEmployeeQualification);

    EmployeeCompetencyDto requirement = new EmployeeCompetencyDto(
        employeeCompetencyId,
        competency.getId(),
        competency.getName(),
        competency.getType(),
        null, null,
        CompetencyStatus.EXPIRING_SOON, null
    );

    QualificationEvaluationResult evaluationResult = new QualificationEvaluationResult(
        QualificationStatus.NOT_QUALIFIED,
        null,
        1, 
        1, 
        List.of(requirement)
    );

    when(qualificationEvaluator.evaluateQualification(eq(qualification), anySet()))
        .thenReturn(evaluationResult);

    List<AtRiskItemDto> result = unitService.getAtRiskCriticalQualificationItems(unit.getId());

    assertTrue(result.isEmpty());
  }

  @Test 
  void getAtRiskCriticalQualificationItems_ShouldReturnEmptyWhenExpirationDateAfterWarningDate() {
    User employee = createEmployee("one@employee.com", unit);
    
    when(unitRepository.getByIdOrThrow(unit.getId()))
        .thenReturn(unit);

    when(userRepository.findAllByUnitIdWithDetails(unit.getId()))
        .thenReturn(List.of(employee));

    EmployeeQualification criticalEmployeeQualification = new EmployeeQualification(
        employee, qualification, true
    );

    employee.getEmployeeQualifications().add(criticalEmployeeQualification);

    LocalDate expirationDate = LocalDate.now().plusDays(
        QualificationEvaluator.WARNING_DAYS_THRESHOLD + 1);

    EmployeeCompetencyDto requirement = new EmployeeCompetencyDto(
        employeeCompetencyId,
        competency.getId(),
        competency.getName(),
        competency.getType(),
        null, expirationDate,
        CompetencyStatus.EXPIRING_SOON, null
    );

    QualificationEvaluationResult evaluationResult = new QualificationEvaluationResult(
        QualificationStatus.NOT_QUALIFIED,
        null,
        1, 
        1, 
        List.of(requirement)
    );

    when(qualificationEvaluator.evaluateQualification(eq(qualification), anySet()))
        .thenReturn(evaluationResult);

    List<AtRiskItemDto> result = unitService.getAtRiskCriticalQualificationItems(unit.getId());

    assertTrue(result.isEmpty());
  }

  @Test 
  void getAtRiskCriticalQualificationItems_ShouldReturnRiskWhenCompetencyMissing() {
    User employee = createEmployee("one@employee.com", unit);
    
    when(unitRepository.getByIdOrThrow(unit.getId()))
        .thenReturn(unit);

    when(userRepository.findAllByUnitIdWithDetails(unit.getId()))
        .thenReturn(List.of(employee));

    EmployeeQualification criticalEmployeeQualification = new EmployeeQualification(
        employee, qualification, true
    );

    employee.getEmployeeQualifications().add(criticalEmployeeQualification);

    EmployeeCompetencyDto requirement = new EmployeeCompetencyDto(
        employeeCompetencyId,
        competency.getId(),
        competency.getName(),
        competency.getType(),
        null, null,
        CompetencyStatus.MISSING, null
    );

    QualificationEvaluationResult evaluationResult = new QualificationEvaluationResult(
        QualificationStatus.NOT_QUALIFIED,
        null,
        1, 
        0, 
        List.of(requirement)
    );

    when(qualificationEvaluator.evaluateQualification(eq(qualification), anySet()))
        .thenReturn(evaluationResult);

    List<AtRiskItemDto> result = unitService.getAtRiskCriticalQualificationItems(unit.getId());

    assertEquals(1, result.size());
    assertEquals(employee.getId(), result.get(0).employeeId());
    assertEquals(qualification.getId(), result.get(0).qualificationId());
    assertEquals(competency.getId(), result.get(0).competencyId());
    assertEquals(CompetencyStatus.MISSING, result.get(0).competencyStatus());
  }

  @Test 
  void getAtRiskCriticalQualificationItems_ShouldReturnRiskWhenCompetencyExpired() {
    User employee = createEmployee("one@employee.com", unit);
    
    when(unitRepository.getByIdOrThrow(unit.getId()))
        .thenReturn(unit);

    when(userRepository.findAllByUnitIdWithDetails(unit.getId()))
        .thenReturn(List.of(employee));

    EmployeeQualification criticalEmployeeQualification = new EmployeeQualification(
        employee, qualification, true
    );

    employee.getEmployeeQualifications().add(criticalEmployeeQualification);

    EmployeeCompetencyDto requirement = new EmployeeCompetencyDto(
        employeeCompetencyId,
        competency.getId(),
        competency.getName(),
        competency.getType(),
        null, null,
        CompetencyStatus.EXPIRED, null
    );

    QualificationEvaluationResult evaluationResult = new QualificationEvaluationResult(
        QualificationStatus.NOT_QUALIFIED,
        null,
        1, 
        0, 
        List.of(requirement)
    );

    when(qualificationEvaluator.evaluateQualification(eq(qualification), anySet()))
        .thenReturn(evaluationResult);

    List<AtRiskItemDto> result = unitService.getAtRiskCriticalQualificationItems(unit.getId());

    assertEquals(1, result.size());
    assertEquals(employee.getId(), result.get(0).employeeId());
    assertEquals(qualification.getId(), result.get(0).qualificationId());
    assertEquals(competency.getId(), result.get(0).competencyId());
    assertEquals(CompetencyStatus.EXPIRED, result.get(0).competencyStatus());
  }
  
  @Test 
  void getAtRiskCriticalQualificationItems_ShouldReturnRiskWhenExpirationDateWithinWarningPeriod() {
    User employee = createEmployee("one@employee.com", unit);
    
    when(unitRepository.getByIdOrThrow(unit.getId()))
        .thenReturn(unit);

    when(userRepository.findAllByUnitIdWithDetails(unit.getId()))
        .thenReturn(List.of(employee));

    EmployeeQualification criticalEmployeeQualification = new EmployeeQualification(
        employee, qualification, true
    );

    employee.getEmployeeQualifications().add(criticalEmployeeQualification);

    LocalDate expirationDate = LocalDate.now().plusDays(
        QualificationEvaluator.WARNING_DAYS_THRESHOLD - 1);

    EmployeeCompetencyDto requirement = new EmployeeCompetencyDto(
        employeeCompetencyId,
        competency.getId(),
        competency.getName(),
        competency.getType(),
        null, expirationDate,
        CompetencyStatus.EXPIRING_SOON, null
    );

    QualificationEvaluationResult evaluationResult = new QualificationEvaluationResult(
        QualificationStatus.NOT_QUALIFIED,
        null,
        1, 
        1, 
        List.of(requirement)
    );

    when(qualificationEvaluator.evaluateQualification(eq(qualification), anySet()))
        .thenReturn(evaluationResult);

    List<AtRiskItemDto> result = unitService.getAtRiskCriticalQualificationItems(unit.getId());

    assertEquals(1, result.size());
    assertEquals(employee.getId(), result.get(0).employeeId());
    assertEquals(qualification.getId(), result.get(0).qualificationId());
    assertEquals(competency.getId(), result.get(0).competencyId());
    assertEquals(CompetencyStatus.EXPIRING_SOON, result.get(0).competencyStatus());
  }
  
  @Test 
  void getAtRiskCriticalQualificationItems_ShouldReturnRiskWhenExpirationDateIsWarningDate() {
    User employee = createEmployee("one@employee.com", unit);
    
    when(unitRepository.getByIdOrThrow(unit.getId()))
        .thenReturn(unit);

    when(userRepository.findAllByUnitIdWithDetails(unit.getId()))
        .thenReturn(List.of(employee));

    EmployeeQualification criticalEmployeeQualification = new EmployeeQualification(
        employee, qualification, true
    );

    employee.getEmployeeQualifications().add(criticalEmployeeQualification);

    LocalDate expirationDate = LocalDate.now().plusDays(
        QualificationEvaluator.WARNING_DAYS_THRESHOLD);

    EmployeeCompetencyDto requirement = new EmployeeCompetencyDto(
        employeeCompetencyId,
        competency.getId(),
        competency.getName(),
        competency.getType(),
        null, expirationDate,
        CompetencyStatus.EXPIRING_SOON, null
    );

    QualificationEvaluationResult evaluationResult = new QualificationEvaluationResult(
        QualificationStatus.NOT_QUALIFIED,
        null,
        1, 
        1, 
        List.of(requirement)
    );

    when(qualificationEvaluator.evaluateQualification(eq(qualification), anySet()))
        .thenReturn(evaluationResult);

    List<AtRiskItemDto> result = unitService.getAtRiskCriticalQualificationItems(unit.getId());

    assertEquals(1, result.size());
    assertEquals(employee.getId(), result.get(0).employeeId());
    assertEquals(qualification.getId(), result.get(0).qualificationId());
    assertEquals(competency.getId(), result.get(0).competencyId());
    assertEquals(CompetencyStatus.EXPIRING_SOON, result.get(0).competencyStatus());
  }

  @Test 
  void getAtRiskCriticalQualificationItems_ShouldReturnRiskWhenRenewalPlanExists() {
    User employee = createEmployee("one@employee.com", unit);
    
    when(unitRepository.getByIdOrThrow(unit.getId()))
        .thenReturn(unit);

    when(userRepository.findAllByUnitIdWithDetails(unit.getId()))
        .thenReturn(List.of(employee));

    EmployeeQualification criticalEmployeeQualification = new EmployeeQualification(
        employee, qualification, true
    );

    employee.getEmployeeQualifications().add(criticalEmployeeQualification);

    LocalDate expirationDate = LocalDate.now().plusDays(
        QualificationEvaluator.WARNING_DAYS_THRESHOLD - 1);

    RenewalPlanDto renewalPlanDto = new RenewalPlanDto(
        1L, employeeCompetencyId,
        expirationDate, "Renew"
    );

    EmployeeCompetencyDto requirement = new EmployeeCompetencyDto(
        employeeCompetencyId,
        competency.getId(),
        competency.getName(),
        competency.getType(),
        null, expirationDate,
        CompetencyStatus.EXPIRING_SOON,
        renewalPlanDto
    );

    QualificationEvaluationResult evaluationResult = new QualificationEvaluationResult(
        QualificationStatus.NOT_QUALIFIED,
        null,
        1, 
        1, 
        List.of(requirement)
    );

    when(qualificationEvaluator.evaluateQualification(eq(qualification), anySet()))
        .thenReturn(evaluationResult);

    List<AtRiskItemDto> result = unitService.getAtRiskCriticalQualificationItems(unit.getId());

    assertEquals(1, result.size());
    assertEquals(employee.getId(), result.get(0).employeeId());
    assertEquals(qualification.getId(), result.get(0).qualificationId());
    assertEquals(competency.getId(), result.get(0).competencyId());
    assertEquals(CompetencyStatus.EXPIRING_SOON, result.get(0).competencyStatus());
    assertEquals(renewalPlanDto.renewalDate(), result.get(0).renewalDate());
  }

  @Test 
  void getAtRiskCriticalQualificationItems_ShouldBubbleUpWhenUnitNotFound() {
    when(unitRepository.getByIdOrThrow(unit.getId()))
        .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));
    
    ResponseStatusException result = assertThrows(ResponseStatusException.class, 
        () -> unitService.getAtRiskCriticalQualificationItems(unit.getId()));

    assertEquals(HttpStatus.NOT_FOUND, result.getStatusCode());
  }

  @Test 
  void getUnitOverview_ShouldReturnDtoWhenUnitHasEmployeeAndSupervisor() {
    User employee = createEmployee("one@employee.com", unit);
    User supervisor = createSupervisor("one@supervisor.com", unit);

    when(unitRepository.getByIdOrThrow(unit.getId()))
        .thenReturn(unit);

    when(userRepository.findAllByUnitId(unit.getId()))
        .thenReturn(List.of(employee));

    when(userRepository.findSupervisorsByUnitId(unit.getId()))
        .thenReturn(List.of(supervisor));

    UnitOverviewDto result = unitService.getUnitOverview(unit.getId());

    assertNotNull(result);
    assertEquals(unit.getId(), result.unitId());
    assertEquals(unit.getName(), result.unitName());

    assertEquals(1, result.employees().size());
    assertEquals(employee.getId(), result.employees().get(0).employeeId());

    assertEquals(1, result.supervisors().size());
    assertEquals(supervisor.getId(), result.supervisors().get(0).id());
  }

  @Test 
  void getUnitOverview_ShouldReturnDtoWhenUnitHasEmployeesAndSupervisors() {
    User employee1 = createEmployee("one@employee.com", unit);
    User employee2 = createEmployee("two@employee.com", unit);
    User supervisor1 = createSupervisor("one@supervisor.com", unit);
    User supervisor2 = createSupervisor("two@supervisor.com", unit);

    when(unitRepository.getByIdOrThrow(unit.getId()))
        .thenReturn(unit);

    when(userRepository.findAllByUnitId(unit.getId()))
        .thenReturn(List.of(employee1, employee2));

    when(userRepository.findSupervisorsByUnitId(unit.getId()))
        .thenReturn(List.of(supervisor1, supervisor2));

    UnitOverviewDto result = unitService.getUnitOverview(unit.getId());

    assertNotNull(result);
    assertEquals(unit.getId(), result.unitId());
    assertEquals(unit.getName(), result.unitName());

    assertThat(result.employees())
        .hasSize(2)
        .extracting(UnitEmployeeSummaryDto::employeeId)
        .containsExactlyInAnyOrder(employee1.getId(), employee2.getId());

    assertThat(result.supervisors())
        .hasSize(2)
        .extracting(SupervisorSummaryDto::id)
        .containsExactlyInAnyOrder(supervisor1.getId(), supervisor2.getId());
  }

  @Test 
  void getUnitOverview_ShouldReturnEmptyWhenUnitHasNoEmployeesOrSupervisors() {
    when(unitRepository.getByIdOrThrow(unit.getId()))
        .thenReturn(unit);

    when(userRepository.findAllByUnitId(unit.getId()))
        .thenReturn(List.of());

    when(userRepository.findSupervisorsByUnitId(unit.getId()))
        .thenReturn(List.of());

    UnitOverviewDto result = unitService.getUnitOverview(unit.getId());

    assertNotNull(result);
    assertEquals(unit.getId(), result.unitId());
    assertEquals(unit.getName(), result.unitName());

    assertEquals(0, result.employees().size());
    assertEquals(0, result.supervisors().size());
  }

  @Test 
  void getUnitOverview_ShouldBubbleUpWhenUnitNotFound() {
    when(unitRepository.getByIdOrThrow(unit.getId()))
        .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));
    
    ResponseStatusException result = assertThrows(ResponseStatusException.class, 
        () -> unitService.getUnitOverview(unit.getId()));

    assertEquals(HttpStatus.NOT_FOUND, result.getStatusCode());
  }
}

