import { baseApi } from "../baseApi";
import type { CategoryResponse } from "./categoryApi";

export type ProductLocale = "fr" | "ar" | "en";

export type ProductUnit =
  | "PIECE"
  | "KG"
  | "G"
  | "L"
  | "ML"
  | "BOX"
  | "PACK"
  | "BOTTLE"
  | "BAG";

export type PublicationStatus = "DRAFT" | "PUBLISHED" | "UNPUBLISHED";

export type ProductLocalizedText = {
  title: string;
  description: string | null;
};

export type ProductTranslations = {
  fr: ProductLocalizedText;
  ar: ProductLocalizedText;
  en: ProductLocalizedText;
};

export type ProductPageQuery = {
  page?: number;
  size?: number;
  sort?: string;
  publicationStatus?: PublicationStatus;
  search?: string;
};

export type ProductPageResponse = {
  items: ProductResponse[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  hasNext: boolean;
  hasPrevious: boolean;
};

export type ProductResponse = {
  id: string;
  organizationId: string;
  name: string;
  slug: string;
  sku: string | null;
  basePrice: string;
  currency: string;
  unit: ProductUnit;
  publicationStatus: PublicationStatus;
  active: boolean;
  deleted: boolean;
  imageUrl: string | null;
  translations: ProductTranslations;
  categoryIds: string[];
  categories: CategoryResponse[];
  createdAt: string;
  updatedAt: string;
};

export type ProductImageResponse = {
  productId: string;
  imageUrl: string | null;
};

export type CreateProductRequest = {
  translations: ProductTranslations;
  sku?: string | null;
  basePrice: string | number;
  currency: string;
  unit: ProductUnit;
  publicationStatus: PublicationStatus;
  active: boolean;
  categoryIds: string[];
};

export type UpdateProductRequest = CreateProductRequest;

export type UploadProductImageRequest = {
  file: File;
};

export const productsApi = baseApi.injectEndpoints({
  endpoints: (builder) => ({
    listProducts: builder.query<ProductPageResponse, ProductPageQuery | void>({
      query: (params) => ({
        url: "/v1/supplier/products",
        params: normalizePageQuery(params),
      }),
      providesTags: (result) =>
        result
          ? [
              { type: "ProductList" as const, id: "LIST" },
              ...result.items.map((product) => ({
                type: "Product" as const,
                id: product.id,
              })),
            ]
          : [{ type: "ProductList" as const, id: "LIST" }],
    }),
    getProduct: builder.query<ProductResponse, string>({
      query: (productId) => `/v1/supplier/products/${productId}`,
      providesTags: (_result, _error, productId) => [
        { type: "Product" as const, id: productId },
      ],
    }),
    createProduct: builder.mutation<ProductResponse, CreateProductRequest>({
      query: (body) => ({
        url: "/v1/supplier/products",
        method: "POST",
        body,
      }),
      invalidatesTags: [{ type: "ProductList", id: "LIST" }],
    }),
    updateProduct: builder.mutation<
      ProductResponse,
      { productId: string; body: UpdateProductRequest }
    >({
      query: ({ productId, body }) => ({
        url: `/v1/supplier/products/${productId}`,
        method: "PATCH",
        body,
      }),
      invalidatesTags: (_result, _error, { productId }) => [
        { type: "ProductList", id: "LIST" },
        { type: "Product", id: productId },
      ],
    }),
    deleteProduct: builder.mutation<void, string>({
      query: (productId) => ({
        url: `/v1/supplier/products/${productId}`,
        method: "DELETE",
      }),
      invalidatesTags: (_result, _error, productId) => [
        { type: "ProductList", id: "LIST" },
        { type: "Product", id: productId },
      ],
    }),
    activateProduct: builder.mutation<void, string>({
      query: (productId) => ({
        url: `/v1/supplier/products/${productId}/activation`,
        method: "PATCH",
      }),
      invalidatesTags: (_result, _error, productId) => [
        { type: "ProductList", id: "LIST" },
        { type: "Product", id: productId },
      ],
    }),
    deactivateProduct: builder.mutation<void, string>({
      query: (productId) => ({
        url: `/v1/supplier/products/${productId}/deactivation`,
        method: "PATCH",
      }),
      invalidatesTags: (_result, _error, productId) => [
        { type: "ProductList", id: "LIST" },
        { type: "Product", id: productId },
      ],
    }),
    uploadProductImage: builder.mutation<
      ProductImageResponse,
      { productId: string; file: File }
    >({
      query: ({ productId, file }) => {
        const formData = new FormData();
        formData.append("file", file);

        return {
          url: `/v1/supplier/products/${productId}/image`,
          method: "POST",
          body: formData,
        };
      },
      invalidatesTags: (_result, _error, { productId }) => [
        { type: "ProductList", id: "LIST" },
        { type: "Product", id: productId },
      ],
    }),
  }),
});

export const {
  useListProductsQuery,
  useGetProductQuery,
  useCreateProductMutation,
  useUpdateProductMutation,
  useDeleteProductMutation,
  useActivateProductMutation,
  useDeactivateProductMutation,
  useUploadProductImageMutation,
} = productsApi;

function normalizePageQuery(params?: ProductPageQuery | void) {
  if (!params) {
    return undefined;
  }

  return {
    ...params,
    search: params.search?.trim() || undefined,
  };
}
