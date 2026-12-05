package com.osaamisenhallinta.qualification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.osaamisenhallinta.competency.Competency;
import com.osaamisenhallinta.competency.CompetencyRepository;
import com.osaamisenhallinta.competency.CompetencyType;
import com.osaamisenhallinta.employee.EmployeeQualificationRepository;
import com.osaamisenhallinta.qualification.dto.QualificationDto;
import com.osaamisenhallinta.testsupport.TestDataFactory;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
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
class QualificationServiceTest {

  @Mock private QualificationRepository qualificationRepository;

  @Mock private EmployeeQualificationRepository employeeQualificationRepository;

  @Mock private CompetencyRepository competencyRepository;

  @InjectMocks private QualificationService qualificationService;

  private final Competency competencyEntity =
      TestDataFactory.competencyWithId(1L, "Fire Safety Training", CompetencyType.TRAINING, 12);

  private final Competency competencyEntity2 =
      TestDataFactory.competencyWithId(2L, "Fire Aid Training", CompetencyType.TRAINING, null);

  private final Qualification qualificationEntity =
      TestDataFactory.qualificationWithId(1L, "Warehouse Operator", Set.of(competencyEntity));

  private final Long nonExistingCompetencyId = 999L;

  @Test
  void getQualificationById_ShouldReturnQualificationDtoWhenQualificationExists() {
    when(qualificationRepository.findById(1L)).thenReturn(Optional.of(qualificationEntity));

    QualificationDto result = qualificationService.getQualificationById(1L);

    assertNotNull(result);
    assertEquals(1L, result.qualificationId());
    assertEquals("Warehouse Operator", result.qualificationName());
    assertEquals(1, result.requiredCompetencies().size());
    assertEquals("Fire Safety Training", result.requiredCompetencies().get(0).competencyName());
  }

  @Test
  void getQualificationById_ShouldThrowNotFoundWhenQualificationDoesNotExist() {
    when(qualificationRepository.findById(1L)).thenReturn(Optional.empty());

    ResponseStatusException result =
        assertThrows(
            ResponseStatusException.class, () -> qualificationService.getQualificationById(1L));

    assertEquals(HttpStatus.NOT_FOUND, result.getStatusCode());
  }

  @Test
  void getAllQualifications_ShouldMapAndReturnAllQualificationsWhenOnlyOneExists() {
    when(qualificationRepository.findAll()).thenReturn(List.of(qualificationEntity));

    List<QualificationDto> result = qualificationService.getAllQualifications();

    assertEquals(1, result.size());
    assertEquals(1L, result.get(0).qualificationId());
    assertEquals("Warehouse Operator", result.get(0).qualificationName());
  }

  @Test
  void getAllQualifications_ShouldReturnEmptyListWhenNoneExist() {
    when(qualificationRepository.findAll()).thenReturn(List.of());

    List<QualificationDto> result = qualificationService.getAllQualifications();

    assertTrue(result.isEmpty());
  }

  @Test
  void getAllQualifications_ShouldMapAndReturnAllQualificationsWhenMultipleExist() {
    Qualification secondQualification =
        TestDataFactory.qualificationWithId(2L, "Testing", Set.of(competencyEntity));
    when(qualificationRepository.findAll())
        .thenReturn(List.of(qualificationEntity, secondQualification));

    List<QualificationDto> result = qualificationService.getAllQualifications();

    assertEquals(2, result.size());
    assertEquals("Warehouse Operator", result.get(0).qualificationName());
    assertEquals("Testing", result.get(1).qualificationName());
  }

  @Test
  void createQualification_ShouldSaveEntityAndReturnDtoWhenQualificationCreated() {
    when(qualificationRepository.existsByName("Warehouse Operator")).thenReturn(false);
    when(competencyRepository.findAllById(Set.of(1L))).thenReturn(List.of(competencyEntity));
    when(qualificationRepository.save(any(Qualification.class))).thenReturn(qualificationEntity);

    QualificationDto result =
        qualificationService.createQualification("Warehouse Operator", List.of(1L));

    ArgumentCaptor<Qualification> captor = ArgumentCaptor.forClass(Qualification.class);
    verify(qualificationRepository).save(captor.capture());
    Qualification savedEntity = captor.getValue();
    assertEquals("Warehouse Operator", savedEntity.getName());
    assertEquals(Set.of(competencyEntity), savedEntity.getRequiredCompetencies());

    assertNotNull(result);
    assertEquals(1L, result.qualificationId());
    assertEquals("Warehouse Operator", result.qualificationName());
    assertEquals(1, result.requiredCompetencies().size());
  }

  @Test
  void createQualification_ShouldDeduplicateCompetencyIdsWhenDuplicatesPassed() {
    when(qualificationRepository.existsByName("Warehouse Operator")).thenReturn(false);
    when(competencyRepository.findAllById(Set.of(1L))).thenReturn(List.of(competencyEntity));
    when(qualificationRepository.save(any(Qualification.class))).thenReturn(qualificationEntity);

    QualificationDto result =
        qualificationService.createQualification("Warehouse Operator", List.of(1L, 1L));

    assertNotNull(result);
    assertEquals(1, result.requiredCompetencies().size());
    verify(competencyRepository).findAllById(Set.of(1L));
  }

  @Test
  void createQualification_ShouldThrowConflictWhenQualificationNameAlreadyExists() {
    when(qualificationRepository.existsByName("Warehouse Operator")).thenReturn(true);

    ResponseStatusException result =
        assertThrows(
            ResponseStatusException.class,
            () -> qualificationService.createQualification("Warehouse Operator", List.of(1L)));

    assertEquals(HttpStatus.CONFLICT, result.getStatusCode());
    verifyNoInteractions(competencyRepository);
    verify(qualificationRepository, never()).save(any(Qualification.class));
  }

  @Test
  void createQualification_ShouldThrowNotFoundWhenSomeRequiredCompetenciesMissing() {
    when(qualificationRepository.existsByName("Warehouse Operator")).thenReturn(false);
    when(competencyRepository.findAllById(Set.of(1L, nonExistingCompetencyId)))
        .thenReturn(List.of(competencyEntity));

    ResponseStatusException result =
        assertThrows(
            ResponseStatusException.class,
            () ->
                qualificationService.createQualification(
                    "Warehouse Operator", List.of(1L, nonExistingCompetencyId)));

    assertEquals(HttpStatus.NOT_FOUND, result.getStatusCode());
    verify(qualificationRepository, never()).save(any(Qualification.class));
  }

  @Test
  void deleteQualification_ShouldThrowNotFoundWhenQualificationDoesNotExist() {
    when(qualificationRepository.findById(1L)).thenReturn(Optional.empty());

    ResponseStatusException result =
        assertThrows(
            ResponseStatusException.class, () -> qualificationService.deleteQualification(1L));

    assertEquals(HttpStatus.NOT_FOUND, result.getStatusCode());
    verifyNoInteractions(employeeQualificationRepository);
    verify(qualificationRepository, never()).delete(any());
  }

  @Test
  void deleteQualification_ShouldDeleteRelatedRecordsBeforeQualificationWhenExists() {
    when(qualificationRepository.findById(1L)).thenReturn(Optional.of(qualificationEntity));

    qualificationService.deleteQualification(1L);

    InOrder order = inOrder(employeeQualificationRepository, qualificationRepository);
    order.verify(employeeQualificationRepository).deleteByQualificationId(1L);
    order.verify(qualificationRepository).delete(qualificationEntity);
  }

  @Test
  void updateQualification_ShouldUpdateEntityAndReturnDtoWhenQualificationExists() {
    when(qualificationRepository.findById(1L)).thenReturn(Optional.of(qualificationEntity));
    when(qualificationRepository.existsByName("New name")).thenReturn(false);
    when(competencyRepository.findAllById(Set.of(1L, 2L)))
        .thenReturn(List.of(competencyEntity, competencyEntity2));

    QualificationDto result =
        qualificationService.updateQualification(1L, "New name", List.of(1L, 2L));

    assertNotNull(result);
    assertEquals(1L, qualificationEntity.getId());
    assertEquals("New name", qualificationEntity.getName());
    assertEquals(
        Set.of(competencyEntity, competencyEntity2), qualificationEntity.getRequiredCompetencies());

    assertEquals(1L, result.qualificationId());
    assertEquals("New name", result.qualificationName());
    assertEquals(2, result.requiredCompetencies().size());
    Set<String> returnedCompetencyNames =
        result.requiredCompetencies().stream()
            .map(c -> c.competencyName())
            .collect(Collectors.toSet());
    assertEquals(Set.of("Fire Safety Training", "Fire Aid Training"), returnedCompetencyNames);
  }

  @Test
  void updateQualification_ShouldSkipDuplicateNameCheckWhenNameUnchanged() {
    when(qualificationRepository.findById(1L)).thenReturn(Optional.of(qualificationEntity));
    when(competencyRepository.findAllById(Set.of(1L))).thenReturn(List.of(competencyEntity));

    QualificationDto result =
        qualificationService.updateQualification(1L, "Warehouse Operator", List.of(1L));

    assertEquals("Warehouse Operator", result.qualificationName());
    verify(qualificationRepository, never()).existsByName(any());
  }

  @Test
  void updateQualification_ShouldThrowNotFoundWhenQualificationDoesNotExist() {
    when(qualificationRepository.findById(1L)).thenReturn(Optional.empty());

    ResponseStatusException result =
        assertThrows(
            ResponseStatusException.class,
            () -> qualificationService.updateQualification(1L, "New name", List.of(1L, 2L)));

    assertEquals(HttpStatus.NOT_FOUND, result.getStatusCode());
    verifyNoInteractions(competencyRepository);
    verify(qualificationRepository, never()).save(any(Qualification.class));
  }

  @Test
  void updateQualification_ShouldThrowNotFoundWhenSomeRequiredCompetenciesMissing() {
    when(qualificationRepository.findById(1L)).thenReturn(Optional.of(qualificationEntity));
    when(competencyRepository.findAllById(Set.of(1L, 2L))).thenReturn(List.of(competencyEntity));

    ResponseStatusException result =
        assertThrows(
            ResponseStatusException.class,
            () -> qualificationService.updateQualification(1L, "New name", List.of(1L, 2L)));

    assertEquals(HttpStatus.NOT_FOUND, result.getStatusCode());
    verify(qualificationRepository, never()).save(any(Qualification.class));
  }

  @Test
  void updateQualification_ShouldThrowConflictWhenQualificationUnderNewNameAlreadyExists() {
    String duplicateName = "First Aid Responder";

    when(qualificationRepository.findById(1L)).thenReturn(Optional.of(qualificationEntity));
    when(competencyRepository.findAllById(Set.of(1L, 2L)))
        .thenReturn(List.of(competencyEntity, competencyEntity2));
    when(qualificationRepository.existsByName(duplicateName)).thenReturn(true);

    ResponseStatusException response =
        assertThrows(
            ResponseStatusException.class,
            () -> qualificationService.updateQualification(1L, duplicateName, List.of(1L, 2L)));

    assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
    verify(qualificationRepository, never()).save(any(Qualification.class));
  }
}
