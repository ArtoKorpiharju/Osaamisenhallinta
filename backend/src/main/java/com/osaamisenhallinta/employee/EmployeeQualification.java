package com.osaamisenhallinta.employee;

import com.osaamisenhallinta.qualification.Qualification;
import com.osaamisenhallinta.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;

/**
 * Represents the relationship between an employee and a qualification.
 *
 * <p>FIX? Consider moving all EmployeeQualification related classes to Qualification package for
 * better coupling. The current separation of concerns does not work well. For example, creating an
 * EmployeeQualification requires checking if qualification exists. Similarly, deleting
 * qualification requires EmployeeQualification related operations.
 */
@Entity
@Getter
@Table(
    name = "employee_qualification",
    uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "qualification_id"}))
public class EmployeeQualification {

  public void setCritical(boolean isCritical) {
    this.isCritical = isCritical;
  }

  public void setFavourite(boolean favourite) {
    this.favourite = favourite;
  }

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "user_id", nullable = false)
  private User employee;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "qualification_id", nullable = false)
  private Qualification qualification;

  @Column(name = "favourite", nullable = false)
  private boolean favourite;

  @Column(name = "critical", nullable = false)
  private boolean isCritical;

  /**
   * Creates a new non-critical employee qualification. Used by employees.
   *
   * @param employee The employee
   * @param qualification The qualification
   */
  public EmployeeQualification(User employee, Qualification qualification) {
    this.employee = employee;
    this.qualification = qualification;
    this.favourite = false;
    this.isCritical = false;
  }

  /**
   * Creates a new employee qualification with possibility to define if qualification is critical.
   * Used by supervisor.
   *
   * @param employee The employee
   * @param qualification The qualification
   * @param isCritical Whether the qualification is critical
   */
  public EmployeeQualification(User employee, Qualification qualification, boolean isCritical) {
    this.employee = employee;
    this.qualification = qualification;
    this.isCritical = isCritical;
  }

  protected EmployeeQualification() {}
}
