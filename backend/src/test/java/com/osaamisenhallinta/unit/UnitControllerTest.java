package com.osaamisenhallinta.unit;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.osaamisenhallinta.unit.dto.AtRiskItemDto;
import com.osaamisenhallinta.unit.dto.UnitOverviewDto;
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

  private AtRiskItemDto atRiskItemDto1 =
      new AtRiskItemDto(null, null, null, null, null, null, null, null, null, null);
  private AtRiskItemDto atRiskItemDto2 =
      new AtRiskItemDto(null, null, null, null, null, null, null, null, null, null);

  private UnitOverviewDto unitOverviewDto = new UnitOverviewDto(1L, "The unit", null, null);

  private Long nonExistentId = 999L;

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
        .andExpect(jsonPath("$.length()").value(1));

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
        .andExpect(jsonPath("$.length()").value(2));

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
  void getUnitOverview_ShouldReturnNotFoundWhenUnitDoesNotExist() throws Exception {
    when(unitService.getUnitOverview(nonExistentId))
        .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Unit not found"));

    mockMvc
        .perform(get("/api/units/{unitId}/overview", nonExistentId))
        .andExpect(status().isNotFound());

    verify(unitService).getUnitOverview(nonExistentId);
  }
}
