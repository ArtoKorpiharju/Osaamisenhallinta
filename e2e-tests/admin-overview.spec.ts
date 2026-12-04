import { test, expect, type Page } from "@playwright/test";

import {
  createCompetency,
  deleteCompetenciesNamed,
  namePrefix,
  uniqueName,
} from "./support/api";

const LABEL = "E2E overview competency";

// Remove anything this test created, even if it failed halfway.
test.afterEach(async ({ request }, testInfo) => {
  await deleteCompetenciesNamed(request, namePrefix(LABEL, testInfo));
});

// Checks the number each total card shows, e.g. { "Total skills": 1 }.
async function expectTotals(page: Page, totals: Record<string, number>) {
  for (const [card, total] of Object.entries(totals)) {
    await expect(
      page
        .getByRole("group", { name: card })
        .getByText(String(total), { exact: true }),
      `"${card}" card`,
    ).toBeVisible();
  }
}

test("admin overview shows the totals of the catalogue", async ({ page }) => {
  await page.goto("/admin/overview");

  await expect(
    page.getByRole("heading", { name: "Admin Center" }),
  ).toBeVisible();
  // Totals in the seed data. Competencies of the type "Other" have no card.
  await expectTotals(page, {
    "Total certificates": 2,
    "Total skills": 1,
    "Total trainings": 4,
    "Total licenses": 1,
    "Total qualifications": 5,
  });
});

test("admin overview totals follow changes to the catalogue", async ({
  page,
  request,
}, testInfo) => {
  await createCompetency(request, {
    name: uniqueName(LABEL, testInfo),
    type: "LICENSE",
    validityMonths: 12,
  });

  await page.goto("/admin/overview");
  await expectTotals(page, {
    "Total licenses": 2,
    "Total certificates": 2,
    "Total skills": 1,
    "Total trainings": 4,
  });

  await deleteCompetenciesNamed(request, namePrefix(LABEL, testInfo));
  await page.reload();
  await expectTotals(page, { "Total licenses": 1 });
});

test("admin overview quick actions open the add forms", async ({ page }) => {
  await page.goto("/admin/overview");

  await page.getByRole("button", { name: "Add competence" }).click();
  await expect(page).toHaveURL("/admin/competencies");
  await expect(
    page.getByRole("dialog", { name: "Add competency" }),
  ).toBeVisible();

  await page.goto("/admin/overview");
  await page.getByRole("button", { name: "Add qualification" }).click();
  await expect(page).toHaveURL("/admin/qualifications/new");
  await expect(
    page.getByRole("heading", { name: "Add qualification" }),
  ).toBeVisible();
});
