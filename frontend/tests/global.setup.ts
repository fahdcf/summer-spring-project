import { clerkSetup } from '@clerk/testing/playwright';

export default async function globalSetup() {
  if (process.env.PLAYWRIGHT_PUBLIC_ONLY !== '1') await clerkSetup();
}