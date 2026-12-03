import { test, expect } from '@playwright/test';
import { setupClerkTestingToken } from '@clerk/testing/playwright';

// =========================================================================
// S1-038 — QA — parcours auth complet + demo sprint
// =========================================================================

test('SignUp fournisseur -> onboarding -> dashboard supplier', async ({ page }) => {
  await setupClerkTestingToken({ page });
  const uniqueEmail = `supplier${Date.now()}+clerk_test@example.com`;

  // 1. Sign up a fresh guest supplier account
  await page.goto('/en/auth/sign-up');
  await page.locator('input[name="emailAddress"]').fill(uniqueEmail);
  await page.locator('input[name="password"]').fill(process.env.PLAYWRIGHT_TEST_PASSWORD!);
  await page.getByRole('button', { name: 'Continue' }).click();
  await page.locator('input[name="code"], input[autocomplete="one-time-code"]').fill('424242');

  // Wait for Clerk's client SDK to set the session cookie
  await page.waitForFunction(() => document.cookie.includes('__session'), { timeout: 10000 });

  // 2. Access onboarding and submit
  await page.goto('/en/onboarding/supplier');

  // Reload to hydrate Clerk React components with the fresh session
  await page.reload({ waitUntil: 'networkidle' });

  // Fill in the form
  await page.getByRole('textbox', { name: 'Organization name' }).fill('TestSupplier');

  await page.getByRole('textbox', { name: 'ICE' }).fill('001234567890');

  await page.getByRole('textbox', { name: 'Phone' }).fill('600000000');

  await page.getByRole('textbox', { name: 'First name' }).fill('Test');

  await page.getByRole('textbox', { name: 'Last name', exact: true }).fill('Supplier');

  await page.getByRole('button', { name: 'Create supplier workspace' }).click();

  // Wait up to 15 seconds (15000ms) or 30 seconds (30000ms) for the redirect
  await expect(page).toHaveURL("/en/supplier/dashboard", { timeout: 15000 });

  // 4. Delete the account to clean up
  await page.getByRole('button', { name: 'Open user menu' }).click();
  await page.getByRole('button', { name: 'Manage account' }).click();
  await page.getByRole('button', { name: 'Security' }).click();
  await page.getByRole('button', { name: 'Delete account' }).click();
  await page.getByRole('textbox', { name: 'Type "Delete account" below' }).fill('Delete account');
  await page.getByRole('button', { name: 'Delete account' }).click();
  await expect(page).toHaveURL(/.*\/en$/);
});

test('SignUp etablissement -> onboarding -> dashboard establishment', async ({ page }) => {
  await setupClerkTestingToken({ page });
  const uniqueEmail = `establishment${Date.now()}+clerk_test@example.com`;

  // 1. Sign up a fresh guest establishment account
  await page.goto('/en/auth/sign-up');
  await page.locator('input[name="emailAddress"]').fill(uniqueEmail);
  await page.locator('input[name="password"]').fill(process.env.PLAYWRIGHT_TEST_PASSWORD!);
  await page.getByRole('button', { name: 'Continue' }).click();
  await page.locator('input[name="code"], input[autocomplete="one-time-code"]').fill('424242');

  // Wait for Clerk's client SDK to set the session cookie
  await page.waitForFunction(() => document.cookie.includes('__session'), { timeout: 10000 });

  // 2. Access onboarding and submit
  await page.goto('/en/onboarding/establishment');

  // Reload to hydrate Clerk React components with the fresh session
  await page.reload({ waitUntil: 'networkidle' });

  // Fill in the form
  await page.getByRole('textbox', { name: 'Organization name' }).fill('TestEstablishment');

  await page.getByRole('textbox', { name: 'Phone' }).fill('600000000');

  await page.getByRole('textbox', { name: 'ICE' }).fill('001234567890');

  await page.getByRole('textbox', { name: 'First name' }).fill('Test');

  await page.getByRole('textbox', { name: 'Last name', exact: true }).fill('Establishment');

  await page.getByRole('button', { name: 'Create establishment workspace' }).click();

  // 3. Lands on the dashboard
  await expect(page).toHaveURL("/en/establishment/dashboard", { timeout: 15000 });

  // 4. Delete the account to clean up
  await page.getByRole('button', { name: 'Open user menu' }).click();
  await page.getByRole('button', { name: 'Manage account' }).click();
  await page.getByRole('button', { name: 'Security' }).click();
  await page.getByRole('button', { name: 'Delete account' }).click();
  await page.getByRole('textbox', { name: 'Type "Delete account" below' }).fill('Delete account');
  await page.getByRole('button', { name: 'Delete account' }).click();
  await expect(page).toHaveURL(/.*\/en$/);
});