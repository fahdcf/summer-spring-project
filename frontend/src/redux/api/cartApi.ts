import { baseApi } from "../baseApi";
import type { ProductUnit } from "./productApi";

export type CartLine = {
  id: string;
  productId: string;
  title: string;
  imageUrl: string | null;
  unitPrice: string;
  currency: string;
  unit: ProductUnit;
  quantity: number;
  lineTotal: string;
};

export type CartSupplierGroup = {
  supplierOrgId: string;
  supplierName: string;
  lines: CartLine[];
  subtotal: string;
  currency: string;
};

export type CartResponse = {
  id: string | null;
  suppliers: CartSupplierGroup[];
  totalAmount: string;
  currency: string;
  totalItems: number;
  updatedAt: string | null;
};

export type OrganizationResponse = {
  organizationId: string;
  name: string;
  phone: string | null;
  address: string | null;
};

export const cartApi = baseApi.injectEndpoints({
  endpoints: (builder) => ({
    getCart: builder.query<CartResponse, void>({
      query: () => "/v1/establishment/cart",
      providesTags: [{ type: "Cart", id: "CURRENT" }],
    }),
    addCartItem: builder.mutation<CartResponse, { productId: string; quantity?: number }>({
      query: (body) => ({ url: "/v1/establishment/cart/items", method: "POST", body }),
      invalidatesTags: [{ type: "Cart", id: "CURRENT" }],
    }),
    updateCartItem: builder.mutation<CartResponse, { itemId: string; quantity: number }>({
      query: ({ itemId, quantity }) => ({
        url: `/v1/establishment/cart/items/${itemId}`,
        method: "PATCH",
        body: { quantity },
      }),
      invalidatesTags: [{ type: "Cart", id: "CURRENT" }],
    }),
    removeCartItem: builder.mutation<CartResponse, string>({
      query: (itemId) => ({ url: `/v1/establishment/cart/items/${itemId}`, method: "DELETE" }),
      invalidatesTags: [{ type: "Cart", id: "CURRENT" }],
    }),
    getEstablishmentOrganization: builder.query<OrganizationResponse, void>({
      query: () => "/v1/establishment/organization",
      providesTags: [{ type: "Organization", id: "CURRENT" }],
    }),
    updateEstablishmentAddress: builder.mutation<OrganizationResponse, { address: string }>({
      query: (body) => ({ url: "/v1/establishment/organization/address", method: "PATCH", body }),
      invalidatesTags: [{ type: "Organization", id: "CURRENT" }],
    }),
  }),
});

export const {
  useGetCartQuery,
  useAddCartItemMutation,
  useUpdateCartItemMutation,
  useRemoveCartItemMutation,
  useGetEstablishmentOrganizationQuery,
  useUpdateEstablishmentAddressMutation,
} = cartApi;
