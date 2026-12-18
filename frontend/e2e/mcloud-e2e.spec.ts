import { test, expect } from '@playwright/test';

/**
 * End-to-End Acceptance Journey (Section 10):
 * Website -> Registration -> Portal Home -> CAD Upload -> Requirements -> RFQ ->
 * Sales Quote -> Final DFM -> Order -> Activation -> PM PUP -> CRM -> Reorder.
 *
 * Requires running PostgreSQL, Spring Boot backend (:8080), and Vite frontend (:5173).
 */
test.describe('MCLOUD Tooling + Production OS E2E', () => {
  test('Public Website & Registration to Customer PUP Portal Home', async ({ page }) => {
    await page.goto('/');
    await expect(page.getByText('From CAD Intake to Production Tooling')).toBeVisible();

    await page.getByRole('link', { name: 'Services' }).click();
    await expect(page.getByText('Manufacturing Services & Product Lines')).toBeVisible();

    await page.getByRole('link', { name: 'Register Now' }).click();
    const uniqueEmail = `e2e_${Date.now()}@acmemed.com`;
    await page.locator('input[name="firstName"]').fill('Alice');
    await page.locator('input[name="lastName"]').fill('Smith');
    await page.locator('input[name="email"]').fill(uniqueEmail);
    await page.locator('input[name="phone"]').fill('+1 404 555 0100');
    await page.locator('input[name="company"]').fill('Acme Medical E2E');
    await page.locator('input[name="state"]').fill('GA');
    await page.locator('input[name="password"]').fill('StrongPass123!');
    await page.getByRole('button', { name: /Create Account/i }).click();

    await expect(page).toHaveURL(/\/customer\/home/);
    await expect(page.getByText('Program Basics')).toBeVisible();
  });
});
