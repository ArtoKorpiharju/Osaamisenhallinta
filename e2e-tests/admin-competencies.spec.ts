import { test, expect, type Page } from "@playwright/test";

import { deleteCompetenciesNamed, namePrefix, uniqueName } from "./support/api";

// Remove anything this test created, even if it failed halfway.
test.afterEach(async ({ request }, testInfo) => {
  await deleteCompetenciesNamed(
    request,
    namePrefix("E2E competency", testInfo),
  );
});

// The table row whose competency name is exactly `name`.
function competencyRow(page: Page, name: string) {
  return page
    .getByRole("row")
    .filter({ has: page.getByText(name, { exact: true }) });
}

async function searchCompetencies(page: Page, text: string) {
  await page.getByRole("textbox", { name: "Search competencies" }).fill(text);
}

test("admin can add, edit and delete a competency", async ({
  page,
}, testInfo) => {
  const name = uniqueName("E2E competency", testInfo);
  const editedName = `${name} edited`;

  await page.goto("/admin/competencies");

  // Add a skill that is valid for 6 months.
  await page.getByRole("button", { name: "Add new competency" }).click();
  const addDialog = page.getByRole("dialog", { name: "Add competency" });
  await addDialog.getByRole("textbox", { name: "Name" }).fill(name);
  await addDialog.getByRole("combobox", { name: "Type" }).click();
  await page.getByRole("option", { name: "Skill" }).click();
  await addDialog
    .getByRole("spinbutton", { name: "Validity in months" })
    .fill("6");
  await addDialog.getByRole("button", { name: "Add competency" }).click();
  await expect(addDialog).toBeHidden();

  // It was saved: it is still listed after reloading the page.
  await page.reload();
  await searchCompetencies(page, name);
  await expect(competencyRow(page, name)).toContainText("Skill");
  await expect(competencyRow(page, name)).toContainText("6 months");

  // Rename it and make it non-expiring.
  await competencyRow(page, name).getByText(name, { exact: true }).click();
  const editDialog = page.getByRole("dialog", { name: "Edit competency" });
  const nameField = editDialog.getByRole("textbox", { name: "Name" });
  await expect(nameField).toHaveValue(name);
  await nameField.fill(editedName);
  await editDialog.getByRole("checkbox", { name: "Does not expire" }).check();
  await editDialog.getByRole("button", { name: "Save changes" }).click();
  await expect(editDialog).toBeHidden();

  await page.reload();
  await searchCompetencies(page, name);
  await expect(competencyRow(page, name)).toHaveCount(0);
  await expect(competencyRow(page, editedName)).toContainText(
    "Does not expire",
  );

  // Delete it.
  await page
    .getByRole("button", { name: `Delete ${editedName}`, exact: true })
    .click();
  const deleteDialog = page.getByRole("dialog", { name: "Delete competency?" });
  await expect(deleteDialog).toContainText(editedName);
  await deleteDialog
    .getByRole("button", { name: "Delete", exact: true })
    .click();
  await expect(deleteDialog).toBeHidden();
  await expect(competencyRow(page, editedName)).toHaveCount(0);

  await page.reload();
  await searchCompetencies(page, name);
  await expect(page.getByText("0 competencies")).toBeVisible();
});

test("a competency that a qualification requires cannot be deleted", async ({
  page,
}) => {
  // Warehouse Operator requires the Forklift License (seed data).
  await page.goto("/admin/competencies");
  await searchCompetencies(page, "Forklift License");

  await page
    .getByRole("button", { name: "Delete Forklift License", exact: true })
    .click();
  const dialog = page.getByRole("dialog", { name: "Delete competency?" });
  await dialog.getByRole("button", { name: "Delete", exact: true }).click();

  await expect(dialog).toContainText(
    "This competency is used by a qualification and cannot be deleted.",
  );
  await dialog.getByRole("button", { name: "Cancel" }).click();
  await expect(dialog).toBeHidden();

  await page.reload();
  await searchCompetencies(page, "Forklift License");
  await expect(competencyRow(page, "Forklift License")).toBeVisible();
});
