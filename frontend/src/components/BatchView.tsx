import { useState } from 'react';
import JSZip from 'jszip';
import { convertBatch, saveBlob, toMdName, type BatchItem } from '../api/client';
import DropZone from './DropZone';

export default function BatchView() {
  const [files, setFiles] = useState<File[]>([]);
  const [results, setResults] = useState<BatchItem[] | null>(null);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const start = async () => {
    if (!files.length) return;
    setLoading(true); setError(''); setResults(null);
    try {
      const env = await convertBatch(files);
      setResults(env.data);
    } catch (e) {
      setError((e as Error).message);
    } finally {
      setLoading(false);
    }
  };

  const downloadAll = async () => {
    const zip = new JSZip();
    for (const item of results?.filter((i) => i.ok) || []) {
      zip.file(toMdName(item.filename), item.markdown || '');
    }
    const blob = await zip.generateAsync({ type: 'blob' });
    saveBlob('markdown.zip', blob);
  };

  const okCount = results?.filter((i) => i.ok).length || 0;

  return (
    <div className="flex flex-col gap-4">
      <DropZone multiple hint="拖拽或点击选择多个 PDF（最多 10 个，单个 ≤ 50MB）"
        onFiles={(fs) => { setFiles((prev) => [...prev, ...fs].slice(0, 10)); setResults(null); }} />
      {files.length > 0 && (
        <ul className="space-y-1 rounded-xl border border-slate-200 bg-white p-4 text-sm text-slate-700">
          {files.map((f, i) => <li key={`${f.name}-${i}`}>{f.name}（{(f.size / 1024).toFixed(1)} KB）</li>)}
        </ul>
      )}
      <div className="flex gap-2">
        <button className="rounded-lg bg-blue-600 px-4 py-2 text-white disabled:opacity-50"
          disabled={!files.length || loading} onClick={start}>
          {loading ? '转换中…' : '开始转换'}
        </button>
        {results && okCount > 0 && (
          <button className="rounded-lg border border-slate-300 px-4 py-2 text-slate-700"
            onClick={downloadAll}>下载全部（zip）</button>
        )}
      </div>
      {error && <p className="rounded-lg bg-red-50 px-4 py-2 text-red-600">{error}</p>}
      {results && (
        <ul className="space-y-2">
          {results.map((item, i) => (
            <li key={`${item.filename}-${i}`}
              className="flex items-center justify-between rounded-lg border border-slate-200 bg-white px-4 py-2 text-sm">
              <span className={item.ok ? 'text-green-700' : 'text-red-600'}>
                {item.ok ? `✓ ${item.filename}` : `✗ ${item.filename} — ${item.error}`}
              </span>
              {item.ok && (
                <button className="text-blue-600 hover:underline"
                  onClick={() => saveBlob(toMdName(item.filename), new Blob([item.markdown || ''], { type: 'text/markdown' }))}>
                  下载 .md
                </button>
              )}
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
