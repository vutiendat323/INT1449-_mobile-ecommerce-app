import { api } from "@/lib/api";
import type { LoginRequest, TokenResponse, UserProfile } from "@/types";

export const authApi = {
  login: (data: LoginRequest) =>
    api.post<TokenResponse>("/auth/login", data).then((r) => r.data),

  getMe: () =>
    api.get<UserProfile>("/auth/me").then((r) => r.data),

  updateProfile: (data: Partial<UserProfile>) =>
    api.put<UserProfile>("/auth/me", data).then((r) => r.data),
};
