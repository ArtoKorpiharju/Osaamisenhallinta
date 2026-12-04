package com.osaamisenhallinta.user;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(UserController.class)
class UserControllerTest {

  @Autowired private MockMvc mockMvc;

  @MockitoBean private UserService userService;

  private final SeedUserResponseDto seedEmployeeDto =
      new SeedUserResponseDto(1L, "John", "Employee", UserRole.EMPLOYEE, null);

  private final SeedUserResponseDto seedSupervisorDto =
      new SeedUserResponseDto(2L, "Anna", "Supervisor", UserRole.SUPERVISOR, 10L);

  @Test
  void getSeedUsers_ShouldReturnOkAndCorrectListWithOneElement() throws Exception {
    when(userService.getSeedUsers()).thenReturn(List.of(seedSupervisorDto));

    mockMvc
        .perform(get("/api/users/seed-users"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].id").value(seedSupervisorDto.id()))
        .andExpect(jsonPath("$[0].firstName").value(seedSupervisorDto.firstName()))
        .andExpect(jsonPath("$[0].lastName").value(seedSupervisorDto.lastName()))
        .andExpect(jsonPath("$[0].role").value(seedSupervisorDto.role().name()))
        .andExpect(jsonPath("$[0].supervisedUnit").value(seedSupervisorDto.supervisedUnit()));

    verify(userService).getSeedUsers();
  }

  @Test
  void getSeedUsers_ShouldReturnOkAndCorrectListWithMultipleElements() throws Exception {
    when(userService.getSeedUsers()).thenReturn(List.of(seedEmployeeDto, seedSupervisorDto));

    mockMvc
        .perform(get("/api/users/seed-users"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(2))
        .andExpect(jsonPath("$[0].id").value(seedEmployeeDto.id()))
        .andExpect(jsonPath("$[0].role").value(UserRole.EMPLOYEE.name()))
        .andExpect(jsonPath("$[0].supervisedUnit").value(nullValue()))
        .andExpect(jsonPath("$[1].id").value(seedSupervisorDto.id()))
        .andExpect(jsonPath("$[1].role").value(UserRole.SUPERVISOR.name()))
        .andExpect(jsonPath("$[1].supervisedUnit").value(seedSupervisorDto.supervisedUnit()));

    verify(userService).getSeedUsers();
  }

  @Test
  void getSeedUsers_ShouldReturnOkAndEmptyList() throws Exception {
    when(userService.getSeedUsers()).thenReturn(List.of());

    mockMvc
        .perform(get("/api/users/seed-users"))
        .andExpect(status().isOk())
        .andExpect(content().json("[]"));

    verify(userService).getSeedUsers();
  }
}
