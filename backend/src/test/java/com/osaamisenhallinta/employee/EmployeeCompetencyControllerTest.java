package com.osaamisenhallinta.employee;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.osaamisenhallinta.competency.CompetencyStatus;
import com.osaamisenhallinta.competency.CompetencyType;
import com.osaamisenhallinta.employee.dto.AddEmployeeCompetencyRequestDto;
import com.osaamisenhallinta.employee.dto.EmployeeCompetencyDto;
import com.osaamisenhallinta.employee.dto.UpdateEmployeeCompetencyRequestDto;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

@WebMvcTest(EmployeeCompetencyController.class)
class EmployeeCompetencyControllerTest {

  @Autowired private MockMvc mockMvc;
  @MockitoBean private EmployeeCompetencyService employeeCompetencyService;

  private EmployeeCompetencyDto employeeCompetencyDto =
      new EmployeeCompetencyDto(
          9L,
          3L,
          "First Aid Certificate",
          CompetencyType.CERTIFICATION,
          LocalDate.of(2026, 06, 02),
          null,
          CompetencyStatus.VALID,
          null);

  private EmployeeCompetencyDto updatedEmployeeCompetencyDto =
      new EmployeeCompetencyDto(
          9L,
          3L,
          "First Aid Certificate",
          CompetencyType.CERTIFICATION,
          LocalDate.of(2026, 06, 04),
          null,
          CompetencyStatus.VALID,
          null);

  private AddEmployeeCompetencyRequestDto addRequest =
      new AddEmployeeCompetencyRequestDto(3L, LocalDate.of(2026, 06, 02));

  private UpdateEmployeeCompetencyRequestDto updateRequest =
      new UpdateEmployeeCompetencyRequestDto(LocalDate.of(2026, 06, 04));

  private Long employeeId = 1L;
  private Long nonExistingId = 999L;

  @Test
  void addCompetency_ShouldReturnCreatedAndDtoWhenSuccessful() throws Exception {
    when(employeeCompetencyService.addCompetency(employeeId, addRequest))
        .thenReturn(employeeCompetencyDto);

    mockMvc
        .perform(
            post("/api/employees/{employeeId}/competencies", employeeId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
            {
                "competencyId": 3,
                "issueDate": "2026-06-02"
            }
            """))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.competencyId").value(employeeCompetencyDto.competencyId()))
        .andExpect(jsonPath("$.issueDate").value(employeeCompetencyDto.issueDate().toString()));

    verify(employeeCompetencyService).addCompetency(employeeId, addRequest);
  }

  @Test
  void addCompetency_ShouldReturnBadRequestWhenEmployeeIdInvalid() throws Exception {
    mockMvc.perform(post("/api/employees/abc/competencies")).andExpect(status().isBadRequest());

    verifyNoInteractions(employeeCompetencyService);
  }

  @Test
  void addCompetency_ShouldReturnBadRequestWhenCompetencyIdNull() throws Exception {
    mockMvc
        .perform(
            post("/api/employees/{employeeId}/competencies", employeeId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
            {
                "competencyId": null,
                "issueDate": "2026-06-02"
            }
            """))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(employeeCompetencyService);
  }

  @Test
  void addCompetency_ShouldReturnBadRequestWhenIssueDateNull() throws Exception {
    mockMvc
        .perform(
            post("/api/employees/{employeeId}/competencies", employeeId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
            {
                "competencyId": 3,
                "issueDate": null
            }
            """))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(employeeCompetencyService);
  }

  @Test
  void addCompetency_ShouldReturnBadRequestWhenIssueDateInFuture() throws Exception {
    mockMvc
        .perform(
            post("/api/employees/{employeeId}/competencies", employeeId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
            {
                "competencyId": 3,
                "issueDate": "2027-06-02"
            }
            """))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(employeeCompetencyService);
  }

  @Test
  void addCompetency_ShouldReturnBadRequestWhenJsonMalformed() throws Exception {
    mockMvc
        .perform(
            post("/api/employees/{employeeId}/competencies", employeeId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
            {
                "competencyId": 3,
                "issueDate": "2026-06-02
            }
            """))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(employeeCompetencyService);
  }

  @Test
  void addCompetency_ShouldReturnConflictWhenEmployeeHasThisCompetency() throws Exception {
    when(employeeCompetencyService.addCompetency(employeeId, addRequest))
        .thenThrow(
            new ResponseStatusException(
                HttpStatus.CONFLICT, "Employee already has this competency"));

    mockMvc
        .perform(
            post("/api/employees/{employeeId}/competencies", employeeId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
            {
                "competencyId": 3,
                "issueDate": "2026-06-02"
            }
            """))
        .andExpect(status().isConflict());

    verify(employeeCompetencyService).addCompetency(employeeId, addRequest);
  }

  @Test
  void addCompetency_ShouldReturnNotFoundWhenEmployeeDoesNotExist() throws Exception {
    when(employeeCompetencyService.addCompetency(employeeId, addRequest))
        .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found"));

    mockMvc
        .perform(
            post("/api/employees/{employeeId}/competencies", employeeId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
            {
                "competencyId": 3,
                "issueDate": "2026-06-02"
            }
            """))
        .andExpect(status().isNotFound());

    verify(employeeCompetencyService).addCompetency(employeeId, addRequest);
  }

  @Test
  void addCompetency_ShouldReturnNotFoundWhenCompetencyDoesNotExist() throws Exception {
    when(employeeCompetencyService.addCompetency(employeeId, addRequest))
        .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Competency not found"));

    mockMvc
        .perform(
            post("/api/employees/{employeeId}/competencies", employeeId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
            {
                "competencyId": 3,
                "issueDate": "2026-06-02"
            }
            """))
        .andExpect(status().isNotFound());

    verify(employeeCompetencyService).addCompetency(employeeId, addRequest);
  }

  @Test
  void updateCompetency_ShouldReturnOkAndDtoWhenSuccessful() throws Exception {
    when(employeeCompetencyService.updateCompetency(
            employeeId, employeeCompetencyDto.employeeCompetencyId(), updateRequest))
        .thenReturn(updatedEmployeeCompetencyDto);

    mockMvc
        .perform(
            put(
                    "/api/employees/{employeeId}/competencies/{employeeCompetencyId}",
                    employeeId,
                    employeeCompetencyDto.employeeCompetencyId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
            {
                "issueDate": "2026-06-04"
            }
            """))
        .andExpect(status().isOk())
        .andExpect(
            jsonPath("$.issueDate").value(updatedEmployeeCompetencyDto.issueDate().toString()));

    verify(employeeCompetencyService)
        .updateCompetency(employeeId, employeeCompetencyDto.employeeCompetencyId(), updateRequest);
  }

  @Test
  void updateCompetency_ShouldReturnBadRequestWhenEmployeeIdInvalid() throws Exception {
    mockMvc
        .perform(
            put(
                    "/api/employees/abc/competencies/{employeeCompetencyId}",
                    employeeCompetencyDto.competencyId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
            {
                "issueDate": "2026-06-04"
            }
            """))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(employeeCompetencyService);
  }

  @Test
  void updateCompetency_ShouldReturnBadRequestWhenCompetencyIdInvalid() throws Exception {
    mockMvc
        .perform(
            put("/api/employees/{employeeId}/competencies/abc", employeeId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
            {
                "issueDate": "2026-06-04"
            }
            """))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(employeeCompetencyService);
  }

  @Test
  void updateCompetency_ShouldReturnBadRequestWhenIssueDateNull() throws Exception {
    mockMvc
        .perform(
            put(
                    "/api/employees/{employeeId}/competencies/{employeeCompetencyId}",
                    employeeId,
                    employeeCompetencyDto.employeeCompetencyId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
            {
                "issueDate": null
            }
            """))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(employeeCompetencyService);
  }

  @Test
  void updateCompetency_ShouldReturnBadRequestWhenIssueDateInFuture() throws Exception {
    mockMvc
        .perform(
            put(
                    "/api/employees/{employeeId}/competencies/{employeeCompetencyId}",
                    employeeId,
                    employeeCompetencyDto.employeeCompetencyId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
            {
                "issueDate": "2027-02-04"
            }
            """))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(employeeCompetencyService);
  }

  @Test
  void updateCompetency_ShouldReturnNotFoundWhenCompetencyDoesNotExist() throws Exception {
    when(employeeCompetencyService.updateCompetency(employeeId, nonExistingId, updateRequest))
        .thenThrow(
            new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee's competency not found"));

    mockMvc
        .perform(
            put(
                    "/api/employees/{employeeId}/competencies/{employeeCompetencyId}",
                    employeeId,
                    nonExistingId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
            {
                "issueDate": "2026-06-04"
            }
            """))
        .andExpect(status().isNotFound());

    verify(employeeCompetencyService).updateCompetency(employeeId, nonExistingId, updateRequest);
  }

  @Test
  void updateCompetency_ShouldReturnNotFoundWhenEmployeeDoesNotExist() throws Exception {

    when(employeeCompetencyService.updateCompetency(
            nonExistingId, employeeCompetencyDto.employeeCompetencyId(), updateRequest))
        .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found"));

    mockMvc
        .perform(
            put(
                    "/api/employees/{employeeId}/competencies/{employeeCompetencyId}",
                    nonExistingId,
                    employeeCompetencyDto.employeeCompetencyId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
            {
                "issueDate": "2026-06-04"
            }
            """))
        .andExpect(status().isNotFound());

    verify(employeeCompetencyService)
        .updateCompetency(
            nonExistingId, employeeCompetencyDto.employeeCompetencyId(), updateRequest);
  }

  @Test
  void deleteCompetency_ShouldReturnNoContentWhenDeletionSuccessful() throws Exception {
    mockMvc
        .perform(
            delete(
                "/api/employees/{employeeId}/competencies/{employeeCompetencyId}",
                employeeId,
                employeeCompetencyDto.employeeCompetencyId()))
        .andExpect(status().isNoContent());

    verify(employeeCompetencyService)
        .deleteCompetency(employeeId, employeeCompetencyDto.employeeCompetencyId());
  }

  @Test
  void deleteCompetency_ShouldReturnNotFoundWhenCompetencyNotFound() throws Exception {
    doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND))
        .when(employeeCompetencyService)
        .deleteCompetency(employeeId, nonExistingId);

    mockMvc
        .perform(
            delete(
                "/api/employees/{employeeId}/competencies/{employeeCompetencyId}",
                employeeId,
                nonExistingId))
        .andExpect(status().isNotFound());

    verify(employeeCompetencyService).deleteCompetency(employeeId, nonExistingId);
  }

  @Test
  void deleteCompetency_ShouldReturnNotFoundWhenEmployeeNotFound() throws Exception {
    doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND))
        .when(employeeCompetencyService)
        .deleteCompetency(nonExistingId, employeeCompetencyDto.employeeCompetencyId());

    mockMvc
        .perform(
            delete(
                "/api/employees/{employeeId}/competencies/{employeeCompetencyId}",
                nonExistingId,
                employeeCompetencyDto.employeeCompetencyId()))
        .andExpect(status().isNotFound());

    verify(employeeCompetencyService)
        .deleteCompetency(nonExistingId, employeeCompetencyDto.employeeCompetencyId());
  }
}
