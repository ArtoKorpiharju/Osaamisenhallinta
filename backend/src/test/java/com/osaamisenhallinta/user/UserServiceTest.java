package com.osaamisenhallinta.user;

import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Service for generic user related operations, independent of their roles. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserServiceTest {

  private final UserRepository userRepository;

  /**
   * Returns a list of test users for each role. The test users are expected to be created in the
   * database with the email format "test_{role}@email.com".
   *
   * @return List of SeedUserResponseDto containing test users for each role.
   */
  public List<SeedUserResponseDto> getSeedUsers() {
    List<SeedUserResponseDto> testUsers = new ArrayList<>();

    User employee = getTestUserByRole(UserRole.EMPLOYEE);
    User supervisor = getTestUserByRole(UserRole.SUPERVISOR);

    User administrator = getTestUserByRole(UserRole.ADMINISTRATOR);

    testUsers.add(mapToDto(employee));
    testUsers.add(mapToDto(supervisor));
    testUsers.add(mapToDto(administrator));

    return testUsers;
  }

  private User getTestUserByRole(UserRole role) {
    // 1 test user of each role is created with this email format.
    return userRepository
        .findByEmail("test_" + role + "@email.com")
        .orElseThrow(
            () ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "No test user found for role " + role));
  }

  private SeedUserResponseDto mapToDto(User user) {
    Long supervisedUnitId = null;
    if (user.getRole() == UserRole.SUPERVISOR) {
      supervisedUnitId = user.getSupervisedUnit() != null ? user.getSupervisedUnit().getId() : null;
    }
    return new SeedUserResponseDto(
        user.getId(), user.getFirstName(), user.getLastName(), user.getRole(), supervisedUnitId);
  }
}
