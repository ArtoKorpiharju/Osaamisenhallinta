import { test, expect, type Page } from "@playwright/test";

import {
  deleteQualificationsNamed,
  namePrefix,
  uniqueName,
} from "./support/api";

const LABEL = "E2E qualification";

// Remove anything this test created, even if it failed halfway.
test.afterEach(async ({ request }, testInfo) => {
  await deleteQualificationsNamed(request, namePrefix(LABEL, testInfo));
});

// The table row whose qualification name is exactly `name`.
function qualificationRow(page: Page, name: string) {
  return page
    .getByRole("row")
    .filter({ has: page.getByText(name, { exact: true }) });
}

async function addRequiredCompetency(page: Page, search: string, name: string) {
  await page
    .getByRole("combobox", { name: "Add required competence" })
    .fill(search);
  await page.getByRole("option", { name, exact: true }).click();
  await expect(
    page.getByRole("button", { name: `Remove ${name}`, exact: true }),
  ).toBeVisible();
}

test("admin can add a qualification with required competencies and delete it", async ({
  page,
}, testInfo) => {
  const name = uniqueName(LABEL, testInfo);

  await page.goto("/admin/qualifications");
  await page.getByRole("link", { name: "Add new qualification" }).click();
  await expect(page).toHaveURL("/admin/qualifications/new");

  await page.getByRole("textbox", { name: "Name" }).fill(name);
  await addRequiredCompetency(page, "Fork", "Forklift License");
  await addRequiredCompetency(page, "First Aid Cert", "First Aid Certificate");
  await page.getByRole("button", { name: "Add qualification" }).click();

  // Saving returns to the list, which shows the new qualification
  // with its two required competencies.
  await expect(page).toHaveURL("/admin/qualifications");
  await page
    .getByRole("searchbox", { name: "Search qualifications" })
    .fill(name);
  await expect(qualificationRow(page, name)).toContainText("2");

  // The edit page shows the saved requirements.
  await qualificationRow(page, name).getByText(name, { exact: true }).click();
  await expect(page).toHaveURL(/\/admin\/qualifications\/\d+\/edit$/);
  await expect(page.getByRole("textbox", { name: "Name" })).toHaveValue(name);
  for (const competency of ["Forklift License", "First Aid Certificate"]) {
    await expect(
      page.getByRole("button", { name: `Remove ${competency}`, exact: true }),
    ).toBeVisible();
  }

  // Delete it from the list.
  await page.getByRole("link", { name: "Back to Qualifications" }).click();
  await page
    .getByRole("searchbox", { name: "Search qualifications" })
    .fill(name);
  await page
    .getByRole("button", { name: `Delete ${name}`, exact: true })
    .click();
  const dialog = page.getByRole("dialog");
  await expect(dialog).toContainText(name);
  await dialog.getByRole("button", { name: "Yes" }).click();
  await expect(dialog).toBeHidden();
  await expect(qualificationRow(page, name)).toHaveCount(0);

  await page.reload();
  await page
    .getByRole("searchbox", { name: "Search qualifications" })
    .fill(name);
  await expect(qualificationRow(page, name)).toHaveCount(0);
});

test("a qualification name that already exists is rejected", async ({
  page,
}) => {
  await page.goto("/admin/qualifications/new");

  await page.getByRole("textbox", { name: "Name" }).fill("Warehouse Operator");
  await addRequiredCompetency(page, "Fork", "Forklift License");
  await page.getByRole("button", { name: "Add qualification" }).click();

  await expect(
    page.getByText("A qualification with this name already exists."),
  ).toBeVisible();
  await expect(page).toHaveURL("/admin/qualifications/new");
});
