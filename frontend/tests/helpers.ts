import { Page, expect } from '@playwright/test';

export async function ensureSupplierOnboarded(
  page: Page,
  email: string = process.env.PLAYWRIGHT_TEST_SUPPLIER_EMAIL!
) {
  // 1. Visit protected route
  await page.goto('/en/supplier/dashboard');

  // 2. Wait for client-side auth redirect to settle on dashboard or onboarding/home
  await page.waitForURL(
    (url) =>
      url.pathname.includes('/supplier/dashboard') ||
      url.pathname.includes('/onboarding') ||
      url.pathname === '/en',
    { timeout: 10000 }
  );

  // 3. Only attempt onboarding if still not on the dashboard
  if (!page.url().includes('/supplier/dashboard')) {
    await page.goto('/en/onboarding/supplier');
    await page.waitForURL('**/onboarding/supplier');

    await page.getByRole('textbox', { name: 'Organization name' }).fill('TestSupplier');

    await page.getByRole('textbox', { name: 'Professional email' }).fill(email);

    await page.getByRole('textbox', { name: 'Phone' }).fill('600000000');

    await page.getByRole('textbox', { name: 'ICE' }).fill('001234567890');

    await page.getByRole('textbox', { name: 'First name' }).fill('Test');

    await page.getByRole('textbox', { name: 'Last name', exact: true }).fill('Supplier');

    await page.getByRole('button', { name: /Créer mon espace fournisseur|Create supplier workspace/i }).click();

    await expect(page).toHaveURL('/en/supplier/dashboard', { timeout: 15000 });
  }
}

export async function ensureEstablishmentOnboarded(
  page: Page,
  email: string = process.env.PLAYWRIGHT_TEST_ESTABLISHMENT_EMAIL!
) {
  // 1. Visit protected route
  await page.goto('/en/establishment/dashboard');

  // 2. Wait for client-side auth redirect to settle on dashboard or onboarding/home
  await page.waitForURL(
    (url) =>
      url.pathname.includes('/establishment/dashboard') ||
      url.pathname.includes('/onboarding') ||
      url.pathname === '/en',
    { timeout: 10000 }
  );

  // 3. Only attempt onboarding if still not on the dashboard
  if (!page.url().includes('/establishment/dashboard')) {
    await page.goto('/en/onboarding/establishment');
    await page.waitForURL('**/onboarding/establishment');

    await page.getByRole('textbox', { name: 'Organization name' }).fill('TestEstablishment');

    await page.getByRole('textbox', { name: 'Professional email' }).fill(email);

    await page.getByRole('textbox', { name: 'Phone' }).fill('600000000');

    await page.getByRole('textbox', { name: 'ICE' }).fill('001234567890');

    await page.getByRole('textbox', { name: 'First name' }).fill('Test');

    await page.getByRole('textbox', { name: 'Last name', exact: true }).fill('Establishment');

    await page.getByRole('button', { name: /Créer mon espace établissement|Create establishment workspace/i }).click();

    await expect(page).toHaveURL('/en/establishment/dashboard', { timeout: 15000 });
  }
}