import { useState } from 'react';
import { convertOne, saveBlob, toMdName, type ConvertResult } from '../api/client';
import DropZone from './DropZone';
import MarkdownPane from './MarkdownPane';

export default function SingleView() {
  const [file, setFile] = useState<File | null>(null);
  const [result, setResult] = useState<ConvertResult | null>(null);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const [copied, setCopied] = useState(false);
  const [hint, setHint] = useState('');

  const handle = async (f: File) => {
    setFile(f); setResult(null); setError(''); setHint(''); setLoading(true);
    try {
      const env = await convertOne(f);
      setResult(env.data);
      setHint(env.data.markdown.trim() === '' && env.message !== 'ok' ? env.message : '');
    } catch (e) {
      setError((e as Error).message);
    } finally {
      setLoading(false);
    }
  };

  const copy = async () => {
    if (!result) return;
    await navigator.clipboard.writeText(result.markdown);
    setCopied(true);
    setTimeout(() => setCopied(false), 1500);
  };

  return (
    <div className="flex flex-col gap-4">
      <DropZone hint="拖拽或点击上传 PDF（≤ 50MB）" onFiles={(fs) => handle(fs[0])} />
      {error && <p className="rounded-lg bg-red-50 px-4 py-2 text-red-600">{error}</p>}
      {hint && <p className="rounded-lg bg-amber-50 px-4 py-2 text-amber-700">{hint}</p>}
      {loading && <p className="text-slate-500">转换中…</p>}
      {file && result && (
        <div className="grid grid-cols-1 gap-4 lg:grid-cols-3">
          <aside className="rounded-xl border border-slate-200 bg-white p-4">
            <h2 className="font-semibold text-slate-800">{result.filename}</h2>
            <p className="mt-1 text-sm text-slate-500">{(file.size / 1024).toFixed(1)} KB</p>
            <dl className="mt-3 space-y-1 text-sm text-slate-600">
              {Object.entries(result.metadata).map(([k, v]) => (
                <div key={k}><span className="text-slate-400">{k}：</span>{v}</div>
              ))}
            </dl>
            <div className="mt-4 flex gap-2">
              <button className="rounded-lg bg-blue-600 px-4 py-2 text-white" onClick={copy}>
                {copied ? '已复制' : '复制'}
              </button>
              <button
                className="rounded-lg border border-slate-300 px-4 py-2 text-slate-700"
                onClick={() => saveBlob(toMdName(result.filename), new Blob([result.markdown], { type: 'text/markdown' }))}
              >下载 .md</button>
            </div>
          </aside>
          <div className="lg:col-span-2"><MarkdownPane markdown={result.markdown} /></div>
        </div>
      )}
    </div>
  );
}
