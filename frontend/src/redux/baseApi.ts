import { createApi, fetchBaseQuery } from "@reduxjs/toolkit/query/react";

export type MeResponse = {
  role: string;
  organizationId: string;
  organizationType: "SUPPLIER" | "ESTABLISHMENT";
  organizationName: string;
  preferredLocale: "fr" | "ar" | "en";
};

type MeErrorResponse = {
  code?: string;
  message?: string;
};

async function getClerkToken() {
  if (typeof window === "undefined") {
    return null;
  }

  const clerk = window as Window & {
    Clerk?: {
      session?: {
        getToken: () => Promise<string | null>;
      } | null;
    };
  };

  return clerk.Clerk?.session ? clerk.Clerk.session.getToken() : null;
}

export const baseApi = createApi({
  reducerPath: "baseApi",
  baseQuery: fetchBaseQuery({
    baseUrl: getApiBaseUrl(),
    credentials: "include",
    prepareHeaders: async (headers) => {
      const token = await getClerkToken();

      if (token) {
        headers.set("Authorization", `Bearer ${token}`);
      }

      return headers;
    },
  }),
  tagTypes: ["Category", "Product", "ProductList", "MarketplaceProduct", "Cart", "Organization", "Order", "Commission"],
  endpoints: (builder) => ({
    me: builder.query<MeResponse, void>({
      query: () => "/v1/me",
      transformErrorResponse: (response: {
        status: number;
        data?: MeErrorResponse;
      }) => response,
    }),
    updatePreferredLocale: builder.mutation<
      { preferredLocale: "fr" | "ar" | "en" },
      "fr" | "ar" | "en"
    >({
      query: (locale) => ({
        url: "/v1/me/locale",
        method: "PATCH",
        body: { locale },
      }),
    }),
  }),
});

function getApiBaseUrl() {
  const origin = process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:8080";
  return `${origin.replace(/\/$/, "")}/api`;
}

export const { useMeQuery, useUpdatePreferredLocaleMutation } = baseApi;
