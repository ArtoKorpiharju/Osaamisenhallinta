import { expect, type Page } from "@playwright/test";

// Helpers for the summary cards at the top of the employee and supervisor overviews.

// The summary card with the given title, e.g. "Expiring soon".
export function summaryCard(page: Page, title: string) {
  return page.getByRole("article").filter({
    has: page.getByRole("heading", { name: title, exact: true, level: 3 }),
  });
}

// Checks the number each summary card shows, e.g. { Invalid: 2, "Expiring soon": 1 }.
export async function expectSummary(
  page: Page,
  values: Record<string, number>,
): Promise<void> {
  for (const [title, value] of Object.entries(values)) {
    await expect(
      summaryCard(page, title).getByText(String(value), { exact: true }),
      `"${title}" card`,
    ).toBeVisible();
  }
}
