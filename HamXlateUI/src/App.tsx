import { useState } from 'react';
import { ColumnMapping, fetchHeaders, translate } from './api';

interface Row {
  id: number;
  output: string;
  input: string;
}

let nextId = 0;

export default function App() {
  const [file, setFile] = useState<File | null>(null);
  const [headers, setHeaders] = useState<string[]>([]);
  const [rows, setRows] = useState<Row[]>([]);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [message, setMessage] = useState<string | null>(null);

  async function onFileChosen(chosen: File | null) {
    setFile(chosen);
    setHeaders([]);
    setRows([]);
    setError(null);
    setMessage(null);
    if (!chosen) {
      return;
    }
    setBusy(true);
    try {
      const found = await fetchHeaders(chosen);
      setHeaders(found);
      setRows(found.map((h) => ({ id: nextId++, output: h, input: h })));
    } catch (e) {
      setError(e instanceof Error ? e.message : String(e));
    } finally {
      setBusy(false);
    }
  }

  function update(id: number, patch: Partial<Row>) {
    setRows((current) => current.map((r) => (r.id === id ? { ...r, ...patch } : r)));
  }

  async function onTranslate() {
    if (!file) {
      return;
    }
    setBusy(true);
    setError(null);
    setMessage(null);
    try {
      const columns: ColumnMapping[] = rows.map((r) => ({ output: r.output, input: r.input }));
      const { blob, filename } = await translate(file, columns);
      const url = URL.createObjectURL(blob);
      const link = document.createElement('a');
      link.href = url;
      link.download = filename;
      link.click();
      URL.revokeObjectURL(url);
      setMessage(`Downloaded ${filename}`);
    } catch (e) {
      setError(e instanceof Error ? e.message : String(e));
    } finally {
      setBusy(false);
    }
  }

  const ready = file !== null && rows.length > 0 && rows.every((r) => r.output.trim() !== '');

  return (
    <main>
      <h1>HamXlate</h1>
      <p>Choose a CSV export, arrange the output columns, then download the translated file.</p>

      <label className="file">
        CSV file
        <input
          type="file"
          accept=".csv,text/csv"
          disabled={busy}
          onChange={(e) => onFileChosen(e.target.files?.[0] ?? null)}
        />
      </label>

      {rows.length > 0 && (
        <section>
          <h2>Output columns</h2>
          <table>
            <thead>
              <tr>
                <th>Output header</th>
                <th>Filled from input column</th>
                <th />
              </tr>
            </thead>
            <tbody>
              {rows.map((r) => (
                <tr key={r.id}>
                  <td>
                    <input
                      value={r.output}
                      aria-label="Output header"
                      onChange={(e) => update(r.id, { output: e.target.value })}
                    />
                  </td>
                  <td>
                    <select
                      value={r.input}
                      aria-label="Input column"
                      onChange={(e) => update(r.id, { input: e.target.value })}
                    >
                      {headers.map((h, i) => (
                        <option key={i} value={h}>
                          {h}
                        </option>
                      ))}
                    </select>
                  </td>
                  <td>
                    <button type="button" onClick={() => setRows(rows.filter((x) => x.id !== r.id))}>
                      Remove
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
          <button
            type="button"
            onClick={() =>
              setRows([...rows, { id: nextId++, output: headers[0] ?? '', input: headers[0] ?? '' }])
            }
          >
            Add column
          </button>
        </section>
      )}

      <button type="button" className="primary" disabled={!ready || busy} onClick={onTranslate}>
        {busy ? 'Working…' : 'Translate & download'}
      </button>

      {error && <p role="alert" className="error">{error}</p>}
      {message && <p role="status" className="ok">{message}</p>}
    </main>
  );
}
