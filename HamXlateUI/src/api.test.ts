import { describe, expect, it } from 'vitest';
import { filenameFrom } from './api';

describe('filenameFrom', () => {
  it('prefers the UTF-8 encoded name', () => {
    expect(filenameFrom("attachment; filename=\"a.csv\"; filename*=UTF-8''%C3%9Cmlaut-translated.csv", 'x'))
      .toBe('Ümlaut-translated.csv');
  });

  it('reads a quoted name', () => {
    expect(filenameFrom('attachment; filename="channels-translated.csv"', 'x')).toBe('channels-translated.csv');
  });

  it('falls back when the header is missing', () => {
    expect(filenameFrom(null, 'translated.csv')).toBe('translated.csv');
  });
});
