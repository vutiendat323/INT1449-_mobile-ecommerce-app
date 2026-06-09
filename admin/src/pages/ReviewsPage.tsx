import { useState } from "react";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import { Star, MessageSquare, Trash2 } from "lucide-react";
import { adminApi } from "@/api/admin";
import type { AdminReview } from "@/types";
import { useToast } from "@/components/ui/Toast";
import Header from "@/components/layout/Header";
import { Card } from "@/components/ui/Card";
import Button from "@/components/ui/Button";
import { TableSkeleton } from "@/components/ui/Skeleton";
import Modal from "@/components/ui/Modal";
import Select from "@/components/ui/Select";
import { formatDateTime } from "@/lib/utils";

const RATING_OPTIONS = [
  { value: "", label: "Tất cả sao" },
  { value: "5", label: "5 sao" },
  { value: "4", label: "4 sao" },
  { value: "3", label: "3 sao" },
  { value: "2", label: "2 sao" },
  { value: "1", label: "1 sao" },
];

function StarRow({ rating }: { rating: number }) {
  return (
    <div className="flex gap-0.5">
      {[1, 2, 3, 4, 5].map((s) => (
        <Star
          key={s}
          size={14}
          className={s <= rating ? "text-amber-400 fill-amber-400" : "text-gray-300"}
        />
      ))}
    </div>
  );
}

export default function ReviewsPage() {
  const qc = useQueryClient();
  const { toast } = useToast();
  const [ratingFilter, setRatingFilter] = useState("");
  const [page, setPage] = useState(1);
  const [deleteTarget, setDeleteTarget] = useState<AdminReview | null>(null);

  const LIMIT = 15;

  const { data, isLoading } = useQuery({
    queryKey: ["admin-reviews", ratingFilter, page],
    queryFn: () =>
      adminApi.getReviews({
        rating: ratingFilter ? Number(ratingFilter) : undefined,
        page,
        limit: LIMIT,
      }),
    placeholderData: (prev) => prev,
  });

  const deleteMutation = useMutation({
    mutationFn: (id: number) => adminApi.deleteReview(id),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ["admin-reviews"] });
      toast("Đã xoá đánh giá", "success");
      setDeleteTarget(null);
    },
    onError: () => {
      toast("Xoá thất bại", "error");
    },
  });

  const reviews = data?.items ?? [];
  const total = data?.total ?? 0;
  const totalPages = Math.ceil(total / LIMIT);

  return (
    <>
      <Header title="Đánh giá" subtitle={`${total} đánh giá`} />

      <div className="flex items-center gap-4 mb-5">
        <Select
          value={ratingFilter}
          onChange={(e) => { setRatingFilter(e.target.value); setPage(1); }}
          options={RATING_OPTIONS}
          className="w-36"
        />
      </div>

      <Card className="p-0 overflow-hidden">
        {isLoading ? (
          <TableSkeleton rows={8} />
        ) : reviews.length === 0 ? (
          <div className="text-center py-16">
            <MessageSquare size={40} className="mx-auto text-text-muted mb-3" />
            <p className="text-text-secondary font-medium">Không có đánh giá nào</p>
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <thead>
                <tr className="border-b border-border bg-surface">
                  <th className="text-left px-5 py-3 text-text-secondary font-medium">Sản phẩm</th>
                  <th className="text-left px-5 py-3 text-text-secondary font-medium">Khách hàng</th>
                  <th className="text-left px-5 py-3 text-text-secondary font-medium">Đánh giá</th>
                  <th className="text-left px-5 py-3 text-text-secondary font-medium">Nội dung</th>
                  <th className="text-left px-5 py-3 text-text-secondary font-medium">Ngày</th>
                  <th className="px-5 py-3" />
                </tr>
              </thead>
              <tbody className="divide-y divide-border">
                {reviews.map((r) => (
                  <tr key={r.id} className="hover:bg-surface/60 transition-colors">
                    <td className="px-5 py-3 font-medium text-text-primary max-w-[160px] truncate">
                      {r.product_title ?? <span className="text-text-muted italic">Đã xoá</span>}
                    </td>
                    <td className="px-5 py-3">
                      <p className="font-medium text-text-primary">{r.user_name ?? "—"}</p>
                      <p className="text-xs text-text-muted">{r.user_email ?? ""}</p>
                    </td>
                    <td className="px-5 py-3">
                      <StarRow rating={r.rating} />
                      <span className="text-xs text-text-muted mt-0.5 block">{r.rating}/5</span>
                    </td>
                    <td className="px-5 py-3 text-text-secondary max-w-[220px]">
                      {r.comment ? (
                        <span className="line-clamp-2">{r.comment}</span>
                      ) : (
                        <span className="italic text-text-muted">Không có nhận xét</span>
                      )}
                    </td>
                    <td className="px-5 py-3 text-text-secondary whitespace-nowrap">
                      {formatDateTime(r.created_at)}
                    </td>
                    <td className="px-5 py-3">
                      <button
                        onClick={() => setDeleteTarget(r)}
                        className="text-red-500 hover:text-red-700 p-1 rounded transition-colors"
                        title="Xoá đánh giá"
                      >
                        <Trash2 size={16} />
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        {totalPages > 1 && (
          <div className="flex items-center justify-between px-5 py-3 border-t border-border">
            <span className="text-sm text-text-secondary">
              Trang {page} / {totalPages} · {total} đánh giá
            </span>
            <div className="flex gap-2">
              <Button
                variant="secondary"
                size="sm"
                disabled={page <= 1}
                onClick={() => setPage((p) => p - 1)}
              >
                Trước
              </Button>
              <Button
                variant="secondary"
                size="sm"
                disabled={page >= totalPages}
                onClick={() => setPage((p) => p + 1)}
              >
                Tiếp
              </Button>
            </div>
          </div>
        )}
      </Card>

      {/* Delete confirmation modal */}
      <Modal
        open={!!deleteTarget}
        onClose={() => setDeleteTarget(null)}
        title="Xoá đánh giá"
        footer={
          <>
            <Button variant="outline" onClick={() => setDeleteTarget(null)} disabled={deleteMutation.isPending}>
              Huỷ
            </Button>
            <Button
              variant="danger"
              onClick={() => deleteTarget && deleteMutation.mutate(deleteTarget.id)}
              loading={deleteMutation.isPending}
            >
              Xoá
            </Button>
          </>
        }
      >
        {deleteTarget && (
          <p className="text-text-secondary text-sm">
            Bạn có chắc muốn xoá đánh giá của{" "}
            <strong>{deleteTarget.user_name ?? "người dùng"}</strong> cho sản phẩm{" "}
            <strong>{deleteTarget.product_title ?? "đã xoá"}</strong>?
            <br />
            Thao tác này sẽ cập nhật lại điểm trung bình của sản phẩm.
          </p>
        )}
      </Modal>
    </>
  );
}
