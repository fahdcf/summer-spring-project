import { test, expect } from '@playwright/test';
import { setupClerkTestingToken } from '@clerk/testing/playwright';
import { ensureSupplierOnboarded } from './helpers';
import { ensureEstablishmentOnboarded } from './helpers';

// ==========================================
// Route Protection Guards
// ==========================================

test('supplier blocked on /establishment/* routes', async ({ page }) => {
  await setupClerkTestingToken({ page });

  await page.goto('/en/auth/sign-in');
  await page.getByRole('textbox', { name: 'Email address' }).fill(process.env.PLAYWRIGHT_TEST_SUPPLIER_EMAIL!);
  await page.getByRole('button', { name: 'Continue' }).click();
  await page.getByRole('textbox', { name: 'Password' }).fill(process.env.PLAYWRIGHT_TEST_PASSWORD!);
  await page.getByRole('button', { name: 'Continue' }).click();
  
  await page.locator('input[name="code"], input[autocomplete="one-time-code"]').fill('424242');
  await ensureSupplierOnboarded(page);

  await page.goto('/en/establishment/dashboard');
  await expect(page).toHaveURL('/en/supplier/dashboard');
});

test('supplier blocked on /establishment/marketplace routes', async ({ page }) => {
  await setupClerkTestingToken({ page });

  await page.goto('/en/auth/sign-in');
  await page.getByRole('textbox', { name: 'Email address' }).fill(process.env.PLAYWRIGHT_TEST_SUPPLIER_EMAIL!);
  await page.getByRole('button', { name: 'Continue' }).click();
  await page.getByRole('textbox', { name: 'Password' }).fill(process.env.PLAYWRIGHT_TEST_PASSWORD!);
  await page.getByRole('button', { name: 'Continue' }).click();

  await page.locator('input[name="code"], input[autocomplete="one-time-code"]').fill('424242');
  await ensureSupplierOnboarded(page);

  await page.goto('/en/establishment/marketplace');
  await expect(page).toHaveURL('/en/supplier/dashboard');
});

test('establishment blocked on /supplier/* routes', async ({ page }) => {
  await setupClerkTestingToken({ page });

  await page.goto('/en/auth/sign-in');
  await page.getByRole('textbox', { name: 'Email address' }).fill(process.env.PLAYWRIGHT_TEST_ESTABLISHMENT_EMAIL!);
  await page.getByRole('button', { name: 'Continue' }).click();
  await page.getByRole('textbox', { name: 'Password' }).fill(process.env.PLAYWRIGHT_TEST_PASSWORD!);
  await page.getByRole('button', { name: 'Continue' }).click();

  await page.locator('input[name="code"], input[autocomplete="one-time-code"]').fill('424242');
  await ensureEstablishmentOnboarded(page);

  await page.goto('/en/supplier/dashboard');
  await expect(page).toHaveURL('/en/establishment/dashboard');
});


test('Double onboarding 4 erreur', async ({ page }) => {
  await setupClerkTestingToken({ page });

  await page.goto('/en/auth/sign-in');
  await page.getByRole('textbox', { name: 'Email address' }).fill(process.env.PLAYWRIGHT_TEST_SUPPLIER_EMAIL!);
  await page.getByRole('button', { name: 'Continue' }).click();
  await page.getByRole('textbox', { name: 'Password' }).fill(process.env.PLAYWRIGHT_TEST_PASSWORD!);
  await page.getByRole('button', { name: 'Continue' }).click();
  
  await page.locator('input[name="code"], input[autocomplete="one-time-code"]').fill('424242');
  await ensureSupplierOnboarded(page);

  await page.goto('/en/onboarding/supplier');
  await expect(page).toHaveURL('/en/supplier/dashboard');
});
