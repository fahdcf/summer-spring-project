"use client";

import { useUser } from "@clerk/nextjs";
import { ChevronDown, Globe2 } from "lucide-react";
import { usePathname } from "next/navigation";
import { useUpdatePreferredLocaleMutation } from "@/src/redux/baseApi";
import { locales, type Locale } from "@/lib/i18n";
import type { Messages } from "@/lib/messages";

type LocaleSwitcherProps = {
  currentLocale: Locale;
  path?: string;
  labels: Messages["navigation"];
};

const localeLabels = {
  fr: "Français",
  en: "English",
  ar: "العربية",
} as const;

function getSwitcherPath(pathname: string, locale: Locale, path?: string) {
  if (path) {
    return `/${locale}${path.startsWith("/") ? path : `/${path}`}`;
  }

  const segments = pathname.split("/");
  segments[1] = locale;
  return segments.join("/") || `/${locale}`;
}

export function LanguageSwitcher({
  currentLocale,
  path,
  labels,
}: LocaleSwitcherProps) {
  const pathname = usePathname();
  const { isSignedIn } = useUser();
  const [updatePreferredLocale] = useUpdatePreferredLocaleMutation();

  return (
    <nav aria-label={labels.language} className="relative z-20 group">
      <button
        className="inline-flex h-11 items-center gap-2 rounded-lg border border-slate-200 bg-white px-4 text-sm font-medium text-slate-800 shadow-sm transition hover:bg-slate-50"
        type="button"
      >
        <Globe2 className="size-4" />
        <span className="hidden sm:inline">{localeLabels[currentLocale]}</span>
        <ChevronDown className="size-4" />
      </button>

      <div className="invisible absolute end-0 top-full mt-2 min-w-36 rounded-lg border border-slate-200 bg-white p-1 opacity-0 shadow-lg transition group-hover:visible group-hover:opacity-100 group-focus-within:visible group-focus-within:opacity-100">
        {locales.map((locale) => (
          <a
            aria-current={locale === currentLocale ? "page" : undefined}
            className={
              locale === currentLocale
                ? "block rounded-md bg-orange-50 px-3 py-2 text-sm font-semibold text-[#e94f1a]"
                : "block rounded-md px-3 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
            }
            href={getSwitcherPath(pathname, locale, path)}
            key={locale}
            onClick={async (event) => {
              document.cookie = `NEXT_LOCALE=${locale}; Path=/; Max-Age=31536000; SameSite=Lax`;

              if (isSignedIn) {
                event.preventDefault();
                const href = event.currentTarget.href;
                try {
                  await updatePreferredLocale(locale).unwrap();
                } finally {
                  window.location.assign(href);
                }
              }
            }}
          >
            {localeLabels[locale]}
          </a>
        ))}
      </div>
    </nav>
  );
}

export const LocaleSwitcher = LanguageSwitcher;
