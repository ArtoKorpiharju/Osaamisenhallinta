import { test, expect } from "@playwright/test";

test("supervisor overview shows stats and upcoming expirations", async ({
  page,
}) => {
  await page.goto("/supervisor/overview");

  await expect(
    page.getByRole("heading", { name: "Supervisor Overview" }),
  ).toBeVisible();
  for (const title of [
    "Invalid or missing",
    "Expiring soon",
    "Require action",
    "Planned renewals",
  ]) {
    await expect(page.getByText(title, { exact: true }).first()).toBeVisible();
  }
  await expect(page.getByText("Mika Niemi").first()).toBeVisible();
});
