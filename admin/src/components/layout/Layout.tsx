import { useState } from "react";
import { Navigate, Outlet, useLocation } from "react-router-dom";
import { Menu } from "lucide-react";
import Sidebar from "./Sidebar";
import ErrorBoundary from "@/components/ErrorBoundary";
import { useAuthStore } from "@/store/auth";

export default function Layout() {
  // Subscribe to `token` (reactive primitive) so login/logout re-renders the
  // guard, then re-check liveness via the store method.
  const token = useAuthStore((s) => s.token);
  const checkAuth = useAuthStore((s) => s.isAuthenticated);
  const { pathname } = useLocation();
  const [sidebarOpen, setSidebarOpen] = useState(false);

  if (!token || !checkAuth()) {
    return <Navigate to="/login" replace />;
  }

  return (
    <div className="flex h-screen bg-surface overflow-hidden">
      {/* Mobile overlay */}
      {sidebarOpen && (
        <div
          className="fixed inset-0 bg-black/40 z-30 lg:hidden"
          onClick={() => setSidebarOpen(false)}
        />
      )}

      {/* Sidebar — always visible on lg+, drawer on mobile */}
      <div
        className={`fixed lg:static inset-y-0 left-0 z-40 transition-transform duration-300
          ${sidebarOpen ? "translate-x-0" : "-translate-x-full lg:translate-x-0"}`}
      >
        <Sidebar />
      </div>

      {/* Main content */}
      <main className="flex-1 overflow-y-auto min-w-0 lg:ml-[220px]">
        {/* Mobile top bar */}
        <div className="lg:hidden flex items-center gap-3 px-4 py-3 bg-white border-b border-border sticky top-0 z-20">
          <button
            onClick={() => setSidebarOpen(true)}
            className="p-2 rounded-xl text-text-secondary hover:bg-surface transition-colors"
          >
            <Menu size={20} />
          </button>
          <span className="font-semibold text-text-primary text-sm">Kutuku Admin</span>
        </div>

        <div className="p-4 lg:p-8 min-h-full">
          {/* Per-route boundary: a render crash on one page recovers when the
              user navigates elsewhere, instead of blanking the whole app. */}
          <ErrorBoundary resetKeys={[pathname]}>
            <Outlet />
          </ErrorBoundary>
        </div>
      </main>
    </div>
  );
}
