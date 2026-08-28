import { useState } from 'react';
import ReactMarkdown from 'react-markdown';
import remarkGfm from 'remark-gfm';

interface Props { markdown: string; }

export default function MarkdownPane({ markdown }: Props) {
  const [source, setSource] = useState(false);
  const btn = (active: boolean) => `px-3 py-1 text-sm rounded ${active ? 'bg-blue-100 text-blue-700' : 'text-slate-500'}`;
  return (
    <section className="flex h-full min-h-0 flex-col rounded-xl border border-slate-200 bg-white">
      <div className="flex items-center gap-2 border-b border-slate-200 px-4 py-2">
        <button className={btn(!source)} onClick={() => setSource(false)}>预览</button>
        <button className={btn(source)} onClick={() => setSource(true)}>源码</button>
      </div>
      <div className="min-h-0 flex-1 overflow-auto p-4">
        {source
          ? <pre className="whitespace-pre-wrap text-sm text-slate-700">{markdown}</pre>
          : <div className="markdown"><ReactMarkdown remarkPlugins={[remarkGfm]}>{markdown}</ReactMarkdown></div>}
      </div>
    </section>
  );
}
