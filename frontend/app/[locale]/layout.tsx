import type {Metadata} from "next";
import {Geist_Mono, Manrope, Noto_Sans_Arabic} from "next/font/google";
import {ClerkProvider} from "@clerk/nextjs";
import {arSA, enUS, frFR} from "@clerk/localizations";
import { notFound } from "next/navigation";
import {NextIntlClientProvider, hasLocale} from "next-intl";
import {getMessages, setRequestLocale} from "next-intl/server";
import {Providers} from "@/app/providers";
import { AppHeader } from "@/components/layout/app-header";
import { getDirection } from "@/lib/i18n";
import { messages } from "@/lib/messages";
import {routing} from "@/i18n/routing";
import "../globals.css";

const manrope = Manrope({variable: "--font-manrope", subsets: ["latin"]});
const notoSansArabic = Noto_Sans_Arabic({variable: "--font-noto-arabic", subsets: ["arabic"]});
const geistMono = Geist_Mono({variable: "--font-geist-mono", subsets: ["latin"]});

const clerkLocalizations = {fr: frFR, ar: arSA, en: enUS};

export const metadata: Metadata = {
  title: "B2B Vista",
  description: "Clerk-authenticated B2B commerce experience",
};

export const dynamic = "force-dynamic";

export default async function LocaleLayout({
  children,
  params,
}: Readonly<{
  children: React.ReactNode;
  params: Promise<{ locale: string }>;
}>) {
  const { locale } = await params;

  if (!hasLocale(routing.locales, locale)) {
    notFound();
  }

  setRequestLocale(locale);
  const intlMessages = await getMessages();
  const clerkMessages = messages[locale].clerk;
  const clerkLocalization = {
    ...clerkLocalizations[locale],
    formFieldInputPlaceholder__emailAddress: clerkMessages.emailPlaceholder,
    formFieldInputPlaceholder__emailAddress_username: clerkMessages.emailOrUsernamePlaceholder,
    formFieldInputPlaceholder__password: clerkMessages.passwordPlaceholder,
    formFieldInputPlaceholder__signUpPassword: clerkMessages.newPasswordPlaceholder,
    formFieldInputPlaceholder__firstName: clerkMessages.firstNamePlaceholder,
    formFieldInputPlaceholder__lastName: clerkMessages.lastNamePlaceholder,
    formFieldInputPlaceholder__phoneNumber: clerkMessages.phonePlaceholder,
    formFieldInputPlaceholder__username: clerkMessages.usernamePlaceholder,
  };

  return (
    <html
      lang={locale}
      dir={getDirection(locale)}
      className={`${manrope.variable} ${notoSansArabic.variable} ${geistMono.variable} h-full antialiased`}
    >
      <body className="flex min-h-full flex-col bg-slate-950 text-slate-100">
        <ClerkProvider localization={clerkLocalization}>
          <NextIntlClientProvider messages={intlMessages}>
            <Providers>
              <AppHeader locale={locale} messages={messages[locale]} />
              {children}
            </Providers>
          </NextIntlClientProvider>
        </ClerkProvider>
      </body>
    </html>
  );
}
