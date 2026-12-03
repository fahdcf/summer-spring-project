import { UserButton } from "@clerk/nextjs";
import { auth } from "@clerk/nextjs/server";
import Link from "next/link";
import { ShoppingBasket } from "lucide-react";
import { LanguageSwitcher } from "@/components/i18n/locale-switcher";
import { getLocalizedPath, type Locale } from "@/lib/i18n";
import type { Messages } from "@/lib/messages";

type AppHeaderProps = {
  locale: Locale;
  messages: Messages;
};

export async function AppHeader({ locale, messages }: AppHeaderProps) {
  const { userId } = await auth();

  return (
    <header className="border-b border-slate-100 bg-white">
      <div className="mx-auto flex min-h-20 w-full max-w-[1480px] items-center justify-between gap-4 px-5 sm:px-8 lg:px-16">
        <Link className="flex items-center gap-3" href={getLocalizedPath(locale)}>
          <span className="flex size-11 items-center justify-center rounded-xl bg-[#ff4f16] text-white">
            <ShoppingBasket className="size-5" />
          </span>
          <span className="leading-tight">
            <span className="block text-2xl font-black text-slate-950">
              <span>B2B </span>
              <span className="text-[#ff4f16]">VISTA</span>
            </span>
            <span className="block text-[11px] text-slate-400">
              {locale === "fr"
                ? "Le réseau business de la restauration"
                : locale === "ar"
                  ? "شبكة الأعمال للمطاعم"
                  : "The business network for restaurants"}
            </span>
          </span>
        </Link>

        <div className="flex items-center gap-3">
          <LanguageSwitcher currentLocale={locale} labels={messages.navigation} />

          {!userId ? (
            <div className="hidden items-center gap-3 sm:flex">
              <Link
                className="inline-flex h-11 items-center justify-center rounded-lg border border-slate-200 bg-white px-5 text-sm font-bold text-slate-700 transition hover:bg-slate-50"
                href={getLocalizedPath(locale, "/auth/sign-in")}
              >
                {messages.navigation.signIn}
              </Link>
              <Link
                className="inline-flex h-11 items-center justify-center rounded-lg bg-[#ff4f16] px-5 text-sm font-bold text-white shadow-sm transition hover:bg-[#ed4610]"
                href={getLocalizedPath(locale, "/auth/sign-up")}
              >
                {messages.navigation.signUp}
              </Link>
            </div>
          ) : (
            <div className="rounded-lg border border-slate-200 bg-white p-1 shadow-sm">
              <UserButton />
            </div>
          )}
        </div>
      </div>
    </header>
  );
}
