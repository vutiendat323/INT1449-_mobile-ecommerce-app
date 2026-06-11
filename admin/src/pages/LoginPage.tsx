import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { Eye, EyeOff, Lock, Mail } from "lucide-react";
import { useAuthStore } from "@/store/auth";
import { authApi } from "@/api/auth";
import Button from "@/components/ui/Button";
import Input from "@/components/ui/Input";

export default function LoginPage() {
  const navigate = useNavigate();
  const setAuth = useAuthStore((s) => s.setAuth);

  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [showPwd, setShowPwd] = useState(false);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!email || !password) {
      setError("Vui lòng nhập đầy đủ thông tin.");
      return;
    }
    setError("");
    setLoading(true);
    try {
      const data = await authApi.login({ email, password });
      // Set tokens in localStorage BEFORE calling getMe so the interceptor can attach them
      localStorage.setItem("access_token", data.access_token);
      localStorage.setItem("refresh_token", data.refresh_token);
      const profile = await authApi.getMe();
      if (!profile.is_admin) {
        // Backend issues tokens to any active user; the panel is staff-only,
        // so reject non-admins here (the API routes also enforce require_admin).
        useAuthStore.getState().logout();
        setError("Tài khoản này không có quyền truy cập trang quản trị.");
        return;
      }
      setAuth(data.access_token, data.refresh_token, profile);
      navigate("/", { replace: true });
    } catch (err: unknown) {
      // Roll back any tokens written above so we never leave a half-authed state
      // (tokens in localStorage but store.token null → interceptor sends a token
      // while the UI thinks we're logged out).
      useAuthStore.getState().logout();
      const msg =
        (err as { response?: { data?: { message?: string } } })?.response?.data?.message ??
        "Email hoặc mật khẩu không đúng.";
      setError(msg);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen bg-surface flex items-center justify-center p-4">
      {/* Background decoration */}
      <div className="absolute inset-0 overflow-hidden pointer-events-none">
        <div className="absolute -top-40 -right-40 w-96 h-96 bg-primary/10 rounded-full blur-3xl" />
        <div className="absolute -bottom-40 -left-40 w-96 h-96 bg-primary/5 rounded-full blur-3xl" />
      </div>

      <div className="relative w-full max-w-md">
        {/* Card */}
        <div className="bg-white rounded-3xl shadow-card p-8">
          {/* Logo & Title */}
          <div className="text-center mb-8">
            <div className="w-16 h-16 bg-primary rounded-2xl flex items-center justify-center mx-auto mb-4 shadow-md">
              <span className="text-white font-bold text-2xl">K</span>
            </div>
            <h1 className="text-2xl font-bold text-text-primary">Kutuku Admin</h1>
            <p className="text-sm text-text-secondary mt-1.5">
              Đăng nhập để quản lý hệ thống
            </p>
          </div>

          {/* Form */}
          <form onSubmit={handleSubmit} className="space-y-4">
            <Input
              label="Email"
              type="email"
              placeholder="admin@example.com"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              leftIcon={<Mail size={16} />}
              autoComplete="email"
            />

            <Input
              label="Mật khẩu"
              type={showPwd ? "text" : "password"}
              placeholder="••••••••"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              leftIcon={<Lock size={16} />}
              rightIcon={
                <button
                  type="button"
                  onClick={() => setShowPwd((v) => !v)}
                  className="text-text-secondary hover:text-primary transition-colors"
                >
                  {showPwd ? <EyeOff size={16} /> : <Eye size={16} />}
                </button>
              }
              autoComplete="current-password"
            />

            {error && (
              <div className="bg-red-50 border border-red-200 rounded-xl p-3">
                <p className="text-sm text-red-600">{error}</p>
              </div>
            )}

            <Button
              type="submit"
              size="lg"
              loading={loading}
              className="w-full mt-2"
            >
              Đăng nhập
            </Button>
          </form>

          {/* Note */}
          <p className="text-xs text-center text-text-muted mt-6">
            Hệ thống quản trị Kutuku E-commerce v1.0
          </p>
        </div>
      </div>
    </div>
  );
}
