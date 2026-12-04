package com.osaamisenhallinta.employee;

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
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class EmployeeCompetencyServiceTest {

  @InjectMocks private EmployeeCompetencyService employeeCompetencyService;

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

  private EmployeeCompetency updatedEmployeeCompetency =
      TestDataFactory.employeeCompetencyWithId(
          9L, employee, competency, LocalDate.of(2026, 6, 4), null);

  private AddEmployeeCompetencyRequestDto addRequest =
      new AddEmployeeCompetencyRequestDto(3L, LocalDate.of(2026, 06, 02));

  private UpdateEmployeeCompetencyRequestDto updateRequest =
      new UpdateEmployeeCompetencyRequestDto(LocalDate.of(2026, 06, 04));

  @Test
  void addCompetency_ShouldReturnDtoWhenEmployeeCompetencyAdded() {
    when(employeeCompetencyRepository.existsByEmployeeIdAndCompetencyId(
            employee.getId(), addRequest.competencyId()))
        .thenReturn(false);

    when(userRepository.getEmployeeByIdOrThrow(employee.getId())).thenReturn(employee);

    when(competencyRepository.findById(addRequest.competencyId()))
        .thenReturn(Optional.of(competency));

    when(employeeCompetencyRepository.save(any(EmployeeCompetency.class)))
        .thenReturn(employeeCompetency);

    EmployeeCompetencyDto result =
        employeeCompetencyService.addCompetency(employee.getId(), addRequest);

    assertNotNull(result);
    assertEquals(employeeCompetency.getId(), result.employeeCompetencyId());
    assertEquals(employeeCompetency.getCompetency().getId(), result.competencyId());
    assertEquals(employeeCompetency.getCompetency().getName(), result.competencyName());
    assertEquals(employeeCompetency.getCompetency().getType(), result.competencyType());

    verify(employeeCompetencyRepository).save(any(EmployeeCompetency.class));
  }

  @Test
  void addCompetency_ShouldBubbleUpWhenEmployeeHasThisCompetency() {
    when(employeeCompetencyRepository.existsByEmployeeIdAndCompetencyId(
            employee.getId(), addRequest.competencyId()))
        .thenReturn(true);

    ResponseStatusException result =
        assertThrows(
            ResponseStatusException.class,
            () -> employeeCompetencyService.addCompetency(employee.getId(), addRequest));

    assertEquals(HttpStatus.CONFLICT, result.getStatusCode());
    verify(employeeCompetencyRepository, never()).save(any(EmployeeCompetency.class));
  }

  @Test
  void addCompetency_ShouldBubbleUpWhenEmployeeNotFound() {
    when(employeeCompetencyRepository.existsByEmployeeIdAndCompetencyId(
            employee.getId(), addRequest.competencyId()))
        .thenReturn(false);

    when(userRepository.getEmployeeByIdOrThrow(employee.getId()))
        .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));

    ResponseStatusException result =
        assertThrows(
            ResponseStatusException.class,
            () -> employeeCompetencyService.addCompetency(employee.getId(), addRequest));

    assertEquals(HttpStatus.NOT_FOUND, result.getStatusCode());
    verify(employeeCompetencyRepository, never()).save(any(EmployeeCompetency.class));
  }

  @Test
  void addCompetency_ShouldBubbleUpWhenCompetencyNotFound() {
    when(employeeCompetencyRepository.existsByEmployeeIdAndCompetencyId(
            employee.getId(), addRequest.competencyId()))
        .thenReturn(false);

    when(userRepository.getEmployeeByIdOrThrow(employee.getId())).thenReturn(employee);

    when(competencyRepository.findById(addRequest.competencyId())).thenReturn(Optional.empty());

    ResponseStatusException result =
        assertThrows(
            ResponseStatusException.class,
            () -> employeeCompetencyService.addCompetency(employee.getId(), addRequest));

    assertEquals(HttpStatus.NOT_FOUND, result.getStatusCode());
    verify(employeeCompetencyRepository, never()).save(any(EmployeeCompetency.class));
  }

  @Test
  void addCompetency_ShouldCalculateExpirationDate() {
    Competency competency =
        TestDataFactory.competencyWithId(
            3L, "First Aid Certificate", CompetencyType.CERTIFICATION, 12);

    when(employeeCompetencyRepository.existsByEmployeeIdAndCompetencyId(
            employee.getId(), addRequest.competencyId()))
        .thenReturn(false);

    when(userRepository.getEmployeeByIdOrThrow(employee.getId())).thenReturn(employee);

    when(competencyRepository.findById(addRequest.competencyId()))
        .thenReturn(Optional.of(competency));

    when(employeeCompetencyRepository.save(any(EmployeeCompetency.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    EmployeeCompetencyDto result =
        employeeCompetencyService.addCompetency(employee.getId(), addRequest);

    assertNotNull(result);
    assertEquals(result.expirationDate(), LocalDate.of(2027, 06, 02));
  }

  @Test
  void addCompetency_ShouldHaveNoExpirationDateWhenValidityMonthsNull() {
    when(employeeCompetencyRepository.existsByEmployeeIdAndCompetencyId(
            employee.getId(), addRequest.competencyId()))
        .thenReturn(false);

    when(userRepository.getEmployeeByIdOrThrow(employee.getId())).thenReturn(employee);

    when(competencyRepository.findById(addRequest.competencyId()))
        .thenReturn(Optional.of(competency));

    when(employeeCompetencyRepository.save(any(EmployeeCompetency.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    EmployeeCompetencyDto result =
        employeeCompetencyService.addCompetency(employee.getId(), addRequest);

    assertNotNull(result);
    assertNull(result.expirationDate());
  }

  @Test
  void updateCompetency_ShouldReturnDtoWhenEmployeeCompetencyUpdated() {
    when(employeeCompetencyRepository.getEmployeeCompetencyOrThrow(
            employeeCompetency.getId(), employee.getId()))
        .thenReturn(employeeCompetency);

    EmployeeCompetencyDto result =
        employeeCompetencyService.updateCompetency(
            employee.getId(), employeeCompetency.getId(), updateRequest);

    assertNotNull(result);

    // Original entity is identical to updatedEmployeeCompetency
    assertEquals(employeeCompetency.getId(), updatedEmployeeCompetency.getId());
    assertEquals(employeeCompetency.getIssueDate(), updatedEmployeeCompetency.getIssueDate());
    assertEquals(
        employeeCompetency.getExpirationDate(), updatedEmployeeCompetency.getExpirationDate());

    // Results are identical to the updated employee competency (function returns correct values)
    assertEquals(employeeCompetency.getId(), result.employeeCompetencyId());
    assertEquals(employeeCompetency.getIssueDate(), result.issueDate());
    assertEquals(employeeCompetency.getExpirationDate(), result.expirationDate());
  }

  @Test
  void updateCompetency_ShouldBubbleWhenEmployeeCompetencyNotFound() {
    when(employeeCompetencyRepository.getEmployeeCompetencyOrThrow(
            employeeCompetency.getId(), employee.getId()))
        .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));

    ResponseStatusException result =
        assertThrows(
            ResponseStatusException.class,
            () ->
                employeeCompetencyService.updateCompetency(
                    employee.getId(), employeeCompetency.getId(), updateRequest));

    assertEquals(HttpStatus.NOT_FOUND, result.getStatusCode());
  }

  @Test
  void deleteCompetency_ShouldBubbleUpWhenEmployeeCompetencyNotFound() {
    when(employeeCompetencyRepository.getEmployeeCompetencyOrThrow(
            employeeCompetency.getId(), employee.getId()))
        .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));

    ResponseStatusException result =
        assertThrows(
            ResponseStatusException.class,
            () ->
                employeeCompetencyService.deleteCompetency(
                    employee.getId(), employeeCompetency.getId()));

    assertEquals(HttpStatus.NOT_FOUND, result.getStatusCode());

    verify(renewalPlanRepository, never()).delete(employeeCompetency.getRenewalPlan());
    verify(employeeCompetencyRepository, never()).delete(employeeCompetency);
  }

  @Test
  void deleteCompetency_ShouldDeleteRenewalPlanAndEmployeeCompetencyWhenAllowed() {
    RenewalPlan renewalPlan = new RenewalPlan(null, null);
    employeeCompetency.setRenewalPlan(renewalPlan);

    when(employeeCompetencyRepository.getEmployeeCompetencyOrThrow(
            employeeCompetency.getId(), employee.getId()))
        .thenReturn(employeeCompetency);

    employeeCompetencyService.deleteCompetency(employee.getId(), employeeCompetency.getId());

    verify(renewalPlanRepository).delete(renewalPlan);
    verify(employeeCompetencyRepository).delete(employeeCompetency);

    assertNull(employeeCompetency.getRenewalPlan());
  }

  @Test
  void deleteCompetency_ShouldDeleteEmployeeCompetencyWhenAllowed() {
    when(employeeCompetencyRepository.getEmployeeCompetencyOrThrow(
            employeeCompetency.getId(), employee.getId()))
        .thenReturn(employeeCompetency);

    employeeCompetencyService.deleteCompetency(employee.getId(), employeeCompetency.getId());

    verify(employeeCompetencyRepository).delete(employeeCompetency);

    assertNull(employeeCompetency.getRenewalPlan());
  }
}
