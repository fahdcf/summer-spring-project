import { test, expect } from '@playwright/test';
import { setupClerkTestingToken } from '@clerk/testing/playwright';
import { ensureSupplierOnboarded } from './helpers';

test('Arabic catalogue smoke test and RTL verification', async ({ page }) => {
  await setupClerkTestingToken({ page });

  // 1. Login as Supplier
  await page.goto('/ar/auth/sign-in');
  await page.getByRole('textbox', { name: 'العنوان الإلكتروني' }).fill(process.env.PLAYWRIGHT_TEST_SUPPLIER_EMAIL!);
  await page.getByRole('button', { name: 'متابعة' }).click();
  await page.getByRole('textbox', { name: 'كلمة المرور' }).fill(process.env.PLAYWRIGHT_TEST_PASSWORD!);
  await page.getByRole('button', { name: 'متابعة' }).click();
  await page.getByRole('textbox', { name: 'Enter verification code' }).fill('424242');
  await ensureSupplierOnboarded(page);

  // 3. Visit Arabic Supplier Catalogue
  await page.goto('/ar/supplier/catalogue');

  // 4. Assert HTML attributes for Arabic / RTL
  await expect(page.locator('html')).toHaveAttribute('lang', 'ar');
  await expect(page.locator('html')).toHaveAttribute('dir', 'rtl');

  // 5. Assert page content is loaded
  await expect(page.locator('body')).toBeVisible();
});

test('Complete supplier flow: login, create product, verify in list, soft delete', async ({ page }) => {
  await setupClerkTestingToken({ page });

  const uniqueSku = `SKU-TNR-${Date.now()}`;
  const productTitleFr = `Produit TNR ${Date.now()}`;
  const productTitleAr = `منتج اختبار ${Date.now()}`;
  const productTitleEn = `TNR Product ${Date.now()}`;

  // 1. Login as Supplier
  await page.goto('/en/auth/sign-in');
  await page.getByRole('textbox', { name: 'Email address' }).fill(process.env.PLAYWRIGHT_TEST_SUPPLIER_EMAIL!);
  await page.getByRole('button', { name: 'Continue' }).click();
  await page.getByRole('textbox', { name: 'Password' }).fill(process.env.PLAYWRIGHT_TEST_PASSWORD!);
  await page.getByRole('button', { name: 'Continue' }).click();
  await page.getByRole('textbox', { name: 'Enter verification code' }).fill('424242');
  await ensureSupplierOnboarded(page);

  // 2. Navigate to Supplier Catalogue and open Product Form
  await page.goto('/fr/supplier/catalogue');
  await page.waitForURL('/fr/supplier/catalogue');

  // Look for create/add product button
  await page.getByRole('link', { name: 'Créer un produit' }).click();

  // 3. Fill localized titles in French, Arabic, English
  await page.getByRole('textbox', { name: 'Titre anglais *' }).fill(productTitleEn);
  await page.getByRole('textbox', { name: 'Titre arabe *' }).fill(productTitleAr);
  await page.getByRole('textbox', { name: 'Titre français' }).fill(productTitleFr);
  await page.getByRole('textbox', { name: 'Description anglaise' }).fill('Test');
  await page.getByRole('textbox', { name: 'Description arabe' }).fill('Test');
  await page.getByRole('textbox', { name: 'Description française' }).fill('Test');

  // Fill SKU and Price
  await page.getByRole('spinbutton', { name: 'Prix de base' }).fill('10');
  await page.getByRole('textbox', { name: 'SKU' }).fill(uniqueSku);
  await page.getByLabel('Statut de publication').selectOption('DRAFT');

  // Select Category (handling transient fetch retries)
  await page.getByRole('button', { name: 'Sélectionner les catégories' }).click();

  const categories = [
    'Fruits et Légumes Frais et',
    'Viandes et Volailles Viandes',
    'Produits Laitiers Produits'
  ];

  const firstCategory = page.getByRole('option', { name: categories[0] });
  const retryBtn = page.getByRole('button', { name: 'Retry' });

  // 1. Wait until EITHER the first category option OR the Retry button appears
  await expect(firstCategory.or(retryBtn)).toBeVisible();

  // 2. If category fetch failed and Retry button is visible, click it once
  if (await retryBtn.isVisible()) {
    await retryBtn.click();
    await expect(firstCategory).toBeVisible();
  }

  // 3. Click all required categories
  for (const name of categories) {
    await page.getByRole('option', { name }).click();
  }


  // Submit Product Form
  await page.keyboard.press('Escape');
  await page.getByRole('button', { name: 'Créer le produit' }).click();

  // 4. Verify product appears in the list
  await page.waitForURL(/\/supplier\/catalogue/);
  await expect(page.getByRole('link', { name: productTitleFr })).toBeVisible();


  // MODIFY PRODUCT FUNCTIONALITY (if implemented)
  await page.getByRole('link', { name: productTitleFr }).click();
  await page.getByLabel('Statut de publication').selectOption('PUBLISHED');
  await page.getByRole('button', { name: 'Mettre à jour' }).click();

  // CHECK THAT PRODUCT IS PUBLISHED (Targeting the table cell badge specifically)
  const productCard = page.locator('div').filter({ hasText: productTitleFr });

  await expect(productCard.getByText('PUBLISHED', { exact: true })).toBeVisible();

  // 5. Soft Delete the created product
  const deleteBtn = page.getByRole('button', { name: 'Supprimer' }).first();

  while (!(await deleteBtn.isVisible().catch(() => false))) {
    await page.getByRole('button', { name: 'Actualiser' }).click();
    // optional: small wait to let the list reload
    await page.waitForTimeout(1000);
  }

  await deleteBtn.click();
  await page.getByRole('button', { name: 'Confirmer' }).click();


  // 6. Verify product completely disappears from the list
  await expect(
    page.getByText(productTitleFr)
      .or(page.getByText(productTitleEn))
      .or(page.getByText(productTitleAr))
    ).toHaveCount(0);
});