import { useQuery } from "@tanstack/react-query";

import { api } from "@/lib/api-client";
import type { RedirectResponse, SubscriptionResponse } from "@/types/api";

export const billingKeys = {
  subscription: ["billing", "subscription"] as const,
};

export function useSubscription() {
  return useQuery({
    queryKey: billingKeys.subscription,
    queryFn: () => api<SubscriptionResponse>("/billing/subscription"),
  });
}

export function startCheckout(): Promise<RedirectResponse> {
  return api<RedirectResponse>("/billing/checkout", { method: "POST" });
}

export function openBillingPortal(): Promise<RedirectResponse> {
  return api<RedirectResponse>("/billing/portal", { method: "POST" });
}
