package com.osaamisenhallinta.employee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.osaamisenhallinta.competency.Competency;
import com.osaamisenhallinta.competency.CompetencyType;
import com.osaamisenhallinta.employee.dto.EmployeeQualificationDto;
import com.osaamisenhallinta.qualification.Qualification;
import com.osaamisenhallinta.qualification.QualificationEvaluationResult;
import com.osaamisenhallinta.qualification.QualificationEvaluator;
import com.osaamisenhallinta.qualification.QualificationRepository;
import com.osaamisenhallinta.qualification.QualificationStatus;
import com.osaamisenhallinta.testsupport.TestDataFactory;
import com.osaamisenhallinta.user.User;
import com.osaamisenhallinta.user.UserRepository;
import com.osaamisenhallinta.user.UserRole;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class EmployeeQualificationServiceTest {

  @Mock private EmployeeQualificationRepository employeeQualificationRepository;

  @Mock private UserRepository userRepository;

  @Mock private QualificationRepository qualificationRepository;

  @Mock private QualificationEvaluator qualificationEvaluator;

  @InjectMocks private EmployeeQualificationService employeeQualificationService;

  private final User employee =
      TestDataFactory.userWithId(
          1L, "John", "Employee", "test_EMPLOYEE@email.com", UserRole.EMPLOYEE, null);

  private final Competency competency =
      TestDataFactory.competencyWithId(
          3L, "First Aid Certificate", CompetencyType.CERTIFICATION, null);

  private final Qualification qualification =
      TestDataFactory.qualificationWithId(2L, "First Aid Responder", Set.of(competency));

  private final EmployeeQualification employeeQualification =
      TestDataFactory.employeeQualificationWithId(6L, employee, qualification);

  private final QualificationEvaluationResult qualificationEvaluationResult =
      new QualificationEvaluationResult(QualificationStatus.QUALIFIED, null, 1, 1, List.of());

  @Test
  void assignQualification_ShouldSaveEntityAndReturnDtoWhenQualificationAssigned() {
    when(userRepository.getEmployeeByIdOrThrow(1L)).thenReturn(employee);
    when(qualificationRepository.getByIdOrThrow(2L)).thenReturn(qualification);
    when(employeeQualificationRepository.existsByEmployeeIdAndQualificationId(1L, 2L))
        .thenReturn(false);
    when(employeeQualificationRepository.save(any(EmployeeQualification.class)))
        .thenReturn(employeeQualification);
    when(qualificationEvaluator.evaluateQualification(
            qualification, employee.getEmployeeCompetencies()))
        .thenReturn(qualificationEvaluationResult);

    EmployeeQualificationDto result =
        employeeQualificationService.assignQualification(1L, 2L, false);

    ArgumentCaptor<EmployeeQualification> captor =
        ArgumentCaptor.forClass(EmployeeQualification.class);
    verify(employeeQualificationRepository).save(captor.capture());
    EmployeeQualification savedEntity = captor.getValue();
    assertEquals(employee, savedEntity.getEmployee());
    assertEquals(qualification, savedEntity.getQualification());
    assertFalse(savedEntity.isCritical());
    assertFalse(savedEntity.isFavourite());

    assertNotNull(result);
    assertEquals(6L, result.employeeQualificationId());
    assertEquals(2L, result.qualificationId());
    assertEquals("First Aid Responder", result.qualificationName());
    assertFalse(result.critical());
    assertEquals(QualificationStatus.QUALIFIED, result.status());
  }

  @Test
  void assignQualification_ShouldPersistCriticalFlagWhenAssignedAsCritical() {
    EmployeeQualification criticalAssignment =
        TestDataFactory.employeeQualificationWithId(6L, employee, qualification);
    criticalAssignment.setCritical(true);

    when(userRepository.getEmployeeByIdOrThrow(1L)).thenReturn(employee);
    when(qualificationRepository.getByIdOrThrow(2L)).thenReturn(qualification);
    when(employeeQualificationRepository.existsByEmployeeIdAndQualificationId(1L, 2L))
        .thenReturn(false);
    when(employeeQualificationRepository.save(any(EmployeeQualification.class)))
        .thenReturn(criticalAssignment);
    when(qualificationEvaluator.evaluateQualification(
            qualification, employee.getEmployeeCompetencies()))
        .thenReturn(qualificationEvaluationResult);

    EmployeeQualificationDto result =
        employeeQualificationService.assignQualification(1L, 2L, true);

    ArgumentCaptor<EmployeeQualification> captor =
        ArgumentCaptor.forClass(EmployeeQualification.class);
    verify(employeeQualificationRepository).save(captor.capture());
    assertTrue(captor.getValue().isCritical());
    assertTrue(result.critical());
  }

  @Test
  void assignQualification_ShouldThrowNotFoundWhenEmployeeDoesNotExist() {
    when(userRepository.getEmployeeByIdOrThrow(1L))
        .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));

    ResponseStatusException result =
        assertThrows(
            ResponseStatusException.class,
            () -> employeeQualificationService.assignQualification(1L, 2L, false));

    assertEquals(HttpStatus.NOT_FOUND, result.getStatusCode());
    verifyNoInteractions(
        qualificationRepository, employeeQualificationRepository, qualificationEvaluator);
  }

  @Test
  void assignQualification_ShouldThrowNotFoundWhenQualificationDoesNotExist() {
    when(userRepository.getEmployeeByIdOrThrow(1L)).thenReturn(employee);
    when(qualificationRepository.getByIdOrThrow(2L))
        .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));

    ResponseStatusException result =
        assertThrows(
            ResponseStatusException.class,
            () -> employeeQualificationService.assignQualification(1L, 2L, false));

    assertEquals(HttpStatus.NOT_FOUND, result.getStatusCode());
    verifyNoInteractions(employeeQualificationRepository, qualificationEvaluator);
  }

  @Test
  void assignQualification_ShouldThrowConflictWhenEmployeeAlreadyHasQualification() {
    when(userRepository.getEmployeeByIdOrThrow(1L)).thenReturn(employee);
    when(qualificationRepository.getByIdOrThrow(2L)).thenReturn(qualification);
    when(employeeQualificationRepository.existsByEmployeeIdAndQualificationId(1L, 2L))
        .thenReturn(true);

    ResponseStatusException result =
        assertThrows(
            ResponseStatusException.class,
            () -> employeeQualificationService.assignQualification(1L, 2L, false));

    assertEquals(HttpStatus.CONFLICT, result.getStatusCode());
    verify(employeeQualificationRepository, never()).save(any(EmployeeQualification.class));
    verifyNoInteractions(qualificationEvaluator);
  }

  @Test
  void removeQualification_ShouldDeleteEmployeeQualificationWhenUncritical() {
    when(employeeQualificationRepository.getByEmployeeIdAndEmployeeQualificationIdOrThrow(1L, 6L))
        .thenReturn(employeeQualification);

    employeeQualificationService.removeQualification(1L, 6L);

    verify(employeeQualificationRepository).delete(employeeQualification);
  }

  @Test
  void removeQualification_ShouldThrowNotFoundWhenEmployeeQualificationDoesNotExist() {
    when(employeeQualificationRepository.getByEmployeeIdAndEmployeeQualificationIdOrThrow(1L, 6L))
        .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));

    ResponseStatusException result =
        assertThrows(
            ResponseStatusException.class,
            () -> employeeQualificationService.removeQualification(1L, 6L));

    assertEquals(HttpStatus.NOT_FOUND, result.getStatusCode());
    verify(employeeQualificationRepository, never()).delete(any());
  }

  @Test
  void removeQualification_ShouldThrowForbiddenWhenQualificationIsCritical() {
    employeeQualification.setCritical(true);

    when(employeeQualificationRepository.getByEmployeeIdAndEmployeeQualificationIdOrThrow(1L, 6L))
        .thenReturn(employeeQualification);

    ResponseStatusException result =
        assertThrows(
            ResponseStatusException.class,
            () -> employeeQualificationService.removeQualification(1L, 6L));

    assertEquals(HttpStatus.FORBIDDEN, result.getStatusCode());
    verify(employeeQualificationRepository, never()).delete(any());
  }

  @Test
  void toggleQualificationFavourite_ShouldSetFavouriteToTrue() {
    employeeQualification.setFavourite(false);

    when(employeeQualificationRepository.getByEmployeeIdAndEmployeeQualificationIdOrThrow(1L, 6L))
        .thenReturn(employeeQualification);

    employeeQualificationService.toggleQualificationFavourite(1L, 6L, true);

    assertTrue(employeeQualification.isFavourite());
    verify(employeeQualificationRepository).save(employeeQualification);
  }

  @Test
  void toggleQualificationFavourite_ShouldSetFavouriteToFalse() {
    employeeQualification.setFavourite(true);

    when(employeeQualificationRepository.getByEmployeeIdAndEmployeeQualificationIdOrThrow(1L, 6L))
        .thenReturn(employeeQualification);

    employeeQualificationService.toggleQualificationFavourite(1L, 6L, false);

    assertFalse(employeeQualification.isFavourite());
    verify(employeeQualificationRepository).save(employeeQualification);
  }

  @Test
  void toggleQualificationFavourite_ShouldThrowNotFoundWhenEmployeeQualificationDoesNotExist() {
    when(employeeQualificationRepository.getByEmployeeIdAndEmployeeQualificationIdOrThrow(1L, 6L))
        .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));

    ResponseStatusException result =
        assertThrows(
            ResponseStatusException.class,
            () -> employeeQualificationService.toggleQualificationFavourite(1L, 6L, false));

    assertEquals(HttpStatus.NOT_FOUND, result.getStatusCode());
    verify(employeeQualificationRepository, never()).save(any(EmployeeQualification.class));
  }

  @Test
  void updateQualificationIsCritical_ShouldSetCriticalToTrue() {
    employeeQualification.setCritical(false);

    when(employeeQualificationRepository.getByEmployeeIdAndEmployeeQualificationIdOrThrow(1L, 6L))
        .thenReturn(employeeQualification);

    employeeQualificationService.updateQualificationIsCritical(1L, 6L, true);

    assertTrue(employeeQualification.isCritical());
    verify(employeeQualificationRepository).save(employeeQualification);
  }

  @Test
  void updateQualificationIsCritical_ShouldSetCriticalToFalse() {
    employeeQualification.setCritical(true);

    when(employeeQualificationRepository.getByEmployeeIdAndEmployeeQualificationIdOrThrow(1L, 6L))
        .thenReturn(employeeQualification);

    employeeQualificationService.updateQualificationIsCritical(1L, 6L, false);

    assertFalse(employeeQualification.isCritical());
    verify(employeeQualificationRepository).save(employeeQualification);
  }

  @Test
  void updateQualificationIsCritical_ShouldThrowNotFoundWhenEmployeeQualificationDoesNotExist() {
    when(employeeQualificationRepository.getByEmployeeIdAndEmployeeQualificationIdOrThrow(1L, 6L))
        .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));

    ResponseStatusException result =
        assertThrows(
            ResponseStatusException.class,
            () -> employeeQualificationService.updateQualificationIsCritical(1L, 6L, false));

    assertEquals(HttpStatus.NOT_FOUND, result.getStatusCode());
    verify(employeeQualificationRepository, never()).save(any(EmployeeQualification.class));
  }
}
