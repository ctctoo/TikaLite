import { useState } from 'react';
import SingleView from './components/SingleView';
import BatchView from './components/BatchView';

type Tab = 'single' | 'batch';

export default function App() {
  const [tab, setTab] = useState<Tab>('single');
  const tabClass = (t: Tab) =>
    `px-4 py-2 rounded-lg font-medium transition ${
      tab === t ? 'bg-blue-600 text-white' : 'text-slate-600 hover:bg-slate-200'
    }`;
  return (
    <div className="min-h-screen bg-slate-100">
      <header className="mx-auto max-w-6xl px-6 py-6">
        <h1 className="text-2xl font-bold text-slate-800">TikaLite · PDF 转 Markdown</h1>
        <nav className="mt-4 flex gap-2">
          <button className={tabClass('single')} onClick={() => setTab('single')}>单文件</button>
          <button className={tabClass('batch')} onClick={() => setTab('batch')}>批量</button>
        </nav>
      </header>
      <main className="mx-auto max-w-6xl px-6 pb-12">
        {tab === 'single' ? <SingleView /> : <BatchView />}
      </main>
    </div>
  );
}
