package com.osaamisenhallinta.employee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.osaamisenhallinta.competency.Competency;
import com.osaamisenhallinta.competency.CompetencyType;
import com.osaamisenhallinta.employee.dto.EmployeeQualificationDto;
import com.osaamisenhallinta.qualification.Qualification;
import com.osaamisenhallinta.qualification.QualificationEvaluationResult;
import com.osaamisenhallinta.qualification.QualificationEvaluator;
import com.osaamisenhallinta.qualification.QualificationRepository;
import com.osaamisenhallinta.testsupport.TestDataFactory;
import com.osaamisenhallinta.user.User;
import com.osaamisenhallinta.user.UserRepository;
import com.osaamisenhallinta.user.UserRole;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class EmployeeQualificationServiceTest {

  @InjectMocks private EmployeeQualificationService employeeQualificationService;

  @Mock private EmployeeQualificationRepository employeeQualificationRepository;

  @Mock private UserRepository userRepository;

  @Mock private QualificationRepository qualificationRepository;

  @Mock private QualificationEvaluator qualificationEvaluator;

  private User employee =
      TestDataFactory.userWithId(
          1L, "John", "Employee", "test_EMPLOYEE@email.com", UserRole.EMPLOYEE);
  private Competency competency =
      TestDataFactory.competencyWithId(
          3L, "First Aid Certificate", CompetencyType.CERTIFICATION, null);

  private Qualification qualification =
      TestDataFactory.qualificationWithId(2L, "First Aid Responder", Set.of(competency));

  private EmployeeQualification employeeQualification =
      TestDataFactory.employeeQualificationWithId(6L, employee, qualification);

  private QualificationEvaluationResult qualificationEvaluationResult =
      new QualificationEvaluationResult(null, null, 0, 0, null);

  @Test
  void assignQualification_ShouldReturnDtoWhenQualificationAssigned() {
    when(userRepository.getEmployeeByIdOrThrow(employee.getId())).thenReturn(employee);

    when(qualificationRepository.getByIdOrThrow(qualification.getId())).thenReturn(qualification);

    when(employeeQualificationRepository.existsByEmployeeIdAndQualificationId(
            employee.getId(), qualification.getId()))
        .thenReturn(false);

    when(employeeQualificationRepository.save(any(EmployeeQualification.class)))
        .thenReturn(employeeQualification);

    when(qualificationEvaluator.evaluateQualification(
            qualification, employee.getEmployeeCompetencies()))
        .thenReturn(qualificationEvaluationResult);

    EmployeeQualificationDto result =
        employeeQualificationService.assignQualification(
            employee.getId(), qualification.getId(), false);

    assertNotNull(result);
    assertEquals(employeeQualification.getId(), result.employeeQualificationId());
    assertEquals(employeeQualification.getQualification().getId(), result.qualificationId());
    assertEquals(employeeQualification.getQualification().getName(), result.qualificationName());

    verify(employeeQualificationRepository).save(any(EmployeeQualification.class));
  }

  @Test
  void assignQualification_ShouldBubbleUpWhenEmployeeNotFound() {
    when(userRepository.getEmployeeByIdOrThrow(employee.getId()))
        .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));

    ResponseStatusException result =
        assertThrows(
            ResponseStatusException.class,
            () ->
                employeeQualificationService.assignQualification(
                    employee.getId(), qualification.getId(), false));

    assertEquals(HttpStatus.NOT_FOUND, result.getStatusCode());
    verify(employeeQualificationRepository, never()).save(any(EmployeeQualification.class));
  }

  @Test
  void assignQualification_ShouldBubbleUpWhenQualificationNotFound() {
    when(userRepository.getEmployeeByIdOrThrow(employee.getId())).thenReturn(employee);

    when(qualificationRepository.getByIdOrThrow(qualification.getId()))
        .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));

    ResponseStatusException result =
        assertThrows(
            ResponseStatusException.class,
            () ->
                employeeQualificationService.assignQualification(
                    employee.getId(), qualification.getId(), false));

    assertEquals(HttpStatus.NOT_FOUND, result.getStatusCode());
    verify(employeeQualificationRepository, never()).save(any(EmployeeQualification.class));
  }

  @Test
  void assignQualification_ShouldBubbleUpWhenEmployeeHasThisQualification() {
    when(userRepository.getEmployeeByIdOrThrow(employee.getId())).thenReturn(employee);

    when(qualificationRepository.getByIdOrThrow(qualification.getId())).thenReturn(qualification);

    when(employeeQualificationRepository.existsByEmployeeIdAndQualificationId(
            employee.getId(), qualification.getId()))
        .thenReturn(true);

    ResponseStatusException result =
        assertThrows(
            ResponseStatusException.class,
            () ->
                employeeQualificationService.assignQualification(
                    employee.getId(), qualification.getId(), false));

    assertEquals(HttpStatus.CONFLICT, result.getStatusCode());
    verify(employeeQualificationRepository, never()).save(any(EmployeeQualification.class));
  }

  @Test
  void removeQualification_ShouldRemoveEmployeeQualificationWhenAllowed() {
    when(employeeQualificationRepository.getByEmployeeIdAndEmployeeQualificationIdOrThrow(
            employee.getId(), employeeQualification.getId()))
        .thenReturn(employeeQualification);

    employeeQualificationService.removeQualification(
        employee.getId(), employeeQualification.getId());

    verify(employeeQualificationRepository).delete(employeeQualification);
  }

  @Test
  void removeQualification_ShouldBubbleUpWhenEmployeeQualificationNotFound() {
    when(employeeQualificationRepository.getByEmployeeIdAndEmployeeQualificationIdOrThrow(
            employee.getId(), employeeQualification.getId()))
        .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));

    ResponseStatusException result =
        assertThrows(
            ResponseStatusException.class,
            () ->
                employeeQualificationService.removeQualification(
                    employee.getId(), employeeQualification.getId()));

    assertEquals(HttpStatus.NOT_FOUND, result.getStatusCode());

    verify(employeeQualificationRepository, never()).delete(employeeQualification);
  }

  @Test
  void removeQualification_ShouldBubbleUpWhenQualificationCritical() {
    employeeQualification.setCritical(true);

    when(employeeQualificationRepository.getByEmployeeIdAndEmployeeQualificationIdOrThrow(
            employee.getId(), employeeQualification.getId()))
        .thenReturn(employeeQualification);

    ResponseStatusException result =
        assertThrows(
            ResponseStatusException.class,
            () ->
                employeeQualificationService.removeQualification(
                    employee.getId(), employeeQualification.getId()));

    assertEquals(HttpStatus.FORBIDDEN, result.getStatusCode());

    verify(employeeQualificationRepository, never()).delete(employeeQualification);
  }

  @Test
  void toggleQualificationFavourite_ShouldSetFavourite() {
    employeeQualification.setFavourite(false);

    when(employeeQualificationRepository.getByEmployeeIdAndEmployeeQualificationIdOrThrow(
            employee.getId(), employeeQualification.getId()))
        .thenReturn(employeeQualification);

    employeeQualificationService.toggleQualificationFavourite(
        employee.getId(), employeeQualification.getId(), true);

    assertEquals(employeeQualification.isFavourite(), true);

    verify(employeeQualificationRepository).save(any(EmployeeQualification.class));
  }

  @Test
  void toggleQualificationFavourite_ShouldUnfavourite() {
    employeeQualification.setFavourite(true);

    when(employeeQualificationRepository.getByEmployeeIdAndEmployeeQualificationIdOrThrow(
            employee.getId(), employeeQualification.getId()))
        .thenReturn(employeeQualification);

    employeeQualificationService.toggleQualificationFavourite(
        employee.getId(), employeeQualification.getId(), false);

    assertEquals(employeeQualification.isFavourite(), false);

    verify(employeeQualificationRepository).save(any(EmployeeQualification.class));
  }

  @Test
  void toggleQualificationFavourite_ShouldBubbleUpWhenEmployeeQualificationNotFound() {
    when(employeeQualificationRepository.getByEmployeeIdAndEmployeeQualificationIdOrThrow(
            employee.getId(), employeeQualification.getId()))
        .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));

    ResponseStatusException result =
        assertThrows(
            ResponseStatusException.class,
            () ->
                employeeQualificationService.toggleQualificationFavourite(
                    employee.getId(), employeeQualification.getId(), false));

    assertEquals(HttpStatus.NOT_FOUND, result.getStatusCode());

    verify(employeeQualificationRepository, never()).save(any(EmployeeQualification.class));
  }

  @Test
  void updateQualificationIsCritical_ShouldUpdateToCritical() {
    employeeQualification.setCritical(false);

    when(employeeQualificationRepository.getByEmployeeIdAndEmployeeQualificationIdOrThrow(
            employee.getId(), employeeQualification.getId()))
        .thenReturn(employeeQualification);

    employeeQualificationService.updateQualificationIsCritical(
        employee.getId(), employeeQualification.getId(), true);

    assertEquals(employeeQualification.isCritical(), true);

    verify(employeeQualificationRepository).save(any(EmployeeQualification.class));
  }

  @Test
  void updateQualificationIsCritical_ShouldUpdateToUncritical() {
    employeeQualification.setCritical(true);

    when(employeeQualificationRepository.getByEmployeeIdAndEmployeeQualificationIdOrThrow(
            employee.getId(), employeeQualification.getId()))
        .thenReturn(employeeQualification);

    employeeQualificationService.updateQualificationIsCritical(
        employee.getId(), employeeQualification.getId(), false);

    assertEquals(employeeQualification.isCritical(), false);

    verify(employeeQualificationRepository).save(any(EmployeeQualification.class));
  }

  @Test
  void updateQualificationIsCritical_ShouldBubbleUpWhenEmployeeQualificationNotFound() {
    when(employeeQualificationRepository.getByEmployeeIdAndEmployeeQualificationIdOrThrow(
            employee.getId(), employeeQualification.getId()))
        .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));

    ResponseStatusException result =
        assertThrows(
            ResponseStatusException.class,
            () ->
                employeeQualificationService.updateQualificationIsCritical(
                    employee.getId(), employeeQualification.getId(), false));

    assertEquals(HttpStatus.NOT_FOUND, result.getStatusCode());

    verify(employeeQualificationRepository, never()).save(any(EmployeeQualification.class));
  }
}
