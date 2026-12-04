import { test, expect, type Page } from "@playwright/test";

import { deleteRenewalPlan, getUnitEmployeeId } from "./support/api";
import { displayDate, isoDateFromToday } from "./support/dates";
import { expectSummary } from "./support/overview";

// The overview of Jane Supervisor's unit (Warehouse) with the seed data.
// It lists the competencies of the unit's critical qualifications that are
// invalid, expiring soon or missing. The numbers assume the database was
// seeded today, as in CI. Locally, reset it with `docker compose down -v`
// if the numbers have drifted.

// Put Mika's renewal plans back to the seed state, even if a test failed halfway.
test.afterEach(async ({ request }) => {
  const mikaId = await getUnitEmployeeId(request, "Mika Niemi");
  await deleteRenewalPlan(request, mikaId, "Fire Safety Training");
});

function competencyTable(page: Page) {
  return page.getByRole("region", {
    name: "Invalid, soon-expiring, or missing competencies",
  });
}

function competencyRow(page: Page, employee: string, competency: string) {
  return competencyTable(page)
    .getByRole("row")
    .filter({ hasText: employee })
    .filter({ hasText: competency });
}

// The renewal plan cell shows "Not planned" or the planned date.
function renewalCell(page: Page, employee: string, competency: string) {
  return competencyRow(page, employee, competency).getByRole("gridcell").last();
}

const PLANNED_DATE = /^\d{2}\.\d{2}\.\d{4}$/;

test("supervisor overview shows the unit's competencies that need attention", async ({
  page,
}) => {
  await page.goto("/supervisor/overview");
  await expect(
    page.getByRole("heading", { name: "Supervisor Overview" }),
  ).toBeVisible();

  await expectSummary(page, {
    "Invalid or missing": 2,
    "Expiring soon": 3,
    "Require action": 3,
    "Planned renewals": 2,
  });

  // A header row and five competencies.
  await expect(competencyTable(page).getByRole("row")).toHaveCount(6);
  await expect(
    competencyRow(page, "John Employee", "Incident Reporting"),
  ).toContainText("Not completed");
  await expect(
    renewalCell(page, "John Employee", "Incident Reporting"),
  ).toHaveText("Not planned");
  await expect(
    renewalCell(page, "Mika Niemi", "Fire Safety Training"),
  ).toHaveText("Not planned");
  await expect(
    renewalCell(page, "Anna Korhonen", "Fire Safety Training"),
  ).toHaveText("Not planned");
  await expect(
    renewalCell(page, "John Employee", "Fire Safety Training"),
  ).toHaveText(PLANNED_DATE);
  await expect(renewalCell(page, "Mika Niemi", "Forklift License")).toHaveText(
    PLANNED_DATE,
  );

  // John's expired Electrical Safety Training is left out:
  // it belongs to Maintenance Technician, which is not critical for him.
  await expect(competencyTable(page)).not.toContainText(
    "Electrical Safety Training",
  );
});

test("supervisor can plan a renewal from the overview", async ({ page }) => {
  const renewalDate = isoDateFromToday(14);

  await page.goto("/supervisor/overview");
  await competencyRow(page, "Mika Niemi", "Fire Safety Training").click();

  // The row opens Mika's dialog with the competency's details on top.
  const details = page.getByRole("dialog").filter({
    has: page.getByRole("heading", { name: "Fire Safety Training", level: 1 }),
  });
  await details.getByLabel("Planned renewal date").fill(renewalDate);
  await details.getByRole("button", { name: "Save change" }).click();
  await expect(details.getByText("Planned", { exact: true })).toBeVisible();
  await details.getByRole("button", { name: "Close" }).click();

  // Mika's competency list shows the plan.
  const employeeDialog = page.getByRole("dialog", { name: "Mika Niemi" });
  await expect(
    employeeDialog
      .getByRole("table", { name: "My competencies" })
      .getByRole("row")
      .filter({ hasText: "Fire Safety Training" }),
  ).toContainText(displayDate(renewalDate));
  await employeeDialog.getByRole("button", { name: "Close" }).click();
  await expect(employeeDialog).toBeHidden();

  // The overview reloads when the dialog closes.
  await expect(
    renewalCell(page, "Mika Niemi", "Fire Safety Training"),
  ).toHaveText(displayDate(renewalDate));
  await expectSummary(page, { "Require action": 2, "Planned renewals": 3 });

  await page.reload();
  await expect(
    renewalCell(page, "Mika Niemi", "Fire Safety Training"),
  ).toHaveText(displayDate(renewalDate));
});
