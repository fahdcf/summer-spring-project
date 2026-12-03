import { test, expect } from '@playwright/test';

test('frontend loads homepage', async ({ page }) => {
  await page.goto('http://localhost:3000');
  await expect(page.locator('body')).toContainText(/Vista/i);
});
