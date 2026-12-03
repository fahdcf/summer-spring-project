import { baseApi } from "../baseApi";

export type OrderPortal = "establishment" | "supplier";
export type OrderStatus = "PENDING" | "CONFIRMED" | "IN_PREPARATION" | "SHIPPED" | "DELIVERED" | "COMPLETED" | "CANCELLED";

type OrderSummary = {
  id: string;
  number: string;
  partnerName: string | null;
  status: OrderStatus;
  subtotal: number | null;
  currency: string;
  createdAt: string;
};

type OrderDetail = {
  order: OrderSummary;
  commissionAmount: number | null;
  commissionStatus: string;
  deliveryAddress: string | null;
  notes: string | null;
  lines: { id: string; name: string | null; quantity: number; unitPrice: number; total: number }[];
  events: { id: string; status: OrderStatus; actor: string; createdAt: string }[];
};

type OrderPage = { content: OrderSummary[]; page: number; totalPages: number };

export const orderApi = baseApi.injectEndpoints({
  endpoints: (builder) => ({
    checkout: builder.mutation<
      { groupId: string; orders: { id: string; number: string }[] },
      { key: string; notes: string; cartUpdatedAt: string | null }
    >({
      query: ({ key, ...body }) => ({
        url: "/v1/establishment/checkout",
        method: "POST",
        headers: { "Idempotency-Key": key },
        body,
      }),
      invalidatesTags: (_result, error) => error ? [] : ["Cart", "Order"],
    }),
    getOrders: builder.query<OrderPage, { portal: OrderPortal; page: number }>({
      query: ({ portal, page }) => ({ url: `/v1/${portal}/orders`, params: { page } }),
      providesTags: ["Order"],
    }),
    getOrder: builder.query<OrderDetail, { portal: OrderPortal; id: string }>({
      query: ({ portal, id }) => `/v1/${portal}/orders/${id}`,
      providesTags: ["Order"],
    }),
    cancelOrder: builder.mutation<OrderDetail, string>({
      query: (id) => ({ url: `/v1/establishment/orders/${id}/cancel`, method: "POST" }),
      invalidatesTags: (_result, error) => error ? [] : ["Order"],
    }),
    fulfillOrder: builder.mutation<OrderDetail, { id: string; status: OrderStatus }>({
      query: ({ id, status }) => ({ url: `/v1/supplier/orders/${id}/status`, method: "PATCH", body: { status } }),
      invalidatesTags: (_result, error) => error ? [] : ["Order"],
    }),
  }),
});

export const { useCheckoutMutation, useGetOrdersQuery, useGetOrderQuery, useCancelOrderMutation, useFulfillOrderMutation } = orderApi;
