import { baseApi } from "../baseApi";

export type CategoryLocale = "fr" | "ar" | "en";

export type CategoryResponse = {
  id: string;
  organizationId?: string | null;
  nameFr: string;
  nameAr: string;
  nameEn: string;
  slug: string;
  descriptionFr: string | null;
  descriptionAr: string | null;
  descriptionEn: string | null;
  parentId: string | null;
  active: boolean;
  sortOrder: number;
  createdAt: string;
  updatedAt: string;
};

export type CategoryListResponse = CategoryResponse[];

export type CreateCategoryRequest = {
  nameFr: string;
  nameAr: string;
  nameEn: string;
  slug?: string;
  descriptionFr?: string | null;
  descriptionAr?: string | null;
  descriptionEn?: string | null;
  parentId?: string | null;
  sortOrder?: number;
};

export type UpdateCategoryRequest = CreateCategoryRequest & {
  active: boolean;
};

export type CategoryOption = {
  value: string;
  label: string;
  description?: string;
  disabled?: boolean;
  category: CategoryResponse;
};

export const categoriesApi = baseApi.injectEndpoints({
  endpoints: (builder) => ({
    getCategories: builder.query<CategoryListResponse, void>({
      query: () => "/v1/categories",
      providesTags: (result) =>
        result
          ? [
              { type: "Category" as const, id: "LIST" },
              ...result.map((category) => ({
                type: "Category" as const,
                id: category.id,
              })),
            ]
          : [{ type: "Category" as const, id: "LIST" }],
    }),
    createCategory: builder.mutation<CategoryResponse, CreateCategoryRequest>({
      query: (body) => ({
        url: "/v1/categories",
        method: "POST",
        body,
      }),
      invalidatesTags: [{ type: "Category", id: "LIST" }],
    }),
    updateCategory: builder.mutation<
      CategoryResponse,
      { categoryId: string; body: UpdateCategoryRequest }
    >({
      query: ({ categoryId, body }) => ({
        url: `/v1/categories/${categoryId}`,
        method: "PUT",
        body,
      }),
      invalidatesTags: (_result, _error, { categoryId }) => [
        { type: "Category", id: "LIST" },
        { type: "Category", id: categoryId },
      ],
    }),
    deleteCategory: builder.mutation<void, string>({
      query: (categoryId) => ({
        url: `/v1/categories/${categoryId}`,
        method: "DELETE",
      }),
      invalidatesTags: (_result, _error, categoryId) => [
        { type: "Category", id: "LIST" },
        { type: "Category", id: categoryId },
      ],
    }),
  }),
});

export const {
  useGetCategoriesQuery,
  useCreateCategoryMutation,
  useUpdateCategoryMutation,
  useDeleteCategoryMutation,
} = categoriesApi;

export function getCategoryLabel(
  category: CategoryResponse,
  locale: CategoryLocale = "en",
) {
  switch (locale) {
    case "fr":
      return category.nameFr || category.nameEn;
    case "ar":
      return category.nameAr || category.nameFr || category.nameEn;
    case "en":
    default:
      return category.nameEn || category.nameFr;
  }
}

export function toCategoryOption(
  category: CategoryResponse,
  locale: CategoryLocale = "en",
): CategoryOption {
  return {
    value: category.id,
    label: getCategoryLabel(category, locale),
    description: getCategoryDescription(category, locale) ?? undefined,
    disabled: !category.active,
    category,
  };
}

export function useCategoryOptionsQuery(locale: CategoryLocale = "en") {
  const query = useGetCategoriesQuery();

  return {
    ...query,
    options: (query.data ?? []).map((category) =>
      toCategoryOption(category, locale),
    ),
  };
}

function getCategoryDescription(
  category: CategoryResponse,
  locale: CategoryLocale,
) {
  switch (locale) {
    case "fr":
      return category.descriptionFr;
    case "ar":
      return category.descriptionAr ?? category.descriptionFr;
    case "en":
    default:
      return category.descriptionEn ?? category.descriptionFr;
  }
}