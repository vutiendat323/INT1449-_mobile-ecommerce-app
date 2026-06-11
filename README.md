# Kutuku — Nền tảng E-Commerce Full-Stack

Kutuku là một hệ thống thương mại điện tử hoàn chỉnh gồm **3 thành phần**: ứng dụng mua sắm Android, trang quản trị web (admin dashboard), và một REST API backend dùng chung.

| Thành phần | Công nghệ | Vị trí |
|---|---|---|
| 📱 **Mobile App** | Java · Android SDK 36 · MVVM + Repository · Retrofit · Navigation Component | [`app/`](app/) |
| 🖥️ **Admin Dashboard** | React 19 · TypeScript · Vite · Zustand · TanStack Query · Tailwind | [`admin/`](admin/) |
| ⚙️ **Backend API** | Python 3.12 · FastAPI · SQLAlchemy (async) · MySQL 8 · Alembic · JWT | [`backend/`](backend/) |

---

## 🎬 Demo

▶️ **[Xem video demo ứng dụng (demo101.mp4)](project227-main/demo101.mp4)** — bấm để tải/mở video record toàn bộ luồng app (đăng nhập, mua sắm, giỏ hàng, đặt hàng, địa chỉ, hồ sơ…).

> 💡 Muốn video **phát trực tiếp ngay trong README** trên GitHub? Mở GitHub → trang repo → **Edit** `README.md` (hoặc tạo 1 Issue), **kéo-thả** file `project227-main/demo101.mp4` vào ô soạn thảo. GitHub sẽ tải lên và sinh link dạng `https://github.com/user-attachments/assets/...` — dán link đó vào đây để có trình phát nhúng:
>
> ```markdown
> https://github.com/user-attachments/assets/<id-sau-khi-upload>
> ```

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
6. [Push lên GitHub](#6-push-lên-github)
7. [Hạn chế đã biết](#7-hạn-chế-đã-biết)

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
- **Đặt hàng (checkout):** atomic transaction — khóa `SELECT ... FOR UPDATE` trên cart + product chống oversell & double-order; **total tính phía server từ giá DB** = `subtotal + phí ship + thuế` (tính bằng `Decimal`, làm tròn 2 chữ số), khớp đúng công thức hiển thị ở client; `unit_price` snapshot tại thời điểm đặt; xóa cart trong cùng transaction.
- **Vòng đời đơn:** `Ordered → Confirmed → Shipped → Delivered` (+ `Cancelled` từ Ordered/Confirmed) — enum đồng bộ giữa app · backend · admin; admin chỉ hiện được các bước chuyển hợp lệ. Hủy đơn hoàn lại tồn kho.
- **Sản phẩm:** danh mục, featured, new-arrivals, popular (theo order volume), tìm kiếm substring (case-insensitive) + filter (giá/size/màu) + sort + phân trang.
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
- API base **theo build type** (`BuildConfig.API_BASE_URL`, khai báo trong `app/build.gradle`):
  - `debug` → **`http://10.0.2.2:8000/api/v1/`** (`10.0.2.2` = `localhost` máy host nhìn từ emulator).
  - `release` → HTTPS production (đang là placeholder `https://api.example.com/...` — **đổi trước khi publish**).
  - Chạy trên thiết bị thật ở chế độ debug: sửa `buildConfigField "API_BASE_URL"` (debug) trong `app/build.gradle` thành IP LAN của máy chạy backend.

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

> ⚠️ **Bắt buộc đọc trước khi push.** Working directory có chứa credential thật (`.env`, `google-services.json`) — đã được gitignore, nhưng hãy xác minh lại.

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
4. Trước khi commit, chạy `git status` và xác nhận **không** thấy: `backend/.env`, `app/google-services.json`, `local.properties`, `*/build/`, `node_modules/`, `dist/`, `.venv/`.

### Lệnh kiểm tra nhanh trước khi commit

```bash
# Đảm bảo các file nhạy cảm bị git bỏ qua (mỗi lệnh phải in ra tên file):
git check-ignore backend/.env app/google-services.json local.properties

# Quét nhanh secret còn sót trong các file SẼ được commit:
git ls-files | xargs grep -nEi "api_secret|smtp_password|AIza|secret_key=" 2>/dev/null
```

---

## 6. Push lên GitHub

Repo **đã được khởi tạo sẵn** và trỏ tới remote `origin`:
`https://github.com/vutiendat323/INT1449-_mobile-ecommerce-app.git` (branch `main`).

### Bước 0 — Kiểm tra an toàn (BẮT BUỘC, xem [mục 5](#5-bảo-mật--checklist-trước-khi-push-github))

```bash
# 3 file này PHẢI in ra tên (tức đang được ignore):
git check-ignore backend/.env app/google-services.json local.properties

# Không được lọt secret vào các file sắp commit (lý tưởng: không in ra gì):
git ls-files | xargs grep -nEi "api_secret|smtp_password|AIza|secret_key=" 2>/dev/null
```

### Bước 1 — Commit toàn bộ thay đổi

```bash
cd /đường-dẫn/tới/mobile          # thư mục gốc repo
git add -A
git status                         # rà lại: KHÔNG có backend/.env, google-services.json, build/, node_modules/, .venv/, dist/
git commit -m "Fix commerce logic (order total, search, addresses, auth), swipe-to-delete, session restore; update README + demo"
```

### Bước 2 — Đẩy lên GitHub

```bash
git push origin main
```

- Nếu GitHub hỏi đăng nhập: dùng **Personal Access Token** (Settings → Developer settings → Tokens) làm mật khẩu, hoặc cài [GitHub CLI](https://cli.github.com/) rồi `gh auth login`.
- Nếu remote đã có commit khác (push bị từ chối non-fast-forward): `git pull --rebase origin main` rồi `git push` lại.

### Lưu ý về video demo (39 MB)

`project227-main/demo101.mp4` ~39 MB — **dưới giới hạn 100 MB** của GitHub nên commit thẳng vẫn được (đã nằm trong các bước trên). Hai lựa chọn tốt hơn nếu muốn repo nhẹ:

```bash
# Cách A — Git LFS (khuyến nghị cho file media lớn):
git lfs install
git lfs track "*.mp4"
git add .gitattributes project227-main/demo101.mp4
git commit -m "Track demo video via Git LFS" && git push origin main

# Cách B — không commit video, đẩy lên GitHub Release rồi link trong README:
#   GitHub repo → Releases → Draft a new release → kéo demo101.mp4 vào Assets.
```

> Sau khi push, vào trang repo → **Edit README** → kéo-thả `demo101.mp4` để lấy link `user-attachments` cho video **phát nhúng** (xem [mục Demo](#-demo)).

---

## 7. Hạn chế đã biết

| Mức | Vấn đề |
|---|---|
| 🟠 | Chỉ hỗ trợ **COD** — chưa tích hợp cổng thanh toán (VNPay/Momo/Stripe). |
| 🟡 | Tìm kiếm dùng `ILIKE` (substring, case-insensitive) — đủ cho quy mô hiện tại; cần FULLTEXT/Elasticsearch/Meilisearch nếu dữ liệu rất lớn. |
| 🟡 | JWT refresh token chưa có cơ chế thu hồi (denylist/jti). |
| 🟡 | Test coverage mới có **unit test phía Android** (Status enum, PriceUtils); backend/admin chưa có test tự động. |
| ⚪ | CORS để `*` ở dev — nên giới hạn origin cụ thể (`CORS_ORIGINS`) khi production. |

> ✔️ **Đã xử lý ở bản này:** phí ship + thuế nay tính **phía server** và đưa vào `Order.total_price` (khớp giá hiển thị ↔ giá ghi nhận); enum trạng thái đơn đồng bộ 3 tầng; admin login bắt buộc `is_admin`; admin set được `stock_quantity`; bất biến "1 địa chỉ mặc định"; khôi phục phiên khi app bị OS kill (không còn màn trắng).

---

*Tài liệu này được tổng hợp từ các file phân tích/hướng dẫn rời rạc của dự án. Tham khảo Swagger UI tại `/docs` khi backend đang chạy để xem chi tiết toàn bộ endpoint.*
