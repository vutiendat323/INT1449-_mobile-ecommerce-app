import { cn } from "@/lib/utils";
import type { OrderStatus } from "@/types";

const statusConfig: Record<
  OrderStatus,
  { label: string; className: string }
> = {
  Ordered: {
    label: "Đã đặt",
    className: "bg-primary-50 text-primary",
  },
  Confirmed: {
    label: "Xác nhận",
    className: "bg-sky-50 text-sky-600",
  },
  Shipped: {
    label: "Đang giao",
    className: "bg-amber-50 text-amber-600",
  },
  Delivered: {
    label: "Đã giao",
    className: "bg-emerald-50 text-emerald-600",
  },
  Cancelled: {
    label: "Huỷ",
    className: "bg-red-50 text-red-500",
  },
};

export function StatusBadge({ status }: { status: string }) {
  const cfg = statusConfig[status as OrderStatus] ?? {
    label: status,
    className: "bg-gray-100 text-gray-600",
  };
  return (
    <span
      className={cn(
        "inline-flex items-center px-2.5 py-1 rounded-lg text-xs font-medium",
        cfg.className
      )}
    >
      {cfg.label}
    </span>
  );
}

interface BadgeProps {
  variant?: "default" | "success" | "warning" | "danger" | "info";
  className?: string;
  children: React.ReactNode;
}

export function Badge({ variant = "default", className, children }: BadgeProps) {
  const variants = {
    default: "bg-gray-100 text-gray-700",
    success: "bg-emerald-50 text-emerald-700",
    warning: "bg-amber-50 text-amber-700",
    danger: "bg-red-50 text-red-600",
    info: "bg-primary-50 text-primary",
  };
  return (
    <span
      className={cn(
        "inline-flex items-center px-2.5 py-1 rounded-lg text-xs font-medium",
        variants[variant],
        className
      )}
    >
      {children}
    </span>
  );
}
