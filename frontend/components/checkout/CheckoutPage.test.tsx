import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";

import { CheckoutPage } from "./CheckoutPage";

const mocks = vi.hoisted(() => ({
  checkout: vi.fn(),
  replace: vi.fn(),
  refetch: vi.fn(),
  address: "12 Market Street" as string | null,
}));

vi.mock("next/navigation", () => ({ useRouter: () => ({ replace: mocks.replace }) }));
vi.mock("@/src/redux/api/orderApi", () => ({
  useCheckoutMutation: () => [mocks.checkout, { isLoading: false }],
}));
vi.mock("@/src/redux/baseApi", () => ({
  useMeQuery: () => ({ data: { role: "STAFF" } }),
}));
vi.mock("@/components/checkout/DeliveryAddressForm", () => ({ DeliveryAddressForm: () => null }));
vi.mock("@/src/redux/api/cartApi", () => ({
  useGetEstablishmentOrganizationQuery: () => ({
    data: { address: mocks.address },
    refetch: mocks.refetch,
  }),
  useGetCartQuery: () => ({
    data: {
      id: "cart-1",
      updatedAt: "2026-01-01T10:00:00Z",
      suppliers: [{
        supplierOrgId: "supplier-1", supplierName: "Supplier", currency: "MAD", subtotal: "20",
        lines: [{ id: "item-1", title: "Supplies", unitPrice: "10", quantity: 2, lineTotal: "20", currency: "MAD" }],
      }],
      totalAmount: "20",
      currency: "MAD",
    },
    refetch: mocks.refetch,
  }),
}));

describe("Checkout", () => {
  beforeEach(() => {
    vi.resetAllMocks();
    window.sessionStorage.clear();
    mocks.address = "12 Market Street";
  });

  it("keeps the same key when retrying and submits no client prices", async () => {
    mocks.checkout
      .mockReturnValueOnce({ unwrap: () => Promise.reject({ status: "FETCH_ERROR" }) })
      .mockReturnValueOnce({ unwrap: () => Promise.resolve({ groupId: "receipt" }) });
    const { unmount } = render(<CheckoutPage locale="en" />);
    const confirm = screen.getByRole("button", { name: "Confirm order" });
    fireEvent.click(confirm);
    await screen.findByRole("alert");
    unmount();
    render(<CheckoutPage locale="en" />);
    fireEvent.click(screen.getByRole("button", { name: "Confirm order" }));

    await waitFor(() => expect(mocks.replace).toHaveBeenCalledWith("/en/establishment/orders"));
    expect(mocks.checkout).toHaveBeenCalledTimes(2);
    expect(mocks.checkout.mock.calls[0][0]).toEqual({
      key: expect.any(String), cartUpdatedAt: "2026-01-01T10:00:00Z", notes: "",
    });
    expect(mocks.checkout.mock.calls[1][0]).toEqual(mocks.checkout.mock.calls[0][0]);
  });

  it("explains the missing address and disables ordering for staff", () => {
    mocks.address = null;
    render(<CheckoutPage locale="en" />);
    expect(screen.getByText("Ask an owner or manager to add your delivery address.")).toBeVisible();
    expect(screen.getByRole("button", { name: "Confirm order" })).toBeDisabled();
  });
});
