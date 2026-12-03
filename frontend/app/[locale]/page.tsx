import { getTranslations, setRequestLocale } from "next-intl/server";
import Link from "next/link";
import { HomeRedirectGuard } from "@/components/guards/HomeRedirectGuard";
import {
  defaultLocale,
  getLocalizedPath,
  isLocale,
  type Locale,
} from "@/lib/i18n";

export const dynamic = "force-dynamic";

export default async function Home({
  params,
}: Readonly<{
  params: Promise<{ locale: string }>;
}>) {
  const { locale: rawLocale } = await params;
  const locale: Locale = isLocale(rawLocale) ? rawLocale : defaultLocale;
  setRequestLocale(locale);

  const navigation = await getTranslations({ locale, namespace: "navigation" });

  return (
    <main className="relative min-h-[calc(100vh-5rem)] overflow-hidden bg-[#fbfaf8] text-slate-950">
      {/* Client-side gatekeeper intercepts and forwards onboarded users seamlessly */}
      <HomeRedirectGuard />

      <section className="flex min-h-[calc(100vh-5rem)] items-center justify-center px-5 py-16">
        <div className="w-full max-w-[520px] rounded-2xl border border-slate-200 bg-white px-7 py-12 text-center shadow-[0_24px_60px_rgba(15,23,42,0.10)] sm:px-14">
          <p className="text-xs font-bold uppercase tracking-[0.28em] text-[#ff5b16]">
            {navigation("welcomeTo")}
          </p>

          <h1 className="mt-4 text-4xl font-black text-slate-950">
            <span>B2B </span>
            <span className="text-[#ff5b16]">VISTA</span>
          </h1>

          <p className="mx-auto mt-4 max-w-md text-base leading-7 text-slate-500">
            {locale === "fr"
              ? "Connectez-vous ou créez votre compte pour rejoindre le réseau professionnel de la restauration."
              : locale === "ar"
                ? "سجّل الدخول أو أنشئ حسابك للانضمام إلى شبكة المطاعم الاحترافية."
                : "Sign in or create your account to join the professional restaurant network."}
          </p>

          <div className="mt-8 flex flex-col justify-center gap-3 sm:flex-row">
            <Link
              className="inline-flex h-12 min-w-40 items-center justify-center rounded-lg bg-[#ff4f16] px-6 text-sm font-bold text-white shadow-sm transition hover:bg-[#ed4610]"
              href={getLocalizedPath(locale, "/auth/sign-up")}
            >
              {navigation("signUp")}
            </Link>
            <Link
              className="inline-flex h-12 min-w-40 items-center justify-center rounded-lg border border-[#ff6a36] bg-white px-6 text-sm font-bold text-[#e94f1a] transition hover:bg-orange-50"
              href={getLocalizedPath(locale, "/auth/sign-in")}
            >
              {navigation("signIn")}
            </Link>
          </div>
        </div>
      </section>
    </main>
  );
}
