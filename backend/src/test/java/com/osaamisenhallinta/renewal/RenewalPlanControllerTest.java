package com.osaamisenhallinta.renewal;

import static org.hamcrest.Matchers.containsString;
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

  private final Long employeeId = 1L;
  private final Long employeeCompetencyId = 10L;
  private final Long nonExistingId = 999L;

  private final LocalDate futureDate = LocalDate.now().plusMonths(6);
  private final LocalDate updatedFutureDate = futureDate.plusDays(10);

  private final RenewalPlanDto renewalPlanDto =
      new RenewalPlanDto(employeeId, employeeCompetencyId, futureDate, "Book the next session");

  private final RenewalPlanDto updatedRenewalPlanDto =
      new RenewalPlanDto(
          employeeId,
          employeeCompetencyId,
          updatedFutureDate,
          "Book the session after the next session");

  private final RenewalPlanRequestDto updateRequest =
      new RenewalPlanRequestDto(updatedFutureDate, "Book the session after the next session");

  @Test
  void createOrUpdateRenewalPlan_ShouldReturnOkAndDtoWhenCreationSuccessful() throws Exception {
    RenewalPlanRequestDto creationRequest =
        new RenewalPlanRequestDto(renewalPlanDto.renewalDate(), renewalPlanDto.renewalComment());

    when(renewalPlanService.addOrUpdateRenewalPlan(
            employeeId, employeeCompetencyId, creationRequest))
        .thenReturn(renewalPlanDto);

    mockMvc
        .perform(
            put(
                    "/api/employees/{employeeId}/competencies/{employeeCompetencyId}/renewal-plan",
                    employeeId,
                    employeeCompetencyId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                        "renewalDate": "%s",
                        "renewalComment": "Book the next session"
                    }
                    """
                        .formatted(futureDate)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.renewalDate").value(futureDate.toString()))
        .andExpect(jsonPath("$.renewalComment").value(renewalPlanDto.renewalComment()));

    verify(renewalPlanService)
        .addOrUpdateRenewalPlan(employeeId, employeeCompetencyId, creationRequest);
  }

  @Test
  void createOrUpdateRenewalPlan_ShouldReturnOkAndDtoWhenUpdateSuccessful() throws Exception {
    when(renewalPlanService.addOrUpdateRenewalPlan(employeeId, employeeCompetencyId, updateRequest))
        .thenReturn(updatedRenewalPlanDto);

    mockMvc
        .perform(
            put(
                    "/api/employees/{employeeId}/competencies/{employeeCompetencyId}/renewal-plan",
                    employeeId,
                    employeeCompetencyId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                        "renewalDate": "%s",
                        "renewalComment": "Book the session after the next session"
                    }
                    """
                        .formatted(updatedFutureDate)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.renewalDate").value(updatedFutureDate.toString()))
        .andExpect(jsonPath("$.renewalComment").value(updatedRenewalPlanDto.renewalComment()));

    verify(renewalPlanService)
        .addOrUpdateRenewalPlan(employeeId, employeeCompetencyId, updateRequest);
  }

  @Test
  void createOrUpdateRenewalPlan_ShouldReturnOkWhenRenewalDateIsToday() throws Exception {
    LocalDate today = LocalDate.now();
    RenewalPlanRequestDto todayRequest = new RenewalPlanRequestDto(today, "Renew today");
    RenewalPlanDto todayDto =
        new RenewalPlanDto(employeeId, employeeCompetencyId, today, "Renew today");

    when(renewalPlanService.addOrUpdateRenewalPlan(employeeId, employeeCompetencyId, todayRequest))
        .thenReturn(todayDto);

    mockMvc
        .perform(
            put(
                    "/api/employees/{employeeId}/competencies/{employeeCompetencyId}/renewal-plan",
                    employeeId,
                    employeeCompetencyId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                        "renewalDate": "%s",
                        "renewalComment": "Renew today"
                    }
                    """
                        .formatted(today)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.renewalDate").value(today.toString()))
        .andExpect(jsonPath("$.renewalComment").value("Renew today"));

    verify(renewalPlanService)
        .addOrUpdateRenewalPlan(employeeId, employeeCompetencyId, todayRequest);
  }

  @Test
  void createOrUpdateRenewalPlan_ShouldReturnOkWhenRenewalCommentIsNull() throws Exception {
    RenewalPlanRequestDto nullCommentRequest = new RenewalPlanRequestDto(futureDate, null);
    RenewalPlanDto nullCommentDto =
        new RenewalPlanDto(employeeId, employeeCompetencyId, futureDate, null);

    when(renewalPlanService.addOrUpdateRenewalPlan(
            employeeId, employeeCompetencyId, nullCommentRequest))
        .thenReturn(nullCommentDto);

    mockMvc
        .perform(
            put(
                    "/api/employees/{employeeId}/competencies/{employeeCompetencyId}/renewal-plan",
                    employeeId,
                    employeeCompetencyId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                        "renewalDate": "%s",
                        "renewalComment": null
                    }
                    """
                        .formatted(futureDate)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.renewalDate").value(futureDate.toString()));

    verify(renewalPlanService)
        .addOrUpdateRenewalPlan(employeeId, employeeCompetencyId, nullCommentRequest);
  }

  @Test
  void createOrUpdateRenewalPlan_ShouldReturnBadRequestWhenEmployeeIdInvalid() throws Exception {
    mockMvc
        .perform(
            put(
                "/api/employees/abc/competencies/{employeeCompetencyId}/renewal-plan",
                employeeCompetencyId))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.detail", containsString("Failed to convert")));

    verifyNoInteractions(renewalPlanService);
  }

  @Test
  void createOrUpdateRenewalPlan_ShouldReturnBadRequestWhenEmployeeCompetencyIdInvalid()
      throws Exception {
    mockMvc
        .perform(put("/api/employees/{employeeId}/competencies/abc/renewal-plan", employeeId))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.detail", containsString("Failed to convert")));

    verifyNoInteractions(renewalPlanService);
  }

  @Test
  void createOrUpdateRenewalPlan_ShouldReturnBadRequestWhenRenewalDateNull() throws Exception {
    mockMvc
        .perform(
            put(
                    "/api/employees/{employeeId}/competencies/{employeeCompetencyId}/renewal-plan",
                    employeeId,
                    employeeCompetencyId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                        "renewalDate": null,
                        "renewalComment": "Book the session after the next session"
                    }
                    """))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.detail", containsString("Validation failed")));

    verifyNoInteractions(renewalPlanService);
  }

  @Test
  void createOrUpdateRenewalPlan_ShouldReturnBadRequestWhenRenewalDateInPast() throws Exception {
    LocalDate pastDate = LocalDate.now().minusDays(1);

    mockMvc
        .perform(
            put(
                    "/api/employees/{employeeId}/competencies/{employeeCompetencyId}/renewal-plan",
                    employeeId,
                    employeeCompetencyId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                        "renewalDate": "%s",
                        "renewalComment": "Book the next session"
                    }
                    """
                        .formatted(pastDate)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.detail", containsString("Validation failed")));

    verifyNoInteractions(renewalPlanService);
  }

  @Test
  void createOrUpdateRenewalPlan_ShouldReturnBadRequestWhenJsonMalformed() throws Exception {
    mockMvc
        .perform(
            put(
                    "/api/employees/{employeeId}/competencies/{employeeCompetencyId}/renewal-plan",
                    employeeId,
                    employeeCompetencyId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                        "renewalDate: "%s",
                        "renewalComment": "Book the session after the next session"
                    }
                    """
                        .formatted(updatedFutureDate)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.detail", containsString("Failed to read request")));

    verifyNoInteractions(renewalPlanService);
  }

  @Test
  void createOrUpdateRenewalPlan_ShouldReturnNotFoundWhenEmployeeDoesNotExist() throws Exception {
    when(renewalPlanService.addOrUpdateRenewalPlan(
            nonExistingId, employeeCompetencyId, updateRequest))
        .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found"));

    mockMvc
        .perform(
            put(
                    "/api/employees/{employeeId}/competencies/{employeeCompetencyId}/renewal-plan",
                    nonExistingId,
                    employeeCompetencyId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                        "renewalDate": "%s",
                        "renewalComment": "Book the session after the next session"
                    }
                    """
                        .formatted(updatedFutureDate)))
        .andExpect(status().isNotFound());

    verify(renewalPlanService)
        .addOrUpdateRenewalPlan(nonExistingId, employeeCompetencyId, updateRequest);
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
                        "renewalDate": "%s",
                        "renewalComment": "Book the session after the next session"
                    }
                    """
                        .formatted(updatedFutureDate)))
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
                employeeCompetencyId))
        .andExpect(status().isNoContent());

    verify(renewalPlanService).deleteRenewalPlan(employeeId, employeeCompetencyId);
  }

  @Test
  void deleteRenewalPlan_ShouldReturnBadRequestWhenEmployeeIdInvalid() throws Exception {
    mockMvc
        .perform(
            delete(
                "/api/employees/abc/competencies/{employeeCompetencyId}/renewal-plan",
                employeeCompetencyId))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.detail", containsString("Failed to convert")));

    verifyNoInteractions(renewalPlanService);
  }

  @Test
  void deleteRenewalPlan_ShouldReturnBadRequestWhenEmployeeCompetencyIdInvalid() throws Exception {
    mockMvc
        .perform(delete("/api/employees/{employeeId}/competencies/abc/renewal-plan", employeeId))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.detail", containsString("Failed to convert")));

    verifyNoInteractions(renewalPlanService);
  }

  @Test
  void deleteRenewalPlan_ShouldReturnNotFoundWhenEmployeeDoesNotExist() throws Exception {
    doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND))
        .when(renewalPlanService)
        .deleteRenewalPlan(nonExistingId, employeeCompetencyId);

    mockMvc
        .perform(
            delete(
                "/api/employees/{employeeId}/competencies/{employeeCompetencyId}/renewal-plan",
                nonExistingId,
                employeeCompetencyId))
        .andExpect(status().isNotFound());

    verify(renewalPlanService).deleteRenewalPlan(nonExistingId, employeeCompetencyId);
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
