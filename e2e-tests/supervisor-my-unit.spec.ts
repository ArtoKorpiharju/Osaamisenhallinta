import { test, expect, type Page } from "@playwright/test";

import { getSeedUserId, restoreEmployeeQualification } from "./support/api";

// In the seed data Jane Supervisor's unit includes John Employee,
// who has Safety Officer assigned as a non-critical qualification.
const EMPLOYEE = "John Employee";
const QUALIFICATION = "Safety Officer";

// Put the qualification back to the seed state, even if the test failed halfway.
test.afterEach(async ({ request }) => {
  const employeeId = await getSeedUserId(request, "EMPLOYEE");
  await restoreEmployeeQualification(request, employeeId, QUALIFICATION, {
    favourite: false,
    critical: false,
  });
});

// Opens the employee's dialog from My unit and shows the qualification's details.
async function openEmployeeQualification(page: Page) {
  await page.getByRole("button", { name: EMPLOYEE, exact: true }).click();
  const dialog = page.getByRole("dialog", { name: EMPLOYEE });
  await dialog.getByRole("tab", { name: "Qualifications" }).click();
  // Not an exact match: a critical qualification has a "Critical" badge next to its name.
  await dialog
    .getByRole("table", { name: "My qualifications" })
    .getByText(QUALIFICATION)
    .click();
  return dialog;
}

test("supervisor can mark an employee's qualification as critical", async ({
  page,
}) => {
  await page.goto("/supervisor/my-unit");

  const dialog = await openEmployeeQualification(page);
  const critical = dialog.getByRole("checkbox", {
    name: `Critical: ${QUALIFICATION}`,
  });
  await expect(critical).not.toBeChecked();
  await critical.check();
  await expect(critical).toBeChecked();
  await dialog.getByRole("button", { name: "Close" }).click();
  await expect(dialog).toBeHidden();

  // The change was saved.
  await page.reload();
  const reopened = await openEmployeeQualification(page);
  await expect(
    reopened.getByRole("checkbox", { name: `Critical: ${QUALIFICATION}` }),
  ).toBeChecked();

  // The employee now sees it among the qualifications on their overview.
  await page.goto("/employee/overview");
  await expect(
    page.getByRole("region", { name: "My Qualifications" }),
  ).toContainText(QUALIFICATION);
});
