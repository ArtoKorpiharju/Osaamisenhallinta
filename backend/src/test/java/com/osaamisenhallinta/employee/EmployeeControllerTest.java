package com.osaamisenhallinta.employee;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.osaamisenhallinta.competency.CompetencyStatus;
import com.osaamisenhallinta.competency.CompetencyType;
import com.osaamisenhallinta.employee.dto.EmployeeCompetencyDto;
import com.osaamisenhallinta.employee.dto.EmployeeOverviewDto;
import com.osaamisenhallinta.employee.dto.EmployeeQualificationDto;
import com.osaamisenhallinta.qualification.QualificationStatus;
import com.osaamisenhallinta.user.UserRole;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

@WebMvcTest(EmployeeController.class)
class EmployeeControllerTest {

  @Autowired private MockMvc mockMvc;

  @MockitoBean private EmployeeService employeeService;

  private final Long employeeId = 1L;
  private final Long nonExistingId = 999L;

  private final EmployeeCompetencyDto employeeCompetencyDto =
      new EmployeeCompetencyDto(
          9L,
          3L,
          "First Aid Certificate",
          CompetencyType.CERTIFICATION,
          LocalDate.of(2026, 6, 2),
          null,
          CompetencyStatus.VALID,
          null);

  private final EmployeeQualificationDto employeeQualificationDto =
      new EmployeeQualificationDto(
          6L,
          2L,
          "First Aid Responder",
          false,
          true,
          null,
          QualificationStatus.QUALIFIED,
          1,
          1,
          List.of(employeeCompetencyDto));

  private final EmployeeOverviewDto employeeOverviewDto =
      new EmployeeOverviewDto(
          employeeId,
          "John",
          "Employee",
          "test_EMPLOYEE@email.com",
          UserRole.EMPLOYEE,
          List.of(employeeQualificationDto));

  @Test
  void getEmployeeById_ShouldReturnOkAndDtoWhenSuccessful() throws Exception {
    when(employeeService.getEmployeeById(employeeId)).thenReturn(employeeOverviewDto);

    mockMvc
        .perform(get("/api/employees/{id}/overview", employeeId))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(employeeOverviewDto.id()))
        .andExpect(jsonPath("$.firstName").value(employeeOverviewDto.firstName()))
        .andExpect(jsonPath("$.lastName").value(employeeOverviewDto.lastName()))
        .andExpect(jsonPath("$.email").value(employeeOverviewDto.email()))
        .andExpect(jsonPath("$.role").value(employeeOverviewDto.role().name()))
        .andExpect(jsonPath("$.qualifications.length()").value(1))
        .andExpect(
            jsonPath("$.qualifications[0].qualificationName")
                .value(employeeQualificationDto.qualificationName()));

    verify(employeeService).getEmployeeById(employeeId);
  }

  @Test
  void getEmployeeById_ShouldReturnBadRequestWhenEmployeeIdInvalid() throws Exception {
    mockMvc
        .perform(get("/api/employees/abc/overview"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.detail", containsString("Failed to convert")));

    verifyNoInteractions(employeeService);
  }

  @Test
  void getEmployeeById_ShouldReturnNotFoundWhenEmployeeDoesNotExist() throws Exception {
    when(employeeService.getEmployeeById(nonExistingId))
        .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found"));

    mockMvc
        .perform(get("/api/employees/{id}/overview", nonExistingId))
        .andExpect(status().isNotFound());

    verify(employeeService).getEmployeeById(nonExistingId);
  }

  @Test
  void getEmployeeQualifications_ShouldReturnOkAndCorrectListWithOnlyOneQualification()
      throws Exception {
    when(employeeService.getEmployeeQualifications(employeeId))
        .thenReturn(List.of(employeeQualificationDto));

    mockMvc
        .perform(get("/api/employees/{id}/qualifications", employeeId))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(
            jsonPath("$[0].qualificationName").value(employeeQualificationDto.qualificationName()));

    verify(employeeService).getEmployeeQualifications(employeeId);
  }

  @Test
  void getEmployeeQualifications_ShouldReturnOkAndCorrectListWithMultipleQualifications()
      throws Exception {
    EmployeeQualificationDto secondQualificationDto =
        new EmployeeQualificationDto(
            5L,
            5L,
            "Testing",
            false,
            true,
            null,
            QualificationStatus.QUALIFIED,
            1,
            1,
            List.of(employeeCompetencyDto));

    when(employeeService.getEmployeeQualifications(employeeId))
        .thenReturn(List.of(employeeQualificationDto, secondQualificationDto));

    mockMvc
        .perform(get("/api/employees/{id}/qualifications", employeeId))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(2))
        .andExpect(
            jsonPath("$[0].qualificationName").value(employeeQualificationDto.qualificationName()))
        .andExpect(
            jsonPath("$[1].qualificationName").value(secondQualificationDto.qualificationName()));

    verify(employeeService).getEmployeeQualifications(employeeId);
  }

  @Test
  void getEmployeeQualifications_ShouldReturnOkAndEmptyList() throws Exception {
    when(employeeService.getEmployeeQualifications(employeeId)).thenReturn(List.of());

    mockMvc
        .perform(get("/api/employees/{id}/qualifications", employeeId))
        .andExpect(status().isOk())
        .andExpect(content().json("[]"));

    verify(employeeService).getEmployeeQualifications(employeeId);
  }

  @Test
  void getEmployeeQualifications_ShouldReturnBadRequestWhenIdInvalid() throws Exception {
    mockMvc
        .perform(get("/api/employees/abc/qualifications"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.detail", containsString("Failed to convert")));

    verifyNoInteractions(employeeService);
  }

  @Test
  void getEmployeeQualifications_ShouldReturnNotFoundWhenEmployeeDoesNotExist() throws Exception {
    when(employeeService.getEmployeeQualifications(nonExistingId))
        .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found"));

    mockMvc
        .perform(get("/api/employees/{id}/qualifications", nonExistingId))
        .andExpect(status().isNotFound());

    verify(employeeService).getEmployeeQualifications(nonExistingId);
  }

  @Test
  void getEmployeeCompetencies_ShouldReturnOkAndCorrectListWithOnlyOneCompetency()
      throws Exception {
    when(employeeService.getEmployeeCompetencies(employeeId))
        .thenReturn(List.of(employeeCompetencyDto));

    mockMvc
        .perform(get("/api/employees/{id}/competencies", employeeId))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].competencyName").value(employeeCompetencyDto.competencyName()));

    verify(employeeService).getEmployeeCompetencies(employeeId);
  }

  @Test
  void getEmployeeCompetencies_ShouldReturnOkAndCorrectListWithMultipleCompetencies()
      throws Exception {
    EmployeeCompetencyDto secondCompetencyDto =
        new EmployeeCompetencyDto(
            4L,
            4L,
            "Testing",
            CompetencyType.CERTIFICATION,
            LocalDate.of(2026, 6, 2),
            null,
            CompetencyStatus.VALID,
            null);

    when(employeeService.getEmployeeCompetencies(employeeId))
        .thenReturn(List.of(employeeCompetencyDto, secondCompetencyDto));

    mockMvc
        .perform(get("/api/employees/{id}/competencies", employeeId))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(2))
        .andExpect(jsonPath("$[0].competencyName").value(employeeCompetencyDto.competencyName()))
        .andExpect(jsonPath("$[1].competencyName").value(secondCompetencyDto.competencyName()));

    verify(employeeService).getEmployeeCompetencies(employeeId);
  }

  @Test
  void getEmployeeCompetencies_ShouldReturnOkAndEmptyList() throws Exception {
    when(employeeService.getEmployeeCompetencies(employeeId)).thenReturn(List.of());

    mockMvc
        .perform(get("/api/employees/{id}/competencies", employeeId))
        .andExpect(status().isOk())
        .andExpect(content().json("[]"));

    verify(employeeService).getEmployeeCompetencies(employeeId);
  }

  @Test
  void getEmployeeCompetencies_ShouldReturnBadRequestWhenIdInvalid() throws Exception {
    mockMvc
        .perform(get("/api/employees/abc/competencies"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.detail", containsString("Failed to convert")));

    verifyNoInteractions(employeeService);
  }

  @Test
  void getEmployeeCompetencies_ShouldReturnNotFoundWhenEmployeeDoesNotExist() throws Exception {
    when(employeeService.getEmployeeCompetencies(nonExistingId))
        .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found"));

    mockMvc
        .perform(get("/api/employees/{id}/competencies", nonExistingId))
        .andExpect(status().isNotFound());

    verify(employeeService).getEmployeeCompetencies(nonExistingId);
  }
}
