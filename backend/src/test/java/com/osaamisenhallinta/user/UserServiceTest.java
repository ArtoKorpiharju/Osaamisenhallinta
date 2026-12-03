package com.osaamisenhallinta.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import com.osaamisenhallinta.unit.Unit;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {
  @InjectMocks private UserService userService;

  @Mock private UserRepository userRepository;

  // getSeedUsers()
  private User employee = new User(
      "Test", "Employee", "test_EMPLOYEE@email.com", UserRole.EMPLOYEE);
  
  private User supervisor = new User(
      "Test", "Employee", "test_SUPERVISOR@email.com", UserRole.SUPERVISOR);

  private User administrator = new User(
      "Test", "Employee", "test_ADMINISTRATOR@email.com", UserRole.ADMINISTRATOR);

  private Unit unit = new Unit("Test unit");

  @Test 
  void getSeedUsers_ShouldReturnAllSeedUsers() {
    when(userRepository.findByEmail(employee.getEmail()))
        .thenReturn(Optional.of(employee));

    when(userRepository.findByEmail(supervisor.getEmail()))
        .thenReturn(Optional.of(supervisor));

    when(userRepository.findByEmail(administrator.getEmail()))
        .thenReturn(Optional.of(administrator));

    List<SeedUserResponseDto> result = userService.getSeedUsers();

    assertNotNull(result);
    assertEquals(3, result.size());

    assertEquals(employee.getId(), result.get(0).id());
    assertEquals(employee.getRole(), result.get(0).role());

    assertEquals(supervisor.getId(), result.get(1).id());
    assertEquals(supervisor.getRole(), result.get(1).role());

    assertEquals(administrator.getId(), result.get(2).id());
    assertEquals(administrator.getRole(), result.get(2).role());
  }

  @Test 
  void getSeedUsers_ShouldReturnNullSupervisedUnitIdWhenSupervisorHasNoUnit() {
    when(userRepository.findByEmail(employee.getEmail()))
        .thenReturn(Optional.of(employee));

    when(userRepository.findByEmail(supervisor.getEmail()))
        .thenReturn(Optional.of(supervisor));

    when(userRepository.findByEmail(administrator.getEmail()))
        .thenReturn(Optional.of(administrator));

    List<SeedUserResponseDto> result = userService.getSeedUsers();

    assertNull(result.get(1).supervisedUnit());
  }

  @Test 
  void getSeedUsers_ShouldReturnUnitIdIdWhenSupervisorHasUnit() {
    ReflectionTestUtils.setField(supervisor, "supervisedUnit", unit);

    when(userRepository.findByEmail(employee.getEmail()))
        .thenReturn(Optional.of(employee));

    when(userRepository.findByEmail(supervisor.getEmail()))
        .thenReturn(Optional.of(supervisor));

    when(userRepository.findByEmail(administrator.getEmail()))
        .thenReturn(Optional.of(administrator));

    List<SeedUserResponseDto> result = userService.getSeedUsers();

    assertEquals(unit.getId(), result.get(1).supervisedUnit());
  }

  @Test 
  void getSeedUsers_ShouldReturnNullSupervisedUnitIdWhenNonSupervisorHasUnit() {
    employee.getUnits().add(unit);

    when(userRepository.findByEmail(employee.getEmail()))
        .thenReturn(Optional.of(employee));

    when(userRepository.findByEmail(supervisor.getEmail()))
        .thenReturn(Optional.of(supervisor));

    when(userRepository.findByEmail(administrator.getEmail()))
        .thenReturn(Optional.of(administrator));

    List<SeedUserResponseDto> result = userService.getSeedUsers();

    assertNull(result.get(0).supervisedUnit());
  }

  @Test 
  void getSeedUsers_ShouldBubbleUpWhenEmployeeNotFound() {
    when(userRepository.findByEmail(employee.getEmail()))
        .thenReturn(Optional.empty());

    ResponseStatusException result = assertThrows(ResponseStatusException.class, 
        () -> userService.getSeedUsers());

    assertEquals(HttpStatus.NOT_FOUND, result.getStatusCode());
  }

  @Test 
  void getSeedUsers_ShouldBubbleUpWhenSupervisorNotFound() {
    when(userRepository.findByEmail(employee.getEmail()))
        .thenReturn(Optional.of(employee));

    when(userRepository.findByEmail(supervisor.getEmail()))
        .thenReturn(Optional.empty());

    ResponseStatusException result = assertThrows(ResponseStatusException.class, 
        () -> userService.getSeedUsers());

    assertEquals(HttpStatus.NOT_FOUND, result.getStatusCode());
  }

  @Test 
  void getSeedUsers_ShouldBubbleUpWhenAdministratorNotFound() {
    when(userRepository.findByEmail(employee.getEmail()))
        .thenReturn(Optional.of(employee));

    when(userRepository.findByEmail(supervisor.getEmail()))
        .thenReturn(Optional.of(supervisor));

    when(userRepository.findByEmail(administrator.getEmail()))
        .thenReturn(Optional.empty());

    ResponseStatusException result = assertThrows(ResponseStatusException.class, 
        () -> userService.getSeedUsers());

    assertEquals(HttpStatus.NOT_FOUND, result.getStatusCode());
  }
}
