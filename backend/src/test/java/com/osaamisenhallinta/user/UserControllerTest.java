package com.osaamisenhallinta.user;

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

  private SeedUserResponseDto seedUserResponseDto1 = new SeedUserResponseDto(
      1L,
      null, null, null, null
  );
  private SeedUserResponseDto seedUserResponseDto2 = new SeedUserResponseDto(
      2L,
      null, null, null, null
  );

  @Test 
  void getSeedUsers_ShouldReturnOkAndCorrectListWithOneElement() throws Exception {
    when(userService.getSeedUsers()).thenReturn(List.of(seedUserResponseDto1));

    mockMvc.perform(get("/api/users/seed-users"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(1));

    verify(userService).getSeedUsers();
  }

  @Test 
  void getSeedUsers_ShouldReturnOkAndCorrectListWithMultipleElements() throws Exception {
    when(userService.getSeedUsers()).thenReturn(
        List.of(seedUserResponseDto1, seedUserResponseDto2));

    mockMvc.perform(get("/api/users/seed-users"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(2));
    
    verify(userService).getSeedUsers();
  }

  @Test 
  void getSeedUsers_ShouldReturnOkAndEmptyList() throws Exception {
    when(userService.getSeedUsers()).thenReturn(List.of());

    mockMvc.perform(get("/api/users/seed-users"))
        .andExpect(status().isOk())
        .andExpect(content().json("[]"));

    verify(userService).getSeedUsers();
  }
}
