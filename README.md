# Kutuku — Nền tảng E-Commerce Full-Stack

Kutuku là một hệ thống thương mại điện tử hoàn chỉnh gồm **3 thành phần**: ứng dụng mua sắm Android, trang quản trị web (admin dashboard), và một REST API backend dùng chung.

| Thành phần | Công nghệ | Vị trí |
|---|---|---|
| 📱 **Mobile App** | Java · Android SDK 36 · MVVM + Repository · Retrofit · Navigation Component | [`app/`](app/) |
| 🖥️ **Admin Dashboard** | React 19 · TypeScript · Vite · Zustand · TanStack Query · Tailwind | [`admin/`](admin/) |
| ⚙️ **Backend API** | Python 3.12 · FastAPI · SQLAlchemy (async) · MySQL 8 · Alembic · JWT | [`backend/`](backend/) |

---

## Mục lục

1. [Tổng quan & Kiến trúc](#1-tổng-quan--kiến-trúc)
2. [Tính năng E-Commerce](#2-tính-năng-e-commerce)
3. [Cách chạy dự án](#3-cách-chạy-dự-án)
   - [Backend (Docker / thủ công)](#31-backend)
   - [Admin Dashboard (npm)](#32-admin-dashboard)
   - [Mobile App (Gradle / Emulator)](#33-mobile-app-android)
4. [Cấu hình môi trường (.env)](#4-cấu-hình-môi-trường-env)
5. [Bảo mật & Checklist trước khi push GitHub](#5-bảo-mật--checklist-trước-khi-push-github)
6. [Hạn chế đã biết](#6-hạn-chế-đã-biết)

---

## 1. Tổng quan & Kiến trúc

```
┌─────────────────────┐     REST/JSON + JWT    ┌──────────────────────────┐
│  Android App (Java) │ ──────────────────────▶│  FastAPI Backend         │
│  MVVM + Repository  │ ◀────────────────────── │  /api/v1/*               │
└─────────────────────┘                         └──────────┬───────────────┘
                                                            │ SQLAlchemy (async)
┌─────────────────────┐     REST/JSON + JWT    ┌──────────▼───────────────┐
│  Admin Dashboard    │ ──────────────────────▶│  MySQL 8.0               │
│  React + Zustand    │ ◀────────────────────── │  kutuku_db               │
└─────────────────────┘                         └──────────────────────────┘
```

**Schema CSDL (tổng quát):**

```
users ──────┬──── addresses
            ├──── cart_items ──── products ──── product_images
            ├──── orders ──────── order_items   product_sizes
            ├──── favorites                      product_colors
            ├──── reviews
            └──── notifications
categories ──── products
```

### Kiến trúc từng tầng

**Backend** — phân tầng chuẩn: `Router (api/v1) → Service (business logic) → Repository (data access) → Model (SQLAlchemy)`. Pydantic v2 cho validation; service layer thuần Python, không phụ thuộc HTTP.

**Android** — `UI/Activity` + `Fragment` → `ViewModel` (LiveData) → `Repository` → `Remote/Api` (Retrofit). DTO request/response tách khỏi `Domain/Model`.

**Admin** — `pages/` → `api/` (Axios) + React Query (server state) + Zustand (`store/auth` — token/user). Component UI dựa trên Radix + Tailwind.

---

## 2. Tính năng E-Commerce

- **Giỏ hàng:** thêm/sửa/xóa, unique theo `(user, product, size, color)`, cap số lượng `1..99`.
- **Đặt hàng (checkout):** atomic transaction — khóa `SELECT ... FOR UPDATE` trên cart + product chống oversell & double-order; **total tính phía server từ giá DB** (không tin client); `unit_price` snapshot tại thời điểm đặt; xóa cart trong cùng transaction.
- **Vòng đời đơn:** `Ordered → Confirmed → Shipped → Delivered` (+ `Cancelled` từ Ordered/Confirmed). Hủy đơn hoàn lại tồn kho.
- **Sản phẩm:** danh mục, featured, new-arrivals, popular (theo order volume), full-text search + filter (giá/size/màu) + sort + phân trang.
- **Yêu thích, Đánh giá (review/rating), Thông báo** (order lifecycle + promo), Quản lý địa chỉ.
- **Auth:** JWT (access + refresh), bcrypt, forgot/reset password qua OTP email, chống dò tài khoản.
- **Admin:** dashboard doanh thu/biểu đồ, CRUD sản phẩm (kèm ảnh Cloudinary), danh mục, quản lý đơn (đổi trạng thái), khách hàng, đánh giá.

---

## 3. Cách chạy dự án

> **Thứ tự khuyến nghị:** Backend (+ DB) ⟶ Admin ⟶ Mobile App.
> Trước tiên tạo `backend/.env` từ mẫu (xem [mục 4](#4-cấu-hình-môi-trường-env)).

### 3.1 Backend

API: **http://localhost:8000** · Swagger docs: **http://localhost:8000/docs**

#### Cách A — Docker (gọn nhất, kèm luôn MySQL)

```bash
cd backend
cp .env.example .env          # rồi điền giá trị thật vào .env
# Tạo SECRET_KEY mạnh:
#   openssl rand -hex 32   → dán vào SECRET_KEY trong .env
docker compose up --build
```

`docker-compose.yml` dựng 2 service: `mysql` (cổng host **3307**) và `api` (cổng **8000**). `SECRET_KEY` được nạp từ `backend/.env` (compose báo lỗi nếu thiếu — không cho phép khóa yếu lọt vào).

#### Cách B — Chạy thủ công (Python venv + MySQL có sẵn)

```bash
cd backend
python3.12 -m venv .venv && source .venv/bin/activate
pip install -r requirements.txt

# Cấu hình DATABASE_URL trong .env trỏ tới MySQL của bạn, sau đó chạy migration:
alembic upgrade head

# Khởi động API (reload khi dev):
uvicorn app.main:app --host 0.0.0.0 --port 8000 --reload
```

#### Seed dữ liệu mẫu (chỉ môi trường dev)

```bash
# Tạo categories, products, notifications demo:
curl -X POST http://localhost:8000/api/v1/dev/seed
# Tạo tài khoản admin mặc định (xem seed.py để biết thông tin đăng nhập dev):
curl -X POST http://localhost:8000/api/v1/dev/bootstrap-admin
```

### 3.2 Admin Dashboard

Chạy ở **http://localhost:3000**, proxy `"/api"` → `http://localhost:8000` (cấu hình trong `vite.config.ts`, không cần CORS khi dev).

```bash
cd admin
npm install
npm run dev          # dev server (Vite, cổng 3000)

npm run build        # build production (tsc -b && vite build → dist/)
npm run preview      # xem thử bản build
npm run lint         # ESLint
```

Đăng nhập bằng tài khoản admin (tạo từ `bootstrap-admin` ở trên).

### 3.3 Mobile App (Android)

- `applicationId`: `com.example.app` · `minSdk 24` · `targetSdk 36` · Launcher: `.UI.Activity.AuthActivity`
- API base: **`http://10.0.2.2:8000/api/v1/`** (`10.0.2.2` = `localhost` của máy host nhìn từ emulator). Sửa trong `app/src/main/java/.../Data/Remote/Api/APIClient.java` nếu chạy trên thiết bị thật.

```bash
# Build & cài lên thiết bị/emulator đang kết nối:
./gradlew installDebug

# Build sạch khi cache lỗi:
./gradlew clean installDebug
```

<details>
<summary><b>Chạy & test bằng emulator không cần mở Android Studio</b> (bấm để mở)</summary>

> Thay `<SDK>` bằng đường dẫn Android SDK của bạn (ví dụ `~/Android/Sdk`), `<AVD>` bằng tên máy ảo.

```bash
# 1. Bật emulator (để chạy nền cả buổi)
<SDK>/emulator/emulator -avd <AVD> -no-boot-anim -gpu host &

# 2. Chờ boot xong
<SDK>/platform-tools/adb wait-for-device
<SDK>/platform-tools/adb shell getprop sys.boot_completed   # in ra 1 là xong

# 3. Build + deploy (chạy lại mỗi lần sửa code)
./gradlew installDebug

# 4. Mở / tắt app
<SDK>/platform-tools/adb shell am start -n com.example.app/.UI.Activity.AuthActivity
<SDK>/platform-tools/adb shell am force-stop com.example.app

# 5. Inspect — chụp màn hình / xem log lỗi
<SDK>/platform-tools/adb exec-out screencap -p > /tmp/ui.png
<SDK>/platform-tools/adb logcat *:E

# 6. Tắt emulator
<SDK>/platform-tools/adb emu kill
```

**Nhẹ nhất:** cắm điện thoại thật qua USB (bật USB debugging) → bỏ bước 1 & 6, `adb` tự nhận device.
</details>

---

## 4. Cấu hình môi trường (.env)

Secrets **không** được commit. Backend đọc cấu hình từ `backend/.env` (đã nằm trong `.gitignore`). Tạo từ `backend/.env.example`:

| Biến | Mô tả |
|---|---|
| `DATABASE_URL` | Chuỗi kết nối MySQL, vd `mysql+aiomysql://user:pass@host:3306/kutuku_db` |
| `SECRET_KEY` | Khóa ký JWT — **bắt buộc ngẫu nhiên ≥32 byte** (`openssl rand -hex 32`) |
| `ALGORITHM` | `HS256` |
| `ACCESS_TOKEN_EXPIRE_MINUTES` / `REFRESH_TOKEN_EXPIRE_MINUTES` | Hạn token |
| `SMTP_HOST` / `SMTP_PORT` / `SMTP_USER` / `SMTP_PASSWORD` / `SMTP_FROM_NAME` | Gmail App Password để gửi OTP |
| `CLOUDINARY_CLOUD_NAME` / `CLOUDINARY_API_KEY` / `CLOUDINARY_API_SECRET` | Upload ảnh sản phẩm |

Mobile cần `app/google-services.json` (Firebase) — file này **không commit**, lấy từ Firebase Console.

---

## 5. Bảo mật & Checklist trước khi push GitHub

> ⚠️ **Bắt buộc đọc trước khi `git init` và push.** Repo này chứa credential thật trong working directory.

### Đã được bảo vệ ✅
- `backend/.env` đã nằm trong `backend/.gitignore` (`.env`, `.env.*`, giữ lại `!.env.example`).
- `local.properties` (đường dẫn SDK) đã được gitignore ở root.
- `docker-compose.yml` nạp `SECRET_KEY` từ env (không hardcode); `SECRET_KEY` trong `.env` đã là chuỗi ngẫu nhiên mạnh.

### Phải xử lý trước khi push 🔴
1. **`app/google-services.json` chứa Firebase API key thật** và trước đây **không** được gitignore → đã thêm vào `app/.gitignore`. Kiểm tra lại nó **không** xuất hiện trong `git status`. Nên [hạn chế (restrict) API key](https://console.cloud.google.com/apis/credentials) theo package name + SHA-1.
2. **Rotate (đổi mới) các credential đã từng nằm plaintext** trong working dir / tài liệu cũ — kể cả khi `.env` không bị commit, chúng đã lộ trong file review:
   - **Gmail App Password** (`SMTP_PASSWORD`) → thu hồi tại https://myaccount.google.com/apppasswords và tạo mới.
   - **Cloudinary API Secret** → regenerate tại https://cloudinary.com/console.
3. **Đổi mật khẩu MySQL dev** (`root` / `kutuku123` trong `docker-compose.yml`) trước khi dùng thật; production nên đưa vào biến môi trường/secret manager.
4. Sau khi `git init`, chạy `git status` và xác nhận **không** thấy: `backend/.env`, `app/google-services.json`, `local.properties`, `*/build/`, `node_modules/`, `dist/`, `.venv/`.

### Lệnh kiểm tra nhanh trước khi commit

```bash
# Đảm bảo các file nhạy cảm bị git bỏ qua (mỗi lệnh phải in ra tên file):
git check-ignore backend/.env app/google-services.json local.properties

# Quét nhanh secret còn sót trong các file SẼ được commit:
git ls-files | xargs grep -nEi "api_secret|smtp_password|AIza|secret_key=" 2>/dev/null
```

---

## 6. Hạn chế đã biết

| Mức | Vấn đề |
|---|---|
| 🟠 | Chỉ hỗ trợ **COD** — chưa tích hợp cổng thanh toán (VNPay/Momo/Stripe). |
| 🟠 | Phí ship & thuế hiện tính ở **client** (Android) — chưa đưa vào `Order.total_price` phía server (giá hiển thị có thể lệch giá ghi nhận). |
| 🟡 | Chưa có **test coverage** (unit/integration) cho cả 3 thành phần. |
| 🟡 | JWT refresh token chưa có cơ chế thu hồi (denylist/jti). |
| 🟡 | Tìm kiếm dựa trên MySQL FULLTEXT — cần Elasticsearch/Meilisearch nếu dữ liệu rất lớn. |
| ⚪ | CORS để `*` ở dev — nên giới hạn origin cụ thể khi production. |

---

*Tài liệu này được tổng hợp từ các file phân tích/hướng dẫn rời rạc của dự án. Tham khảo Swagger UI tại `/docs` khi backend đang chạy để xem chi tiết toàn bộ endpoint.*
