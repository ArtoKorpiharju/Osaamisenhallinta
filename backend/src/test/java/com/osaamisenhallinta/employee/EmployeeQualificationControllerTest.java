package com.osaamisenhallinta.employee;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.osaamisenhallinta.competency.CompetencyStatus;
import com.osaamisenhallinta.competency.CompetencyType;
import com.osaamisenhallinta.employee.dto.EmployeeCompetencyDto;
import com.osaamisenhallinta.employee.dto.EmployeeQualificationDto;
import com.osaamisenhallinta.qualification.QualificationStatus;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

@WebMvcTest(EmployeeQualificationController.class)
class EmployeeQualificationControllerTest {

  @Autowired private MockMvc mockMvc;

  @MockitoBean private EmployeeQualificationService employeeQualificationService;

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

  private final EmployeeQualificationDto uncriticalQualificationDto =
      new EmployeeQualificationDto(
          7L,
          3L,
          "Uncritical Test Qualification",
          false,
          false,
          null,
          QualificationStatus.QUALIFIED,
          1,
          1,
          List.of(employeeCompetencyDto));

  @Test
  void assignQualification_ShouldReturnCreatedAndDtoWhenSuccessful() throws Exception {
    when(employeeQualificationService.assignQualification(
            employeeId,
            employeeQualificationDto.qualificationId(),
            employeeQualificationDto.critical()))
        .thenReturn(employeeQualificationDto);

    mockMvc
        .perform(
            post("/api/employees/{employeeId}/qualifications", employeeId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                        "qualificationId": 2,
                        "isCritical": true
                    }
                    """))
        .andExpect(status().isCreated())
        .andExpect(
            jsonPath("$.employeeQualificationId")
                .value(employeeQualificationDto.employeeQualificationId()))
        .andExpect(jsonPath("$.qualificationId").value(employeeQualificationDto.qualificationId()))
        .andExpect(
            jsonPath("$.qualificationName").value(employeeQualificationDto.qualificationName()))
        .andExpect(jsonPath("$.critical").value(employeeQualificationDto.critical()))
        .andExpect(jsonPath("$.status").value(employeeQualificationDto.status().name()));

    verify(employeeQualificationService)
        .assignQualification(
            employeeId,
            employeeQualificationDto.qualificationId(),
            employeeQualificationDto.critical());
  }

  @Test
  void assignQualification_ShouldReturnBadRequestWhenEmployeeIdInvalid() throws Exception {
    mockMvc
        .perform(
            post("/api/employees/abc/qualifications")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                        "qualificationId": 2,
                        "isCritical": true
                    }
                    """))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.detail", containsString("Failed to convert")));

    verifyNoInteractions(employeeQualificationService);
  }

  @Test
  void assignQualification_ShouldReturnBadRequestWhenQualificationIdNull() throws Exception {
    mockMvc
        .perform(
            post("/api/employees/{employeeId}/qualifications", employeeId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                        "qualificationId": null,
                        "isCritical": true
                    }
                    """))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.detail", containsString("Validation failed")));

    verifyNoInteractions(employeeQualificationService);
  }

  @Test
  void assignQualification_ShouldReturnBadRequestWhenJsonMalformed() throws Exception {
    mockMvc
        .perform(
            post("/api/employees/{employeeId}/qualifications", employeeId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                        "qualificationId: 2,
                        "isCritical": true
                    }
                    """))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.detail", containsString("Failed to read request")));

    verifyNoInteractions(employeeQualificationService);
  }

  @Test
  void assignQualification_ShouldReturnNotFoundWhenEmployeeDoesNotExist() throws Exception {
    when(employeeQualificationService.assignQualification(
            nonExistingId,
            employeeQualificationDto.qualificationId(),
            employeeQualificationDto.critical()))
        .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found"));

    mockMvc
        .perform(
            post("/api/employees/{employeeId}/qualifications", nonExistingId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                        "qualificationId": 2,
                        "isCritical": true
                    }
                    """))
        .andExpect(status().isNotFound());

    verify(employeeQualificationService)
        .assignQualification(
            nonExistingId,
            employeeQualificationDto.qualificationId(),
            employeeQualificationDto.critical());
  }

  @Test
  void assignQualification_ShouldReturnNotFoundWhenQualificationDoesNotExist() throws Exception {
    when(employeeQualificationService.assignQualification(
            employeeId, nonExistingId, employeeQualificationDto.critical()))
        .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Qualification not found"));

    mockMvc
        .perform(
            post("/api/employees/{employeeId}/qualifications", employeeId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                        "qualificationId": 999,
                        "isCritical": true
                    }
                    """))
        .andExpect(status().isNotFound());

    verify(employeeQualificationService)
        .assignQualification(employeeId, nonExistingId, employeeQualificationDto.critical());
  }

  @Test
  void assignQualification_ShouldReturnConflictWhenEmployeeHasThisQualification() throws Exception {
    when(employeeQualificationService.assignQualification(
            employeeId,
            employeeQualificationDto.qualificationId(),
            employeeQualificationDto.critical()))
        .thenThrow(
            new ResponseStatusException(
                HttpStatus.CONFLICT, "Employee already holds this qualification"));

    mockMvc
        .perform(
            post("/api/employees/{employeeId}/qualifications", employeeId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                        "qualificationId": 2,
                        "isCritical": true
                    }
                    """))
        .andExpect(status().isConflict());

    verify(employeeQualificationService)
        .assignQualification(
            employeeId,
            employeeQualificationDto.qualificationId(),
            employeeQualificationDto.critical());
  }

  @Test
  void removeQualification_ShouldReturnNoContentWhenRemovingSuccessful() throws Exception {
    mockMvc
        .perform(
            delete(
                "/api/employees/{employeeId}/qualifications/{employeeQualificationId}",
                employeeId,
                uncriticalQualificationDto.employeeQualificationId()))
        .andExpect(status().isNoContent());

    verify(employeeQualificationService)
        .removeQualification(employeeId, uncriticalQualificationDto.employeeQualificationId());
  }

  @Test
  void removeQualification_ShouldReturnBadRequestWhenEmployeeIdInvalid() throws Exception {
    mockMvc
        .perform(
            delete(
                "/api/employees/abc/qualifications/{employeeQualificationId}",
                uncriticalQualificationDto.employeeQualificationId()))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.detail", containsString("Failed to convert")));

    verifyNoInteractions(employeeQualificationService);
  }

  @Test
  void removeQualification_ShouldReturnBadRequestWhenEmployeeQualificationIdInvalid()
      throws Exception {
    mockMvc
        .perform(delete("/api/employees/{employeeId}/qualifications/abc", employeeId))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.detail", containsString("Failed to convert")));

    verifyNoInteractions(employeeQualificationService);
  }

  @Test
  void removeQualification_ShouldReturnForbiddenWhenCannotRemoveQualification() throws Exception {
    doThrow(new ResponseStatusException(HttpStatus.FORBIDDEN))
        .when(employeeQualificationService)
        .removeQualification(employeeId, employeeQualificationDto.employeeQualificationId());

    mockMvc
        .perform(
            delete(
                "/api/employees/{employeeId}/qualifications/{employeeQualificationId}",
                employeeId,
                employeeQualificationDto.employeeQualificationId()))
        .andExpect(status().isForbidden());

    verify(employeeQualificationService)
        .removeQualification(employeeId, employeeQualificationDto.employeeQualificationId());
  }

  @Test
  void removeQualification_ShouldReturnNotFoundWhenQualificationDoesNotExist() throws Exception {
    doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND))
        .when(employeeQualificationService)
        .removeQualification(employeeId, nonExistingId);

    mockMvc
        .perform(
            delete(
                "/api/employees/{employeeId}/qualifications/{employeeQualificationId}",
                employeeId,
                nonExistingId))
        .andExpect(status().isNotFound());

    verify(employeeQualificationService).removeQualification(employeeId, nonExistingId);
  }

  @Test
  void toggleQualificationFavourite_ShouldReturnNoContentWhenStatusUpdatedSuccessfully()
      throws Exception {
    mockMvc
        .perform(
            patch(
                    "/api/employees/{employeeId}/qualifications/{employeeQualificationId}/favourite",
                    employeeId,
                    employeeQualificationDto.employeeQualificationId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                        "favourite": true
                    }
                    """))
        .andExpect(status().isNoContent());

    verify(employeeQualificationService)
        .toggleQualificationFavourite(
            employeeId, employeeQualificationDto.employeeQualificationId(), true);
  }

  @Test
  void toggleQualificationFavourite_ShouldReturnBadRequestWhenEmployeeIdInvalid() throws Exception {
    mockMvc
        .perform(
            patch(
                    "/api/employees/abc/qualifications/{employeeQualificationId}/favourite",
                    employeeQualificationDto.employeeQualificationId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                        "favourite": true
                    }
                    """))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.detail", containsString("Failed to convert")));

    verifyNoInteractions(employeeQualificationService);
  }

  @Test
  void toggleQualificationFavourite_ShouldReturnBadRequestWhenQualificationIdInvalid()
      throws Exception {
    mockMvc
        .perform(
            patch("/api/employees/{employeeId}/qualifications/abc/favourite", employeeId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                        "favourite": true
                    }
                    """))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.detail", containsString("Failed to convert")));

    verifyNoInteractions(employeeQualificationService);
  }

  @Test
  void toggleQualificationFavourite_ShouldReturnBadRequestWhenFavouriteNull() throws Exception {
    mockMvc
        .perform(
            patch(
                    "/api/employees/{employeeId}/qualifications/{employeeQualificationId}/favourite",
                    employeeId,
                    employeeQualificationDto.employeeQualificationId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                        "favourite": null
                    }
                    """))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.detail", containsString("Validation failed")));

    verifyNoInteractions(employeeQualificationService);
  }

  @Test
  void toggleQualificationFavourite_ShouldReturnBadRequestWhenJsonMalformed() throws Exception {
    mockMvc
        .perform(
            patch(
                    "/api/employees/{employeeId}/qualifications/{employeeQualificationId}/favourite",
                    employeeId,
                    employeeQualificationDto.employeeQualificationId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                        "favourite: true
                    }
                    """))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.detail", containsString("Failed to read request")));

    verifyNoInteractions(employeeQualificationService);
  }

  @Test
  void toggleQualificationFavourite_ShouldReturnNotFoundWhenQualificationDoesNotExist()
      throws Exception {
    doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND))
        .when(employeeQualificationService)
        .toggleQualificationFavourite(employeeId, nonExistingId, true);

    mockMvc
        .perform(
            patch(
                    "/api/employees/{employeeId}/qualifications/{employeeQualificationId}/favourite",
                    employeeId,
                    nonExistingId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                        "favourite": true
                    }
                    """))
        .andExpect(status().isNotFound());

    verify(employeeQualificationService)
        .toggleQualificationFavourite(employeeId, nonExistingId, true);
  }

  @Test
  void updateCriticalFlag_ShouldReturnNoContentWhenStatusUpdatedSuccessfully() throws Exception {
    mockMvc
        .perform(
            patch(
                    "/api/employees/{employeeId}/qualifications/{employeeQualificationId}/critical",
                    employeeId,
                    employeeQualificationDto.employeeQualificationId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                        "isCritical": true
                    }
                    """))
        .andExpect(status().isNoContent());

    verify(employeeQualificationService)
        .updateQualificationIsCritical(
            employeeId, employeeQualificationDto.employeeQualificationId(), true);
  }

  @Test
  void updateCriticalFlag_ShouldReturnBadRequestWhenEmployeeIdInvalid() throws Exception {
    mockMvc
        .perform(
            patch(
                    "/api/employees/abc/qualifications/{employeeQualificationId}/critical",
                    employeeQualificationDto.employeeQualificationId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                        "isCritical": true
                    }
                    """))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.detail", containsString("Failed to convert")));

    verifyNoInteractions(employeeQualificationService);
  }

  @Test
  void updateCriticalFlag_ShouldReturnBadRequestWhenQualificationIdInvalid() throws Exception {
    mockMvc
        .perform(
            patch("/api/employees/{employeeId}/qualifications/abc/critical", employeeId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                        "isCritical": true
                    }
                    """))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.detail", containsString("Failed to convert")));

    verifyNoInteractions(employeeQualificationService);
  }

  @Test
  void updateCriticalFlag_ShouldReturnBadRequestWhenCriticalNull() throws Exception {
    mockMvc
        .perform(
            patch(
                    "/api/employees/{employeeId}/qualifications/{employeeQualificationId}/critical",
                    employeeId,
                    employeeQualificationDto.employeeQualificationId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                        "isCritical": null
                    }
                    """))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.detail", containsString("Validation failed")));

    verifyNoInteractions(employeeQualificationService);
  }

  @Test
  void updateCriticalFlag_ShouldReturnBadRequestWhenJsonMalformed() throws Exception {
    mockMvc
        .perform(
            patch(
                    "/api/employees/{employeeId}/qualifications/{employeeQualificationId}/critical",
                    employeeId,
                    employeeQualificationDto.employeeQualificationId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                        "isCritical: true
                    }
                    """))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.detail", containsString("Failed to read request")));

    verifyNoInteractions(employeeQualificationService);
  }

  @Test
  void updateCriticalFlag_ShouldReturnNotFoundWhenQualificationDoesNotExist() throws Exception {
    doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND))
        .when(employeeQualificationService)
        .updateQualificationIsCritical(employeeId, nonExistingId, true);

    mockMvc
        .perform(
            patch(
                    "/api/employees/{employeeId}/qualifications/{employeeQualificationId}/critical",
                    employeeId,
                    nonExistingId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                        "isCritical": true
                    }
                    """))
        .andExpect(status().isNotFound());

    verify(employeeQualificationService)
        .updateQualificationIsCritical(employeeId, nonExistingId, true);
  }
}
