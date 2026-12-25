import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { api } from "../api/client";

const cardStyle = {
  maxWidth: 380,
  margin: "80px auto",
  padding: 28,
  borderRadius: 12,
  border: "1px solid #e2e8f0",
  background: "#fff",
  boxShadow: "0 10px 25px rgba(15, 23, 42, 0.08)",
  fontFamily: "system-ui, -apple-system, sans-serif",
};

const fieldStyle = {
  display: "flex",
  flexDirection: "column",
  gap: 6,
  marginBottom: 14,
  fontSize: 14,
  fontWeight: 500,
  color: "#1e293b",
};

const inputStyle = {
  width: "100%",
  boxSizing: "border-box",
  padding: "10px 12px",
  borderRadius: 8,
  border: "1px solid #cbd5e1",
  fontSize: 14,
  outline: "none",
};

export default function Login() {
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [afficherMdp, setAfficherMdp] = useState(false);
  const [chargement, setChargement] = useState(false);
  const [erreur, setErreur] = useState("");
  const navigate = useNavigate();

  async function connecter(e) {
    e.preventDefault();
    if (!username.trim() || !password) return;

    setErreur("");
    setChargement(true);
    try {
      const data = await api("/api/auth/login", {
        method: "POST",
        body: { username: username.trim(), password },
      });
      localStorage.setItem("token", data.token);
      const moi = await api("/api/auth/me");
      localStorage.setItem("role", moi.role);
      localStorage.setItem("nom", moi.nom || moi.username);
      navigate("/");
    } catch (err) {
      setErreur(err?.message || "Identifiants invalides");
    } finally {
      setChargement(false);
    }
  }

  return (
    <div style={{ minHeight: "100vh", background: "#f8fafc", padding: 16 }}>
      <form style={cardStyle} onSubmit={connecter}>
        <div style={{ marginBottom: 20 }}>
          <div style={{ fontSize: 12, fontWeight: 700, color: "#0f172a", textTransform: "uppercase", letterSpacing: 0.6 }}>
            Facturation PME
          </div>
          <h1 style={{ margin: "6px 0 4px", fontSize: 24 }}>Connexion</h1>
          <p style={{ margin: 0, fontSize: 13, color: "#64748b" }}>
            Connectez-vous pour accéder à votre espace.
          </p>
        </div>

        <label style={fieldStyle}>
          Utilisateur
          <input
            type="text"
            autoComplete="username"
            placeholder="Ex. admin"
            value={username}
            required
            disabled={chargement}
            style={inputStyle}
            onChange={(e) => {
              setUsername(e.target.value);
              if (erreur) setErreur("");
            }}
          />
        </label>

        <label style={fieldStyle}>
          Mot de passe
          <div style={{ position: "relative", display: "flex", alignItems: "center" }}>
            <input
              type={afficherMdp ? "text" : "password"}
              autoComplete="current-password"
              placeholder="••••••••"
              value={password}
              required
              disabled={chargement}
              style={{ ...inputStyle, paddingRight: 64 }}
              onChange={(e) => {
                setPassword(e.target.value);
                if (erreur) setErreur("");
              }}
            />
            <button
              type="button"
              disabled={chargement}
              onClick={() => setAfficherMdp((v) => !v)}
              style={{
                position: "absolute",
                right: 8,
                background: "transparent",
                border: "none",
                color: "#475569",
                fontSize: 12,
                fontWeight: 600,
                cursor: "pointer",
              }}
            >
              {afficherMdp ? "Masquer" : "Afficher"}
            </button>
          </div>
        </label>

        {erreur && (
          <div
            role="alert"
            style={{
              marginBottom: 14,
              padding: "9px 12px",
              borderRadius: 8,
              background: "#fef2f2",
              border: "1px solid #fecaca",
              color: "#b91c1c",
              fontSize: 13,
            }}
          >
            {erreur}
          </div>
        )}

        <button
          type="submit"
          disabled={chargement || !username.trim() || !password}
          style={{
            width: "100%",
            padding: "10px 14px",
            borderRadius: 8,
            border: "none",
            background: chargement ? "#64748b" : "#0f172a",
            color: "#fff",
            fontSize: 14,
            fontWeight: 600,
            cursor: chargement ? "not-allowed" : "pointer",
          }}
        >
          {chargement ? "Connexion en cours..." : "Se connecter"}
        </button>
      </form>
    </div>
  );
}