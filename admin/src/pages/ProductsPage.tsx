import { useState, useCallback } from "react";
import { useSearchParams } from "react-router-dom";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import { Plus, Search, Pencil, Trash2, Star, Package, SlidersHorizontal, CheckSquare, Download } from "lucide-react";
import { adminApi } from "@/api/admin";
import { getErrorMessage } from "@/lib/api";
import type { ProductDetail } from "@/types";
import { useDebounce } from "@/hooks/useDebounce";
import { useToast } from "@/components/ui/Toast";
import Header from "@/components/layout/Header";
import { Card } from "@/components/ui/Card";
import Button from "@/components/ui/Button";
import Input from "@/components/ui/Input";
import { Badge } from "@/components/ui/Badge";
import { ProductCardSkeleton } from "@/components/ui/Skeleton";
import { ConfirmModal } from "@/components/ui/Modal";
import ProductFormPage from "./ProductFormPage";
import { formatCurrency } from "@/lib/utils";

export default function ProductsPage() {
  const qc = useQueryClient();
  const { toast } = useToast();
  const [searchParams, setSearchParams] = useSearchParams();

  // URL-persisted filters
  const q              = searchParams.get("q") ?? "";
  const categoryFilter = searchParams.get("cat") ? Number(searchParams.get("cat")) : undefined;
  const featuredFilter = searchParams.get("featured") ? searchParams.get("featured") === "true" : undefined;
  const availableFilter= searchParams.get("available") ? searchParams.get("available") === "true" : undefined;
  const page           = Number(searchParams.get("page") ?? "1");

  const setQ             = (v: string) => setSearchParams((p) => { if (v) p.set("q", v); else p.delete("q"); p.set("page","1"); return p; });
  const setCategoryFilter= (v: number | undefined) => setSearchParams((p) => { if (v != null) p.set("cat", String(v)); else p.delete("cat"); p.set("page","1"); return p; });
  const setFeaturedFilter= (v: boolean | undefined) => setSearchParams((p) => { if (v != null) p.set("featured", String(v)); else p.delete("featured"); p.set("page","1"); return p; });
  const setAvailableFilter=(v: boolean | undefined) => setSearchParams((p) => { if (v != null) p.set("available", String(v)); else p.delete("available"); p.set("page","1"); return p; });
  const setPage          = (n: number) => setSearchParams((p) => { p.set("page", String(n)); return p; });

  const [formOpen, setFormOpen] = useState(false);
  const [editProduct, setEditProduct] = useState<ProductDetail | null>(null);
  const [deleteTarget, setDeleteTarget] = useState<ProductDetail | null>(null);
  const [showFilters, setShowFilters] = useState(false);
  const [selectedIds, setSelectedIds] = useState<Set<number>>(new Set());
  const [bulkDeleteOpen, setBulkDeleteOpen] = useState(false);

  const toggleSelectProduct = (id: number) =>
    setSelectedIds((prev) => { const next = new Set(prev); next.has(id) ? next.delete(id) : next.add(id); return next; });
  const toggleAllProducts = (list: ProductDetail[]) =>
    setSelectedIds((prev) => prev.size === list.length ? new Set() : new Set(list.map((p) => p.id)));

  const exportProductsCSV = useCallback((list: ProductDetail[]) => {
    const rows = [
      ["ID", "Tên sản phẩm", "Seller", "Giá", "Danh mục", "Đánh giá", "Trạng thái"],
      ...list.map((p) => [p.id, p.title, p.seller ?? "", (p.price ?? 0).toFixed(2), p.category_id, (p.rating ?? 0).toFixed(1), p.is_available ? "Có sẵn" : "Hết hàng"]),
    ];
    const csv = rows.map((r) => r.map((c) => `"${c}"`).join(",")).join("\n");
    const blob = new Blob(["﻿" + csv], { type: "text/csv;charset=utf-8;" });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a"); a.href = url;
    a.download = `products_${new Date().toISOString().slice(0,10)}.csv`; a.click();
    URL.revokeObjectURL(url);
    toast(`Đã xuất ${list.length} sản phẩm`);
  }, [toast]);

  const debouncedQ = useDebounce(q, 400);

  const { data, isLoading, isPlaceholderData } = useQuery({
    queryKey: ["admin-products", debouncedQ, categoryFilter, featuredFilter, availableFilter, page],
    queryFn: () =>
      adminApi.getProducts({
        q: debouncedQ || undefined,
        category_id: categoryFilter,
        is_featured: featuredFilter,
        is_available: availableFilter,
        page,
        limit: 12,
      }),
    placeholderData: (prev) => prev,
  });

  const { data: categories = [] } = useQuery({
    queryKey: ["categories"],
    queryFn: adminApi.getCategories,
  });

  const deleteMutation = useMutation({
    mutationFn: (id: number) => adminApi.deleteProduct(id),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ["admin-products"] });
      qc.invalidateQueries({ queryKey: ["admin-stats"] });
      setDeleteTarget(null);
      toast("Đã xoá sản phẩm thành công");
    },
    onError: (err: unknown) => toast(getErrorMessage(err, "Xoá sản phẩm thất bại"), "error"),
  });

  const products = data?.items ?? [];
  const total = data?.total ?? 0;
  const totalPages = Math.ceil(total / 12);

  const openCreate = () => {
    setEditProduct(null);
    setFormOpen(true);
  };
  const openEdit = (p: ProductDetail) => {
    setEditProduct(p);
    setFormOpen(true);
  };

  // setQ already resets page to 1 in the same setSearchParams call.
  // A second setSearchParams here would run on stale params and clobber `q`.
  const handleSearch = (v: string) => setQ(v);

  return (
    <>
      <Header
        title="Sản phẩm"
        subtitle={`${total} sản phẩm`}
        actions={
          <Button variant="secondary" size="sm" onClick={() => exportProductsCSV(products)}>
            <Download size={14} /> Xuất CSV
          </Button>
        }
      />

      {/* Toolbar */}
      <div className="flex flex-wrap items-center gap-3 mb-4">
        <Input
          placeholder="Tìm kiếm sản phẩm..."
          value={q}
          onChange={(e) => handleSearch(e.target.value)}
          leftIcon={<Search size={16} />}
          className="w-64"
        />
        <Button
          variant={showFilters ? "secondary" : "outline"}
          onClick={() => setShowFilters((v) => !v)}
        >
          <SlidersHorizontal size={15} />
          Bộ lọc
        </Button>
        <div className="flex-1" />
        <Button onClick={openCreate}>
          <Plus size={16} />
          Thêm sản phẩm
        </Button>
      </div>

      {/* Filter bar */}
      {showFilters && (
        <div className="flex flex-wrap gap-2 mb-4 p-3 bg-white rounded-xl border border-border shadow-sm">
          {/* Category filter */}
          <div className="flex items-center gap-1.5">
            <span className="text-xs text-text-secondary font-medium">Danh mục:</span>
            {[{ id: undefined, name: "Tất cả" }, ...categories].map((c) => (
              <button
                key={c.id ?? "all"}
                onClick={() => setCategoryFilter(c.id)}
                className={`px-2.5 py-1 rounded-lg text-xs font-medium transition-colors ${
                  categoryFilter === c.id
                    ? "bg-primary text-white"
                    : "bg-surface text-text-secondary hover:text-primary"
                }`}
              >
                {c.name}
              </button>
            ))}
          </div>
          <div className="w-px bg-border" />
          {/* Featured filter */}
          <div className="flex items-center gap-1.5">
            <span className="text-xs text-text-secondary font-medium">Trạng thái:</span>
            {[
              { val: undefined, label: "Tất cả" },
              { val: true as boolean | undefined, label: "Nổi bật" },
            ].map((opt) => (
              <button
                key={String(opt.val)}
                onClick={() => setFeaturedFilter(opt.val)}
                className={`px-2.5 py-1 rounded-lg text-xs font-medium transition-colors ${
                  featuredFilter === opt.val
                    ? "bg-primary text-white"
                    : "bg-surface text-text-secondary hover:text-primary"
                }`}
              >
                {opt.label}
              </button>
            ))}
            {[
              { val: true as boolean | undefined, label: "Còn hàng" },
              { val: false as boolean | undefined, label: "Hết hàng" },
            ].map((opt) => (
              <button
                key={String(opt.val) + "avail"}
                onClick={() => setAvailableFilter(opt.val)}
                className={`px-2.5 py-1 rounded-lg text-xs font-medium transition-colors ${
                  availableFilter === opt.val
                    ? "bg-emerald-500 text-white"
                    : "bg-surface text-text-secondary hover:text-emerald-600"
                }`}
              >
                {opt.label}
              </button>
            ))}
          </div>
          <button
            onClick={() =>
              setSearchParams((p) => {
                p.delete("cat");
                p.delete("featured");
                p.delete("available");
                p.set("page", "1");
                return p;
              })
            }
            className="text-xs text-text-muted hover:text-red-500 ml-auto"
          >
            Xoá bộ lọc
          </button>
        </div>
      )}

      {/* Grid */}
      {isLoading ? (
        <div className="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-4 gap-4 mb-6">
          {Array.from({ length: 8 }).map((_, i) => (
            <ProductCardSkeleton key={i} />
          ))}
        </div>
      ) : products.length === 0 ? (
        <Card className="text-center py-16">
          <Package size={40} className="mx-auto text-text-muted mb-3" />
          <p className="text-text-secondary font-medium">Không tìm thấy sản phẩm nào</p>
          <p className="text-sm text-text-muted mt-1">
            {q ? `Không có kết quả cho "${q}"` : "Thêm sản phẩm đầu tiên của bạn"}
          </p>
          {!q && (
            <Button onClick={openCreate} className="mt-4 mx-auto">
              <Plus size={16} /> Thêm sản phẩm
            </Button>
          )}
        </Card>
      ) : (
        <>
          {/* Bulk action bar */}
          {selectedIds.size > 0 && (
            <div className="flex items-center gap-3 px-4 py-2.5 bg-primary-50 rounded-xl border border-primary-100 mb-3">
              <CheckSquare size={15} className="text-primary" />
              <span className="text-sm font-medium text-primary">{selectedIds.size} sản phẩm đã chọn</span>
              <button
                onClick={() => exportProductsCSV(products.filter((p) => selectedIds.has(p.id)))}
                className="ml-auto flex items-center gap-1.5 text-xs font-medium text-primary hover:text-primary-dark transition-colors"
              >
                <Download size={13} /> Xuất CSV
              </button>
              <button
                onClick={() => setBulkDeleteOpen(true)}
                className="flex items-center gap-1.5 text-xs font-medium text-red-500 hover:text-red-700 transition-colors"
              >
                <Trash2 size={13} /> Xoá đã chọn
              </button>
              <button onClick={() => setSelectedIds(new Set())} className="text-xs text-text-muted hover:text-text-secondary transition-colors">Bỏ chọn</button>
            </div>
          )}

          <div className={`relative grid grid-cols-2 md:grid-cols-3 lg:grid-cols-4 gap-4 mb-5 ${isPlaceholderData ? "opacity-60 pointer-events-none" : ""}`}>
            {isPlaceholderData && (
              <div className="absolute inset-0 flex items-center justify-center z-10">
                <div className="w-6 h-6 border-2 border-primary border-t-transparent rounded-full animate-spin" />
              </div>
            )}
            {/* Select-all toggle */}
            <div className="col-span-full flex items-center gap-2 mb-1">
              <input
                type="checkbox"
                aria-label="Chọn tất cả sản phẩm"
                className="w-4 h-4 rounded accent-primary"
                checked={selectedIds.size === products.length && products.length > 0}
                onChange={() => toggleAllProducts(products)}
              />
              <span className="text-xs text-text-muted">Chọn tất cả ({products.length})</span>
            </div>
            {products.map((product) => (
              <div key={product.id} className="relative group/card">
                <input
                  type="checkbox"
                  aria-label={`Chọn sản phẩm ${product.title}`}
                  className="absolute top-2 left-2 z-10 w-4 h-4 rounded accent-primary opacity-0 group-hover/card:opacity-100 transition-opacity"
                  style={{ opacity: selectedIds.has(product.id) ? 1 : undefined }}
                  checked={selectedIds.has(product.id)}
                  onChange={() => toggleSelectProduct(product.id)}
                />
                <ProductCard
                  product={product}
                  onEdit={() => openEdit(product)}
                  onDelete={() => setDeleteTarget(product)}
                />
              </div>
            ))}
          </div>

          {/* Pagination */}
          {totalPages > 1 && (
            <Pagination page={page} total={totalPages} onChange={setPage} />
          )}
        </>
      )}

      <ProductFormPage
        open={formOpen}
        onClose={() => setFormOpen(false)}
        product={editProduct}
      />

      <ConfirmModal
        open={!!deleteTarget}
        onClose={() => setDeleteTarget(null)}
        onConfirm={() => deleteTarget && deleteMutation.mutate(deleteTarget.id)}
        title="Xoá sản phẩm"
        message={`Bạn có chắc muốn xoá "${deleteTarget?.title}"? Hành động này không thể hoàn tác.`}
        loading={deleteMutation.isPending}
      />

      {/* Bulk delete confirmation */}
      <ConfirmModal
        open={bulkDeleteOpen}
        onClose={() => setBulkDeleteOpen(false)}
        onConfirm={async () => {
          for (const id of selectedIds) await deleteMutation.mutateAsync(id).catch(() => null);
          setSelectedIds(new Set());
          setBulkDeleteOpen(false);
          toast(`Đã xoá ${selectedIds.size} sản phẩm`);
        }}
        title="Xoá nhiều sản phẩm"
        message={`Xoá ${selectedIds.size} sản phẩm đã chọn? Hành động này không thể hoàn tác.`}
        loading={deleteMutation.isPending}
      />
    </>
  );
}

function ProductCard({
  product,
  onEdit,
  onDelete,
}: {
  product: ProductDetail;
  onEdit: () => void;
  onDelete: () => void;
}) {
  const thumb = product.images[0]?.url;
  return (
    <Card className="p-0 overflow-hidden group">
      <div className="relative aspect-square bg-surface">
        {thumb ? (
          <img
            src={thumb}
            alt={product.title}
            className="w-full h-full object-cover"
          />
        ) : (
          <div className="w-full h-full flex items-center justify-center">
            <Package size={32} className="text-text-muted" />
          </div>
        )}
        <div className="absolute inset-0 bg-black/40 opacity-0 group-hover:opacity-100 transition-opacity flex items-center justify-center gap-2">
          <button
            onClick={onEdit}
            className="p-2 bg-white rounded-xl text-primary hover:bg-primary hover:text-white transition-colors shadow-sm"
            title="Chỉnh sửa"
          >
            <Pencil size={14} />
          </button>
          <button
            onClick={onDelete}
            className="p-2 bg-white rounded-xl text-red-500 hover:bg-red-500 hover:text-white transition-colors shadow-sm"
            title="Xoá"
          >
            <Trash2 size={14} />
          </button>
        </div>
        <div className="absolute top-2 left-2 flex flex-col gap-1">
          {product.is_featured && (
            <Badge variant="warning" className="text-[10px] py-0.5 px-2">
              <Star size={9} className="mr-0.5 fill-amber-500" /> Nổi bật
            </Badge>
          )}
          {!product.is_available && (
            <Badge variant="danger" className="text-[10px] py-0.5 px-2">
              Hết hàng
            </Badge>
          )}
        </div>
      </div>

      <div className="p-3">
        <p className="text-sm font-medium text-text-primary line-clamp-1 mb-0.5" title={product.title}>
          {product.title}
        </p>
        {product.seller && (
          <p className="text-xs text-text-secondary mb-1 truncate">{product.seller}</p>
        )}
        <div className="flex items-center justify-between">
          <span className="text-sm font-semibold text-primary">
            {formatCurrency(product.price)}
          </span>
          {product.old_price && (
            <span className="text-xs text-text-muted line-through">
              {formatCurrency(product.old_price)}
            </span>
          )}
        </div>
        <div className="flex items-center gap-1 mt-1">
          <div className="flex">
            {[1, 2, 3, 4, 5].map((s) => (
              <Star
                key={s}
                size={10}
                className={
                  s <= Math.round(product.rating ?? 0)
                    ? "text-amber-400 fill-amber-400"
                    : "text-gray-200 fill-gray-200"
                }
              />
            ))}
          </div>
          <span className="text-xs text-text-muted">({product.review_count})</span>
        </div>
      </div>
    </Card>
  );
}

function Pagination({
  page,
  total,
  onChange,
}: {
  page: number;
  total: number;
  onChange: (p: number) => void;
}) {
  const pages = Array.from({ length: Math.min(total, 7) }, (_, i) => {
    if (total <= 7) return i + 1;
    if (page <= 4) return i + 1;
    if (page >= total - 3) return total - 6 + i;
    return page - 3 + i;
  });

  return (
    <div className="flex items-center justify-center gap-1.5">
      <Button
        variant="outline"
        size="sm"
        disabled={page === 1}
        onClick={() => onChange(page - 1)}
      >
        ‹ Trước
      </Button>
      {pages.map((p) => (
        <button
          key={p}
          onClick={() => onChange(p)}
          className={`w-8 h-8 rounded-lg text-sm font-medium transition-colors ${
            p === page
              ? "bg-primary text-white shadow-sm"
              : "bg-white border border-border text-text-secondary hover:border-primary hover:text-primary"
          }`}
        >
          {p}
        </button>
      ))}
      <Button
        variant="outline"
        size="sm"
        disabled={page === total}
        onClick={() => onChange(page + 1)}
      >
        Sau ›
      </Button>
    </div>
  );
}
