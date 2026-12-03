import { clerk } from "@clerk/testing/playwright";
import { expect, test } from "@playwright/test";

const productId = process.env.PLAYWRIGHT_CHECKOUT_PRODUCT_ID;
const secondProductId = process.env.PLAYWRIGHT_CHECKOUT_SECOND_PRODUCT_ID;
const buyerEmail = process.env.PLAYWRIGHT_TEST_ESTABLISHMENT_EMAIL;
const password = process.env.PLAYWRIGHT_TEST_PASSWORD;

test("a visitor can browse the public marketplace in Arabic", async ({ page }) => {
  if (process.env.PLAYWRIGHT_PUBLIC_ONLY === "1") {
    await page.route("**/*", (route) => {
      const host = new URL(route.request().url()).hostname;
      return host === "localhost" || host === "127.0.0.1" ? route.continue() : route.abort();
    });
  }
  const response = await page.goto("/ar/marketplace");
  expect(response?.status()).toBe(200);
  await expect(page.locator("html")).toHaveAttribute("dir", "rtl");
  await expect(page.getByRole("heading", { level: 1 })).toBeVisible();
  if (productId) {
    const detail = await page.goto(`/en/marketplace/products/${productId}`);
    expect(detail?.status()).toBe(200);
    await expect(page.getByRole("heading", { level: 1 })).toBeVisible();
  }
});

test("an establishment can place and cancel an order", async ({ page }) => {
  test.skip(process.env.PLAYWRIGHT_PUBLIC_ONLY === "1" || !productId || !buyerEmail || !password,
    "Requires a Clerk development buyer and a published fixture on a test database.");
  await page.goto("/en/marketplace");
  await clerk.signIn({ page, signInParams: { strategy: "password", identifier: buyerEmail!, password: password! } });
  await page.goto("/en/establishment/cart");
  await expect(page.getByRole("heading", { name: "Your cart is empty" })).toBeVisible();
  for (const id of [productId, secondProductId].filter(Boolean)) {
    await page.goto(`/en/establishment/marketplace/products/${id}`);
    await page.getByRole("button", { name: "Add to cart", exact: true }).click();
    await expect(page.getByRole("button", { name: "Added to cart" })).toBeVisible();
  }
  await page.goto("/en/establishment/cart");
  await page.getByRole("link", { name: "Proceed to checkout" }).click();
  await expect(page.getByRole("heading", { name: "Review your order" })).toBeVisible();

  const receiptResponse = page.waitForResponse((response) =>
    response.url().endsWith("/api/v1/establishment/checkout") && response.request().method() === "POST");
  await page.getByRole("button", { name: "Confirm order" }).click();
  const receipt = await receiptResponse;
  expect(receipt.status()).toBe(201);
  const { orders } = await receipt.json() as { orders: { id: string; number: string }[] };
  expect(orders).toHaveLength(secondProductId ? 2 : 1);
  await expect(page).toHaveURL(/\/establishment\/orders$/);
  for (const order of orders) {
    await page.getByRole("link", { name: new RegExp(order.number) }).click();
    await expect(page.getByText("Pending", { exact: true }).first()).toBeVisible();
    page.once("dialog", (dialog) => dialog.accept());
    await page.getByRole("button", { name: "Cancel order" }).click();
    await expect(page.getByText("Cancelled", { exact: true }).first()).toBeVisible();
    await page.getByRole("link", { name: "Back to orders" }).click();
  }
});
