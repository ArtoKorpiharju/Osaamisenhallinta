import { test, expect, type Page } from "@playwright/test";

import {
  deleteRenewalPlan,
  getSeedUserId,
  removeEmployeeCompetency,
} from "./support/api";
import { isoDateFromToday } from "./support/dates";
import { expectSummary } from "./support/overview";

// The overview of John Employee (the employee role's user) with the seed data.
// The numbers assume the database was seeded today, as in CI.
// Locally, reset it with `docker compose down -v` if the numbers have drifted.

// Put John's competencies back to the seed state, even if a test failed halfway.
test.afterEach(async ({ request }) => {
  const employeeId = await getSeedUserId(request, "EMPLOYEE");
  await removeEmployeeCompetency(request, employeeId, "Incident Reporting");
  await deleteRenewalPlan(request, employeeId, "Electrical Safety Training");
});

function qualificationRow(page: Page, name: string) {
  return page
    .getByRole("region", { name: "My Qualifications" })
    .getByRole("row")
    .filter({ hasText: name });
}

// Checks a row of the "My Qualifications" table cell by cell.
async function expectQualification(
  page: Page,
  name: string,
  cells: { status: string; requirements: string; validUntil?: string },
) {
  const row = qualificationRow(page, name);
  for (const cell of Object.values(cells)) {
    await expect(
      row.getByRole("gridcell", { name: cell, exact: true }),
      `${name}: ${cell}`,
    ).toBeVisible();
  }
}

function actionCard(page: Page, competency: string) {
  return page
    .getByRole("region", { name: "Action required" })
    .getByRole("article")
    .filter({ has: page.getByRole("heading", { name: competency }) });
}

test("employee overview shows the employee's competencies and qualifications", async ({
  page,
}) => {
  await page.goto("/employee/overview");
  await expect(
    page.getByRole("heading", { name: "Employee Overview" }),
  ).toBeVisible();

  await expectSummary(page, {
    "Invalid or missing": 2,
    "Expiring soon": 1,
    "Require action": 2,
    "Planned renewals": 1,
  });

  // Favourite and critical qualifications are shown, with their status.
  await expectQualification(page, "Logistics Coordinator", {
    status: "Invalid",
    requirements: "1/2",
    validUntil: "-",
  });
  await expectQualification(page, "Warehouse Operator", {
    status: "Expiring soon",
    requirements: "2/2",
  });
  await expectQualification(page, "First Aid Responder", {
    status: "Qualified",
    requirements: "2/2",
    validUntil: "No expiry date",
  });
  await expectQualification(page, "Maintenance Technician", {
    status: "Invalid",
    requirements: "1/2",
    validUntil: "-",
  });
  // Safety Officer is neither a favourite nor critical.
  await expect(qualificationRow(page, "Safety Officer")).toHaveCount(0);
  await expect(qualificationRow(page, "Logistics Coordinator")).toContainText(
    "Critical",
  );
  await expect(
    qualificationRow(page, "Maintenance Technician"),
  ).not.toContainText("Critical");

  // The expired and the missing competency need action.
  await expect(
    page.getByRole("region", { name: "Action required" }).getByRole("article"),
  ).toHaveCount(2);
  const expired = actionCard(page, "Electrical Safety Training");
  await expect(expired).toContainText("No renewal planned");
  await expect(
    expired.getByRole("button", { name: "Plan renewal" }),
  ).toBeVisible();
  const missing = actionCard(page, "Incident Reporting");
  await expect(missing).toContainText("The competency is missing");
  await expect(
    missing.getByRole("button", { name: "Add competency information" }),
  ).toBeVisible();
});

test("employee overview links to the qualifications page", async ({ page }) => {
  await page.goto("/employee/overview");
  // The URL checks ignore case: the overview currently links to
  // /employee/Qualifications, which works because routes are case-insensitive.
  await page.getByRole("button", { name: "View All" }).click();
  await expect(page).toHaveURL(/\/employee\/qualifications$/i);
  await expect(
    page.getByRole("heading", { name: "Employee Qualifications" }),
  ).toBeVisible();

  // A qualification row opens that qualification on the qualifications page.
  await page.goto("/employee/overview");
  await qualificationRow(page, "Warehouse Operator").click();
  await expect(page).toHaveURL(/\/employee\/qualifications\/\d+$/i);
  await expect(
    page.getByRole("heading", { name: "Employee Qualifications" }),
  ).toBeVisible();
});

test("employee can add a missing competency from the overview", async ({
  page,
}) => {
  await page.goto("/employee/overview");
  await actionCard(page, "Incident Reporting")
    .getByRole("button", { name: "Add competency information" })
    .click();

  const dialog = page.getByRole("dialog");
  await expect(
    dialog.getByRole("heading", { name: "Incident Reporting" }),
  ).toBeVisible();
  await dialog
    .getByLabel("Issue date", { exact: true })
    .fill(isoDateFromToday(-30));
  await dialog.getByRole("button", { name: "Add competency" }).click();
  await expect(dialog.getByText("Valid", { exact: true })).toBeVisible();
  await dialog.getByRole("button", { name: "Close" }).click();
  await expect(dialog).toBeHidden();

  // The overview updates: the competency no longer needs action,
  // and the qualification that needed it is now complete.
  await expect(actionCard(page, "Incident Reporting")).toHaveCount(0);
  await expectSummary(page, { "Invalid or missing": 1, "Require action": 1 });
  await expectQualification(page, "Logistics Coordinator", {
    status: "Qualified",
    requirements: "2/2",
  });

  await page.reload();
  await expect(actionCard(page, "Incident Reporting")).toHaveCount(0);
});

test("employee can plan a renewal from the overview", async ({ page }) => {
  await page.goto("/employee/overview");
  await actionCard(page, "Electrical Safety Training")
    .getByRole("button", { name: "Plan renewal" })
    .click();

  const dialog = page.getByRole("dialog");
  await dialog.getByLabel("Planned renewal date").fill(isoDateFromToday(14));
  await dialog.getByRole("button", { name: "Save plan" }).click();
  await expect(dialog.getByText("Planned", { exact: true })).toBeVisible();
  await dialog.getByRole("button", { name: "Close" }).click();
  await expect(dialog).toBeHidden();

  // A competency with a planned renewal no longer needs action.
  await expect(actionCard(page, "Electrical Safety Training")).toHaveCount(0);
  await expectSummary(page, { "Require action": 1, "Planned renewals": 2 });

  await page.reload();
  await expect(actionCard(page, "Electrical Safety Training")).toHaveCount(0);
  await expectSummary(page, { "Require action": 1, "Planned renewals": 2 });
});
