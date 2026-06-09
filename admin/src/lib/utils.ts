import { clsx, type ClassValue } from "clsx";
import { twMerge } from "tailwind-merge";

/**
 * Extract Cloudinary public_id from a full URL.
 * e.g. https://res.cloudinary.com/xxx/image/upload/v123/kutuku/products/abc.jpg
 *   → kutuku/products/abc
 */
export function extractCloudinaryPublicId(url: string): string {
  const parts = url.split("/upload/");
  if (parts.length < 2) return url;
  return parts[1]
    .replace(/^v\d+\//, "")  // strip optional version segment
    .replace(/\.[^.]+$/, ""); // strip file extension
}

export function cn(...inputs: ClassValue[]) {
  return twMerge(clsx(inputs));
}

export function formatCurrency(amount: number | null | undefined): string {
  return new Intl.NumberFormat("vi-VN", {
    style: "currency",
    currency: "VND",
    minimumFractionDigits: 0,
  }).format(Number(amount) || 0);
}

export function formatDate(dateStr: string): string {
  return new Intl.DateTimeFormat("vi-VN", {
    day: "2-digit",
    month: "2-digit",
    year: "numeric",
  }).format(new Date(dateStr));
}

export function formatDateTime(dateStr: string): string {
  return new Intl.DateTimeFormat("vi-VN", {
    day: "2-digit",
    month: "2-digit",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  }).format(new Date(dateStr));
}
