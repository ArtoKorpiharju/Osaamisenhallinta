import { test, expect, type Page } from "@playwright/test";

import { getSeedUserId, restoreEmployeeQualification } from "./support/api";

// In the seed data John Employee has Safety Officer assigned,
// but it is neither a favourite nor critical, so it is not shown on the overview.
const QUALIFICATION = "Safety Officer";

// Put the qualification back to the seed state, even if a test failed halfway.
test.afterEach(async ({ request }) => {
  const employeeId = await getSeedUserId(request, "EMPLOYEE");
  await restoreEmployeeQualification(request, employeeId, QUALIFICATION, {
    favourite: false,
    critical: false,
  });
});

function myQualificationRow(page: Page, name: string) {
  return page
    .getByRole("table", { name: "My qualifications" })
    .getByRole("row")
    .filter({ hasText: name });
}

test("employee can pin a qualification to the overview and unpin it", async ({
  page,
}) => {
  const overviewQualifications = page.getByRole("region", {
    name: "My Qualifications",
  });

  await page.goto("/employee/overview");
  await expect(overviewQualifications).toContainText("Warehouse Operator");
  await expect(overviewQualifications).not.toContainText(QUALIFICATION);

  await page.goto("/employee/qualifications");
  await page
    .getByRole("button", { name: `Add ${QUALIFICATION} to Overview` })
    .click();
  await expect(
    page.getByRole("button", { name: `Remove ${QUALIFICATION} from Overview` }),
  ).toBeVisible();

  await page.goto("/employee/overview");
  await expect(overviewQualifications).toContainText(QUALIFICATION);

  await page.goto("/employee/qualifications");
  await page
    .getByRole("button", { name: `Remove ${QUALIFICATION} from Overview` })
    .click();
  await expect(
    page.getByRole("button", { name: `Add ${QUALIFICATION} to Overview` }),
  ).toBeVisible();

  await page.goto("/employee/overview");
  await expect(overviewQualifications).toContainText("Warehouse Operator");
  await expect(overviewQualifications).not.toContainText(QUALIFICATION);
});

test("employee can remove a qualification and add it back", async ({
  page,
}) => {
  await page.goto("/employee/qualifications");

  await myQualificationRow(page, QUALIFICATION)
    .getByRole("button", { name: `Remove ${QUALIFICATION}`, exact: true })
    .click();
  const dialog = page.getByRole("dialog");
  await expect(dialog).toContainText("Remove Qualification?");
  await dialog.getByRole("button", { name: "Remove", exact: true }).click();
  await expect(myQualificationRow(page, QUALIFICATION)).toHaveCount(0);

  await page.reload();
  await expect(myQualificationRow(page, QUALIFICATION)).toHaveCount(0);

  // Add it back from the catalogue.
  await page
    .getByRole("textbox", { name: "Search qualifications" })
    .fill(QUALIFICATION);
  const exploreRow = page
    .getByRole("table", { name: "Explore qualifications" })
    .getByRole("row")
    .filter({ hasText: QUALIFICATION });
  await exploreRow.getByRole("button", { name: "Add", exact: true }).click();
  await expect(
    exploreRow.getByRole("button", { name: "Added", exact: true }),
  ).toBeDisabled();
  await expect(myQualificationRow(page, QUALIFICATION)).toBeVisible();

  await page.reload();
  await expect(myQualificationRow(page, QUALIFICATION)).toBeVisible();
});
