package com.osaamisenhallinta.renewal;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.osaamisenhallinta.renewal.dto.RenewalPlanDto;
import com.osaamisenhallinta.renewal.dto.RenewalPlanRequestDto;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

@WebMvcTest(RenewalPlanController.class)
class RenewalPlanControllerTest {
  @Autowired private MockMvc mockMvc;

  @MockitoBean private RenewalPlanService renewalPlanService;

  private RenewalPlanDto renewalPlanDto =
      new RenewalPlanDto(1L, 10L, LocalDate.of(2026, 06, 12), "Book the next session");

  private RenewalPlanDto updatedRenewalPlanDto =
      new RenewalPlanDto(
          1L, 10L, LocalDate.of(2026, 06, 22), "Book the session after the next session");

  private RenewalPlanRequestDto updateRequest =
      new RenewalPlanRequestDto(
          LocalDate.of(2026, 06, 22), "Book the session after the next session");

  private Long employeeId = 1L;
  private Long nonExistingId = 999L;

  @Test
  void createOrUpdateRenewalPlan_ShouldReturnOkAndDtoWhenCreationSuccessful() throws Exception {
    RenewalPlanRequestDto creationRequest =
        new RenewalPlanRequestDto(renewalPlanDto.renewalDate(), renewalPlanDto.renewalComment());

    when(renewalPlanService.addOrUpdateRenewalPlan(
            employeeId, renewalPlanDto.employeeCompetencyId(), creationRequest))
        .thenReturn(renewalPlanDto);

    mockMvc
        .perform(
            put(
                    "/api/employees/{employeeId}/competencies/{employeeCompetencyId}/renewal-plan",
                    employeeId,
                    renewalPlanDto.employeeCompetencyId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
            {
                "renewalDate": "2026-06-12",
                "renewalComment": "Book the next session"
            }
            """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.renewalDate").value(renewalPlanDto.renewalDate().toString()))
        .andExpect(jsonPath("$.renewalComment").value(renewalPlanDto.renewalComment()));

    verify(renewalPlanService)
        .addOrUpdateRenewalPlan(employeeId, renewalPlanDto.employeeCompetencyId(), creationRequest);
  }

  @Test
  void createOrUpdateRenewalPlan_ShouldReturnOkAndDtoWhenUpdateSuccessful() throws Exception {
    when(renewalPlanService.addOrUpdateRenewalPlan(
            employeeId, renewalPlanDto.employeeCompetencyId(), updateRequest))
        .thenReturn(updatedRenewalPlanDto);

    mockMvc
        .perform(
            put(
                    "/api/employees/{employeeId}/competencies/{employeeCompetencyId}/renewal-plan",
                    employeeId,
                    renewalPlanDto.employeeCompetencyId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
            {
                "renewalDate": "2026-06-22",
                "renewalComment": "Book the session after the next session"
            }
            """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.renewalDate").value(updatedRenewalPlanDto.renewalDate().toString()))
        .andExpect(jsonPath("$.renewalComment").value(updatedRenewalPlanDto.renewalComment()));

    verify(renewalPlanService)
        .addOrUpdateRenewalPlan(employeeId, renewalPlanDto.employeeCompetencyId(), updateRequest);
  }

  @Test
  void createOrUpdateRenewalPlan_ShouldReturnBadRequestWhenEmployeeIdInvalid() throws Exception {
    mockMvc
        .perform(
            put(
                "/api/employees/abc/competencies/{employeeCompetencyId}/renewal-plan",
                renewalPlanDto.employeeCompetencyId()))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(renewalPlanService);
  }

  @Test
  void createOrUpdateRenewalPlan_ShouldReturnBadRequestWhenEmployeeCompetencyIdInvalid()
      throws Exception {
    mockMvc
        .perform(put("/api/employees/{employeeId}/competencies/abc/renewal-plan", employeeId))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(renewalPlanService);
  }

  @Test
  void createOrUpdateRenewalPlan_ShouldReturnBadRequestWhenRenewalDateNull() throws Exception {
    mockMvc
        .perform(
            put(
                    "/api/employees/{employeeId}/competencies/{employeeCompetencyId}/renewal-plan",
                    employeeId,
                    renewalPlanDto.employeeCompetencyId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
            {
                "renewalDate": null,
                "renewalComment": "Book the session after the next session"
            }
            """))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(renewalPlanService);
  }

  @Test
  void createOrUpdateRenewalPlan_ShouldReturnBadRequestWhenJsonMalformed() throws Exception {
    mockMvc
        .perform(
            put(
                    "/api/employees/{employeeId}/competencies/{employeeCompetencyId}/renewal-plan",
                    employeeId,
                    renewalPlanDto.employeeCompetencyId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
            {
                "renewalDate: "2026-06-22",
                "renewalComment": "Book the session after the next session"
            }
            """))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(renewalPlanService);
  }

  @Test
  void createOrUpdateRenewalPlan_ShouldReturnNotFoundWhenEmployeeDoesNotExist() throws Exception {
    when(renewalPlanService.addOrUpdateRenewalPlan(
            nonExistingId, renewalPlanDto.employeeCompetencyId(), updateRequest))
        .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found"));

    mockMvc
        .perform(
            put(
                    "/api/employees/{employeeId}/competencies/{employeeCompetencyId}/renewal-plan",
                    nonExistingId,
                    renewalPlanDto.employeeCompetencyId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
            {
                "renewalDate": "2026-06-22",
                "renewalComment": "Book the session after the next session"
            }
            """))
        .andExpect(status().isNotFound());

    verify(renewalPlanService)
        .addOrUpdateRenewalPlan(
            nonExistingId, renewalPlanDto.employeeCompetencyId(), updateRequest);
  }

  @Test
  void createOrUpdateRenewalPlan_ShouldReturnNotFoundWhenEmployeeCompetencyDoesNotExist()
      throws Exception {
    when(renewalPlanService.addOrUpdateRenewalPlan(employeeId, nonExistingId, updateRequest))
        .thenThrow(
            new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee competency not found"));

    mockMvc
        .perform(
            put(
                    "/api/employees/{employeeId}/competencies/{employeeCompetencyId}/renewal-plan",
                    employeeId,
                    nonExistingId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
            {
                "renewalDate": "2026-06-22",
                "renewalComment": "Book the session after the next session"
            }
            """))
        .andExpect(status().isNotFound());

    verify(renewalPlanService).addOrUpdateRenewalPlan(employeeId, nonExistingId, updateRequest);
  }

  @Test
  void deleteRenewalPlan_ShouldReturnNoContentWhenDeletionSuccessful() throws Exception {
    mockMvc
        .perform(
            delete(
                "/api/employees/{employeeId}/competencies/{employeeCompetencyId}/renewal-plan",
                employeeId,
                renewalPlanDto.employeeCompetencyId()))
        .andExpect(status().isNoContent());

    verify(renewalPlanService).deleteRenewalPlan(employeeId, renewalPlanDto.employeeCompetencyId());
  }

  @Test
  void deleteRenewalPlan_ShouldReturnNotFoundWhenEmployeeDoesNotExist() throws Exception {
    doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND))
        .when(renewalPlanService)
        .deleteRenewalPlan(nonExistingId, renewalPlanDto.employeeCompetencyId());

    mockMvc
        .perform(
            delete(
                "/api/employees/{employeeId}/competencies/{employeeCompetencyId}/renewal-plan",
                nonExistingId,
                renewalPlanDto.employeeCompetencyId()))
        .andExpect(status().isNotFound());

    verify(renewalPlanService)
        .deleteRenewalPlan(nonExistingId, renewalPlanDto.employeeCompetencyId());
  }

  @Test
  void deleteRenewalPlan_ShouldReturnNotFoundWhenEmployeeCompetencyDoesNotExist() throws Exception {
    doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND))
        .when(renewalPlanService)
        .deleteRenewalPlan(employeeId, nonExistingId);

    mockMvc
        .perform(
            delete(
                "/api/employees/{employeeId}/competencies/{employeeCompetencyId}/renewal-plan",
                employeeId,
                nonExistingId))
        .andExpect(status().isNotFound());

    verify(renewalPlanService).deleteRenewalPlan(employeeId, nonExistingId);
  }
}
