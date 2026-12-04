import { test, expect } from "@playwright/test";

test("user can switch the language to Finnish", async ({ page }) => {
  await page.goto("/employee/overview");
  await expect(
    page.getByRole("heading", { name: "Employee Overview" }),
  ).toBeVisible();

  await page.getByRole("button", { name: "EN", exact: true }).click();
  await page.getByRole("menuitem", { name: "Finnish" }).click();

  await expect(
    page.getByRole("heading", { name: "Työntekijän yleisnäkymä" }),
  ).toBeVisible();
  await expect(
    page.getByRole("button", { name: "FI", exact: true }),
  ).toBeVisible();

  // The choice is remembered after a reload.
  await page.reload();
  await expect(
    page.getByRole("heading", { name: "Työntekijän yleisnäkymä" }),
  ).toBeVisible();
});
