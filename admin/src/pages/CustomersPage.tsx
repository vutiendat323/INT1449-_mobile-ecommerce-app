import { useState, useCallback } from "react";
import { useSearchParams } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import { Search, Users, ShoppingBag, CheckCircle, XCircle, DollarSign, ExternalLink, Download, CheckSquare, Bell } from "lucide-react";
import { adminApi, type AdminUserDetail } from "@/api/admin";
import type { AdminOrder } from "@/types";
import { useDebounce } from "@/hooks/useDebounce";
import Header from "@/components/layout/Header";
import { Card } from "@/components/ui/Card";
import Input from "@/components/ui/Input";
import Button from "@/components/ui/Button";
import { Badge, StatusBadge } from "@/components/ui/Badge";
import { TableSkeleton } from "@/components/ui/Skeleton";
import Modal from "@/components/ui/Modal";
import { formatCurrency, formatDate, formatDateTime } from "@/lib/utils";

export default function CustomersPage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const q    = searchParams.get("q") ?? "";
  const page = Number(searchParams.get("page") ?? "1");
  const setQ    = (v: string) => setSearchParams((p) => { if (v) p.set("q", v); else p.delete("q"); p.set("page","1"); return p; });
  const setPage = (n: number) => setSearchParams((p) => { p.set("page", String(n)); return p; });

  const [selectedUserId, setSelectedUserId] = useState<number | null>(null);
  const [selectedIds, setSelectedIds]       = useState<Set<number>>(new Set());

  const toggleSelectUser = (id: number) =>
    setSelectedIds((prev) => { const next = new Set(prev); next.has(id) ? next.delete(id) : next.add(id); return next; });
  const toggleAllUsers = (list: { id: number }[]) =>
    setSelectedIds((prev) => prev.size === list.length ? new Set() : new Set(list.map((u) => u.id)));

  const exportCustomersCSV = useCallback((list: typeof users) => {
    const rows = [
      ["ID", "Username", "Email", "Họ tên", "Đơn hàng", "Tổng chi tiêu", "Trạng thái"],
      ...list.map((u) => [u.id, u.username, u.email, u.full_name ?? "", u.order_count, (u.total_spent ?? 0).toFixed(2), u.is_active ? "Hoạt động" : "Khoá"]),
    ];
    const csv = rows.map((r) => r.map((c) => `"${c}"`).join(",")).join("\n");
    const blob = new Blob(["﻿" + csv], { type: "text/csv;charset=utf-8;" });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a"); a.href = url;
    a.download = `customers_${new Date().toISOString().slice(0,10)}.csv`; a.click();
    URL.revokeObjectURL(url);
  }, []);

  const debouncedQ = useDebounce(q, 400);

  const { data, isLoading, isPlaceholderData } = useQuery({
    queryKey: ["admin-users", debouncedQ, page],
    queryFn: () => adminApi.getUsers({ q: debouncedQ || undefined, page, limit: 15 }),
    placeholderData: (prev) => prev,
  });

  const users = data?.items ?? [];
  const total = data?.total ?? 0;
  const totalPages = Math.ceil(total / 15);

  return (
    <>
      <Header
        title="Khách hàng"
        subtitle={`${total} tài khoản đã đăng ký`}
        actions={
          <Button variant="secondary" size="sm" onClick={() => exportCustomersCSV(users)}>
            <Download size={14} /> Xuất CSV
          </Button>
        }
      />

      <div className="flex items-center gap-4 mb-5">
        <Input
          placeholder="Tìm theo tên, email, username..."
          value={q}
          onChange={(e) => { setQ(e.target.value); }}
          leftIcon={<Search size={16} />}
          className="w-72"
          aria-label="Tìm kiếm khách hàng"
        />
        {selectedIds.size > 0 && (
          <div className="flex items-center gap-2 px-3 py-1.5 bg-primary-50 rounded-xl border border-primary-100">
            <CheckSquare size={14} className="text-primary" />
            <span className="text-xs font-medium text-primary">{selectedIds.size} đã chọn</span>
            <button onClick={() => exportCustomersCSV(users.filter((u) => selectedIds.has(u.id)))} className="text-xs text-primary hover:text-primary-dark ml-1">
              <Download size={12} className="inline" /> Xuất
            </button>
            <button onClick={() => setSelectedIds(new Set())} className="text-xs text-text-muted ml-1">✕</button>
          </div>
        )}
      </div>

      <Card className="p-0 overflow-hidden">
        {isLoading ? (
          <TableSkeleton rows={8} />
        ) : users.length === 0 ? (
          <div className="text-center py-16">
            <Users size={40} className="mx-auto text-text-muted mb-3" />
            <p className="text-text-secondary font-medium">Không tìm thấy khách hàng</p>
            {debouncedQ && (
              <p className="text-sm text-text-muted mt-1">Không có kết quả cho "{debouncedQ}"</p>
            )}
          </div>
        ) : (
          <div className={`overflow-x-auto relative ${isPlaceholderData ? "opacity-60" : ""}`}>
            {isPlaceholderData && (
              <div className="absolute inset-0 flex items-center justify-center z-10">
                <div className="w-6 h-6 border-2 border-primary border-t-transparent rounded-full animate-spin" />
              </div>
            )}
            <table className="w-full text-sm">
              <thead>
                <tr className="bg-surface border-b border-border">
                  <th className="py-3.5 px-3">
                    <input type="checkbox" aria-label="Chọn tất cả" className="w-4 h-4 rounded accent-primary"
                      checked={selectedIds.size === users.length && users.length > 0}
                      onChange={() => toggleAllUsers(users)} />
                  </th>
                  <th className="text-left py-3.5 px-4 text-xs font-semibold text-text-secondary">Khách hàng</th>
                  <th className="text-left py-3.5 px-4 text-xs font-semibold text-text-secondary">Email</th>
                  <th className="text-left py-3.5 px-4 text-xs font-semibold text-text-secondary">SĐT</th>
                  <th className="text-center py-3.5 px-4 text-xs font-semibold text-text-secondary">Đơn hàng</th>
                  <th className="text-right py-3.5 px-4 text-xs font-semibold text-text-secondary">Tổng chi tiêu</th>
                  <th className="text-left py-3.5 px-4 text-xs font-semibold text-text-secondary">Tham gia</th>
                  <th className="text-center py-3.5 px-4 text-xs font-semibold text-text-secondary">Trạng thái</th>
                  <th className="py-3.5 px-4" />
                </tr>
              </thead>
              <tbody>
                {users.map((user) => {
                  const initial = (user.full_name || user.username || "?")[0].toUpperCase();
                  return (
                    <tr key={user.id} className={`border-b border-border/50 hover:bg-surface/50 transition-colors ${selectedIds.has(user.id) ? "bg-primary-50/40" : ""}`}>
                      <td className="py-3.5 px-3">
                        <input type="checkbox" aria-label={`Chọn ${user.username}`}
                          className="w-4 h-4 rounded accent-primary"
                          checked={selectedIds.has(user.id)}
                          onChange={() => toggleSelectUser(user.id)} />
                      </td>
                      <td className="py-3.5 px-4">
                        <div className="flex items-center gap-3">
                          <div className="w-9 h-9 rounded-xl bg-primary-100 flex items-center justify-center shrink-0 overflow-hidden">
                            {user.avatar_url ? (
                              <img src={user.avatar_url} alt="" className="w-full h-full object-cover" />
                            ) : (
                              <span className="text-primary font-semibold text-sm">{initial}</span>
                            )}
                          </div>
                          <div>
                            <p className="font-medium text-text-primary text-xs">
                              {user.full_name || user.username}
                            </p>
                            <p className="text-[11px] text-text-secondary">@{user.username}</p>
                          </div>
                        </div>
                      </td>
                      <td className="py-3.5 px-4 text-text-secondary text-xs">{user.email}</td>
                      <td className="py-3.5 px-4 text-text-secondary text-xs">{user.phone || "—"}</td>
                      <td className="py-3.5 px-4 text-center">
                        <span className="inline-flex items-center gap-1 bg-primary-50 text-primary px-2 py-1 rounded-lg text-xs font-medium">
                          <ShoppingBag size={10} /> {user.order_count}
                        </span>
                      </td>
                      <td className="py-3.5 px-4 text-right">
                        <span className="text-xs font-semibold text-text-primary">
                          {user.total_spent > 0 ? formatCurrency(user.total_spent) : "—"}
                        </span>
                      </td>
                      <td className="py-3.5 px-4 text-text-secondary text-xs whitespace-nowrap">
                        {formatDate(user.created_at)}
                      </td>
                      <td className="py-3.5 px-4 text-center">
                        {user.is_active ? (
                          <Badge variant="success" className="gap-1 text-[10px]">
                            <CheckCircle size={10} /> Hoạt động
                          </Badge>
                        ) : (
                          <Badge variant="danger" className="gap-1 text-[10px]">
                            <XCircle size={10} /> Đã khoá
                          </Badge>
                        )}
                      </td>
                      <td className="py-3.5 px-4 text-center">
                        <button
                          onClick={() => setSelectedUserId(user.id)}
                          className="p-1.5 rounded-lg text-text-secondary hover:text-primary hover:bg-primary-50 transition-colors"
                          title="Xem chi tiết"
                        >
                          <ExternalLink size={14} />
                        </button>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
      </Card>

      {/* Pagination */}
      {totalPages > 1 && (
        <div className="flex items-center justify-center gap-2 mt-4">
          <Button variant="outline" size="sm" disabled={page === 1} onClick={() => setPage(page - 1)}>
            ‹ Trước
          </Button>
          <span className="text-sm text-text-secondary px-2">{page} / {totalPages}</span>
          <Button variant="outline" size="sm" disabled={page === totalPages} onClick={() => setPage(page + 1)}>
            Sau ›
          </Button>
        </div>
      )}

      {/* Customer Detail Modal */}
      <CustomerDetailModal
        userId={selectedUserId}
        onClose={() => setSelectedUserId(null)}
      />
    </>
  );
}

function CustomerDetailModal({
  userId,
  onClose,
}: {
  userId: number | null;
  onClose: () => void;
}) {
  const { data: user, isLoading } = useQuery({
    queryKey: ["admin-user-detail", userId],
    queryFn: () => adminApi.getUserDetail(userId!),
    enabled: !!userId,
  });

  return (
    <Modal
      open={!!userId}
      onClose={onClose}
      title="Chi tiết khách hàng"
      className="max-w-lg"
    >
      {isLoading && (
        <div className="space-y-3 py-4">
          <TableSkeleton rows={3} />
        </div>
      )}
      {user && <CustomerDetail user={user} />}
    </Modal>
  );
}

function CustomerDetail({ user }: { user: AdminUserDetail }) {
  const initial = (user.full_name || user.username || "?")[0].toUpperCase();
  return (
    <div className="space-y-5">
      {/* Profile */}
      <div className="flex items-center gap-4">
        <div className="w-16 h-16 rounded-2xl bg-primary-100 flex items-center justify-center shrink-0 overflow-hidden">
          {user.avatar_url ? (
            <img src={user.avatar_url} alt="" className="w-full h-full object-cover" />
          ) : (
            <span className="text-primary font-bold text-xl">{initial}</span>
          )}
        </div>
        <div>
          <p className="font-semibold text-text-primary">{user.full_name || user.username}</p>
          <p className="text-sm text-text-secondary">{user.email}</p>
          {user.phone && <p className="text-sm text-text-secondary">{user.phone}</p>}
          <p className="text-xs text-text-muted mt-0.5">Tham gia {formatDate(user.created_at)}</p>
        </div>
        <div className="ml-auto">
          {user.is_active ? (
            <Badge variant="success" className="gap-1">
              <CheckCircle size={11} /> Hoạt động
            </Badge>
          ) : (
            <Badge variant="danger" className="gap-1">
              <XCircle size={11} /> Đã khoá
            </Badge>
          )}
        </div>
      </div>

      {/* Stats */}
      <div className="grid grid-cols-2 gap-3">
        <div className="bg-primary-50 rounded-xl p-3 flex items-center gap-3">
          <div className="w-9 h-9 bg-primary/10 rounded-xl flex items-center justify-center">
            <ShoppingBag size={16} className="text-primary" />
          </div>
          <div>
            <p className="text-xs text-text-secondary">Đơn hàng</p>
            <p className="text-lg font-bold text-primary">{user.order_count}</p>
          </div>
        </div>
        <div className="bg-emerald-50 rounded-xl p-3 flex items-center gap-3">
          <div className="w-9 h-9 bg-emerald-100 rounded-xl flex items-center justify-center">
            <DollarSign size={16} className="text-emerald-600" />
          </div>
          <div>
            <p className="text-xs text-text-secondary">Tổng chi tiêu</p>
            <p className="text-base font-bold text-emerald-600">
              {user.total_spent > 0 ? formatCurrency(user.total_spent) : "—"}
            </p>
          </div>
        </div>
      </div>

      {/* Notification preferences (read-only) */}
      <div>
        <p className="text-xs font-semibold text-text-secondary mb-2 flex items-center gap-1.5">
          <Bell size={12} /> Tuỳ chọn thông báo
        </p>
        <div className="flex flex-wrap gap-2">
          <NotifPrefBadge label="Thanh toán" on={user.notif_payment} />
          <NotifPrefBadge label="Vận chuyển" on={user.notif_tracking} />
          <NotifPrefBadge label="Hoàn tất đơn" on={user.notif_complete_order} />
          <NotifPrefBadge label="Tổng (bật/tắt)" on={user.notif_enabled} />
        </div>
      </div>

      {/* Recent orders */}
      {user.recent_orders.length > 0 && (
        <div>
          <p className="text-xs font-semibold text-text-secondary mb-2">
            Đơn hàng gần đây ({user.recent_orders.length})
          </p>
          <div className="space-y-2 max-h-56 overflow-y-auto scrollbar-thin">
            {user.recent_orders.map((order: AdminOrder) => (
              <div key={order.id} className="flex items-center justify-between bg-surface rounded-xl px-3 py-2.5">
                <div>
                  <p className="text-xs font-medium text-primary font-mono">{order.order_number}</p>
                  <p className="text-[11px] text-text-secondary">{formatDateTime(order.created_at)}</p>
                </div>
                <div className="flex items-center gap-2">
                  <span className="text-xs font-semibold text-text-primary">
                    {formatCurrency(order.total_price)}
                  </span>
                  <StatusBadge status={order.status} />
                </div>
              </div>
            ))}
          </div>
        </div>
      )}
    </div>
  );
}

function NotifPrefBadge({ label, on }: { label: string; on: boolean }) {
  return (
    <Badge variant={on ? "success" : "default"} className="gap-1 text-[11px]">
      {on ? <CheckCircle size={11} /> : <XCircle size={11} />}
      {label}
    </Badge>
  );
}
