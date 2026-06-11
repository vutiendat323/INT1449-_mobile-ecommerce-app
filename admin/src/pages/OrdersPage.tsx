import { useState, useCallback } from "react";
import { useSearchParams } from "react-router-dom";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import { ChevronDown, ShoppingBag, MapPin, Package, Download, CheckSquare, Search, Calendar } from "lucide-react";
import { adminApi } from "@/api/admin";
import { getErrorMessage } from "@/lib/api";
import type { AdminOrder, OrderStatus } from "@/types";
import { useToast } from "@/components/ui/Toast";
import Header from "@/components/layout/Header";
import { Card } from "@/components/ui/Card";
import Button from "@/components/ui/Button";
import { StatusBadge } from "@/components/ui/Badge";
import { TableSkeleton } from "@/components/ui/Skeleton";
import Modal from "@/components/ui/Modal";
import Select from "@/components/ui/Select";
import { formatCurrency, formatDateTime } from "@/lib/utils";

const STATUS_OPTIONS: OrderStatus[] = [
  "Ordered",
  "Confirmed",
  "Shipped",
  "Delivered",
  "Cancelled",
];

const STATUS_LABELS: Record<OrderStatus, string> = {
  Ordered: "Đã đặt",
  Confirmed: "Xác nhận",
  Shipped: "Đang giao",
  Delivered: "Đã giao",
  Cancelled: "Đã huỷ",
};

// Mirrors the backend VALID_TRANSITIONS so the dropdown only offers legal moves
// (the backend still enforces this; this is purely for UX).
const VALID_TRANSITIONS: Record<OrderStatus, OrderStatus[]> = {
  Ordered: ["Confirmed", "Cancelled"],
  Confirmed: ["Shipped", "Cancelled"],
  Shipped: ["Delivered"],
  Delivered: [],
  Cancelled: [],
};

export default function OrdersPage() {
  const qc = useQueryClient();
  const { toast } = useToast();
  const [searchParams, setSearchParams] = useSearchParams();
  // All filters + page persisted in URL
  const statusFilter = searchParams.get("status") ?? "";
  const q            = searchParams.get("q") ?? "";
  const dateFrom     = searchParams.get("from") ?? "";
  const dateTo       = searchParams.get("to") ?? "";
  const page         = Number(searchParams.get("page") ?? "1");

  const setParam = (key: string, value: string) =>
    setSearchParams((p) => { if (value) p.set(key, value); else p.delete(key); p.set("page", "1"); return p; });
  const setStatusFilter = (s: string) => setParam("status", s);
  const setQ            = (v: string) => setParam("q", v);
  const setDateFrom     = (v: string) => setParam("from", v);
  const setDateTo       = (v: string) => setParam("to", v);
  const clearFilters    = () =>
    setSearchParams({ page: "1" });
  const hasFilters      = !!statusFilter || !!q || !!dateFrom || !!dateTo;
  const setPage = (n: number | ((prev: number) => number)) =>
    setSearchParams((p) => {
      const next = typeof n === "function" ? n(Number(p.get("page") ?? "1")) : n;
      p.set("page", String(next));
      return p;
    });
  const [detailOrder, setDetailOrder] = useState<AdminOrder | null>(null);
  const [statusTarget, setStatusTarget] = useState<AdminOrder | null>(null);
  const [newStatus, setNewStatus] = useState<OrderStatus>("Ordered");
  const [selectedIds, setSelectedIds] = useState<Set<number>>(new Set());

  const toggleSelect = (id: number) =>
    setSelectedIds((prev) => {
      const next = new Set(prev);
      next.has(id) ? next.delete(id) : next.add(id);
      return next;
    });

  const toggleAll = (orders: AdminOrder[]) =>
    setSelectedIds((prev) =>
      prev.size === orders.length ? new Set() : new Set(orders.map((o) => o.id))
    );

  // CSV export helper
  const exportCSV = useCallback((orders: AdminOrder[]) => {
    const rows = [
      ["Mã đơn", "Khách hàng", "Email", "Ngày đặt", "Sản phẩm", "Tổng tiền", "Trạng thái", "Thanh toán"],
      ...orders.map((o) => [
        o.order_number,
        o.user_name ?? "",
        o.user_email ?? "",
        new Date(o.created_at).toLocaleDateString("vi-VN"),
        o.items.length,
        (o.total_price ?? 0).toFixed(2),
        STATUS_LABELS[o.status as OrderStatus] ?? o.status,
        o.payment_method ?? "COD",
      ]),
    ];
    const csv = rows.map((r) => r.map((c) => `"${c}"`).join(",")).join("\n");
    const blob = new Blob(["﻿" + csv], { type: "text/csv;charset=utf-8;" });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = `orders_${new Date().toISOString().slice(0, 10)}.csv`;
    a.click();
    URL.revokeObjectURL(url);
    toast(`Đã xuất ${orders.length} đơn hàng ra CSV`);
  }, [toast]);

  const { data, isLoading, isPlaceholderData } = useQuery({
    queryKey: ["admin-orders", statusFilter, q, dateFrom, dateTo, page],
    queryFn: () =>
      adminApi.getOrders({ status: statusFilter || undefined, page, limit: 15 }),
    placeholderData: (prev) => prev,
  });

  // Client-side filter by order_number / customer name / date range
  const allOrders = data?.items ?? [];
  const filteredOrders = allOrders.filter((o) => {
    if (q) {
      const lq = q.toLowerCase();
      const match = o.order_number.toLowerCase().includes(lq)
        || (o.user_name ?? "").toLowerCase().includes(lq)
        || (o.user_email ?? "").toLowerCase().includes(lq);
      if (!match) return false;
    }
    if (dateFrom && new Date(o.created_at) < new Date(dateFrom)) return false;
    if (dateTo   && new Date(o.created_at) > new Date(dateTo + "T23:59:59")) return false;
    return true;
  });

  const statusMutation = useMutation({
    mutationFn: ({ id, status }: { id: number; status: string }) =>
      adminApi.updateOrderStatus(id, status),
    onSuccess: (updated) => {
      qc.invalidateQueries({ queryKey: ["admin-orders"] });
      qc.invalidateQueries({ queryKey: ["admin-stats"] });
      setStatusTarget(null);
      toast(`Đã cập nhật đơn ${updated.order_number} → ${STATUS_LABELS[updated.status as OrderStatus] ?? updated.status}`);
    },
    onError: (err) => toast(getErrorMessage(err, "Cập nhật trạng thái thất bại"), "error"),
  });

  const orders = filteredOrders;
  const total = data?.total ?? 0;
  const totalPages = Math.ceil(total / 15);

  return (
    <>
      <Header
        title="Đơn hàng"
        subtitle={`${total} đơn hàng tổng cộng`}
        actions={
          <Button variant="secondary" size="sm" onClick={() => exportCSV(orders)}>
            <Download size={14} /> Xuất CSV
          </Button>
        }
      />

      {/* Status tabs */}
      <div className="flex flex-wrap gap-2 mb-5">
        {["", ...STATUS_OPTIONS].map((s) => {
          const count = s ? (data ? undefined : undefined) : total;
          return (
            <button
              key={s}
              onClick={() => setStatusFilter(s)}
              className={`px-3.5 py-2 rounded-xl text-xs font-medium transition-all ${
                statusFilter === s
                  ? "bg-primary text-white shadow-sm"
                  : "bg-white border border-border text-text-secondary hover:border-primary hover:text-primary"
              }`}
            >
              {s ? STATUS_LABELS[s as OrderStatus] : "Tất cả"}
              {!s && count !== undefined && (
                <span className="ml-1.5 text-[10px] opacity-70">({count})</span>
              )}
            </button>
          );
        })}
      </div>

      {/* Advanced filter bar */}
      <div className="flex flex-wrap items-center gap-2 mb-4">
        <div className="relative">
          <Search size={14} className="absolute left-3 top-1/2 -translate-y-1/2 text-text-muted" />
          <input
            aria-label="Tìm đơn hàng"
            className="pl-8 pr-3 h-9 rounded-xl border border-border bg-white text-sm focus:outline-none focus:ring-2 focus:ring-primary/30 focus:border-primary w-56"
            placeholder="Mã đơn / khách hàng / email..."
            value={q}
            onChange={(e) => setQ(e.target.value)}
          />
        </div>
        <div className="flex items-center gap-1">
          <Calendar size={14} className="text-text-muted" />
          <input
            type="date"
            aria-label="Từ ngày"
            className="h-9 rounded-xl border border-border bg-white text-sm px-3 focus:outline-none focus:ring-2 focus:ring-primary/30 focus:border-primary"
            value={dateFrom}
            onChange={(e) => setDateFrom(e.target.value)}
          />
          <span className="text-text-muted text-sm">—</span>
          <input
            type="date"
            aria-label="Đến ngày"
            className="h-9 rounded-xl border border-border bg-white text-sm px-3 focus:outline-none focus:ring-2 focus:ring-primary/30 focus:border-primary"
            value={dateTo}
            onChange={(e) => setDateTo(e.target.value)}
          />
        </div>
        {hasFilters && (
          <button
            onClick={clearFilters}
            className="h-9 px-3 rounded-xl text-xs font-medium text-red-500 hover:bg-red-50 border border-red-200 transition-colors"
          >
            Xoá bộ lọc
          </button>
        )}
      </div>

      {/* Table */}
      <Card className="p-0 overflow-hidden relative">
        {isPlaceholderData && (
          <div className="absolute inset-0 bg-white/60 z-10 flex items-center justify-center rounded-2xl">
            <div className="w-6 h-6 border-2 border-primary border-t-transparent rounded-full animate-spin" />
          </div>
        )}
        {isLoading ? (
          <TableSkeleton rows={8} />
        ) : orders.length === 0 ? (
          <div className="text-center py-16">
            <ShoppingBag size={40} className="mx-auto text-text-muted mb-3" />
            <p className="text-text-secondary font-medium">Không có đơn hàng nào</p>
            {statusFilter && (
              <p className="text-sm text-text-muted mt-1">
                Không có đơn hàng nào với trạng thái "{STATUS_LABELS[statusFilter as OrderStatus]}"
              </p>
            )}
          </div>
        ) : (
          <>
          {/* Bulk action bar */}
          {selectedIds.size > 0 && (
            <div className="flex items-center gap-3 px-4 py-2.5 bg-primary-50 border-b border-primary-100">
              <CheckSquare size={15} className="text-primary" />
              <span className="text-sm font-medium text-primary">{selectedIds.size} đơn đã chọn</span>
              <button
                onClick={() => exportCSV(orders.filter((o) => selectedIds.has(o.id)))}
                className="ml-auto flex items-center gap-1.5 text-xs font-medium text-primary hover:text-primary-dark transition-colors"
              >
                <Download size={13} /> Xuất CSV đã chọn
              </button>
              <button
                onClick={() => setSelectedIds(new Set())}
                className="text-xs text-text-muted hover:text-text-secondary transition-colors"
              >
                Bỏ chọn
              </button>
            </div>
          )}

          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <thead>
                <tr className="bg-surface border-b border-border">
                  <th className="py-3.5 px-3">
                    <input
                      type="checkbox"
                      className="w-4 h-4 rounded accent-primary"
                      checked={selectedIds.size === orders.length && orders.length > 0}
                      onChange={() => toggleAll(orders)}
                    />
                  </th>
                  <th className="text-left py-3.5 px-4 text-xs font-semibold text-text-secondary">Mã đơn</th>
                  <th className="text-left py-3.5 px-4 text-xs font-semibold text-text-secondary">Khách hàng</th>
                  <th className="text-left py-3.5 px-4 text-xs font-semibold text-text-secondary">Ngày đặt</th>
                  <th className="text-center py-3.5 px-4 text-xs font-semibold text-text-secondary">Sản phẩm</th>
                  <th className="text-right py-3.5 px-4 text-xs font-semibold text-text-secondary">Tổng tiền</th>
                  <th className="text-center py-3.5 px-4 text-xs font-semibold text-text-secondary">Trạng thái</th>
                  <th className="text-center py-3.5 px-4 text-xs font-semibold text-text-secondary">Hành động</th>
                </tr>
              </thead>
              <tbody>
                {orders.map((order) => (
                  <tr key={order.id} className={`border-b border-border/50 hover:bg-surface/50 transition-colors ${selectedIds.has(order.id) ? "bg-primary-50/40" : ""}`}>
                    <td className="py-4 px-3">
                      <input
                        type="checkbox"
                        className="w-4 h-4 rounded accent-primary"
                        checked={selectedIds.has(order.id)}
                        onChange={() => toggleSelect(order.id)}
                      />
                    </td>
                    <td className="py-4 px-4">
                      <button
                        onClick={() => setDetailOrder(order)}
                        className="font-medium text-primary hover:underline font-mono text-xs"
                      >
                        {order.order_number}
                      </button>
                    </td>
                    <td className="py-4 px-4">
                      <p className="font-medium text-text-primary text-xs">
                        {order.user_name || `User #${order.user_id}`}
                      </p>
                      <p className="text-[11px] text-text-secondary">{order.user_email}</p>
                    </td>
                    <td className="py-4 px-4 text-text-secondary text-xs whitespace-nowrap">
                      {formatDateTime(order.created_at)}
                    </td>
                    <td className="py-4 px-4 text-center">
                      <span className="inline-flex items-center gap-1 bg-surface text-text-secondary px-2 py-1 rounded-lg text-xs">
                        <Package size={11} /> {order.items.length}
                      </span>
                    </td>
                    <td className="py-4 px-4 text-right font-semibold text-text-primary text-xs whitespace-nowrap">
                      {formatCurrency(order.total_price)}
                    </td>
                    <td className="py-4 px-4 text-center">
                      <StatusBadge status={order.status} />
                    </td>
                    <td className="py-4 px-4 text-center">
                      <Button
                        variant="ghost"
                        size="sm"
                        onClick={() => {
                          setStatusTarget(order);
                          // Default to the first legal next state, if any.
                          const next = VALID_TRANSITIONS[order.status as OrderStatus];
                          setNewStatus(next.length ? next[0] : (order.status as OrderStatus));
                        }}
                        className="text-xs"
                      >
                        <ChevronDown size={13} /> Cập nhật
                      </Button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          </>
        )}
      </Card>

      {/* Pagination */}
      {totalPages > 1 && (
        <div className="flex items-center justify-center gap-2 mt-4">
          <Button variant="outline" size="sm" disabled={page === 1} onClick={() => setPage((p) => p - 1)}>
            ‹ Trước
          </Button>
          <span className="text-sm text-text-secondary px-2">
            {page} / {totalPages}
          </span>
          <Button variant="outline" size="sm" disabled={page === totalPages} onClick={() => setPage((p) => p + 1)}>
            Sau ›
          </Button>
        </div>
      )}

      {/* Order Detail Modal */}
      <Modal
        open={!!detailOrder}
        onClose={() => setDetailOrder(null)}
        title={`Đơn hàng ${detailOrder?.order_number ?? ""}`}
        className="max-w-lg"
      >
        {detailOrder && <OrderDetail order={detailOrder} />}
      </Modal>

      {/* Status Update Modal */}
      <Modal
        open={!!statusTarget}
        onClose={() => setStatusTarget(null)}
        title="Cập nhật trạng thái"
        className="max-w-sm"
        footer={
          <>
            <Button variant="outline" onClick={() => setStatusTarget(null)} disabled={statusMutation.isPending}>
              Huỷ
            </Button>
            <Button
              onClick={() => statusTarget && statusMutation.mutate({ id: statusTarget.id, status: newStatus })}
              loading={statusMutation.isPending}
              disabled={!statusTarget || VALID_TRANSITIONS[statusTarget.status].length === 0}
            >
              Xác nhận
            </Button>
          </>
        }
      >
        <div className="space-y-3">
          <p className="text-sm text-text-secondary">
            Đơn:{" "}
            <span className="font-medium text-text-primary font-mono">
              {statusTarget?.order_number}
            </span>
          </p>
          <div className="flex items-center gap-2 text-sm">
            <span className="text-text-secondary">Hiện tại:</span>
            {statusTarget && <StatusBadge status={statusTarget.status} />}
          </div>
          {statusTarget && VALID_TRANSITIONS[statusTarget.status].length > 0 ? (
            <Select
              label="Trạng thái mới"
              value={newStatus}
              onChange={(e) => setNewStatus(e.target.value as OrderStatus)}
              options={VALID_TRANSITIONS[statusTarget.status].map((s) => ({
                value: s,
                label: STATUS_LABELS[s],
              }))}
            />
          ) : (
            <p className="text-sm text-text-secondary">
              Đơn hàng ở trạng thái cuối — không thể chuyển tiếp.
            </p>
          )}
        </div>
      </Modal>
    </>
  );
}

function OrderDetail({ order }: { order: AdminOrder }) {
  // shipping_address can be null or a non-object for legacy orders — guard so
  // the detail modal never throws (a render crash would blank the page).
  const raw = order.shipping_address;
  const addr: Record<string, string> =
    raw && typeof raw === "object" && !Array.isArray(raw)
      ? (raw as Record<string, string>)
      : {};
  return (
    <div className="space-y-4">
      {/* Header info */}
      <div className="grid grid-cols-2 gap-3 text-sm">
        <InfoRow label="Khách hàng" value={order.user_name || `User #${order.user_id}`} />
        <InfoRow label="Email" value={order.user_email ?? "—"} />
        <InfoRow label="Ngày đặt" value={formatDateTime(order.created_at)} />
        <div>
          <p className="text-text-secondary text-xs mb-1">Trạng thái</p>
          <StatusBadge status={order.status} />
        </div>
      </div>

      {/* Shipping address */}
      <div className="bg-surface rounded-xl p-3">
        <p className="text-xs font-medium text-text-secondary flex items-center gap-1.5 mb-1.5">
          <MapPin size={12} /> Địa chỉ giao hàng
        </p>
        <p className="text-sm text-text-primary">
          {[addr.full_name, addr.street, addr.city, addr.country, addr.postcode]
            .filter(Boolean)
            .join(", ")}
        </p>
        {addr.phone && <p className="text-xs text-text-secondary mt-0.5">{addr.phone}</p>}
      </div>

      {/* Items */}
      <div>
        <p className="text-xs font-medium text-text-secondary mb-2">
          Sản phẩm ({order.items.length})
        </p>
        <div className="space-y-2">
          {order.items.map((item) => (
            <div key={item.id} className="flex items-center gap-3 bg-surface rounded-xl p-3">
              {item.product?.images?.[0]?.url ? (
                <img
                  src={item.product.images[0].url}
                  alt=""
                  className="w-12 h-12 rounded-xl object-cover shrink-0"
                />
              ) : (
                <div className="w-12 h-12 rounded-xl bg-gray-100 flex items-center justify-center shrink-0">
                  <Package size={16} className="text-text-muted" />
                </div>
              )}
              <div className="flex-1 min-w-0">
                <p className="text-xs font-medium text-text-primary truncate">
                  {item.product?.title ?? `Sản phẩm #${item.product_id}`}
                </p>
                <p className="text-[11px] text-text-secondary mt-0.5">
                  Size: {item.size || "—"} · Màu: {item.color || "—"} · x{item.quantity}
                </p>
              </div>
              <p className="text-sm font-semibold text-text-primary shrink-0">
                {formatCurrency(item.unit_price * item.quantity)}
              </p>
            </div>
          ))}
        </div>
      </div>

      {/* Total */}
      <div className="flex justify-between items-center pt-2 border-t border-border">
        <span className="text-sm text-text-secondary">Tổng cộng</span>
        <span className="text-lg font-bold text-primary">
          {formatCurrency(order.total_price)}
        </span>
      </div>
    </div>
  );
}

function InfoRow({ label, value }: { label: string; value: string }) {
  return (
    <div>
      <p className="text-[11px] text-text-secondary mb-0.5">{label}</p>
      <p className="text-sm font-medium text-text-primary truncate">{value}</p>
    </div>
  );
}
