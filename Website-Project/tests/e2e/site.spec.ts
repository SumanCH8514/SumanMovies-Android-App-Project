import { expect, test } from "@playwright/test";

const routes = [
  "/",
  "/features",
  "/downloads",
  "/screenshots",
  "/changelog",
  "/installation",
  "/faq",
  "/about",
  "/support",
  "/privacy-policy",
  "/terms",
  "/disclaimer",
];

test.describe("SumanMovies website verification", () => {
  for (const route of routes) {
    test(`renders ${route} without horizontal overflow`, async ({ page }) => {
      await page.goto(route);
      await expect(page.locator("h1").first()).toBeVisible();
      const hasOverflow = await page.evaluate(
        () => document.documentElement.scrollWidth > window.innerWidth
      );
      expect(hasOverflow).toBe(false);
    });
  }

  test("switches theme between light and dark modes", async ({ page }) => {
    await page.goto("/");
    const darkBtn = page.getByRole("button", { name: "Dark mode" }).first();
    await darkBtn.click();
    await expect(page.locator("html")).toHaveClass(/dark/);

    const lightBtn = page.getByRole("button", { name: "Light mode" }).first();
    await lightBtn.click();
    await expect(page.locator("html")).not.toHaveClass(/dark/);
  });

  test("FAQ accordion expands and collapses", async ({ page }) => {
    await page.goto("/faq");
    const firstQuestion = page.getByRole("button", { name: /What is SumanMovies/i });
    await expect(firstQuestion).toHaveAttribute("aria-expanded", "true");
    await firstQuestion.click();
    await expect(firstQuestion).toHaveAttribute("aria-expanded", "false");
  });
});
