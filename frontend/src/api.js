// Small fetch wrapper for the Spring Boot REST API.
// Spring keeps the user logged in with a session cookie and protects POST/DELETE with a CSRF token
// that it puts in the XSRF-TOKEN cookie. We copy it into the X-XSRF-TOKEN header.

export class ApiError extends Error {
  constructor(status, message, errors = {}) {
    super(message);
    this.status = status;
    this.errors = errors;
  }
}

function csrfToken() {
  const m = document.cookie.match(/(?:^|; )XSRF-TOKEN=([^;]*)/);
  return m ? decodeURIComponent(m[1]) : '';
}

async function request(method, url, { json, form } = {}) {
  const headers = { Accept: 'application/json' };
  let body;
  if (json !== undefined) {
    headers['Content-Type'] = 'application/json';
    body = JSON.stringify(json);
  } else if (form) {
    headers['Content-Type'] = 'application/x-www-form-urlencoded';
    body = new URLSearchParams(form).toString();
  }
  if (method !== 'GET') headers['X-XSRF-TOKEN'] = csrfToken();

  const res = await fetch(url, { method, headers, body, credentials: 'same-origin' });
  let data = null;
  const text = await res.text();
  if (text) {
    try { data = JSON.parse(text); } catch { data = null; }
  }
  if (!res.ok) {
    throw new ApiError(res.status, data?.message || 'Something went wrong. Please try again.', data?.errors || {});
  }
  return data;
}

export const api = {
  get: (url) => request('GET', url),
  post: (url, json) => request('POST', url, { json: json ?? {} }),
  put: (url, json) => request('PUT', url, { json: json ?? {} }),
  del: (url) => request('DELETE', url),
  login: (username, password) => request('POST', '/login', { form: { username, password } }),
  logout: () => request('POST', '/logout'),
};
