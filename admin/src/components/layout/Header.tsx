import { Bell, Package, CheckCheck } from "lucide-react";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import { useState, useRef, useEffect } from "react";
import { adminApi } from "@/api/admin";
import { useAuthStore } from "@/store/auth";

interface HeaderProps {
  title: string;
  subtitle?: string;
  actions?: React.ReactNode;
}

export default function Header({ title, subtitle, actions }: HeaderProps) {
  const user = useAuthStore((s) => s.user);
  const qc = useQueryClient();
  const [open, setOpen] = useState(false);
  const ref = useRef<HTMLDivElement>(null);

  // Close dropdown when clicking outside
  useEffect(() => {
    function handle(e: MouseEvent) {
      if (ref.current && !ref.current.contains(e.target as Node)) setOpen(false);
    }
    document.addEventListener("mousedown", handle);
    return () => document.removeEventListener("mousedown", handle);
  }, []);

  const { data: stats } = useQuery({
    queryKey: ["admin-stats"],
    queryFn: adminApi.getStats,
    staleTime: 60_000,
    refetchInterval: 120_000,
  });

  // Fetch recent notifications for the dropdown
  const { data: notifData } = useQuery({
    queryKey: ["admin-notifications"],
    queryFn: () => adminApi.getNotifications({ limit: 8 }),
    staleTime: 30_000,
    enabled: open, // only fetch when dropdown is open
  });

  const markAllMutation = useMutation({
    mutationFn: adminApi.markAllNotificationsRead,
    onSuccess: () => qc.invalidateQueries({ queryKey: ["admin-notifications"] }),
  });

  const pendingCount = stats?.pending_orders ?? 0;
  const notifications = notifData?.items ?? [];
  const unreadCount = notifData?.unread_count ?? pendingCount;

  return (
    <header className="flex items-center justify-between mb-6">
      <div>
        <h1 className="text-xl font-semibold text-text-primary">{title}</h1>
        {subtitle && (
          <p className="text-sm text-text-secondary mt-0.5">{subtitle}</p>
        )}
      </div>

      <div className="flex items-center gap-3">
        {actions}

        {/* Notification Bell with dropdown */}
        <div ref={ref} className="relative">
          <button
            onClick={() => setOpen((v) => !v)}
            aria-label={`Thông báo${unreadCount > 0 ? `, ${unreadCount} chưa đọc` : ""}`}
            aria-haspopup="true"
            aria-expanded={open}
            className="relative p-2.5 rounded-xl bg-white border border-border text-text-secondary hover:text-primary hover:border-primary transition-all shadow-sm"
          >
            <Bell size={18} aria-hidden="true" />
            {unreadCount > 0 && (
              <span className="absolute -top-1 -right-1 w-4 h-4 bg-red-500 text-white text-[9px] font-bold rounded-full flex items-center justify-center leading-none" aria-hidden="true">
                {unreadCount > 9 ? "9+" : unreadCount}
              </span>
            )}
          </button>

          {open && (
            <div
              role="dialog"
              aria-label="Thông báo"
              aria-modal="false"
              className="absolute right-0 top-full mt-2 w-80 bg-white rounded-2xl shadow-lg border border-border z-50 overflow-hidden"
              onKeyDown={(e) => { if (e.key === "Escape") setOpen(false); }}
            >
              {/* Header */}
              <div className="flex items-center justify-between px-4 py-3 border-b border-border">
                <span className="text-sm font-semibold text-text-primary">
                  Thông báo{unreadCount > 0 && <span className="ml-1.5 text-xs text-red-500">({unreadCount} mới)</span>}
                </span>
                {unreadCount > 0 && (
                  <button
                    onClick={() => markAllMutation.mutate()}
                    className="flex items-center gap-1 text-xs text-primary hover:text-primary-dark transition-colors"
                  >
                    <CheckCheck size={13} /> Đọc tất cả
                  </button>
                )}
              </div>

              {/* List */}
              <div className="max-h-80 overflow-y-auto divide-y divide-border">
                {notifications.length === 0 ? (
                  <div className="text-center py-8 text-text-muted text-sm">
                    <Bell size={24} className="mx-auto mb-2 opacity-40" />
                    Không có thông báo
                  </div>
                ) : (
                  notifications.map((n) => (
                    <div
                      key={n.id}
                      className={`px-4 py-3 hover:bg-surface transition-colors ${!n.is_read ? "bg-primary-50/30" : ""}`}
                    >
                      <div className="flex items-start gap-2.5">
                        <div className={`mt-0.5 p-1.5 rounded-lg flex-shrink-0 ${!n.is_read ? "bg-primary-100" : "bg-surface"}`}>
                          <Package size={13} className={!n.is_read ? "text-primary" : "text-text-muted"} />
                        </div>
                        <div className="flex-1 min-w-0">
                          <p className={`text-xs leading-snug ${!n.is_read ? "font-semibold text-text-primary" : "text-text-secondary"}`}>
                            {n.title}
                          </p>
                          <p className="text-[11px] text-text-muted mt-0.5 line-clamp-2">{n.message}</p>
                          <p className="text-[10px] text-text-muted mt-1">{formatRelative(n.created_at)}</p>
                        </div>
                        {!n.is_read && (
                          <span className="w-2 h-2 rounded-full bg-primary flex-shrink-0 mt-1" />
                        )}
                      </div>
                    </div>
                  ))
                )}
              </div>

              {/* Footer */}
              {pendingCount > 0 && (
                <div className="px-4 py-2.5 border-t border-border bg-amber-50/50 text-xs text-amber-700 font-medium">
                  ⚠️ {pendingCount} đơn hàng đang chờ xác nhận
                </div>
              )}
            </div>
          )}
        </div>

        <div className="flex items-center gap-2.5 pl-3 border-l border-border">
          <div className="w-9 h-9 rounded-xl bg-primary-100 flex items-center justify-center overflow-hidden">
            {user?.avatar_url ? (
              <img src={user.avatar_url} alt="avatar" className="w-full h-full object-cover" />
            ) : (
              <span className="text-primary font-semibold text-sm">
                {(user?.full_name || user?.username || "A")[0].toUpperCase()}
              </span>
            )}
          </div>
          <div className="hidden sm:block">
            <p className="text-sm font-medium text-text-primary leading-tight">
              {user?.full_name || user?.username}
            </p>
            <p className="text-xs text-text-secondary">Admin</p>
          </div>
        </div>
      </div>
    </header>
  );
}

function formatRelative(iso: string): string {
  try {
    const diff = Date.now() - new Date(iso).getTime();
    const m = Math.floor(diff / 60000);
    const h = Math.floor(m / 60);
    const d = Math.floor(h / 24);
    if (m < 1) return "Vừa xong";
    if (m < 60) return `${m} phút trước`;
    if (h < 24) return `${h} giờ trước`;
    return `${d} ngày trước`;
  } catch {
    return iso;
  }
}
