export interface ConvertResult {
  filename: string;
  markdown: string;
  metadata: Record<string, string>;
}

export interface BatchItem {
  filename: string;
  ok: boolean;
  markdown?: string;
  error?: string;
}

interface Envelope<T> { code: number; message: string; data: T; }

async function postForm<T>(url: string, form: FormData): Promise<Envelope<T>> {
  const res = await fetch(url, { method: 'POST', body: form });
  const json = (await res.json().catch(() => null)) as Envelope<T> | null;
  if (!res.ok || !json || json.code !== 0) {
    throw new Error(json?.message || `请求失败（HTTP ${res.status}）`);
  }
  return json;
}

export function convertOne(file: File): Promise<Envelope<ConvertResult>> {
  const form = new FormData();
  form.append('file', file);
  return postForm<ConvertResult>('/api/convert', form);
}

export function convertBatch(files: File[]): Promise<Envelope<BatchItem[]>> {
  const form = new FormData();
  for (const f of files) form.append('files', f);
  return postForm<BatchItem[]>('/api/batch', form);
}

export function saveBlob(name: string, blob: Blob): void {
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = name;
  a.click();
  URL.revokeObjectURL(url);
}

export function toMdName(pdfName: string): string {
  const base = pdfName.split(/[\\/]/).pop() || pdfName;
  const clean = base.replace(/\.\./g, '');
  return clean.replace(/\.pdf$/i, '') + '.md';
}
