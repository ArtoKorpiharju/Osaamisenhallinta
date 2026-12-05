package com.osaamisenhallinta.unit;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.osaamisenhallinta.competency.CompetencyStatus;
import com.osaamisenhallinta.unit.dto.AtRiskItemDto;
import com.osaamisenhallinta.unit.dto.UnitOverviewDto;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

@WebMvcTest(UnitController.class)
class UnitControllerTest {

  @Autowired private MockMvc mockMvc;

  @MockitoBean private UnitService unitService;

  private final AtRiskItemDto atRiskItemDto1 =
      new AtRiskItemDto(
          10L,
          "John",
          "Doe",
          20L,
          "First Aid Responder",
          30L,
          "First Aid Certificate",
          LocalDate.of(2026, 6, 15),
          CompetencyStatus.EXPIRING_SOON,
          LocalDate.of(2026, 6, 1));

  private final AtRiskItemDto atRiskItemDto2 =
      new AtRiskItemDto(
          11L,
          "Jane",
          "Smith",
          21L,
          "Fire Safety Officer",
          31L,
          "Fire Safety Training",
          LocalDate.of(2026, 5, 1),
          CompetencyStatus.EXPIRED,
          null);

  private final UnitOverviewDto unitOverviewDto = new UnitOverviewDto(1L, "The unit", null, null);

  private final Long nonExistentId = 999L;

  @Test
  void getAtRiskCriticalQualificationItems_ShouldReturnOkAndListWithOneElement() throws Exception {
    when(unitService.getAtRiskCriticalQualificationItems(unitOverviewDto.unitId()))
        .thenReturn(List.of(atRiskItemDto1));

    mockMvc
        .perform(
            get(
                "/api/units/{unitId}/at-risk-critical-qualification-items",
                unitOverviewDto.unitId()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].employeeId").value(atRiskItemDto1.employeeId()))
        .andExpect(jsonPath("$[0].employeeFirstName").value(atRiskItemDto1.employeeFirstName()))
        .andExpect(jsonPath("$[0].employeeLastName").value(atRiskItemDto1.employeeLastName()))
        .andExpect(jsonPath("$[0].qualificationId").value(atRiskItemDto1.qualificationId()))
        .andExpect(jsonPath("$[0].qualificationName").value(atRiskItemDto1.qualificationName()))
        .andExpect(jsonPath("$[0].competencyId").value(atRiskItemDto1.competencyId()))
        .andExpect(jsonPath("$[0].competencyName").value(atRiskItemDto1.competencyName()))
        .andExpect(
            jsonPath("$[0].expirationDate").value(atRiskItemDto1.expirationDate().toString()))
        .andExpect(
            jsonPath("$[0].competencyStatus").value(atRiskItemDto1.competencyStatus().name()))
        .andExpect(jsonPath("$[0].renewalDate").value(atRiskItemDto1.renewalDate().toString()));

    verify(unitService).getAtRiskCriticalQualificationItems(unitOverviewDto.unitId());
  }

  @Test
  void getAtRiskCriticalQualificationItems_ShouldReturnOkAndListWithMultipleElements()
      throws Exception {
    when(unitService.getAtRiskCriticalQualificationItems(unitOverviewDto.unitId()))
        .thenReturn(List.of(atRiskItemDto1, atRiskItemDto2));

    mockMvc
        .perform(
            get(
                "/api/units/{unitId}/at-risk-critical-qualification-items",
                unitOverviewDto.unitId()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(2))
        .andExpect(jsonPath("$[0].employeeId").value(atRiskItemDto1.employeeId()))
        .andExpect(jsonPath("$[1].employeeId").value(atRiskItemDto2.employeeId()))
        .andExpect(
            jsonPath("$[1].competencyStatus").value(atRiskItemDto2.competencyStatus().name()))
        .andExpect(jsonPath("$[1].renewalDate").value(nullValue()));

    verify(unitService).getAtRiskCriticalQualificationItems(unitOverviewDto.unitId());
  }

  @Test
  void getAtRiskCriticalQualificationItems_ShouldReturnOkAndEmptyList() throws Exception {
    when(unitService.getAtRiskCriticalQualificationItems(unitOverviewDto.unitId()))
        .thenReturn(List.of());

    mockMvc
        .perform(
            get(
                "/api/units/{unitId}/at-risk-critical-qualification-items",
                unitOverviewDto.unitId()))
        .andExpect(status().isOk())
        .andExpect(content().json("[]"));

    verify(unitService).getAtRiskCriticalQualificationItems(unitOverviewDto.unitId());
  }

  @Test
  void getAtRiskCriticalQualificationItems_ShouldReturnBadRequestWhenUnitIdInvalid()
      throws Exception {
    mockMvc
        .perform(get("/api/units/abc/at-risk-critical-qualification-items"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.detail", containsString("Failed to convert")));

    verifyNoInteractions(unitService);
  }

  @Test
  void getAtRiskCriticalQualificationItems_ShouldReturnNotFoundWhenUnitDoesNotExist()
      throws Exception {
    when(unitService.getAtRiskCriticalQualificationItems(nonExistentId))
        .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Unit not found"));

    mockMvc
        .perform(get("/api/units/{unitId}/at-risk-critical-qualification-items", nonExistentId))
        .andExpect(status().isNotFound());

    verify(unitService).getAtRiskCriticalQualificationItems(nonExistentId);
  }

  @Test
  void getUnitOverview_ShouldReturnOkAndDtoWhenSuccessful() throws Exception {
    when(unitService.getUnitOverview(unitOverviewDto.unitId())).thenReturn(unitOverviewDto);

    mockMvc
        .perform(get("/api/units/{unitId}/overview", unitOverviewDto.unitId()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.unitId").value(unitOverviewDto.unitId()))
        .andExpect(jsonPath("$.unitName").value(unitOverviewDto.unitName()));

    verify(unitService).getUnitOverview(unitOverviewDto.unitId());
  }

  @Test
  void getUnitOverview_ShouldReturnBadRequestWhenUnitIdInvalid() throws Exception {
    mockMvc
        .perform(get("/api/units/abc/overview"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.detail", containsString("Failed to convert")));

    verifyNoInteractions(unitService);
  }

  @Test
  void getUnitOverview_ShouldReturnNotFoundWhenUnitDoesNotExist() throws Exception {
    when(unitService.getUnitOverview(nonExistentId))
        .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Unit not found"));

    mockMvc
        .perform(get("/api/units/{unitId}/overview", nonExistentId))
        .andExpect(status().isNotFound());

    verify(unitService).getUnitOverview(nonExistentId);
  }
}
