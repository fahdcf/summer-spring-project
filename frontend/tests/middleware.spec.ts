import { test, expect } from '@playwright/test';

test('public homepage remains accessible without authentication', async ({ page }) => {
  await page.goto('/');
  await expect(page.locator('body')).toContainText(/Vista|sign-in|sign-up/i);
});

test('supplier routes redirect unauthenticated users to sign-in', async ({ page }) => {
  await page.context().addCookies([
    {name: 'NEXT_LOCALE', value: 'fr', domain: 'localhost', path: '/'},
  ]);
  await page.goto('/supplier/dashboard');
  await expect(page).toHaveURL(/\/fr\/auth\/sign-in/);
});
