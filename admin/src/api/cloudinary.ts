import { api } from "@/lib/api";

export interface CloudinarySignature {
  signature: string;
  timestamp: number;
  api_key: string;
  cloud_name: string;
  folder: string;
  upload_url: string;
  eager: string;
  eager_async: boolean;
}

export interface CloudinaryUploadResult {
  public_id: string;
  secure_url: string;
  width: number;
  height: number;
  format: string;
  bytes: number;
  eager?: Array<{ secure_url: string; width: number; height: number }>;
}

export const cloudinaryApi = {
  /** Get signed params from backend (no API secret exposed to client) */
  getSignature: (folder = "kutuku/products") =>
    api
      .get<CloudinarySignature>(`/cloudinary/signature`, { params: { folder } })
      .then((r) => r.data),

  /** Upload a single file directly to Cloudinary, with progress callback */
  uploadFile: async (
    file: File,
    folder = "kutuku/products",
    onProgress?: (pct: number) => void
  ): Promise<CloudinaryUploadResult> => {
    const sig = await cloudinaryApi.getSignature(folder);

    const form = new FormData();
    form.append("file", file);
    form.append("api_key", sig.api_key);
    form.append("timestamp", String(sig.timestamp));
    form.append("signature", sig.signature);
    form.append("folder", sig.folder);
    form.append("eager", sig.eager);
    // Must match exactly what the backend signed, or Cloudinary rejects the
    // upload with "Invalid Signature". Don't hard-code it.
    form.append("eager_async", String(sig.eager_async));

    return new Promise((resolve, reject) => {
      const xhr = new XMLHttpRequest();
      xhr.open("POST", sig.upload_url);

      if (onProgress) {
        xhr.upload.onprogress = (e) => {
          if (e.lengthComputable) {
            onProgress(Math.round((e.loaded / e.total) * 100));
          }
        };
      }

      xhr.onload = () => {
        if (xhr.status >= 200 && xhr.status < 300) {
          resolve(JSON.parse(xhr.responseText) as CloudinaryUploadResult);
        } else {
          const errBody = (() => {
            try {
              return JSON.parse(xhr.responseText);
            } catch {
              return {};
            }
          })();
          reject(new Error(errBody?.error?.message ?? `Upload failed (${xhr.status})`));
        }
      };
      xhr.onerror = () => reject(new Error("Network error during upload"));
      xhr.send(form);
    });
  },

  /** Delete an asset from Cloudinary via backend (keeps API secret server-side) */
  destroy: (public_id: string) =>
    api
      .post<{ result: string }>("/cloudinary/destroy", { public_id })
      .then((r) => r.data),
};
