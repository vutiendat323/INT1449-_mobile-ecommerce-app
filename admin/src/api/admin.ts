import { api } from "@/lib/api";
import type {
  AdminNotification,
  AdminOrder,
  AdminReview,
  AdminUser,
  AdminUserDetail,
  Category,
  CategoryCreateRequest,
  CategoryUpdateRequest,
  DashboardStats,
  PaginatedResponse,
  ProductCreateRequest,
  ProductDetail,
  ProductUpdateRequest,
} from "@/types";

export const adminApi = {
  // ─── Stats ─────────────────────────────────────────────────────────────────
  getStats: () =>
    api.get<DashboardStats>("/admin/stats").then((r) => r.data),

  // ─── Products ──────────────────────────────────────────────────────────────
  getProducts: (params?: {
    q?: string;
    category_id?: number;
    is_featured?: boolean;
    is_available?: boolean;
    page?: number;
    limit?: number;
  }) =>
    api
      .get<PaginatedResponse<ProductDetail>>("/admin/products", { params })
      .then((r) => r.data),

  createProduct: (data: ProductCreateRequest) =>
    api.post<ProductDetail>("/admin/products", data).then((r) => r.data),

  updateProduct: (id: number, data: ProductUpdateRequest) =>
    api.put<ProductDetail>(`/admin/products/${id}`, data).then((r) => r.data),

  deleteProduct: (id: number) =>
    api.delete(`/admin/products/${id}`).then((r) => r.data),

  // ─── Categories ────────────────────────────────────────────────────────────
  getCategories: () =>
    api.get<Category[]>("/categories").then((r) => r.data),

  createCategory: (data: CategoryCreateRequest) =>
    api.post<Category>("/admin/categories", data).then((r) => r.data),

  updateCategory: (id: number, data: CategoryUpdateRequest) =>
    api.put<Category>(`/admin/categories/${id}`, data).then((r) => r.data),

  deleteCategory: (id: number) =>
    api.delete(`/admin/categories/${id}`).then((r) => r.data),

  // ─── Orders ────────────────────────────────────────────────────────────────
  getOrders: (params?: {
    status?: string;
    page?: number;
    limit?: number;
  }) =>
    api
      .get<PaginatedResponse<AdminOrder>>("/admin/orders", { params })
      .then((r) => r.data),

  updateOrderStatus: (id: number, status: string) =>
    api
      .patch<AdminOrder>(`/admin/orders/${id}/status`, { status })
      .then((r) => r.data),

  // ─── Users ─────────────────────────────────────────────────────────────────
  getUsers: (params?: { q?: string; page?: number; limit?: number }) =>
    api
      .get<PaginatedResponse<AdminUser>>("/admin/users", { params })
      .then((r) => r.data),

  getUserDetail: (id: number) =>
    api.get<AdminUserDetail>(`/admin/users/${id}`).then((r) => r.data),

  // ─── Reviews ───────────────────────────────────────────────────────────────
  getReviews: (params?: {
    product_id?: number;
    rating?: number;
    page?: number;
    limit?: number;
  }) =>
    api
      .get<PaginatedResponse<AdminReview>>("/admin/reviews", { params })
      .then((r) => r.data),

  deleteReview: (id: number) =>
    api.delete(`/admin/reviews/${id}`).then((r) => r.data),

  // ─── Notifications (user-facing, read via user token) ──────────────────────
  getNotifications: (params?: { page?: number; limit?: number }) =>
    api
      .get<{ items: AdminNotification[]; total: number; unread_count: number; page: number; limit: number }>(
        "/notifications",
        { params }
      )
      .then((r) => r.data),

  markAllNotificationsRead: () =>
    api.patch("/notifications/read-all").then((r) => r.data),
};

// Re-export for convenience — canonical definition is in @/types
export type { AdminUserDetail };
