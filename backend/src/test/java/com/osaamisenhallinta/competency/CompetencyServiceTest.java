package com.osaamisenhallinta.competency;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.osaamisenhallinta.competency.dto.CompetencyDto;
import com.osaamisenhallinta.employee.EmployeeCompetencyRepository;
import com.osaamisenhallinta.renewal.RenewalPlanRepository;
import com.osaamisenhallinta.testsupport.TestDataFactory;
import java.util.List;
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
class CompetencyServiceTest {

  @Mock private CompetencyRepository competencyRepository;

  @Mock private RenewalPlanRepository renewalPlanRepository;

  @Mock private EmployeeCompetencyRepository employeeCompetencyRepository;

  @InjectMocks private CompetencyService competencyService;

  private final Competency competencyEntity =
      TestDataFactory.competencyWithId(1L, "Fire Safety Training", CompetencyType.TRAINING, 12);

  @Test
  void getCompetencyById_ShouldReturnCompetencyDtoWhenCompetencyExists() {
    when(competencyRepository.findById(1L)).thenReturn(Optional.of(competencyEntity));

    CompetencyDto result = competencyService.getCompetencyById(1L);

    assertNotNull(result);
    assertEquals(1L, result.competencyId());
    assertEquals("Fire Safety Training", result.competencyName());
    assertEquals(CompetencyType.TRAINING, result.competencyType());
    assertEquals(12, result.validityMonths());
  }

  @Test
  void getCompetencyById_ShouldThrowNotFoundWhenCompetencyDoesNotExist() {
    when(competencyRepository.findById(1L)).thenReturn(Optional.empty());

    ResponseStatusException response =
        assertThrows(ResponseStatusException.class, () -> competencyService.getCompetencyById(1L));

    assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
  }

  @Test
  void getAllCompetencies_ShouldReturnEmptyListWhenNoneExist() {
    when(competencyRepository.findAll()).thenReturn(List.of());

    List<CompetencyDto> result = competencyService.getAllCompetencies();

    assertTrue(result.isEmpty());
  }

  @Test
  void getAllCompetencies_ShouldMapAndReturnAllCompetenciesWhenMultipleExist() {
    Competency secondCompetency =
        TestDataFactory.competencyWithId(2L, "First Aid", CompetencyType.OTHER, null);
    when(competencyRepository.findAll()).thenReturn(List.of(competencyEntity, secondCompetency));

    List<CompetencyDto> result = competencyService.getAllCompetencies();

    assertEquals(2, result.size());

    assertEquals(1L, result.get(0).competencyId());
    assertEquals("Fire Safety Training", result.get(0).competencyName());
    assertEquals(CompetencyType.TRAINING, result.get(0).competencyType());
    assertEquals(12, result.get(0).validityMonths());

    assertEquals(2L, result.get(1).competencyId());
    assertEquals("First Aid", result.get(1).competencyName());
    assertEquals(CompetencyType.OTHER, result.get(1).competencyType());
    assertNull(result.get(1).validityMonths());
  }

  @Test
  void createCompetency_ShouldSaveEntityWithGivenValuesAndReturnDto() {
    when(competencyRepository.existsByName("Fire Safety Training")).thenReturn(false);
    when(competencyRepository.save(any(Competency.class))).thenReturn(competencyEntity);

    CompetencyDto result =
        competencyService.createCompetency("Fire Safety Training", CompetencyType.TRAINING, 12);

    ArgumentCaptor<Competency> captor = ArgumentCaptor.forClass(Competency.class);
    verify(competencyRepository).save(captor.capture());
    Competency savedEntity = captor.getValue();
    assertEquals("Fire Safety Training", savedEntity.getName());
    assertEquals(CompetencyType.TRAINING, savedEntity.getType());
    assertEquals(12, savedEntity.getValidityMonths());

    assertNotNull(result);
    assertEquals(1L, result.competencyId());
    assertEquals("Fire Safety Training", result.competencyName());
    assertEquals(CompetencyType.TRAINING, result.competencyType());
    assertEquals(12, result.validityMonths());
  }

  @Test
  void createCompetency_ShouldAllowNullValidityMonthsForPermanentCompetency() {
    Competency permanentCompetency =
        TestDataFactory.competencyWithId(2L, "Code of Conduct", CompetencyType.OTHER, null);
    when(competencyRepository.existsByName("Code of Conduct")).thenReturn(false);
    when(competencyRepository.save(any(Competency.class))).thenReturn(permanentCompetency);

    CompetencyDto result =
        competencyService.createCompetency("Code of Conduct", CompetencyType.OTHER, null);

    ArgumentCaptor<Competency> captor = ArgumentCaptor.forClass(Competency.class);
    verify(competencyRepository).save(captor.capture());
    assertNull(captor.getValue().getValidityMonths());
    assertNull(result.validityMonths());
  }

  @Test
  void createCompetency_ShouldThrowConflictWhenNameAlreadyExists() {
    when(competencyRepository.existsByName("Fire Safety Training")).thenReturn(true);

    ResponseStatusException response =
        assertThrows(
            ResponseStatusException.class,
            () ->
                competencyService.createCompetency(
                    "Fire Safety Training", CompetencyType.TRAINING, 12));

    assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
    verify(competencyRepository, never()).save(any(Competency.class));
  }

  @Test
  void deleteCompetency_ShouldThrowNotFoundWhenCompetencyDoesNotExist() {
    when(competencyRepository.findById(1L)).thenReturn(Optional.empty());

    ResponseStatusException response =
        assertThrows(ResponseStatusException.class, () -> competencyService.deleteCompetency(1L));

    assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    verify(renewalPlanRepository, never()).deleteByCompetencyId(any());
    verify(employeeCompetencyRepository, never()).deleteByCompetencyId(any());
    verify(competencyRepository, never()).delete(any());
  }

  @Test
  void deleteCompetency_ShouldThrowConflictWhenCompetencyIsUsedByQualification() {
    when(competencyRepository.findById(1L)).thenReturn(Optional.of(competencyEntity));
    when(competencyRepository.isUsedByQualification(1L)).thenReturn(true);

    ResponseStatusException response =
        assertThrows(ResponseStatusException.class, () -> competencyService.deleteCompetency(1L));

    assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
    verify(renewalPlanRepository, never()).deleteByCompetencyId(1L);
    verify(employeeCompetencyRepository, never()).deleteByCompetencyId(1L);
    verify(competencyRepository, never()).delete(competencyEntity);
  }

  @Test
  void deleteCompetency_ShouldDeleteRelatedRecordsBeforeCompetencyWhenAllowed() {
    when(competencyRepository.findById(1L)).thenReturn(Optional.of(competencyEntity));
    when(competencyRepository.isUsedByQualification(1L)).thenReturn(false);

    competencyService.deleteCompetency(1L);

    InOrder order =
        inOrder(renewalPlanRepository, employeeCompetencyRepository, competencyRepository);
    order.verify(renewalPlanRepository).deleteByCompetencyId(1L);
    order.verify(employeeCompetencyRepository).deleteByCompetencyId(1L);
    order.verify(competencyRepository).delete(competencyEntity);
  }

  @Test
  void updateCompetency_ShouldUpdateEntityAndReturnDtoWhenCompetencyExists() {
    when(competencyRepository.findById(1L)).thenReturn(Optional.of(competencyEntity));
    when(competencyRepository.existsByName("New name")).thenReturn(false);

    CompetencyDto result =
        competencyService.updateCompetency(1L, "New name", CompetencyType.OTHER, 14);

    assertNotNull(result);
    assertEquals(1L, result.competencyId());
    assertEquals("New name", result.competencyName());
    assertEquals(CompetencyType.OTHER, result.competencyType());
    assertEquals(14, result.validityMonths());

    assertEquals("New name", competencyEntity.getName());
    assertEquals(CompetencyType.OTHER, competencyEntity.getType());
    assertEquals(14, competencyEntity.getValidityMonths());
  }

  @Test
  void updateCompetency_ShouldAllowClearingValidityMonthsToNull() {
    when(competencyRepository.findById(1L)).thenReturn(Optional.of(competencyEntity));

    CompetencyDto result =
        competencyService.updateCompetency(
            1L, "Fire Safety Training", CompetencyType.TRAINING, null);

    assertNull(result.validityMonths());
    assertNull(competencyEntity.getValidityMonths());
  }

  @Test
  void updateCompetency_ShouldThrowNotFoundWhenCompetencyDoesNotExist() {
    when(competencyRepository.findById(1L)).thenReturn(Optional.empty());

    ResponseStatusException response =
        assertThrows(
            ResponseStatusException.class,
            () -> competencyService.updateCompetency(1L, "New name", CompetencyType.OTHER, 14));

    assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    verify(competencyRepository, never()).existsByName(any());
  }

  @Test
  void updateCompetency_ShouldThrowConflictWhenNewNameAlreadyExists() {
    when(competencyRepository.findById(1L)).thenReturn(Optional.of(competencyEntity));
    when(competencyRepository.existsByName("First Aid Training")).thenReturn(true);

    ResponseStatusException response =
        assertThrows(
            ResponseStatusException.class,
            () ->
                competencyService.updateCompetency(
                    1L, "First Aid Training", CompetencyType.OTHER, 14));

    assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
    assertEquals("Fire Safety Training", competencyEntity.getName());
  }

  @Test
  void updateCompetency_ShouldAllowKeepingOriginalNameWithoutDuplicateCheck() {
    when(competencyRepository.findById(1L)).thenReturn(Optional.of(competencyEntity));

    CompetencyDto result =
        competencyService.updateCompetency(1L, "Fire Safety Training", CompetencyType.OTHER, 14);

    assertNotNull(result);
    assertEquals(1L, result.competencyId());
    assertEquals("Fire Safety Training", result.competencyName());
    assertEquals(CompetencyType.OTHER, result.competencyType());
    assertEquals(14, result.validityMonths());

    verify(competencyRepository, never()).existsByName(any());
  }
}
