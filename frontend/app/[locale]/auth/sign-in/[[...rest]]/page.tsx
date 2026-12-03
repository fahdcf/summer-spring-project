import { notFound } from "next/navigation";
import { AuthPage } from "@/components/auth/auth-page";
import { defaultLocale, isLocale } from "@/lib/i18n";

export const dynamic = "force-dynamic";

export default async function SignInPage({
  params,
}: Readonly<{
  params: Promise<{ locale: string }>;
}>) {
  const { locale } = await params;

  if (!isLocale(locale)) {
    notFound();
  }

  return <AuthPage locale={locale ?? defaultLocale} mode="sign-in" />;
}
