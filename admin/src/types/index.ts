// ─── Auth ────────────────────────────────────────────────────────────────────

export interface TokenResponse {
  access_token: string;
  refresh_token: string;
  token_type: string;
  expires_in: number;
  user_id: number;
  username: string;
  email: string;
}

export interface UserProfile {
  id: number;
  username: string;
  email: string;
  full_name: string | null;
  phone: string | null;
  avatar_url: string | null;
  is_active: boolean;
  is_admin: boolean;
}

export interface LoginRequest {
  email: string;
  password: string;
}

// ─── Product ─────────────────────────────────────────────────────────────────

export interface ProductImage {
  id: number;
  url: string;
  position: number;
}

export interface ProductSize {
  id: number;
  size: string;
}

export interface ProductColor {
  id: number;
  hex_color: string;
}

export interface ProductListItem {
  id: number;
  title: string;
  seller: string | null;
  price: number;
  old_price: number | null;
  rating: number;
  review_count: number;
  is_available: boolean;
  is_featured: boolean;
  stock_quantity: number;
  images: ProductImage[];
}

export interface ProductDetail extends ProductListItem {
  description: string | null;
  category_id: number;
  sizes: ProductSize[];
  colors: ProductColor[];
}

export interface ProductCreateRequest {
  title: string;
  description?: string;
  seller?: string;
  price: number;
  old_price?: number;
  category_id: number;
  rating?: number;
  review_count?: number;
  stock_quantity?: number;
  is_available?: boolean;
  is_featured?: boolean;
  image_urls?: string[];
  sizes?: string[];
  colors?: string[];
}

export type ProductUpdateRequest = Partial<ProductCreateRequest>;

// ─── Category ────────────────────────────────────────────────────────────────

export interface Category {
  id: number;
  name: string;
  icon_url: string | null;
  image_url: string | null;
  product_count: number;
}

export interface CategoryCreateRequest {
  name: string;
  icon_url?: string;
  image_url?: string;
}

export type CategoryUpdateRequest = Partial<CategoryCreateRequest>;

// ─── Order ───────────────────────────────────────────────────────────────────

export type OrderStatus =
  | "Ordered"
  | "Confirmed"
  | "Shipped"
  | "Delivered"
  | "Cancelled";

export interface OrderItem {
  id: number;
  product_id: number | null;
  size: string;
  color: string;
  quantity: number;
  unit_price: number;
  product: ProductListItem | null;
}

export interface AdminOrder {
  id: number;
  order_number: string;
  status: OrderStatus;
  payment_method: string;
  payment_status: string;
  total_price: number;
  shipping_address: Record<string, unknown>;
  created_at: string;
  updated_at: string | null;
  user_id: number;
  user_email: string | null;
  user_name: string | null;
  items: OrderItem[];
}

// ─── User ────────────────────────────────────────────────────────────────────

export interface AdminUser {
  id: number;
  username: string;
  email: string;
  full_name: string | null;
  phone: string | null;
  avatar_url: string | null;
  is_active: boolean;
  created_at: string;
  order_count: number;
  total_spent: number;
}

export interface AdminUserDetail extends AdminUser {
  recent_orders: AdminOrder[];
  notif_payment: boolean;
  notif_tracking: boolean;
  notif_complete_order: boolean;
  notif_enabled: boolean;
}

// ─── Dashboard ───────────────────────────────────────────────────────────────

export interface DashboardStats {
  total_revenue: number;
  total_orders: number;
  total_products: number;
  total_users: number;
  pending_orders: number;
  recent_orders: AdminOrder[];
  revenue_by_month: Array<{ month: string; revenue: number; orders: number }>;
  orders_by_status: Record<string, number>;
}

// ─── Review ──────────────────────────────────────────────────────────────────

export interface AdminReview {
  id: number;
  user_id: number;
  product_id: number | null;
  order_id: number | null;
  rating: number;
  comment: string | null;
  created_at: string;
  user_name: string | null;
  user_email: string | null;
  product_title: string | null;
}

// ─── Notification ────────────────────────────────────────────────────────────

export interface AdminNotification {
  id: number;
  title: string;
  message: string;
  type: string;
  is_read: boolean;
  created_at: string;
}

// ─── Pagination ──────────────────────────────────────────────────────────────

export interface PaginatedResponse<T> {
  items: T[];
  total: number;
  page: number;
  limit: number;
}
