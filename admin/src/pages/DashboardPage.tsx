import { useQuery } from "@tanstack/react-query";
import {
  AreaChart,
  Area,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  ResponsiveContainer,
  PieChart,
  Pie,
  Cell,
  Legend,
} from "recharts";
import {
  DollarSign,
  ShoppingBag,
  Package,
  Users,
  Clock,
  TrendingUp,
} from "lucide-react";
import { adminApi } from "@/api/admin";
import Header from "@/components/layout/Header";
import { Card, CardHeader, CardTitle } from "@/components/ui/Card";
import { StatusBadge } from "@/components/ui/Badge";
import { PageLoader } from "@/components/ui/Spinner";
import { formatCurrency, formatDate } from "@/lib/utils";

const STATUS_COLORS: Record<string, string> = {
  Ordered: "#4B47CC",
  Confirmed: "#0EA5E9",
  Shipped: "#F59E0B",
  Delivered: "#10B981",
  Cancelled: "#EF4444",
};

interface StatCardProps {
  title: string;
  value: string;
  icon: React.ReactNode;
  color: string;
  sub?: string;
}

function StatCard({ title, value, icon, color, sub }: StatCardProps) {
  return (
    <Card>
      <div className="flex items-start justify-between">
        <div>
          <p className="text-sm text-text-secondary mb-1">{title}</p>
          <p className="text-2xl font-bold text-text-primary">{value}</p>
          {sub && <p className="text-xs text-text-muted mt-1">{sub}</p>}
        </div>
        <div
          className="w-11 h-11 rounded-xl flex items-center justify-center"
          style={{ backgroundColor: color + "18" }}
        >
          <span style={{ color }}>{icon}</span>
        </div>
      </div>
    </Card>
  );
}

export default function DashboardPage() {
  const { data: stats, isLoading } = useQuery({
    queryKey: ["admin-stats"],
    queryFn: adminApi.getStats,
    refetchInterval: 60_000,
  });

  if (isLoading || !stats) return <PageLoader />;

  const pieData = Object.entries(stats.orders_by_status).map(
    ([name, value]) => ({ name, value })
  );

  return (
    <>
      <Header
        title="Dashboard"
        subtitle="Tổng quan hệ thống Kutuku E-commerce"
      />

      {/* Stat cards */}
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4 mb-6">
        <StatCard
          title="Doanh thu"
          value={formatCurrency(stats.total_revenue)}
          icon={<DollarSign size={20} />}
          color="#4B47CC"
          sub="Tổng tất cả đơn"
        />
        <StatCard
          title="Đơn hàng"
          value={stats.total_orders.toLocaleString()}
          icon={<ShoppingBag size={20} />}
          color="#10B981"
          sub="Tổng đơn hàng"
        />
        <StatCard
          title="Sản phẩm"
          value={stats.total_products.toLocaleString()}
          icon={<Package size={20} />}
          color="#F59E0B"
          sub="Đang kinh doanh"
        />
        <StatCard
          title="Khách hàng"
          value={stats.total_users.toLocaleString()}
          icon={<Users size={20} />}
          color="#0EA5E9"
          sub="Đã đăng ký"
        />
      </div>

      {/* Charts row */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-4 mb-6">
        {/* Revenue Chart */}
        <Card className="lg:col-span-2">
          <CardHeader>
            <CardTitle>Doanh thu theo tháng</CardTitle>
            <div className="flex items-center gap-1.5 text-xs text-emerald-600 font-medium">
              <TrendingUp size={14} />
              Xu hướng tốt
            </div>
          </CardHeader>
          {stats.revenue_by_month.length === 0 ? (
            <div className="h-48 flex items-center justify-center text-sm text-text-muted">
              Chưa có dữ liệu doanh thu
            </div>
          ) : (
            <ResponsiveContainer width="100%" height={220}>
              <AreaChart data={stats.revenue_by_month}>
                <defs>
                  <linearGradient id="revenueGrad" x1="0" y1="0" x2="0" y2="1">
                    <stop offset="5%" stopColor="#4B47CC" stopOpacity={0.15} />
                    <stop offset="95%" stopColor="#4B47CC" stopOpacity={0} />
                  </linearGradient>
                </defs>
                <CartesianGrid strokeDasharray="3 3" stroke="#f0f0f0" />
                <XAxis
                  dataKey="month"
                  tick={{ fontSize: 11, fill: "#8A8A8A" }}
                  axisLine={false}
                  tickLine={false}
                />
                <YAxis
                  tickFormatter={(v) => `${(v / 1000).toFixed(0)}k`}
                  tick={{ fontSize: 11, fill: "#8A8A8A" }}
                  axisLine={false}
                  tickLine={false}
                />
                <Tooltip
                  formatter={(val) => [formatCurrency(Number(val ?? 0)), "Doanh thu"]}
                  contentStyle={{
                    borderRadius: 12,
                    border: "1px solid #e5e7eb",
                    fontSize: 12,
                  }}
                />
                <Area
                  type="monotone"
                  dataKey="revenue"
                  stroke="#4B47CC"
                  strokeWidth={2.5}
                  fill="url(#revenueGrad)"
                />
              </AreaChart>
            </ResponsiveContainer>
          )}
        </Card>

        {/* Order Status Pie */}
        <Card>
          <CardHeader>
            <CardTitle>Trạng thái đơn</CardTitle>
          </CardHeader>
          {pieData.length === 0 ? (
            <div className="h-48 flex items-center justify-center text-sm text-text-muted">
              Chưa có đơn hàng
            </div>
          ) : (
            <ResponsiveContainer width="100%" height={220}>
              <PieChart>
                <Pie
                  data={pieData}
                  cx="50%"
                  cy="45%"
                  innerRadius={55}
                  outerRadius={80}
                  paddingAngle={3}
                  dataKey="value"
                >
                  {pieData.map((entry) => (
                    <Cell
                      key={entry.name}
                      fill={STATUS_COLORS[entry.name] ?? "#ccc"}
                    />
                  ))}
                </Pie>
                <Legend
                  iconType="circle"
                  iconSize={8}
                  formatter={(v) => (
                    <span style={{ fontSize: 11, color: "#8A8A8A" }}>{v}</span>
                  )}
                />
                <Tooltip
                  contentStyle={{ borderRadius: 12, fontSize: 12 }}
                />
              </PieChart>
            </ResponsiveContainer>
          )}
        </Card>
      </div>

      {/* Recent Orders */}
      <Card>
        <CardHeader>
          <CardTitle>Đơn hàng gần đây</CardTitle>
          <div className="flex items-center gap-1.5 text-xs text-amber-600 font-medium bg-amber-50 px-2.5 py-1 rounded-lg">
            <Clock size={12} />
            {stats.pending_orders} chờ xử lý
          </div>
        </CardHeader>
        <div className="overflow-x-auto">
          <table className="w-full text-sm">
            <thead>
              <tr className="border-b border-border">
                <th className="text-left py-3 px-2 text-xs font-semibold text-text-secondary">Mã đơn</th>
                <th className="text-left py-3 px-2 text-xs font-semibold text-text-secondary">Khách hàng</th>
                <th className="text-left py-3 px-2 text-xs font-semibold text-text-secondary">Ngày</th>
                <th className="text-right py-3 px-2 text-xs font-semibold text-text-secondary">Tổng tiền</th>
                <th className="text-left py-3 px-2 text-xs font-semibold text-text-secondary">Trạng thái</th>
              </tr>
            </thead>
            <tbody>
              {stats.recent_orders.length === 0 ? (
                <tr>
                  <td colSpan={5} className="text-center py-8 text-text-muted">
                    Chưa có đơn hàng nào
                  </td>
                </tr>
              ) : (
                stats.recent_orders.map((order) => (
                  <tr
                    key={order.id}
                    className="border-b border-border/50 hover:bg-surface/50 transition-colors"
                  >
                    <td className="py-3.5 px-2 font-medium text-primary">
                      {order.order_number}
                    </td>
                    <td className="py-3.5 px-2 text-text-primary">
                      {order.user_name || order.user_email || `User #${order.user_id}`}
                    </td>
                    <td className="py-3.5 px-2 text-text-secondary">
                      {formatDate(order.created_at)}
                    </td>
                    <td className="py-3.5 px-2 text-right font-medium text-text-primary">
                      {formatCurrency(order.total_price)}
                    </td>
                    <td className="py-3.5 px-2">
                      <StatusBadge status={order.status} />
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </Card>
    </>
  );
}
