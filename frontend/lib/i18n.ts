import {routing} from "@/i18n/routing";

export const locales = routing.locales;

export type Locale = (typeof locales)[number];

export const defaultLocale: Locale = routing.defaultLocale;

export function isLocale(value: string): value is Locale {
  return (locales as readonly string[]).includes(value);
}

export function getLocaleFromPathname(pathname: string): Locale | null {
  const [, locale] = pathname.split("/");
  return locale && isLocale(locale) ? locale : null;
}

export function getLocalizedPath(locale: Locale, path = "") {
  const normalizedPath = path.startsWith("/") ? path : `/${path}`;

  if (normalizedPath === "/") {
    return `/${locale}`;
  }

  return `/${locale}${normalizedPath}`;
}

export function hasLocalePrefix(pathname: string) {
  return Boolean(getLocaleFromPathname(pathname));
}

export function getDirection(locale: Locale) {
  return locale === "ar" ? "rtl" : "ltr";
}
