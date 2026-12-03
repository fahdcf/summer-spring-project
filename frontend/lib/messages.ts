import ar from "@/messages/ar.json";
import en from "@/messages/en.json";
import fr from "@/messages/fr.json";
import type { Locale } from "@/lib/i18n";

export type Messages = typeof fr;

export const messages: Record<Locale, Messages> = {
  fr,
  ar,
  en,
};
