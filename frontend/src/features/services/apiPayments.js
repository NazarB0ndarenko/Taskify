import apiClient from "./apiClient";

export async function getCheckoutSession() {
  const response = await apiClient.post("/payments/create-checkout-session", {});
  return response.data.checkoutUrl;
}
