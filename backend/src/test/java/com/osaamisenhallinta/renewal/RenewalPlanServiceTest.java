package com.osaamisenhallinta.renewal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.osaamisenhallinta.competency.Competency;
import com.osaamisenhallinta.competency.CompetencyType;
import com.osaamisenhallinta.employee.EmployeeCompetency;
import com.osaamisenhallinta.employee.EmployeeCompetencyRepository;
import com.osaamisenhallinta.renewal.dto.RenewalPlanDto;
import com.osaamisenhallinta.renewal.dto.RenewalPlanRequestDto;
import com.osaamisenhallinta.testsupport.TestDataFactory;
import com.osaamisenhallinta.user.User;
import com.osaamisenhallinta.user.UserRole;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class RenewalPlanServiceTest {

  @Mock private EmployeeCompetencyRepository employeeCompetencyRepository;

  @Mock private RenewalPlanRepository renewalPlanRepository;

  @InjectMocks private RenewalPlanService renewalPlanService;

  private final User employee =
      TestDataFactory.userWithId(
          1L, "John", "Employee", "test_EMPLOYEE@email.com", UserRole.EMPLOYEE, null);

  private final Competency competency =
      TestDataFactory.competencyWithId(
          3L, "First Aid Certificate", CompetencyType.CERTIFICATION, null);

  private final EmployeeCompetency employeeCompetency =
      TestDataFactory.employeeCompetencyWithId(
          9L, employee, competency, LocalDate.of(2026, 6, 2), null);

  private final RenewalPlan existingRenewalPlan =
      new RenewalPlan(LocalDate.of(2026, 6, 12), "Book the next session");

  private final RenewalPlanRequestDto updateRequest =
      new RenewalPlanRequestDto(
          LocalDate.of(2026, 6, 22), "Book the session after the next session");

  @Test
  void addOrUpdateRenewalPlan_ShouldCreateAndSaveNewRenewalPlanWhenNoneExists() {
    when(employeeCompetencyRepository.getEmployeeCompetencyOrThrow(9L, 1L))
        .thenReturn(employeeCompetency);
    when(renewalPlanRepository.save(any(RenewalPlan.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    RenewalPlanDto result = renewalPlanService.addOrUpdateRenewalPlan(1L, 9L, updateRequest);

    ArgumentCaptor<RenewalPlan> captor = ArgumentCaptor.forClass(RenewalPlan.class);
    verify(renewalPlanRepository).save(captor.capture());
    RenewalPlan savedPlan = captor.getValue();
    assertEquals(LocalDate.of(2026, 6, 22), savedPlan.getRenewalDate());
    assertEquals("Book the session after the next session", savedPlan.getRenewalComment());
    assertEquals(savedPlan, employeeCompetency.getRenewalPlan());

    assertNotNull(result);
    assertEquals(LocalDate.of(2026, 6, 22), result.renewalDate());
    assertEquals("Book the session after the next session", result.renewalComment());
  }

  @Test
  void addOrUpdateRenewalPlan_ShouldOverwriteExistingRenewalPlanWhenAlreadyPresent() {
    employeeCompetency.setRenewalPlan(existingRenewalPlan);

    when(employeeCompetencyRepository.getEmployeeCompetencyOrThrow(9L, 1L))
        .thenReturn(employeeCompetency);

    RenewalPlanDto result = renewalPlanService.addOrUpdateRenewalPlan(1L, 9L, updateRequest);

    assertNotNull(result);
    assertEquals(LocalDate.of(2026, 6, 22), result.renewalDate());
    assertEquals("Book the session after the next session", result.renewalComment());

    assertEquals(LocalDate.of(2026, 6, 22), existingRenewalPlan.getRenewalDate());
    assertEquals(
        "Book the session after the next session", existingRenewalPlan.getRenewalComment());
    verify(renewalPlanRepository, never()).save(any(RenewalPlan.class));
  }

  @Test
  void addOrUpdateRenewalPlan_ShouldAllowClearingRenewalCommentWhenUpdating() {
    employeeCompetency.setRenewalPlan(existingRenewalPlan);
    RenewalPlanRequestDto clearCommentRequest =
        new RenewalPlanRequestDto(LocalDate.of(2026, 7, 1), null);

    when(employeeCompetencyRepository.getEmployeeCompetencyOrThrow(9L, 1L))
        .thenReturn(employeeCompetency);

    RenewalPlanDto result = renewalPlanService.addOrUpdateRenewalPlan(1L, 9L, clearCommentRequest);

    assertEquals(LocalDate.of(2026, 7, 1), result.renewalDate());
    assertNull(result.renewalComment());
    assertNull(existingRenewalPlan.getRenewalComment());
  }

  @Test
  void addOrUpdateRenewalPlan_ShouldThrowNotFoundWhenEmployeeCompetencyDoesNotExist() {
    when(employeeCompetencyRepository.getEmployeeCompetencyOrThrow(9L, 1L))
        .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));

    ResponseStatusException result =
        assertThrows(
            ResponseStatusException.class,
            () -> renewalPlanService.addOrUpdateRenewalPlan(1L, 9L, updateRequest));

    assertEquals(HttpStatus.NOT_FOUND, result.getStatusCode());
    verify(renewalPlanRepository, never()).save(any(RenewalPlan.class));
  }

  @Test
  void deleteRenewalPlan_ShouldDeleteAndUnlinkRenewalPlanWhenExists() {
    employeeCompetency.setRenewalPlan(existingRenewalPlan);

    when(employeeCompetencyRepository.getEmployeeCompetencyOrThrow(9L, 1L))
        .thenReturn(employeeCompetency);

    renewalPlanService.deleteRenewalPlan(1L, 9L);

    assertNull(employeeCompetency.getRenewalPlan());
    verify(renewalPlanRepository).delete(existingRenewalPlan);
  }

  @Test
  void deleteRenewalPlan_ShouldDoNothingWhenRenewalPlanDoesNotExist() {
    when(employeeCompetencyRepository.getEmployeeCompetencyOrThrow(9L, 1L))
        .thenReturn(employeeCompetency);

    renewalPlanService.deleteRenewalPlan(1L, 9L);

    assertNull(employeeCompetency.getRenewalPlan());
    verify(renewalPlanRepository, never()).delete(any(RenewalPlan.class));
  }

  @Test
  void deleteRenewalPlan_ShouldThrowNotFoundWhenEmployeeCompetencyDoesNotExist() {
    when(employeeCompetencyRepository.getEmployeeCompetencyOrThrow(9L, 1L))
        .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));

    ResponseStatusException result =
        assertThrows(
            ResponseStatusException.class, () -> renewalPlanService.deleteRenewalPlan(1L, 9L));

    assertEquals(HttpStatus.NOT_FOUND, result.getStatusCode());
    verify(renewalPlanRepository, never()).delete(any());
  }
}
