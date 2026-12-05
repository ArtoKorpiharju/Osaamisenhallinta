import { test, expect, type Page } from "@playwright/test";

import {
  deleteRenewalPlan,
  getSeedUserId,
  removeEmployeeCompetency,
} from "./support/api";
import { displayDate, isoDateFromToday } from "./support/dates";

// Seed data for John Employee (the employee role's user):
// - Incident Reporting is missing, so Logistics Coordinator is invalid (1/2).
// - Electrical Safety Training has expired and has no renewal plan.
const MISSING_COMPETENCY = "Incident Reporting";
const EXPIRED_COMPETENCY = "Electrical Safety Training";

// Put John's competencies back to the seed state, even if a test failed halfway.
test.afterEach(async ({ request }) => {
  const employeeId = await getSeedUserId(request, "EMPLOYEE");
  await removeEmployeeCompetency(request, employeeId, MISSING_COMPETENCY);
  await deleteRenewalPlan(request, employeeId, EXPIRED_COMPETENCY);
});

function myCompetencyRow(page: Page, name: string) {
  return page
    .getByRole("table", { name: "My competencies" })
    .getByRole("row")
    .filter({ hasText: name });
}

function exploreRow(page: Page, name: string) {
  return page
    .getByRole("table", { name: "Explore competencies" })
    .getByRole("row")
    .filter({ hasText: name });
}

test("employee can add a missing competency and remove it", async ({
  page,
}) => {
  const actionRequired = page.getByRole("region", { name: "Action required" });
  await page.goto("/employee/overview");
  await expect(actionRequired).toContainText(MISSING_COMPETENCY);

  // Add the competency from the catalogue with an issue date a month ago.
  await page.goto("/employee/competencies");
  await page
    .getByRole("textbox", { name: "Search competencies", exact: true })
    .fill(MISSING_COMPETENCY);
  await exploreRow(page, MISSING_COMPETENCY)
    .getByRole("button", { name: "Add", exact: true })
    .click();
  const dialog = page.getByRole("dialog");
  await dialog
    .getByLabel("Issue date", { exact: true })
    .fill(isoDateFromToday(-30));
  await dialog.getByRole("button", { name: "Add competency" }).click();
  await expect(dialog).toBeHidden();

  await expect(
    myCompetencyRow(page, MISSING_COMPETENCY).getByText("Valid", {
      exact: true,
    }),
  ).toBeVisible();
  await expect(
    exploreRow(page, MISSING_COMPETENCY).getByRole("button", {
      name: "Added",
      exact: true,
    }),
  ).toBeDisabled();

  // The qualification that needed it is now complete...
  await page.goto("/employee/qualifications");
  const logistics = page
    .getByRole("table", { name: "My qualifications" })
    .getByRole("row")
    .filter({ hasText: "Logistics Coordinator" });
  await expect(logistics.getByText("Qualified", { exact: true })).toBeVisible();
  await expect(logistics).toContainText("2/2");

  // ...and the competency no longer needs action.
  await page.goto("/employee/overview");
  await expect(actionRequired).not.toContainText(MISSING_COMPETENCY);

  // Remove it again.
  await page.goto("/employee/competencies");
  await myCompetencyRow(page, MISSING_COMPETENCY)
    .getByRole("button", { name: `Remove ${MISSING_COMPETENCY}` })
    .click();
  const removeDialog = page.getByRole("dialog");
  await expect(removeDialog).toContainText("Remove Competency?");
  await removeDialog
    .getByRole("button", { name: "Remove", exact: true })
    .click();
  await expect(myCompetencyRow(page, MISSING_COMPETENCY)).toHaveCount(0);

  await page.reload();
  await expect(myCompetencyRow(page, MISSING_COMPETENCY)).toHaveCount(0);
  await page
    .getByRole("textbox", { name: "Search competencies", exact: true })
    .fill(MISSING_COMPETENCY);
  await expect(
    exploreRow(page, MISSING_COMPETENCY).getByRole("button", {
      name: "Add",
      exact: true,
    }),
  ).toBeEnabled();
});

test("employee can plan a renewal for an expired competency", async ({
  page,
}) => {
  const renewalDate = isoDateFromToday(14);
  const actionRequired = page.getByRole("region", { name: "Action required" });

  // The overview asks the employee to plan a renewal for the expired competency.
  await page.goto("/employee/overview");
  await expect(actionRequired).toContainText(EXPIRED_COMPETENCY);
  await expect(actionRequired).toContainText("No renewal planned");

  await page.goto("/employee/competencies");
  await myCompetencyRow(page, EXPIRED_COMPETENCY)
    .getByText(EXPIRED_COMPETENCY, { exact: true })
    .click();

  const dialog = page.getByRole("dialog");
  await expect(
    dialog.getByRole("heading", { name: EXPIRED_COMPETENCY }),
  ).toBeVisible();
  await dialog.getByLabel("Planned renewal date").fill(renewalDate);
  await dialog
    .getByRole("textbox", { name: "Comment (optional)" })
    .fill("Planned by an e2e test");
  await dialog.getByRole("button", { name: "Save plan" }).click();
  await expect(dialog.getByText("Planned", { exact: true })).toBeVisible();
  await dialog.getByRole("button", { name: "Close" }).click();

  // The plan was saved: the table shows the planned date after a reload,
  // and the overview no longer asks for action on this competency.
  await page.reload();
  await expect(myCompetencyRow(page, EXPIRED_COMPETENCY)).toContainText(
    displayDate(renewalDate),
  );
  await page.goto("/employee/overview");
  await expect(actionRequired).toContainText(MISSING_COMPETENCY);
  await expect(actionRequired).not.toContainText(EXPIRED_COMPETENCY);
});
