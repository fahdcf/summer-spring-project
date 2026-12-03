import { OnboardingForm } from "@/components/onboarding/OnboardingForm";
import { defaultLocale, isLocale } from "@/lib/i18n";

export default async function SupplierOnboardingPage({
  params,
}: Readonly<{
  params: Promise<{ locale: string }>;
}>) {
  const { locale: rawLocale } = await params;
  const locale = isLocale(rawLocale) ? rawLocale : defaultLocale;
  return (
    <OnboardingForm
      organizationType="SUPPLIER"
      dashboardPath={`/${locale}/supplier/dashboard`}
    />
  );
}
