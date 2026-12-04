package com.osaamisenhallinta.renewal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.osaamisenhallinta.competency.Competency;
import com.osaamisenhallinta.competency.CompetencyRepository;
import com.osaamisenhallinta.competency.CompetencyType;
import com.osaamisenhallinta.employee.EmployeeCompetency;
import com.osaamisenhallinta.employee.EmployeeCompetencyRepository;
import com.osaamisenhallinta.renewal.dto.RenewalPlanDto;
import com.osaamisenhallinta.renewal.dto.RenewalPlanRequestDto;
import com.osaamisenhallinta.testsupport.TestDataFactory;
import com.osaamisenhallinta.user.User;
import com.osaamisenhallinta.user.UserRepository;
import com.osaamisenhallinta.user.UserRole;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class RenewalPlanServiceTest {
  @InjectMocks private RenewalPlanService renewalPlanService;

  @Mock private EmployeeCompetencyRepository employeeCompetencyRepository;

  @Mock private UserRepository userRepository;

  @Mock private CompetencyRepository competencyRepository;

  @Mock private RenewalPlanRepository renewalPlanRepository;

  private User employee =
      TestDataFactory.userWithId(
          1L, "John", "Employee", "test_EMPLOYEE@email.com", UserRole.EMPLOYEE);
  private Competency competency =
      TestDataFactory.competencyWithId(
          3L, "First Aid Certificate", CompetencyType.CERTIFICATION, null);

  private EmployeeCompetency employeeCompetency =
      TestDataFactory.employeeCompetencyWithId(
          9L, employee, competency, LocalDate.of(2026, 06, 02), null);

  private RenewalPlan renewalPlan =
      new RenewalPlan(LocalDate.of(2026, 06, 12), "Book the next session");

  private RenewalPlanRequestDto updateRequest =
      new RenewalPlanRequestDto(
          LocalDate.of(2026, 06, 22), "Book the session after the next session");

  @Test
  void addOrUpdateRenewalPlan_ShouldAddNewRenewalPlanWhenNoneExist() {
    when(employeeCompetencyRepository.getEmployeeCompetencyOrThrow(
            employeeCompetency.getId(), employee.getId()))
        .thenReturn(employeeCompetency);

    when(renewalPlanRepository.save(any(RenewalPlan.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    RenewalPlanDto result =
        renewalPlanService.addOrUpdateRenewalPlan(
            employee.getId(), employeeCompetency.getId(), updateRequest);

    assertNotNull(result);
    assertEquals(updateRequest.renewalDate(), result.renewalDate());
    assertEquals(updateRequest.renewalComment(), result.renewalComment());
  }

  @Test
  void addOrUpdateRenewalPlan_ShouldUpdateExistingRenewalPlan() {
    final RenewalPlanRequestDto creationRequest =
        new RenewalPlanRequestDto(renewalPlan.getRenewalDate(), renewalPlan.getRenewalComment());

    employeeCompetency.setRenewalPlan(renewalPlan);

    when(employeeCompetencyRepository.getEmployeeCompetencyOrThrow(
            employeeCompetency.getId(), employee.getId()))
        .thenReturn(employeeCompetency);

    RenewalPlanDto result =
        renewalPlanService.addOrUpdateRenewalPlan(
            employee.getId(), employeeCompetency.getId(), creationRequest);

    assertNotNull(result);
    assertEquals(creationRequest.renewalDate(), result.renewalDate());
    assertEquals(creationRequest.renewalComment(), result.renewalComment());

    verify(renewalPlanRepository, never()).save(any(RenewalPlan.class));
  }

  @Test
  void addOrUpdateRenewalPlan_ShouldBubbleUpWhenEmployeeCompetencyNotFound() {
    when(employeeCompetencyRepository.getEmployeeCompetencyOrThrow(
            employeeCompetency.getId(), employee.getId()))
        .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));

    ResponseStatusException result =
        assertThrows(
            ResponseStatusException.class,
            () ->
                renewalPlanService.addOrUpdateRenewalPlan(
                    employee.getId(), employeeCompetency.getId(), updateRequest));

    assertEquals(HttpStatus.NOT_FOUND, result.getStatusCode());
    verify(renewalPlanRepository, never()).save(any(RenewalPlan.class));
  }

  @Test
  void deleteRenewalPlan_ShouldDeleteRenewalPlanWhenAllowed() {
    employeeCompetency.setRenewalPlan(renewalPlan);

    when(employeeCompetencyRepository.getEmployeeCompetencyOrThrow(
            employeeCompetency.getId(), employee.getId()))
        .thenReturn(employeeCompetency);

    renewalPlanService.deleteRenewalPlan(employee.getId(), employeeCompetency.getId());

    assertNull(employeeCompetency.getRenewalPlan());
    verify(renewalPlanRepository).delete(renewalPlan);
  }

  @Test
  void deleteRenewalPlan_ShouldDoNothingWhenRenewalPlanDoesNotExist() {
    when(employeeCompetencyRepository.getEmployeeCompetencyOrThrow(
            employeeCompetency.getId(), employee.getId()))
        .thenReturn(employeeCompetency);

    renewalPlanService.deleteRenewalPlan(employee.getId(), employeeCompetency.getId());

    assertNull(employeeCompetency.getRenewalPlan());
    verify(renewalPlanRepository, never()).delete(any(RenewalPlan.class));
  }

  @Test
  void deleteRenewalPlan_ShouldBubbleUpWhenEmployeeCompetencyNotFound() {
    when(employeeCompetencyRepository.getEmployeeCompetencyOrThrow(
            employeeCompetency.getId(), employee.getId()))
        .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));

    ResponseStatusException result =
        assertThrows(
            ResponseStatusException.class,
            () ->
                renewalPlanService.deleteRenewalPlan(employee.getId(), employeeCompetency.getId()));

    assertEquals(HttpStatus.NOT_FOUND, result.getStatusCode());
    verify(renewalPlanRepository, never()).delete(renewalPlan);
  }
}
