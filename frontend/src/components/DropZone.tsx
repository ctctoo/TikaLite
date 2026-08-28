import { useRef, useState } from 'react';

interface Props {
  multiple?: boolean;
  hint: string;
  onFiles: (files: File[]) => void;
}

export default function DropZone({ multiple = false, hint, onFiles }: Props) {
  const [drag, setDrag] = useState(false);
  const input = useRef<HTMLInputElement>(null);
  const pick = (list: FileList | null) => {
    if (!list) return;
    const files = Array.from(list).filter((f) => f.name.toLowerCase().endsWith('.pdf'));
    if (files.length) onFiles(multiple ? files : files.slice(0, 1));
  };
  return (
    <div
      onDragOver={(e) => { e.preventDefault(); setDrag(true); }}
      onDragLeave={() => setDrag(false)}
      onDrop={(e) => { e.preventDefault(); setDrag(false); pick(e.dataTransfer.files); }}
      onClick={() => input.current?.click()}
      className={`cursor-pointer rounded-xl border-2 border-dashed p-8 text-center transition ${
        drag ? 'border-blue-500 bg-blue-50' : 'border-slate-300 bg-white hover:border-blue-400'
      }`}
    >
      <input
        ref={input} type="file" accept=".pdf" multiple={multiple} hidden
        onChange={(e) => { pick(e.currentTarget.files); e.currentTarget.value = ''; }}
      />
      <p className="text-slate-600">{hint}</p>
    </div>
  );
}
