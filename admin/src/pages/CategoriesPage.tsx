import { useState } from "react";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import { Plus, Pencil, Trash2, Tag } from "lucide-react";
import { adminApi } from "@/api/admin";
import type { Category, CategoryCreateRequest } from "@/types";
import { useToast } from "@/components/ui/Toast";
import { extractCloudinaryPublicId } from "@/lib/utils";
import Header from "@/components/layout/Header";
import { Card } from "@/components/ui/Card";
import Button from "@/components/ui/Button";
import Input from "@/components/ui/Input";
import { CardSkeleton } from "@/components/ui/Skeleton";
import Modal, { ConfirmModal } from "@/components/ui/Modal";
import ImageUploader from "@/components/ui/ImageUploader";
import type { UploadedImage } from "@/components/ui/ImageUploader";

const EMPTY_FORM: CategoryCreateRequest = {
  name: "",
  icon_url: "",
  image_url: "",
};

export default function CategoriesPage() {
  const qc = useQueryClient();
  const [formOpen, setFormOpen] = useState(false);
  const [editCat, setEditCat] = useState<Category | null>(null);
  const [deleteCat, setDeleteCat] = useState<Category | null>(null);
  const [form, setForm] = useState<CategoryCreateRequest>(EMPTY_FORM);
  const [iconImages, setIconImages] = useState<UploadedImage[]>([]);
  const [coverImages, setCoverImages] = useState<UploadedImage[]>([]);
  const [nameError, setNameError] = useState("");

  const { toast } = useToast();

  const { data: categories = [], isLoading } = useQuery({
    queryKey: ["categories"],
    queryFn: adminApi.getCategories,
  });

  const createMutation = useMutation({
    mutationFn: (data: CategoryCreateRequest) =>
      editCat
        ? adminApi.updateCategory(editCat.id, data)
        : adminApi.createCategory(data),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ["categories"] });
      toast(editCat ? "Cập nhật danh mục thành công" : "Tạo danh mục thành công");
      setFormOpen(false);
      setEditCat(null);
    },
    onError: (err: unknown) => {
      const msg =
        (err as { response?: { data?: { message?: string } } })?.response?.data
          ?.message ?? "Có lỗi xảy ra";
      setNameError(msg);
      toast(msg, "error");
    },
  });

  const deleteMutation = useMutation({
    mutationFn: (id: number) => adminApi.deleteCategory(id),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ["categories"] });
      toast("Đã xoá danh mục");
      setDeleteCat(null);
    },
    onError: () => toast("Xoá danh mục thất bại. Có thể danh mục có sản phẩm.", "error"),
  });

  const openCreate = () => {
    setEditCat(null);
    setForm(EMPTY_FORM);
    setIconImages([]);
    setCoverImages([]);
    setNameError("");
    setFormOpen(true);
  };

  const openEdit = (cat: Category) => {
    setEditCat(cat);
    setForm({ name: cat.name, icon_url: cat.icon_url ?? "", image_url: cat.image_url ?? "" });
    setIconImages(cat.icon_url ? [{ public_id: extractCloudinaryPublicId(cat.icon_url), url: cat.icon_url, width: 0, height: 0 }] : []);
    setCoverImages(cat.image_url ? [{ public_id: extractCloudinaryPublicId(cat.image_url), url: cat.image_url, width: 0, height: 0 }] : []);
    setNameError("");
    setFormOpen(true);
  };

  const handleSubmit = () => {
    if (!form.name.trim()) {
      setNameError("Tên danh mục không được để trống");
      return;
    }
    setNameError("");
    createMutation.mutate({
      ...form,
      icon_url: iconImages[0]?.url ?? "",
      image_url: coverImages[0]?.url ?? "",
    });
  };

  return (
    <>
      <Header
        title="Danh mục"
        subtitle={`${categories.length} danh mục sản phẩm`}
      />

      <div className="flex justify-end mb-5">
        <Button onClick={openCreate}>
          <Plus size={16} />
          Thêm danh mục
        </Button>
      </div>

      {isLoading ? (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-4">
          {Array.from({ length: 8 }).map((_, i) => <CardSkeleton key={i} />)}
        </div>
      ) : categories.length === 0 ? (
        <Card className="text-center py-16">
          <Tag size={40} className="mx-auto text-text-muted mb-3" />
          <p className="text-text-secondary font-medium">Chưa có danh mục nào</p>
        </Card>
      ) : (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-4">
          {categories.map((cat) => (
            <Card key={cat.id} className="flex items-start gap-3">
              {/* Icon/Image */}
              <div className="w-12 h-12 rounded-xl bg-primary-50 flex items-center justify-center shrink-0 overflow-hidden">
                {cat.icon_url ? (
                  <img src={cat.icon_url} alt="" className="w-8 h-8 object-contain" />
                ) : cat.image_url ? (
                  <img src={cat.image_url} alt="" className="w-full h-full object-cover" />
                ) : (
                  <Tag size={20} className="text-primary" />
                )}
              </div>
              <div className="flex-1 min-w-0">
                <p className="font-semibold text-text-primary text-sm">{cat.name}</p>
                <p className="text-xs text-text-secondary mt-0.5">
                  {cat.product_count} sản phẩm
                </p>
              </div>
              <div className="flex items-center gap-1 shrink-0">
                <button
                  onClick={() => openEdit(cat)}
                  className="p-1.5 rounded-lg text-text-secondary hover:text-primary hover:bg-primary-50 transition-colors"
                >
                  <Pencil size={14} />
                </button>
                <button
                  onClick={() => setDeleteCat(cat)}
                  className="p-1.5 rounded-lg text-text-secondary hover:text-red-500 hover:bg-red-50 transition-colors"
                >
                  <Trash2 size={14} />
                </button>
              </div>
            </Card>
          ))}
        </div>
      )}

      {/* Form Modal */}
      <Modal
        open={formOpen}
        onClose={() => setFormOpen(false)}
        title={editCat ? "Chỉnh sửa danh mục" : "Thêm danh mục mới"}
        className="max-w-md"
        footer={
          <>
            <Button
              variant="outline"
              onClick={() => setFormOpen(false)}
              disabled={createMutation.isPending}
            >
              Huỷ
            </Button>
            <Button onClick={handleSubmit} loading={createMutation.isPending}>
              {editCat ? "Cập nhật" : "Tạo"}
            </Button>
          </>
        }
      >
        <div className="space-y-4">
          <Input
            label="Tên danh mục *"
            value={form.name}
            onChange={(e) => setForm((f) => ({ ...f, name: e.target.value }))}
            placeholder="Ví dụ: Thời trang"
            error={nameError}
          />
          <ImageUploader
            label="Icon danh mục (tuỳ chọn)"
            value={iconImages}
            onChange={setIconImages}
            folder="kutuku/categories"
            maxFiles={1}
          />
          <ImageUploader
            label="Ảnh bìa danh mục (tuỳ chọn)"
            value={coverImages}
            onChange={setCoverImages}
            folder="kutuku/categories"
            maxFiles={1}
          />
        </div>
      </Modal>

      <ConfirmModal
        open={!!deleteCat}
        onClose={() => setDeleteCat(null)}
        onConfirm={() => deleteCat && deleteMutation.mutate(deleteCat.id)}
        title="Xoá danh mục"
        message={`Xoá danh mục "${deleteCat?.name}"? Danh mục có ${deleteCat?.product_count ?? 0} sản phẩm sẽ bị ảnh hưởng.`}
        loading={deleteMutation.isPending}
      />
    </>
  );
}
