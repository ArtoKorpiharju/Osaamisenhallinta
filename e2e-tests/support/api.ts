import {
  expect,
  type APIRequestContext,
  type TestInfo,
} from "@playwright/test";

// Helpers that talk to the backend API directly (through the frontend's /api proxy).
// The tests use them to look up seed data and to restore the database after a test,
// so a failed test does not leave changes behind that break the next run.

type SeedRole = "EMPLOYEE" | "SUPERVISOR" | "ADMINISTRATOR";

interface SeedUser {
  id: number;
  role: SeedRole;
  supervisedUnit: number | null;
}

interface UnitOverview {
  employees: {
    employeeId: number;
    employeeFirstName: string;
    employeeLastName: string;
  }[];
}

interface Competency {
  competencyId: number;
  competencyName: string;
}

interface Qualification {
  qualificationId: number;
  qualificationName: string;
}

interface EmployeeCompetency {
  employeeCompetencyId: number;
  competencyName: string;
  renewalPlan: unknown;
}

export interface EmployeeQualification {
  employeeQualificationId: number;
  qualificationId: number;
  qualificationName: string;
  favourite: boolean;
  critical: boolean;
}

// Prefix for the names a test creates. It includes the browser, so cleanup in one
// browser's test never deletes data that another browser's test is still using.
export function namePrefix(label: string, testInfo: TestInfo): string {
  return `${label} ${testInfo.project.name}`;
}

// Returns a name that is unique per test run, browser and retry,
// so tests never collide with seed data or with each other.
export function uniqueName(label: string, testInfo: TestInfo): string {
  return `${namePrefix(label, testInfo)} ${Date.now().toString(36)}`;
}

async function getJson<T>(
  request: APIRequestContext,
  path: string,
): Promise<T> {
  const response = await request.get(path);
  expect(response.ok(), `GET ${path} failed: ${response.status()}`).toBe(true);
  return (await response.json()) as T;
}

async function send(
  request: APIRequestContext,
  method: "POST" | "PATCH" | "DELETE",
  path: string,
  data?: unknown,
): Promise<void> {
  const response = await request.fetch(path, { method, data });
  expect(response.ok(), `${method} ${path} failed: ${response.status()}`).toBe(
    true,
  );
}

// Returns the id of the seed user the frontend uses for the given role.
export async function getSeedUserId(
  request: APIRequestContext,
  role: SeedRole,
): Promise<number> {
  const users = await getJson<SeedUser[]>(request, "/api/users/seed-users");
  const user = users.find((u) => u.role === role);
  if (!user) {
    throw new Error(`No seed user with role ${role}`);
  }
  return user.id;
}

// Returns the id of an employee in the unit of the supervisor role's seed user.
export async function getUnitEmployeeId(
  request: APIRequestContext,
  fullName: string,
): Promise<number> {
  const users = await getJson<SeedUser[]>(request, "/api/users/seed-users");
  const unitId = users.find((u) => u.role === "SUPERVISOR")?.supervisedUnit;
  if (unitId == null) {
    throw new Error("The supervisor seed user has no unit");
  }
  const unit = await getJson<UnitOverview>(
    request,
    `/api/units/${unitId}/overview`,
  );
  const employee = unit.employees.find(
    (e) => `${e.employeeFirstName} ${e.employeeLastName}` === fullName,
  );
  if (!employee) {
    throw new Error(`No employee named ${fullName} in unit ${unitId}`);
  }
  return employee.employeeId;
}

// Adds a competency to the catalogue.
export async function createCompetency(
  request: APIRequestContext,
  competency: {
    name: string;
    type: "CERTIFICATION" | "SKILL" | "TRAINING" | "LICENSE" | "OTHER";
    validityMonths: number | null;
  },
): Promise<void> {
  await send(request, "POST", "/api/competencies", competency);
}

// Deletes every competency in the catalogue whose name starts with the prefix.
export async function deleteCompetenciesNamed(
  request: APIRequestContext,
  prefix: string,
): Promise<void> {
  const competencies = await getJson<Competency[]>(
    request,
    "/api/competencies",
  );
  for (const competency of competencies) {
    if (competency.competencyName.startsWith(prefix)) {
      await send(
        request,
        "DELETE",
        `/api/competencies/${competency.competencyId}`,
      );
    }
  }
}

// Deletes every qualification whose name starts with the prefix.
export async function deleteQualificationsNamed(
  request: APIRequestContext,
  prefix: string,
): Promise<void> {
  const qualifications = await getJson<Qualification[]>(
    request,
    "/api/qualifications",
  );
  for (const qualification of qualifications) {
    if (qualification.qualificationName.startsWith(prefix)) {
      await send(
        request,
        "DELETE",
        `/api/qualifications/${qualification.qualificationId}`,
      );
    }
  }
}

async function findEmployeeCompetency(
  request: APIRequestContext,
  employeeId: number,
  competencyName: string,
): Promise<EmployeeCompetency | undefined> {
  const competencies = await getJson<EmployeeCompetency[]>(
    request,
    `/api/employees/${employeeId}/competencies`,
  );
  return competencies.find((c) => c.competencyName === competencyName);
}

// Removes a competency from an employee if they have it.
export async function removeEmployeeCompetency(
  request: APIRequestContext,
  employeeId: number,
  competencyName: string,
): Promise<void> {
  const competency = await findEmployeeCompetency(
    request,
    employeeId,
    competencyName,
  );
  if (competency) {
    await send(
      request,
      "DELETE",
      `/api/employees/${employeeId}/competencies/${competency.employeeCompetencyId}`,
    );
  }
}

// Deletes the renewal plan of an employee's competency if it has one.
export async function deleteRenewalPlan(
  request: APIRequestContext,
  employeeId: number,
  competencyName: string,
): Promise<void> {
  const competency = await findEmployeeCompetency(
    request,
    employeeId,
    competencyName,
  );
  if (competency?.renewalPlan) {
    await send(
      request,
      "DELETE",
      `/api/employees/${employeeId}/competencies/${competency.employeeCompetencyId}/renewal-plan`,
    );
  }
}

export async function getEmployeeQualifications(
  request: APIRequestContext,
  employeeId: number,
): Promise<EmployeeQualification[]> {
  return getJson<EmployeeQualification[]>(
    request,
    `/api/employees/${employeeId}/qualifications`,
  );
}

// Puts an employee's qualification back to the given state:
// assigned (re-adding it if a test removed it) with the given favourite and critical flags.
export async function restoreEmployeeQualification(
  request: APIRequestContext,
  employeeId: number,
  qualificationName: string,
  flags: { favourite: boolean; critical: boolean },
): Promise<void> {
  const path = `/api/employees/${employeeId}/qualifications`;
  let assigned = (await getEmployeeQualifications(request, employeeId)).find(
    (q) => q.qualificationName === qualificationName,
  );

  if (!assigned) {
    const qualifications = await getJson<Qualification[]>(
      request,
      "/api/qualifications",
    );
    const qualification = qualifications.find(
      (q) => q.qualificationName === qualificationName,
    );
    if (!qualification) {
      throw new Error(`No qualification named ${qualificationName}`);
    }
    await send(request, "POST", path, {
      qualificationId: qualification.qualificationId,
      isCritical: flags.critical,
    });
    assigned = (await getEmployeeQualifications(request, employeeId)).find(
      (q) => q.qualificationName === qualificationName,
    );
    if (!assigned) {
      throw new Error(`Could not re-assign ${qualificationName}`);
    }
  }

  const id = assigned.employeeQualificationId;
  if (assigned.favourite !== flags.favourite) {
    await send(request, "PATCH", `${path}/${id}/favourite`, {
      favourite: flags.favourite,
    });
  }
  if (assigned.critical !== flags.critical) {
    await send(request, "PATCH", `${path}/${id}/critical`, {
      isCritical: flags.critical,
    });
  }
}
