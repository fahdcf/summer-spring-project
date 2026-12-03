import {expect, test} from '@playwright/test';

test('Switch langue FR -> AR (RTL) -> EN', async ({page}) => {
  await page.goto('/fr/auth/sign-in');
  await expect(page).toHaveURL(/\/fr\/auth\/sign-in/);
  await expect(page.locator('html')).toHaveAttribute('lang', 'fr');
  await expect(page.locator('html')).toHaveAttribute('dir', 'ltr');
  await expect(page.getByRole('heading', {name: 'Bon retour parmi nous', level: 2})).toBeVisible();

  await page.getByRole('link', {name: 'العربية', exact: true}).click();
  await expect(page).toHaveURL(/\/ar\/auth\/sign-in/);
  await expect(page.locator('html')).toHaveAttribute('lang', 'ar');
  await expect(page.locator('html')).toHaveAttribute('dir', 'rtl');
  await expect(page.getByRole('heading', {name: 'مرحباً بعودتك', level: 2})).toBeVisible();
  await expect(page.getByRole('textbox', {name: 'العنوان الإلكتروني'})).toHaveAttribute(
    'placeholder',
    'أدخل عنوان بريدك الإلكتروني',
  );
  await expect(page.getByRole('button', {name: 'متابعة', exact: true})).toBeVisible();

  await page.getByRole('link', {name: 'إنشاء حساب', exact: true}).click();
  await expect(page).toHaveURL(/\/ar\/auth\/sign-up/);
  await expect(page.getByRole('textbox', {name: 'العنوان الإلكتروني'})).toBeVisible();

  await page.getByRole('link', {name: 'English', exact: true}).click();
  await expect(page).toHaveURL(/\/en\/auth\/sign-up/);
  await expect(page.locator('html')).toHaveAttribute('lang', 'en');
  await expect(page.locator('html')).toHaveAttribute('dir', 'ltr');
  await expect(page.getByRole('heading', {name: 'Create your account', level: 2})).toBeVisible();

  const localeCookie = (await page.context().cookies()).find(
    (cookie) => cookie.name === 'NEXT_LOCALE',
  );
  expect(localeCookie?.value).toBe('en');
});
