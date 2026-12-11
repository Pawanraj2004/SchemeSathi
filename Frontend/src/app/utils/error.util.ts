export function extractApiError(err: any, fallback: string): string {
  if (!err) return fallback;
  if (err.status === 0) {
    return 'Cannot connect to the backend server. Please ensure Spring Boot is running on http://localhost:8080.';
  }

  let body = err.error;
  if (typeof body === 'string') {
    const trimmed = body.trim();
    if (trimmed.startsWith('{')) {
      try {
        body = JSON.parse(trimmed);
      } catch {
        return trimmed || fallback;
      }
    } else if (trimmed) {
      return trimmed;
    }
  }

  if (body && typeof body === 'object') {
    if (typeof body.message === 'string' && body.message.trim()) {
      return body.message;
    }
    if (body.messages && typeof body.messages === 'object') {
      const parts = Object.entries(body.messages).map(([k, v]) => `${k}: ${v}`);
      if (parts.length) return parts.join(' | ');
    }
  }

  return fallback;
}
