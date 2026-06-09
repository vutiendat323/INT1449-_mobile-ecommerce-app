import { create } from "zustand";
import { persist } from "zustand/middleware";
import type { UserProfile } from "@/types";

interface AuthState {
  token: string | null;
  user: UserProfile | null;
  setAuth: (token: string, refreshToken: string, user: UserProfile) => void;
  logout: () => void;
  isAuthenticated: () => boolean;
}

function isTokenAlive(token: string): boolean {
  try {
    const payload = JSON.parse(atob(token.split(".")[1]));
    return typeof payload.exp === "number" && payload.exp * 1000 > Date.now();
  } catch {
    return false;
  }
}

export const useAuthStore = create<AuthState>()(
  persist(
    (set, get) => ({
      token: null,
      user: null,
      setAuth: (token, refreshToken, user) => {
        localStorage.setItem("access_token", token);
        localStorage.setItem("refresh_token", refreshToken);
        set({ token, user });
      },
      logout: () => {
        localStorage.removeItem("access_token");
        localStorage.removeItem("refresh_token");
        set({ token: null, user: null });
      },
      isAuthenticated: () => {
        const token = get().token;
        if (!token) return false;
        if (!isTokenAlive(token)) {
          // Access token expired — but if we still hold a refresh token, stay
          // authenticated; the API interceptor refreshes transparently on the
          // next request. Only sign out if there's nothing left to refresh with.
          if (localStorage.getItem("refresh_token")) return true;
          localStorage.removeItem("access_token");
          set({ token: null, user: null });
          return false;
        }
        return true;
      },
    }),
    {
      name: "kutuku-admin-auth",
      partialize: (state) => ({ token: state.token, user: state.user }),
    }
  )
);
