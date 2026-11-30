const BASE = "http://localhost:7070";

export async function api(path, options = {}) {
  const token = localStorage.getItem("token");
  const res = await fetch(BASE + path, {
    headers: {
      "Content-Type": "application/json",
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
    ...options,
    body: options.body ? JSON.stringify(options.body) : undefined,
  });
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw new Error(err.erreur || `Erreur ${res.status}`);
  }
  return res.status === 204 ? null : res.json();
}