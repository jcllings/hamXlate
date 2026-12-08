const BASE: string = import.meta.env.VITE_API_BASE ?? '';

export interface ColumnMapping {
  output: string;
  input?: string;
}

async function post(path: string, form: FormData): Promise<Response> {
  const response = await fetch(`${BASE}${path}`, { method: 'POST', body: form });
  if (!response.ok) {
    const message = (await response.text()).trim();
    throw new Error(message || `Request failed (${response.status})`);
  }
  return response;
}

export async function fetchHeaders(file: File): Promise<string[]> {
  const form = new FormData();
  form.append('file', file);
  return (await post('/api/headers', form)).json();
}

export function filenameFrom(disposition: string | null, fallback: string): string {
  const encoded = disposition?.match(/filename\*=UTF-8''([^;]+)/i)?.[1];
  if (encoded) {
    return decodeURIComponent(encoded);
  }
  return disposition?.match(/filename="?([^";]+)"?/i)?.[1] ?? fallback;
}

/** Sends the file (and optional column layout) to the service; returns the translated CSV. */
export async function translate(
  file: File,
  columns?: ColumnMapping[],
): Promise<{ blob: Blob; filename: string }> {
  const form = new FormData();
  form.append('file', file);
  if (columns) {
    form.append('columns', JSON.stringify(columns));
  }
  const response = await post('/api/translations', form);
  return {
    blob: await response.blob(),
    filename: filenameFrom(response.headers.get('Content-Disposition'), 'translated.csv'),
  };
}
