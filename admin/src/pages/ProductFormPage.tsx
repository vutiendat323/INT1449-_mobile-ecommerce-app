import { useState, useEffect } from "react";
import { X, Plus } from "lucide-react";
// X and Plus only used for sizes/colors tags below
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { adminApi } from "@/api/admin";
import type { ProductDetail, ProductCreateRequest } from "@/types";
import type { UploadedImage } from "@/components/ui/ImageUploader";
import { useToast } from "@/components/ui/Toast";
import { extractCloudinaryPublicId } from "@/lib/utils";
import { getErrorMessage } from "@/lib/api";
import ImageUploader from "@/components/ui/ImageUploader";
import Modal from "@/components/ui/Modal";
import Button from "@/components/ui/Button";
import Input from "@/components/ui/Input";
import Textarea from "@/components/ui/Textarea";
import Select from "@/components/ui/Select";

// Basic color swatches shown above the HEX input field
const BASIC_COLORS = [
  { hex: "#000000", name: "Đen" },
  { hex: "#FFFFFF", name: "Trắng" },
  { hex: "#808080", name: "Xám" },
  { hex: "#FF0000", name: "Đỏ" },
  { hex: "#FF6B6B", name: "Đỏ nhạt" },
  { hex: "#FF8C00", name: "Cam" },
  { hex: "#FFD700", name: "Vàng" },
  { hex: "#2ECC71", name: "Xanh lá" },
  { hex: "#1ABC9C", name: "Ngọc" },
  { hex: "#3498DB", name: "Xanh dương" },
  { hex: "#4B47CC", name: "Tím xanh" },
  { hex: "#9B59B6", name: "Tím" },
  { hex: "#F39C12", name: "Vàng đậm" },
  { hex: "#8B4513", name: "Nâu" },
  { hex: "#FFC0CB", name: "Hồng" },
  { hex: "#C0C0C0", name: "Bạc" },
];

interface Props {
  open: boolean;
  onClose: () => void;
  product?: ProductDetail | null;
}

const EMPTY_FORM: ProductCreateRequest = {
  title: "",
  description: "",
  seller: "",
  price: 0,
  old_price: undefined,
  category_id: 0,
  rating: 0,
  review_count: 0,
  stock_quantity: 0,
  is_available: true,
  is_featured: false,
  image_urls: [],
  sizes: [],
  colors: [],
};

export default function ProductFormPage({ open, onClose, product }: Props) {
  const qc = useQueryClient();
  const { toast } = useToast();
  const [form, setForm] = useState<ProductCreateRequest>(EMPTY_FORM);
  const [uploadedImages, setUploadedImages] = useState<UploadedImage[]>([]);
  const [sizeInput, setSizeInput] = useState("");
  const [colorInput, setColorInput] = useState("");
  const [errors, setErrors] = useState<Partial<Record<keyof ProductCreateRequest, string>>>({});

  const { data: categories = [] } = useQuery({
    queryKey: ["categories"],
    queryFn: adminApi.getCategories,
  });

  useEffect(() => {
    if (product) {
      const existingImages: UploadedImage[] = product.images.map((img) => ({
        public_id: extractCloudinaryPublicId(img.url),
        url: img.url,
        width: 0,
        height: 0,
      }));
      setUploadedImages(existingImages);
      setForm({
        title: product.title,
        description: product.description ?? "",
        seller: product.seller ?? "",
        price: product.price,
        old_price: product.old_price ?? undefined,
        category_id: product.category_id,
        rating: product.rating,
        review_count: product.review_count,
        stock_quantity: product.stock_quantity,
        is_available: product.is_available,
        is_featured: product.is_featured,
        image_urls: product.images.map((i) => i.url),
        sizes: product.sizes.map((s) => s.size),
        colors: product.colors.map((c) => c.hex_color),
      });
    } else {
      setUploadedImages([]);
      setForm(EMPTY_FORM);
    }
    setErrors({});
    // Depend on product?.id (not the object ref) so a background list refetch
    // that returns a new object for the same product doesn't clobber the user's
    // in-progress edits while the modal is open.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [product?.id, open]);

  const mutation = useMutation({
    mutationFn: (data: ProductCreateRequest) =>
      product
        ? adminApi.updateProduct(product.id, data)
        : adminApi.createProduct(data),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ["admin-products"] });
      qc.invalidateQueries({ queryKey: ["admin-stats"] });
      toast(product ? "Cập nhật sản phẩm thành công" : "Tạo sản phẩm thành công");
      onClose();
    },
    onError: (err) => toast(getErrorMessage(err), "error"),
  });

  const validate = () => {
    const e: typeof errors = {};
    if (!form.title.trim()) e.title = "Tiêu đề không được để trống";
    if (form.price <= 0) e.price = "Giá phải lớn hơn 0";
    if ((form.stock_quantity ?? 0) < 0) e.stock_quantity = "Tồn kho không hợp lệ";
    if (!form.category_id) e.category_id = "Chọn danh mục";
    setErrors(e);
    return Object.keys(e).length === 0;
  };

  const handleSubmit = () => {
    if (!validate()) return;
    // Sync uploadedImages → form.image_urls before submit
    const finalForm: ProductCreateRequest = {
      ...form,
      image_urls: uploadedImages.map((img) => img.url),
    };
    mutation.mutate(finalForm);
  };

  const addItem = (
    field: "sizes" | "colors",
    value: string,
    setter: (v: string) => void
  ) => {
    const trimmed = value.trim();
    if (!trimmed) return;
    if (field === "colors" && !/^#[0-9A-Fa-f]{3,6}$/.test(trimmed)) {
      toast("Màu phải là mã HEX hợp lệ (VD: #FF5733)", "error");
      return;
    }
    const current = (form[field] ?? []) as string[];
    if (!current.includes(trimmed)) {
      setForm((f) => ({ ...f, [field]: [...current, trimmed] }));
    }
    setter("");
  };

  const removeItem = (field: "sizes" | "colors", index: number) => {
    const current = (form[field] ?? []) as string[];
    setForm((f) => ({ ...f, [field]: current.filter((_, i) => i !== index) }));
  };

  return (
    <Modal
      open={open}
      onClose={onClose}
      title={product ? "Chỉnh sửa sản phẩm" : "Thêm sản phẩm mới"}
      className="max-w-2xl"
      footer={
        <>
          <Button variant="outline" onClick={onClose} disabled={mutation.isPending}>
            Huỷ
          </Button>
          <Button onClick={handleSubmit} loading={mutation.isPending}>
            {product ? "Cập nhật" : "Tạo sản phẩm"}
          </Button>
        </>
      }
    >
      <div className="space-y-4">
        {mutation.isError && (
          <div className="bg-red-50 border border-red-200 rounded-xl p-3 text-sm text-red-600">
            Có lỗi xảy ra. Vui lòng thử lại.
          </div>
        )}

        {/* Basic Info */}
        <div className="grid grid-cols-1 gap-4">
          <Input
            label="Tên sản phẩm *"
            value={form.title}
            onChange={(e) => setForm((f) => ({ ...f, title: e.target.value }))}
            placeholder="Ví dụ: Nike Air Max 270"
            error={errors.title}
          />
          <Textarea
            label="Mô tả"
            value={form.description ?? ""}
            onChange={(e) => setForm((f) => ({ ...f, description: e.target.value }))}
            placeholder="Mô tả chi tiết sản phẩm..."
          />
        </div>

        <div className="grid grid-cols-2 gap-4">
          <Input
            label="Thương hiệu / Seller"
            value={form.seller ?? ""}
            onChange={(e) => setForm((f) => ({ ...f, seller: e.target.value }))}
            placeholder="Ví dụ: Nike"
          />
          <Select
            label="Danh mục *"
            value={form.category_id || ""}
            onChange={(e) =>
              setForm((f) => ({ ...f, category_id: Number(e.target.value) }))
            }
            options={categories.map((c) => ({ value: c.id, label: c.name }))}
            placeholder="Chọn danh mục"
            error={errors.category_id}
          />
        </div>

        <div className="grid grid-cols-2 gap-4">
          <Input
            label="Giá *"
            type="number"
            value={form.price || ""}
            onChange={(e) =>
              setForm((f) => ({ ...f, price: Number(e.target.value) }))
            }
            placeholder="0"
            error={errors.price}
          />
          <Input
            label="Giá gốc (tuỳ chọn)"
            type="number"
            value={form.old_price ?? ""}
            onChange={(e) =>
              setForm((f) => ({
                ...f,
                old_price: e.target.value ? Number(e.target.value) : undefined,
              }))
            }
            placeholder="0"
          />
        </div>

        <div className="grid grid-cols-2 gap-4">
          <Input
            label="Tồn kho *"
            type="number"
            value={form.stock_quantity ?? 0}
            onChange={(e) =>
              setForm((f) => ({ ...f, stock_quantity: Number(e.target.value) }))
            }
            placeholder="0"
            error={errors.stock_quantity}
          />
        </div>

        {/* Images — Cloudinary Direct Upload */}
        <ImageUploader
          label="Hình ảnh sản phẩm"
          value={uploadedImages}
          onChange={setUploadedImages}
          folder="kutuku/products"
          maxFiles={8}
        />

        {/* Sizes */}
        <div>
          <label className="text-sm font-medium text-text-primary block mb-1.5">
            Kích cỡ
          </label>
          <div className="flex gap-2 mb-2">
            <input
              className="flex-1 rounded-xl border border-border bg-white px-4 py-2.5 text-sm focus:outline-none focus:ring-2 focus:ring-primary/30 focus:border-primary"
              value={sizeInput}
              onChange={(e) => setSizeInput(e.target.value)}
              onKeyDown={(e) => {
                if (e.key === "Enter") {
                  e.preventDefault();
                  addItem("sizes", sizeInput, setSizeInput);
                }
              }}
              placeholder="XS, S, M, L, XL..."
            />
            <Button
              variant="secondary"
              size="md"
              onClick={() => addItem("sizes", sizeInput, setSizeInput)}
            >
              <Plus size={16} />
            </Button>
          </div>
          <div className="flex flex-wrap gap-1.5">
            {(form.sizes ?? []).map((size, i) => (
              <span
                key={i}
                className="inline-flex items-center gap-1.5 bg-primary-50 text-primary px-3 py-1 rounded-lg text-xs font-medium"
              >
                {size}
                <button onClick={() => removeItem("sizes", i)}>
                  <X size={12} />
                </button>
              </span>
            ))}
          </div>
        </div>

        {/* Colors */}
        <div>
          <label className="text-sm font-medium text-text-primary block mb-1.5">
            Màu sắc (mã HEX)
          </label>

          {/* Basic color swatches — click to prefill HEX input */}
          <div className="flex flex-wrap gap-1.5 mb-2.5">
            {BASIC_COLORS.map(({ hex, name }) => {
              const alreadyAdded = (form.colors ?? []).includes(hex);
              return (
                <button
                  key={hex}
                  type="button"
                  title={`${name} (${hex})`}
                  onClick={() => {
                    if (!alreadyAdded) addItem("colors", hex, setColorInput);
                  }}
                  className={`w-7 h-7 rounded-full border-2 transition-all hover:scale-110 ${
                    alreadyAdded
                      ? "border-primary shadow-md scale-110"
                      : "border-white shadow-sm hover:border-gray-300"
                  }`}
                  style={{ backgroundColor: hex }}
                />
              );
            })}
          </div>

          <div className="flex gap-2 mb-2">
            {/* Styled color preview — click opens native color picker */}
            <label
              className="relative flex-shrink-0 w-10 h-10 rounded-xl border-2 border-border cursor-pointer overflow-hidden hover:border-primary transition-colors"
              title="Mở bảng chọn màu"
              style={{
                backgroundColor: colorInput.match(/^#[0-9A-Fa-f]{3,6}$/)
                  ? colorInput
                  : "#F4F4F5",
              }}
            >
              <input
                type="color"
                className="absolute opacity-0 w-0 h-0"
                value={colorInput.match(/^#[0-9A-Fa-f]{6}$/) ? colorInput : "#4B47CC"}
                onChange={(e) => setColorInput(e.target.value)}
              />
            </label>

            <input
              className="flex-1 rounded-xl border border-border bg-white px-4 py-2.5 text-sm focus:outline-none focus:ring-2 focus:ring-primary/30 focus:border-primary font-mono tracking-wider"
              value={colorInput}
              onChange={(e) => setColorInput(e.target.value)}
              onKeyDown={(e) => {
                if (e.key === "Enter") {
                  e.preventDefault();
                  addItem("colors", colorInput, setColorInput);
                }
              }}
              placeholder="#FF0000"
            />
            <Button
              variant="secondary"
              size="md"
              onClick={() => addItem("colors", colorInput, setColorInput)}
            >
              <Plus size={16} />
            </Button>
          </div>
          <div className="flex flex-wrap gap-2">
            {(form.colors ?? []).map((hex, i) => (
              <div
                key={i}
                className="group relative flex items-center gap-1.5 bg-white border border-border rounded-lg px-2.5 py-1.5"
              >
                <span
                  className="w-4 h-4 rounded-full border border-white shadow-sm"
                  style={{ backgroundColor: hex }}
                />
                <span className="text-xs font-mono text-text-secondary">{hex}</span>
                <button
                  onClick={() => removeItem("colors", i)}
                  className="text-text-muted hover:text-red-500 transition-colors"
                >
                  <X size={12} />
                </button>
              </div>
            ))}
          </div>
        </div>

        {/* Toggles */}
        <div className="grid grid-cols-2 gap-4">
          <label className="flex items-center gap-3 cursor-pointer">
            <input
              type="checkbox"
              className="w-4 h-4 rounded accent-primary"
              checked={form.is_available}
              onChange={(e) =>
                setForm((f) => ({ ...f, is_available: e.target.checked }))
              }
            />
            <span className="text-sm text-text-primary">Còn hàng</span>
          </label>
          <label className="flex items-center gap-3 cursor-pointer">
            <input
              type="checkbox"
              className="w-4 h-4 rounded accent-primary"
              checked={form.is_featured}
              onChange={(e) =>
                setForm((f) => ({ ...f, is_featured: e.target.checked }))
              }
            />
            <span className="text-sm text-text-primary">Sản phẩm nổi bật</span>
          </label>
        </div>
      </div>
    </Modal>
  );
}
