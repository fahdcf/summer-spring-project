import { setRequestLocale } from "next-intl/server";
import { OrganizationTypeSelector } from "@/components/onboarding/OrganizationTypeSelector";
import { defaultLocale, isLocale, type Locale } from "@/lib/i18n";

export default async function OnboardingChoicePage({
  params,
}: Readonly<{
  params: Promise<{ locale: string }>;
}>) {
  const { locale: rawLocale } = await params;
  const locale: Locale = isLocale(rawLocale) ? rawLocale : defaultLocale;
  setRequestLocale(locale);

  return (
    <main className="min-h-[calc(100dvh-5rem)] bg-[radial-gradient(circle_at_83%_12%,rgba(255,102,35,.08),transparent_30rem)] bg-[#fbfaf9] px-4 py-7 text-slate-950 sm:px-6 lg:flex lg:h-[calc(100dvh-5rem)] lg:items-center lg:overflow-hidden">
      <div className="mx-auto w-full max-w-[1360px]">
        <OrganizationTypeSelector locale={locale} />
      </div>
    </main>
  );
}
