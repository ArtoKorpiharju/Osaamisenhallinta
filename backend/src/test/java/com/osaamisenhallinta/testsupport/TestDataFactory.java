package com.osaamisenhallinta.testsupport;

import com.osaamisenhallinta.competency.Competency;
import com.osaamisenhallinta.competency.CompetencyType;
import com.osaamisenhallinta.employee.EmployeeCompetency;
import com.osaamisenhallinta.employee.EmployeeQualification;
import com.osaamisenhallinta.qualification.Qualification;
import com.osaamisenhallinta.unit.Unit;
import com.osaamisenhallinta.user.User;
import com.osaamisenhallinta.user.UserRole;
import java.time.LocalDate;
import java.util.Set;
import org.springframework.test.util.ReflectionTestUtils;

/** Test constructors for entitites. */
public final class TestDataFactory {

  private TestDataFactory() {}

  /** Constructor with id for competency. */
  public static Competency competencyWithId(
      Long id, String name, CompetencyType type, Integer validityMonths) {
    Competency competency = new Competency(name, type, validityMonths);
    ReflectionTestUtils.setField(competency, "id", id);
    return competency;
  }

  /** Constructor with id for qualification. */
  public static Qualification qualificationWithId(
      Long id, String name, Set<Competency> requiredCompetencies) {
    Qualification qualification = new Qualification(name, requiredCompetencies);
    ReflectionTestUtils.setField(qualification, "id", id);
    return qualification;
  }

  /** Constructor with id for employee competency. */
  public static EmployeeCompetency employeeCompetencyWithId(
      Long id,
      User employee,
      Competency competency,
      LocalDate issueDate,
      LocalDate expirationDate) {
    EmployeeCompetency employeeCompetency =
        new EmployeeCompetency(employee, competency, issueDate, expirationDate);
    ReflectionTestUtils.setField(employeeCompetency, "id", id);
    return employeeCompetency;
  }

  /** Constructor with id for an user. */
  public static User userWithId(
      Long id, String firstName, String lastName, String email, UserRole role) {
    User user = new User(firstName, lastName, email, role);
    ReflectionTestUtils.setField(user, "id", id);
    return user;
  }

  /** Constructor with id for employee qualification. */
  public static EmployeeQualification employeeQualificationWithId(
      Long id, User employee, Qualification qualification) {
    EmployeeQualification employeeQualification =
        new EmployeeQualification(employee, qualification);
    ReflectionTestUtils.setField(employeeQualification, "id", id);
    return employeeQualification;
  }

  /** Constructor with id for unit. */
  public static Unit unitWithId(Long id, String name) {
    Unit unit = new Unit(name);
    ReflectionTestUtils.setField(unit, "id", id);
    return unit;
  }
}
