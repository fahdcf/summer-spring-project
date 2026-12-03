import { baseApi } from "../baseApi";
import type { Locale } from "@/lib/i18n";
import type { ProductUnit } from "./productApi";

/**
 * Marketplace product response.
 * Includes title (with locale + FR fallback), price, unit, image, supplier name, and categories.
 */
export type MarketplaceProductResponse = {
  id: string;
  organizationId: string;
  organizationName: string;
  title: string;
  description: string | null;
  basePrice: string;
  currency: string;
  unit: ProductUnit;
  imageUrl: string | null;
  categoryIds: string[];
  updatedAt: string;
  createdAt: string;
};

/**
 * Marketplace products paginated response (16 per page).
 */
export type MarketplaceProductsPageResponse = {
  items: MarketplaceProductResponse[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  hasNext: boolean;
  hasPrevious: boolean;
};

/**
 * Marketplace products of the week response (max 8).
 * Products published or updated within the last 7 days, sorted by updated_at DESC.
 */
export type MarketplaceProductsOfWeekResponse = {
  items: MarketplaceProductResponse[];
};

/**
 * Marketplace popular supplier item.
 */
export type MarketplaceSupplierResponse = {
  id: string;
  name: string;
  productCount: number;
};

/**
 * Marketplace popular suppliers response (max 6).
 * Suppliers with the most published products.
 */
export type MarketplacePopularSuppliersResponse = {
  items: MarketplaceSupplierResponse[];
};

export type MarketplaceProductsPageQuery = {
  page?: number;
  size?: number;
  locale?: Locale;
  supplierId?: string;
};

export const marketplaceApi = baseApi.injectEndpoints({
  endpoints: (builder) => ({
    /**
     * List marketplace products (paginated, 16 per page).
     * GET /api/v1/marketplace/products
     * Public endpoint - no authentication required.
     */
    listMarketplaceProducts: builder.query<
      MarketplaceProductsPageResponse,
      MarketplaceProductsPageQuery | void
    >({
      query: (params) => ({
        url: "/v1/marketplace/products",
        params: normalizeMarketplacePageQuery(params),
      }),
      providesTags: (result) =>
        result
          ? [
              { type: "MarketplaceProduct" as const, id: "LIST" },
              ...result.items.map((product) => ({
                type: "MarketplaceProduct" as const,
                id: product.id,
              })),
            ]
          : [{ type: "MarketplaceProduct" as const, id: "LIST" }],
    }),

    /**
     * Get marketplace products of the week.
     * GET /api/v1/marketplace/products-of-week
     * Public endpoint - no authentication required.
     * Returns up to 8 products from the last 7 days, sorted by most recently updated first.
     */
    getMarketplaceProductsOfWeek: builder.query<
      MarketplaceProductsOfWeekResponse,
      Locale | void
    >({
      query: (locale) => ({
        url: "/v1/marketplace/products-of-week",
        params: locale ? { locale } : undefined,
      }),
      providesTags: [{ type: "MarketplaceProduct" as const, id: "WEEK" }],
    }),

    /**
     * Get popular marketplace suppliers.
     * GET /api/v1/marketplace/popular-suppliers
     * Public endpoint - no authentication required.
     * Returns up to 6 suppliers with the most published products.
     */
    getMarketplacePopularSuppliers: builder.query<
      MarketplacePopularSuppliersResponse,
      void
    >({
      query: () => "/v1/marketplace/popular-suppliers",
      providesTags: [{ type: "MarketplaceProduct" as const, id: "SUPPLIERS" }],
    }),

    /**
     * Get marketplace product details.
     * GET /api/v1/marketplace/products/{id}
     * Public endpoint - no authentication required.
     */
    getMarketplaceProduct: builder.query<
      MarketplaceProductResponse,
      { id: string; locale?: Locale }
    >({
      query: ({ id, locale }) => ({
        url: `/v1/marketplace/products/${id}`,
        params: locale ? { locale } : undefined,
      }),
      providesTags: (_result, _error, productId) => [
        { type: "MarketplaceProduct" as const, id: productId.id },
      ],
    }),
  }),
});

export const {
  useListMarketplaceProductsQuery,
  useGetMarketplaceProductsOfWeekQuery,
  useGetMarketplacePopularSuppliersQuery,
  useGetMarketplaceProductQuery,
} = marketplaceApi;

function normalizeMarketplacePageQuery(params?: MarketplaceProductsPageQuery | void) {
  if (!params) {
    return {
      page: 0,
      size: 16,
    };
  }

  return {
    page: params.page ?? 0,
    size: Math.min(params.size ?? 16, 100),
    locale: params.locale,
    supplierId: params.supplierId || undefined,
  };
}
