package com.osaamisenhallinta.employee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.osaamisenhallinta.competency.Competency;
import com.osaamisenhallinta.competency.CompetencyRepository;
import com.osaamisenhallinta.competency.CompetencyType;
import com.osaamisenhallinta.employee.dto.AddEmployeeCompetencyRequestDto;
import com.osaamisenhallinta.employee.dto.EmployeeCompetencyDto;
import com.osaamisenhallinta.employee.dto.UpdateEmployeeCompetencyRequestDto;
import com.osaamisenhallinta.renewal.RenewalPlan;
import com.osaamisenhallinta.renewal.RenewalPlanRepository;
import com.osaamisenhallinta.testsupport.TestDataFactory;
import com.osaamisenhallinta.user.User;
import com.osaamisenhallinta.user.UserRepository;
import com.osaamisenhallinta.user.UserRole;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class EmployeeCompetencyServiceTest {

  @Mock private EmployeeCompetencyRepository employeeCompetencyRepository;

  @Mock private UserRepository userRepository;

  @Mock private CompetencyRepository competencyRepository;

  @Mock private RenewalPlanRepository renewalPlanRepository;

  @InjectMocks private EmployeeCompetencyService employeeCompetencyService;

  private final User employee =
      TestDataFactory.userWithId(
          1L, "John", "Employee", "test_EMPLOYEE@email.com", UserRole.EMPLOYEE, null);

  private final Competency permanentCompetency =
      TestDataFactory.competencyWithId(
          3L, "First Aid Certificate", CompetencyType.CERTIFICATION, null);

  private final EmployeeCompetency employeeCompetency =
      TestDataFactory.employeeCompetencyWithId(
          9L, employee, permanentCompetency, LocalDate.of(2026, 6, 2), null);

  private final AddEmployeeCompetencyRequestDto addRequest =
      new AddEmployeeCompetencyRequestDto(3L, LocalDate.of(2026, 6, 2));

  private final UpdateEmployeeCompetencyRequestDto updateRequest =
      new UpdateEmployeeCompetencyRequestDto(LocalDate.of(2026, 6, 4));

  @Test
  void addCompetency_ShouldSaveEntityAndReturnDtoWhenAdded() {
    when(employeeCompetencyRepository.existsByEmployeeIdAndCompetencyId(1L, 3L)).thenReturn(false);
    when(userRepository.getEmployeeByIdOrThrow(1L)).thenReturn(employee);
    when(competencyRepository.findById(3L)).thenReturn(Optional.of(permanentCompetency));
    when(employeeCompetencyRepository.save(any(EmployeeCompetency.class)))
        .thenReturn(employeeCompetency);

    EmployeeCompetencyDto result = employeeCompetencyService.addCompetency(1L, addRequest);

    ArgumentCaptor<EmployeeCompetency> captor = ArgumentCaptor.forClass(EmployeeCompetency.class);
    verify(employeeCompetencyRepository).save(captor.capture());
    EmployeeCompetency savedEntity = captor.getValue();
    assertEquals(employee, savedEntity.getEmployee());
    assertEquals(permanentCompetency, savedEntity.getCompetency());
    assertEquals(LocalDate.of(2026, 6, 2), savedEntity.getIssueDate());
    assertNull(savedEntity.getExpirationDate());

    assertNotNull(result);
    assertEquals(9L, result.employeeCompetencyId());
    assertEquals(3L, result.competencyId());
    assertEquals("First Aid Certificate", result.competencyName());
    assertEquals(CompetencyType.CERTIFICATION, result.competencyType());
    assertEquals(LocalDate.of(2026, 6, 2), result.issueDate());
    assertNull(result.expirationDate());
  }

  @Test
  void addCompetency_ShouldThrowConflictWhenEmployeeAlreadyHasCompetency() {
    when(employeeCompetencyRepository.existsByEmployeeIdAndCompetencyId(1L, 3L)).thenReturn(true);

    ResponseStatusException result =
        assertThrows(
            ResponseStatusException.class,
            () -> employeeCompetencyService.addCompetency(1L, addRequest));

    assertEquals(HttpStatus.CONFLICT, result.getStatusCode());
    verifyNoInteractions(userRepository, competencyRepository);
    verify(employeeCompetencyRepository, never()).save(any(EmployeeCompetency.class));
  }

  @Test
  void addCompetency_ShouldThrowNotFoundWhenEmployeeDoesNotExist() {
    when(employeeCompetencyRepository.existsByEmployeeIdAndCompetencyId(1L, 3L)).thenReturn(false);
    when(userRepository.getEmployeeByIdOrThrow(1L))
        .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));

    ResponseStatusException result =
        assertThrows(
            ResponseStatusException.class,
            () -> employeeCompetencyService.addCompetency(1L, addRequest));

    assertEquals(HttpStatus.NOT_FOUND, result.getStatusCode());
    verifyNoInteractions(competencyRepository);
    verify(employeeCompetencyRepository, never()).save(any(EmployeeCompetency.class));
  }

  @Test
  void addCompetency_ShouldThrowNotFoundWhenCompetencyDoesNotExist() {
    when(employeeCompetencyRepository.existsByEmployeeIdAndCompetencyId(1L, 3L)).thenReturn(false);
    when(userRepository.getEmployeeByIdOrThrow(1L)).thenReturn(employee);
    when(competencyRepository.findById(3L)).thenReturn(Optional.empty());

    ResponseStatusException result =
        assertThrows(
            ResponseStatusException.class,
            () -> employeeCompetencyService.addCompetency(1L, addRequest));

    assertEquals(HttpStatus.NOT_FOUND, result.getStatusCode());
    verify(employeeCompetencyRepository, never()).save(any(EmployeeCompetency.class));
  }

  @Test
  void addCompetency_ShouldCalculateExpirationDateWhenValidityMonthsPresent() {
    Competency expiringCompetency =
        TestDataFactory.competencyWithId(
            3L, "First Aid Certificate", CompetencyType.CERTIFICATION, 12);

    when(employeeCompetencyRepository.existsByEmployeeIdAndCompetencyId(1L, 3L)).thenReturn(false);
    when(userRepository.getEmployeeByIdOrThrow(1L)).thenReturn(employee);
    when(competencyRepository.findById(3L)).thenReturn(Optional.of(expiringCompetency));
    when(employeeCompetencyRepository.save(any(EmployeeCompetency.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    EmployeeCompetencyDto result = employeeCompetencyService.addCompetency(1L, addRequest);

    assertNotNull(result);
    assertEquals(LocalDate.of(2027, 6, 2), result.expirationDate());
  }

  @Test
  void addCompetency_ShouldLeaveExpirationDateNullWhenValidityMonthsNull() {
    when(employeeCompetencyRepository.existsByEmployeeIdAndCompetencyId(1L, 3L)).thenReturn(false);
    when(userRepository.getEmployeeByIdOrThrow(1L)).thenReturn(employee);
    when(competencyRepository.findById(3L)).thenReturn(Optional.of(permanentCompetency));
    when(employeeCompetencyRepository.save(any(EmployeeCompetency.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    EmployeeCompetencyDto result = employeeCompetencyService.addCompetency(1L, addRequest);

    assertNotNull(result);
    assertNull(result.expirationDate());
  }

  @Test
  void updateCompetency_ShouldUpdateIssueDateAndKeepNullExpirationWhenPermanent() {
    when(employeeCompetencyRepository.getEmployeeCompetencyOrThrow(9L, 1L))
        .thenReturn(employeeCompetency);

    EmployeeCompetencyDto result =
        employeeCompetencyService.updateCompetency(1L, 9L, updateRequest);

    assertNotNull(result);
    assertEquals(9L, result.employeeCompetencyId());
    assertEquals(LocalDate.of(2026, 6, 4), result.issueDate());
    assertNull(result.expirationDate());

    assertEquals(LocalDate.of(2026, 6, 4), employeeCompetency.getIssueDate());
    assertNull(employeeCompetency.getExpirationDate());
  }

  @Test
  void updateCompetency_ShouldRecalculateExpirationDateWhenValidityMonthsPresent() {
    Competency expiringCompetency =
        TestDataFactory.competencyWithId(
            3L, "First Aid Certificate", CompetencyType.CERTIFICATION, 12);
    EmployeeCompetency expiringRecord =
        TestDataFactory.employeeCompetencyWithId(
            9L, employee, expiringCompetency, LocalDate.of(2026, 6, 2), LocalDate.of(2027, 6, 2));

    when(employeeCompetencyRepository.getEmployeeCompetencyOrThrow(9L, 1L))
        .thenReturn(expiringRecord);

    EmployeeCompetencyDto result =
        employeeCompetencyService.updateCompetency(1L, 9L, updateRequest);

    assertNotNull(result);
    assertEquals(LocalDate.of(2026, 6, 4), result.issueDate());
    assertEquals(LocalDate.of(2027, 6, 4), result.expirationDate());
    assertEquals(LocalDate.of(2027, 6, 4), expiringRecord.getExpirationDate());
  }

  @Test
  void updateCompetency_ShouldThrowNotFoundWhenEmployeeCompetencyDoesNotExist() {
    when(employeeCompetencyRepository.getEmployeeCompetencyOrThrow(9L, 1L))
        .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));

    ResponseStatusException result =
        assertThrows(
            ResponseStatusException.class,
            () -> employeeCompetencyService.updateCompetency(1L, 9L, updateRequest));

    assertEquals(HttpStatus.NOT_FOUND, result.getStatusCode());
  }

  @Test
  void deleteCompetency_ShouldThrowNotFoundWhenEmployeeCompetencyDoesNotExist() {
    when(employeeCompetencyRepository.getEmployeeCompetencyOrThrow(9L, 1L))
        .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));

    ResponseStatusException result =
        assertThrows(
            ResponseStatusException.class,
            () -> employeeCompetencyService.deleteCompetency(1L, 9L));

    assertEquals(HttpStatus.NOT_FOUND, result.getStatusCode());
    verify(renewalPlanRepository, never()).delete(any());
    verify(employeeCompetencyRepository, never()).delete(any());
  }

  @Test
  void deleteCompetency_ShouldDeleteRenewalPlanAndEmployeeCompetencyWhenPlanExists() {
    RenewalPlan renewalPlan = new RenewalPlan(null, null);
    employeeCompetency.setRenewalPlan(renewalPlan);

    when(employeeCompetencyRepository.getEmployeeCompetencyOrThrow(9L, 1L))
        .thenReturn(employeeCompetency);

    employeeCompetencyService.deleteCompetency(1L, 9L);

    InOrder order = inOrder(renewalPlanRepository, employeeCompetencyRepository);
    order.verify(renewalPlanRepository).delete(renewalPlan);
    order.verify(employeeCompetencyRepository).delete(employeeCompetency);
    assertNull(employeeCompetency.getRenewalPlan());
  }

  @Test
  void deleteCompetency_ShouldDeleteEmployeeCompetencyWithoutTouchingRenewalPlanWhenNoneExists() {
    when(employeeCompetencyRepository.getEmployeeCompetencyOrThrow(9L, 1L))
        .thenReturn(employeeCompetency);

    employeeCompetencyService.deleteCompetency(1L, 9L);

    verify(employeeCompetencyRepository).delete(employeeCompetency);
    verifyNoInteractions(renewalPlanRepository);
    assertNull(employeeCompetency.getRenewalPlan());
  }
}
