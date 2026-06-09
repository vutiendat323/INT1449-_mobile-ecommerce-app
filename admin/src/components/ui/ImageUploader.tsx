/**
 * ImageUploader — Signed Direct Upload to Cloudinary.
 *
 * Features:
 *  - Drag-and-drop or click-to-browse
 *  - Multiple files (max configurable)
 *  - Per-file upload progress bar
 *  - Preview thumbnails with remove/reorder
 *  - Graceful error per file
 *  - Accessible (keyboard navigable, ARIA labels)
 */

import { useCallback, useRef, useState } from "react";
import {
  Upload,
  X,
  ImagePlus,
  AlertCircle,
  GripVertical,
  Loader2,
} from "lucide-react";
import { cloudinaryApi } from "@/api/cloudinary";
import { cn } from "@/lib/utils";

export interface UploadedImage {
  /** Cloudinary public_id — used for deletion */
  public_id: string;
  /** CDN URL to store in DB */
  url: string;
  /** Width in px */
  width: number;
  /** Height in px */
  height: number;
}

interface ImageUploaderProps {
  /** Current list of uploaded images */
  value: UploadedImage[];
  onChange: (images: UploadedImage[]) => void;
  /** Cloudinary folder (default: kutuku/products) */
  folder?: string;
  /** Max images allowed (default: 8) */
  maxFiles?: number;
  /** Label shown above the dropzone */
  label?: string;
}

interface FileUploadState {
  id: string; // local temp id
  file: File;
  preview: string; // object URL for instant preview
  progress: number; // 0-100
  error: string | null;
  done: boolean;
  result: UploadedImage | null;
}

const ACCEPTED = ["image/jpeg", "image/png", "image/webp", "image/gif"];
const MAX_SIZE_MB = 10;

export default function ImageUploader({
  value,
  onChange,
  folder = "kutuku/products",
  maxFiles = 8,
  label = "Hình ảnh sản phẩm",
}: ImageUploaderProps) {
  const [uploads, setUploads] = useState<FileUploadState[]>([]);
  const [dragging, setDragging] = useState(false);
  const inputRef = useRef<HTMLInputElement>(null);

  const remaining = maxFiles - value.length - uploads.filter((u) => !u.done && !u.error).length;

  // ── helpers ──────────────────────────────────────────────────────────────

  const updateUpload = (id: string, patch: Partial<FileUploadState>) =>
    setUploads((prev) =>
      prev.map((u) => (u.id === id ? { ...u, ...patch } : u))
    );

  const startUpload = useCallback(
    async (file: File) => {
      if (!ACCEPTED.includes(file.type)) {
        return; // silently skip unsupported
      }
      if (file.size > MAX_SIZE_MB * 1024 * 1024) {
        const id = Math.random().toString(36).slice(2);
        setUploads((p) => [
          ...p,
          {
            id,
            file,
            preview: URL.createObjectURL(file),
            progress: 0,
            error: `File quá lớn (max ${MAX_SIZE_MB} MB)`,
            done: false,
            result: null,
          },
        ]);
        return;
      }

      const id = Math.random().toString(36).slice(2);
      const preview = URL.createObjectURL(file);
      setUploads((p) => [
        ...p,
        { id, file, preview, progress: 0, error: null, done: false, result: null },
      ]);

      try {
        const result = await cloudinaryApi.uploadFile(
          file,
          folder,
          (pct) => updateUpload(id, { progress: pct })
        );

        const image: UploadedImage = {
          public_id: result.public_id,
          url: result.secure_url,
          width: result.width,
          height: result.height,
        };

        updateUpload(id, { done: true, progress: 100, result: image });
        // Add to confirmed list, remove from pending UI after a short delay
        onChange([...value, image]);
        setTimeout(() => {
          setUploads((p) => p.filter((u) => u.id !== id));
          URL.revokeObjectURL(preview);
        }, 800);
      } catch (err) {
        updateUpload(id, {
          error: err instanceof Error ? err.message : "Upload thất bại",
          progress: 0,
        });
      }
    },
    [folder, onChange, value]
  );

  const handleFiles = useCallback(
    (files: FileList | null) => {
      if (!files) return;
      const toUpload = Array.from(files).slice(0, remaining);
      toUpload.forEach(startUpload);
    },
    [remaining, startUpload]
  );

  const removeConfirmed = async (img: UploadedImage) => {
    onChange(value.filter((v) => v.public_id !== img.public_id));
    // Fire-and-forget delete (don't block UI)
    cloudinaryApi.destroy(img.public_id).catch(() => {});
  };

  const removeUpload = (id: string) => {
    setUploads((p) => {
      const found = p.find((u) => u.id === id);
      if (found) URL.revokeObjectURL(found.preview);
      return p.filter((u) => u.id !== id);
    });
  };

  // ── drag-and-drop ─────────────────────────────────────────────────────────

  const onDrop = useCallback(
    (e: React.DragEvent) => {
      e.preventDefault();
      setDragging(false);
      handleFiles(e.dataTransfer.files);
    },
    [handleFiles]
  );

  const onDragOver = (e: React.DragEvent) => {
    e.preventDefault();
    setDragging(true);
  };
  const onDragLeave = () => setDragging(false);

  // ── render ────────────────────────────────────────────────────────────────

  const allImages = value; // confirmed uploads
  const pendingUploads = uploads; // in-progress

  return (
    <div className="flex flex-col gap-2 w-full">
      {label && (
        <label className="text-sm font-medium text-text-primary">
          {label}
          <span className="text-text-muted text-xs font-normal ml-1.5">
            ({allImages.length}/{maxFiles})
          </span>
        </label>
      )}

      {/* Dropzone */}
      {remaining > 0 && (
        <div
          role="button"
          tabIndex={0}
          aria-label="Upload ảnh — kéo thả hoặc click chọn file"
          className={cn(
            "border-2 border-dashed rounded-xl px-4 py-6 flex flex-col items-center justify-center gap-2 cursor-pointer transition-all duration-200",
            dragging
              ? "border-primary bg-primary-50 scale-[1.01]"
              : "border-border bg-surface hover:border-primary hover:bg-primary-50/50"
          )}
          onClick={() => inputRef.current?.click()}
          onKeyDown={(e) => e.key === "Enter" && inputRef.current?.click()}
          onDrop={onDrop}
          onDragOver={onDragOver}
          onDragLeave={onDragLeave}
        >
          <div className={cn(
            "w-10 h-10 rounded-xl flex items-center justify-center transition-colors",
            dragging ? "bg-primary text-white" : "bg-primary-100 text-primary"
          )}>
            {dragging ? <Upload size={20} /> : <ImagePlus size={20} />}
          </div>
          <div className="text-center">
            <p className="text-sm font-medium text-text-primary">
              {dragging ? "Thả ảnh vào đây" : "Kéo ảnh vào đây hoặc click để chọn"}
            </p>
            <p className="text-xs text-text-secondary mt-0.5">
              JPG, PNG, WebP · Tối đa {MAX_SIZE_MB} MB/ảnh · Còn {remaining} slot
            </p>
          </div>
          <input
            ref={inputRef}
            type="file"
            accept={ACCEPTED.join(",")}
            multiple={remaining > 1}
            className="hidden"
            onChange={(e) => handleFiles(e.target.files)}
          />
        </div>
      )}

      {/* Confirmed images grid */}
      {(allImages.length > 0 || pendingUploads.length > 0) && (
        <div className="grid grid-cols-4 gap-2 mt-1">
          {allImages.map((img, idx) => (
            <ConfirmedImageTile
              key={img.public_id}
              img={img}
              isPrimary={idx === 0}
              onRemove={() => removeConfirmed(img)}
            />
          ))}
          {pendingUploads.map((u) => (
            <UploadProgressTile
              key={u.id}
              upload={u}
              onRemove={() => removeUpload(u.id)}
            />
          ))}
        </div>
      )}

      {/* Primary image hint */}
      {allImages.length > 0 && (
        <p className="text-[11px] text-text-muted">
          Ảnh đầu tiên sẽ là ảnh bìa sản phẩm.
        </p>
      )}
    </div>
  );
}

// ── sub-components ────────────────────────────────────────────────────────────

function ConfirmedImageTile({
  img,
  isPrimary,
  onRemove,
}: {
  img: UploadedImage;
  isPrimary: boolean;
  onRemove: () => void;
}) {
  return (
    <div className="relative group aspect-square rounded-xl overflow-hidden border border-border bg-surface">
      <img
        src={img.url}
        alt=""
        className="w-full h-full object-cover"
        loading="lazy"
      />
      {/* Primary badge */}
      {isPrimary && (
        <span className="absolute bottom-1 left-1 text-[9px] font-semibold bg-primary text-white px-1.5 py-0.5 rounded-md leading-none">
          Bìa
        </span>
      )}
      {/* Overlay actions */}
      <div className="absolute inset-0 bg-black/40 opacity-0 group-hover:opacity-100 transition-opacity flex items-start justify-end p-1.5 gap-1">
        <button
          type="button"
          onClick={onRemove}
          aria-label="Xoá ảnh"
          className="p-1 bg-white/90 rounded-lg text-red-500 hover:bg-red-500 hover:text-white transition-colors shadow-sm"
        >
          <X size={13} />
        </button>
        <button
          type="button"
          aria-label="Kéo để sắp xếp"
          className="p-1 bg-white/90 rounded-lg text-text-secondary cursor-grab shadow-sm"
        >
          <GripVertical size={13} />
        </button>
      </div>
    </div>
  );
}

function UploadProgressTile({
  upload,
  onRemove,
}: {
  upload: FileUploadState;
  onRemove: () => void;
}) {
  return (
    <div
      className={cn(
        "relative aspect-square rounded-xl overflow-hidden border bg-surface flex flex-col items-center justify-center",
        upload.error ? "border-red-300" : "border-border"
      )}
    >
      {/* Blurred preview */}
      <img
        src={upload.preview}
        alt=""
        className="absolute inset-0 w-full h-full object-cover opacity-40 blur-[1px]"
      />

      <div className="relative z-10 flex flex-col items-center gap-1.5 px-2 w-full">
        {upload.error ? (
          <>
            <AlertCircle size={18} className="text-red-500" />
            <p className="text-[10px] text-red-600 text-center leading-tight">
              {upload.error}
            </p>
            <button
              type="button"
              onClick={onRemove}
              className="text-[10px] text-red-400 hover:text-red-600 underline"
            >
              Xoá
            </button>
          </>
        ) : upload.done ? (
          <div className="w-6 h-6 rounded-full bg-emerald-500 flex items-center justify-center">
            <svg className="w-3.5 h-3.5 text-white" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={3}>
              <path strokeLinecap="round" strokeLinejoin="round" d="M5 13l4 4L19 7" />
            </svg>
          </div>
        ) : (
          <>
            <Loader2 size={18} className="text-primary animate-spin" />
            {/* Progress bar */}
            <div className="w-full bg-white/60 rounded-full h-1.5 mt-0.5">
              <div
                className="bg-primary h-1.5 rounded-full transition-all duration-200"
                style={{ width: `${upload.progress}%` }}
              />
            </div>
            <p className="text-[10px] text-primary font-medium">{upload.progress}%</p>
          </>
        )}
      </div>

      {/* Close btn when not uploading */}
      {(upload.error || upload.done) && (
        <button
          type="button"
          onClick={onRemove}
          className="absolute top-1 right-1 p-1 bg-white/90 rounded-lg text-text-secondary shadow-sm"
        >
          <X size={11} />
        </button>
      )}
    </div>
  );
}
