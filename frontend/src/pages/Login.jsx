import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { api } from "../api/client";

export default function Login() {
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [erreur, setErreur] = useState("");
  const navigate = useNavigate();

  async function connecter() {
    try {
      const data = await api("/api/auth/login", {
        method: "POST",
        body: { username, password },
      });
      localStorage.setItem("token", data.token);
      const moi = await api("/api/auth/me");
      localStorage.setItem("role", moi.role);
      localStorage.setItem("nom", moi.nom || moi.username);
      navigate("/");
    } catch (e) {
      setErreur(e.message);
    }
  }

  return (
    <div style={{ maxWidth: 320, margin: "100px auto" }}>
      <h1>Connexion</h1>
      <input placeholder="Utilisateur" value={username}
             onChange={(e) => setUsername(e.target.value)} />
      <br />
      <input type="password" placeholder="Mot de passe" value={password}
             onChange={(e) => setPassword(e.target.value)} />
      <br />
      <button onClick={connecter}>Se connecter</button>
      {erreur && <p style={{ color: "red" }}>{erreur}</p>}
    </div>
  );
}