import { OnboardingForm } from "@/components/onboarding/OnboardingForm";
import { defaultLocale, isLocale } from "@/lib/i18n";

export default async function EstablishmentOnboardingPage({
  params,
}: Readonly<{
  params: Promise<{ locale: string }>;
}>) {
  const { locale: rawLocale } = await params;
  const locale = isLocale(rawLocale) ? rawLocale : defaultLocale;
  return (
    <OnboardingForm
      organizationType="ESTABLISHMENT"
      dashboardPath={`/${locale}/establishment/dashboard`}
    />
  );
}
