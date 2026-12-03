export const supportedLocales = ['fr', 'ar', 'en'] as const;

export type Locale = (typeof supportedLocales)[number];

export type PortalTranslation = {
  dashboard: string;
  catalog: string;
  marketplace: string;
  cart: string;
  orders: string;
  comingSoon: string;
  organizationFallback: string;
  dashboardTitle: string;
  dashboardDescription: string;
  establishmentDashboardTitle: string;
  establishmentDashboardDescription: string;
  menu: string;
  closeMenu: string;
};

export const portalTranslations: Record<Locale, PortalTranslation> = {
  fr: {
    dashboard: 'Tableau de bord', catalog: 'Catalogue', marketplace: 'Marketplace', cart: 'Panier', orders: 'Commandes',
    comingSoon: 'Bient\u00f4t disponible', organizationFallback: 'Mon organisation',
    dashboardTitle: 'Tableau de bord fournisseur', dashboardDescription: 'Bienvenue dans votre espace fournisseur B2B VISTA.',
    establishmentDashboardTitle: 'Tableau de bord \u00e9tablissement', establishmentDashboardDescription: 'Bienvenue dans votre espace \u00e9tablissement B2B VISTA.',
    menu: 'Ouvrir le menu', closeMenu: 'Fermer le menu',
  },
  ar: {
    dashboard: '\u0644\u0648\u062d\u0629 \u0627\u0644\u062a\u062d\u0643\u0645', catalog: '\u0627\u0644\u0643\u062a\u0627\u0644\u0648\u062c', marketplace: '\u0627\u0644\u0633\u0648\u0642', cart: '\u0627\u0644\u0633\u0644\u0629', orders: '\u0627\u0644\u0637\u0644\u0628\u0627\u062a',
    comingSoon: '\u0642\u0631\u064a\u0628\u0627\u064b', organizationFallback: '\u0645\u0624\u0633\u0633\u062a\u064a',
    dashboardTitle: '\u0644\u0648\u062d\u0629 \u062a\u062d\u0643\u0645 \u0627\u0644\u0645\u0648\u0631\u062f', dashboardDescription: '\u0645\u0631\u062d\u0628\u0627\u064b \u0628\u0643 \u0641\u064a \u0645\u0633\u0627\u062d\u0629 \u0627\u0644\u0645\u0648\u0631\u062f B2B VISTA.',
    establishmentDashboardTitle: '\u0644\u0648\u062d\u0629 \u062a\u062d\u0643\u0645 \u0627\u0644\u0645\u0624\u0633\u0633\u0629', establishmentDashboardDescription: '\u0645\u0631\u062d\u0628\u0627\u064b \u0628\u0643 \u0641\u064a \u0645\u0633\u0627\u062d\u0629 \u0627\u0644\u0645\u0624\u0633\u0633\u0629 B2B VISTA.',
    menu: '\u0641\u062a\u062d \u0627\u0644\u0642\u0627\u0626\u0645\u0629', closeMenu: '\u0625\u063a\u0644\u0627\u0642 \u0627\u0644\u0642\u0627\u0626\u0645\u0629',
  },
  en: {
    dashboard: 'Dashboard', catalog: 'Catalog', marketplace: 'Marketplace', cart: 'Cart', orders: 'Orders', comingSoon: 'Coming soon', organizationFallback: 'My organization',
    dashboardTitle: 'Supplier dashboard', dashboardDescription: 'Welcome to your B2B VISTA supplier portal.',
    establishmentDashboardTitle: 'Establishment dashboard', establishmentDashboardDescription: 'Welcome to your B2B VISTA establishment portal.',
    menu: 'Open menu', closeMenu: 'Close menu',
  },
};

export function isLocale(value: string): value is Locale {
  return supportedLocales.includes(value as Locale);
}
