"use client";

import { SignIn, SignUp } from "@clerk/nextjs";
import {
  Box,
  Handshake,
  PackageCheck,
  ShieldCheck,
  Store,
  Truck,
} from "lucide-react";
import Link from "next/link";
import { useEffect } from "react";
import { getLocalizedPath, locales, type Locale } from "@/lib/i18n";
import styles from "./auth-page.module.css";

type AuthPageProps = {
  locale: Locale;
  mode: "sign-in" | "sign-up";
};

const localeLabels = {
  fr: "Français",
  ar: "العربية",
  en: "English",
} as const;

const copy = {
  "sign-up": {
    heroTitle: {
      fr: "Rejoignez le réseau B2B de la restauration",
      ar: "انضم إلى شبكة B2B للمطاعم",
      en: "Join the B2B restaurant network",
    },
    heroText: {
      fr: "Trouvez les bons fournisseurs, centralisez vos commandes et développez des relations durables avec vos partenaires.",
      ar: "اعثر على الموردين المناسبين، واجمع طلباتك، وطوّر علاقات قوية مع شركائك.",
      en: "Find the right suppliers, centralize orders, and build lasting partner relationships.",
    },
    cardTitle: {
      fr: "Créer votre compte",
      ar: "إنشاء حسابك",
      en: "Create your account",
    },
    cardSubtitle: {
      fr: "Commencez à gérer vos achats ou votre catalogue",
      ar: "ابدأ في إدارة مشترياتك أو كتالوجك",
      en: "Start managing your purchases or catalogue",
    },
    footerQuestion: {
      fr: "Vous avez déjà un compte ?",
      ar: "هل لديك حساب بالفعل؟",
      en: "Already have an account?",
    },
    footerLink: {
      fr: "Se connecter",
      ar: "تسجيل الدخول",
      en: "Sign in",
    },
    features: {
      fr: ["Fournisseurs de confiance", "Produits de qualité", "Livraisons fiables", "Achats simplifiés"],
      ar: ["موردون موثوقون", "منتجات عالية الجودة", "توصيل موثوق", "مشتريات مبسطة"],
      en: ["Trusted suppliers", "Quality products", "Reliable deliveries", "Simplified purchasing"],
    },
    image: "/images/b2b-marketplace-signup-hero-v2.png",
  },
  "sign-in": {
    heroTitle: {
      fr: "Centralisez vos achats professionnels",
      ar: "مركز مشترياتك المهنية",
      en: "Centralize your professional purchasing",
    },
    heroText: {
      fr: "Découvrez de nouveaux fournisseurs, commandez vos produits en quelques clics et suivez vos livraisons depuis une seule plateforme.",
      ar: "اكتشف موردين جدد، واطلب منتجاتك بنقرات قليلة، وتابع تسليماتك من منصة واحدة.",
      en: "Discover suppliers, order products in a few clicks, and track deliveries from one platform.",
    },
    cardTitle: {
      fr: "Bon retour parmi nous",
      ar: "مرحباً بعودتك",
      en: "Welcome back",
    },
    cardSubtitle: {
      fr: "Connectez-vous à votre espace B2B VISTA",
      ar: "سجّل الدخول إلى مساحة B2B VISTA",
      en: "Sign in to your B2B VISTA workspace",
    },
    footerQuestion: {
      fr: "Vous n'avez pas encore de compte ?",
      ar: "ليس لديك حساب بعد؟",
      en: "Do not have an account yet?",
    },
    footerLink: {
      fr: "Créer un compte",
      ar: "إنشاء حساب",
      en: "Create an account",
    },
    features: {
      fr: ["Fournisseurs fiables", "Produits de qualité", "Livraisons suivies", "Paiements sécurisés"],
      ar: ["موردون موثوقون", "منتجات عالية الجودة", "تتبع التسليم", "مدفوعات آمنة"],
      en: ["Reliable suppliers", "Quality products", "Tracked deliveries", "Secure payments"],
    },
    image: "/images/b2b-marketplace-login-hero-v2.png",
  },
} as const;

const featureIcons = [Store, Box, Truck, ShieldCheck] as const;

const appearance = {
  elements: {
    rootBox: "w-full",
    cardBox: "w-full shadow-none",
    card: "w-full bg-transparent shadow-none border-none p-0",
    header: "hidden",
    footer: "hidden",
    main: "gap-4",
    form: "gap-4",
    formField: "gap-1.5",
    formFieldLabel: "text-sm font-medium text-slate-700",
    formFieldInput:
      "h-12 rounded-lg border border-slate-200 bg-white text-slate-950 placeholder:text-slate-400 focus:border-orange-500 focus:ring-orange-500/20",
    formButtonPrimary:
      "h-12 rounded-lg bg-[#f0440a] text-base font-bold text-white shadow-none transition hover:bg-[#d93c08] focus:bg-[#d93c08]",
    dividerLine: "bg-slate-200",
    dividerText: "px-3 text-xs text-slate-400",
    socialButtonsBlockButton:
      "h-12 rounded-lg border border-slate-200 bg-white text-sm font-medium text-slate-700 shadow-none transition hover:bg-orange-50",
    footerActionLink: "text-[#f0440a] hover:text-[#d93c08]",
    formFieldAction: "text-sm font-medium text-[#f0440a] hover:text-[#d93c08]",
    identityPreviewEditButton: "text-[#f0440a]",
  },
} as const;

function localizedAuthPath(locale: Locale, mode: AuthPageProps["mode"]) {
  return getLocalizedPath(locale, `/auth/${mode}`);
}

export function AuthPage({ locale, mode }: AuthPageProps) {
  const isSignIn = mode === "sign-in";
  const pageCopy = copy[mode];
  const alternateMode = isSignIn ? "sign-up" : "sign-in";

  useEffect(() => {
    document.body.classList.add("auth-page-active");
    return () => document.body.classList.remove("auth-page-active");
  }, []);

  return (
    <main className={`${styles.page} auth-page-root`} dir={locale === "ar" ? "rtl" : "ltr"} lang={locale}>
      <section
        className={styles.hero}
        style={{ backgroundImage: `linear-gradient(rgba(240, 68, 10, 0.08), rgba(240, 68, 10, 0.08)), url(${pageCopy.image})` }}
      >
        <div className={styles.brandRow}>
          <div className={styles.brandIcon}>
            <Handshake className="size-7" />
          </div>
          <div>
            <p className={styles.brandName}>B2B VISTA</p>
            <p className={styles.brandMeta}>ACHATS • FOURNISSEURS • LIVRAISONS</p>
          </div>
        </div>

        <div className={styles.languageTabs}>
          {locales.map((item) => (
            <Link
              aria-current={item === locale ? "page" : undefined}
              className={item === locale ? styles.languageTabActive : styles.languageTab}
              href={localizedAuthPath(item, mode)}
              key={item}
            >
              {localeLabels[item]}
            </Link>
          ))}
        </div>

        <div className={styles.heroCopy}>
          <h1>{pageCopy.heroTitle[locale]}</h1>
          <p>{pageCopy.heroText[locale]}</p>
        </div>

        <div className={styles.featureBar}>
          {pageCopy.features[locale].map((feature, index) => {
            const Icon = featureIcons[index];
            return (
              <div className={styles.featureItem} key={feature}>
                <Icon className="size-7" />
                <span>{feature}</span>
              </div>
            );
          })}
        </div>
      </section>

      <section className={styles.formPane}>
        <div className={styles.authCard}>
          <div className={styles.cardHeader}>
            <h2>{pageCopy.cardTitle[locale]}</h2>
            <p>{pageCopy.cardSubtitle[locale]}</p>
          </div>

          <div className={styles.clerkFrame}>
            {isSignIn ? (
              <SignIn
                appearance={appearance}
                fallbackRedirectUrl={getLocalizedPath(locale)}
                path={localizedAuthPath(locale, "sign-in")}
                routing="path"
                signUpUrl={localizedAuthPath(locale, "sign-up")}
              />
            ) : (
              <SignUp
                appearance={appearance}
                fallbackRedirectUrl={getLocalizedPath(locale)}
                path={localizedAuthPath(locale, "sign-up")}
                routing="path"
                signInUrl={localizedAuthPath(locale, "sign-in")}
              />
            )}
          </div>

          <p className={styles.switchText}>
            {pageCopy.footerQuestion[locale]}{" "}
            <Link href={localizedAuthPath(locale, alternateMode)}>{pageCopy.footerLink[locale]}</Link>
          </p>

          <div className={styles.secureLine}>
            <PackageCheck className="size-4" />
            <span>
              {locale === "fr"
                ? "Authentification sécurisée via Clerk"
                : locale === "ar"
                  ? "مصادقة آمنة عبر Clerk"
                  : "Secure authentication via Clerk"}
            </span>
          </div>
        </div>
      </section>
    </main>
  );
}
