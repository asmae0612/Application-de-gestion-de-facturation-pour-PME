import { useEffect, useState } from "react";
import { api } from "../api/client";

export default function AuditPage() {
  const [logs, setLogs] = useState([]);
  const [utilisateurId, setUtilisateurId] = useState("");
  const [entite, setEntite] = useState("");
  const [du, setDu] = useState("");
  const [au, setAu] = useState("");
  const [loading, setLoading] = useState(false);
  const [erreur, setErreur] = useState("");
  const [majLe, setMajLe] = useState("");

  async function chargerLogs(filtres = { utilisateurId, entite, du, au }) {
    setLoading(true);
    setErreur("");

    try {
      const params = new URLSearchParams();
      if (filtres.utilisateurId?.trim()) params.set("utilisateurId", filtres.utilisateurId.trim());
      if (filtres.entite?.trim()) params.set("entite", filtres.entite.trim());
      if (filtres.du) params.set("du", filtres.du);
      if (filtres.au) params.set("au", filtres.au);
      params.set("_ts", String(Date.now()));

      const qs = params.toString();
      const data = await api(qs ? `/api/audit?${qs}` : "/api/audit");
      setLogs(Array.isArray(data) ? data : data?.items ?? []);
      setMajLe(new Date().toLocaleTimeString());
    } catch (e) {
      setLogs([]);
      setErreur(e?.message || "Impossible de charger le journal d'audit");
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    chargerLogs({ utilisateurId: "", entite: "", du: "", au: "" });

    const onFocus = () => chargerLogs();
    window.addEventListener("focus", onFocus);
    return () => window.removeEventListener("focus", onFocus);
  }, []);

  function onFiltrer(e) {
    e.preventDefault();
    chargerLogs({ utilisateurId, entite, du, au });
  }

  function onReinitialiser() {
    const vide = { utilisateurId: "", entite: "", du: "", au: "" };
    setUtilisateurId("");
    setEntite("");
    setDu("");
    setAu("");
    chargerLogs(vide);
  }

  return (
    <div>
      <h1>Journal d&apos;audit</h1>

      <form onSubmit={onFiltrer} style={{ display: "flex", gap: 8, flexWrap: "wrap", marginBottom: 16 }}>
        <input
          type="number"
          placeholder="ID utilisateur"
          value={utilisateurId}
          onChange={(e) => setUtilisateurId(e.target.value)}
        />
        <input
          type="text"
          placeholder="Entité (ex: UTILISATEUR, CLIENT)"
          value={entite}
          onChange={(e) => setEntite(e.target.value)}
        />
        <input type="date" value={du} onChange={(e) => setDu(e.target.value)} />
        <input type="date" value={au} onChange={(e) => setAu(e.target.value)} />
        <button type="submit" disabled={loading}>Filtrer</button>
        <button type="button" onClick={() => chargerLogs()} disabled={loading}>Actualiser</button>
        <button type="button" onClick={onReinitialiser} disabled={loading}>Réinitialiser</button>
      </form>

      {majLe && <p style={{ fontSize: 12, color: "#666" }}>Dernière mise à jour : {majLe}</p>}
      {loading && <p>Chargement...</p>}
      {erreur && <p style={{ color: "crimson" }}>{erreur}</p>}

      <table border="1" cellPadding="6" cellSpacing="0" width="100%">
        <thead>
          <tr>
            <th>Date</th>
            <th>Utilisateur</th>
            <th>Action</th>
            <th>Entité</th>
            <th>ID entité</th>
            <th>Détails</th>
          </tr>
        </thead>
        <tbody>
          {logs.length === 0 ? (
            <tr>
              <td colSpan="6">Aucune trace trouvée</td>
            </tr>
          ) : (
            logs.map((row, i) => (
              <tr key={row.id ?? i}>
                <td>{row.dateCreation ?? row.createdAt ?? row.created_at ?? "-"}</td>
                <td>{row.utilisateurId ?? row.utilisateur_id ?? row.utilisateur ?? "-"}</td>
                <td>{row.action ?? "-"}</td>
                <td>{row.entite ?? "-"}</td>
                <td>{row.entiteId ?? row.entite_id ?? "-"}</td>
                <td>
                  <code>
                    {typeof row.details === "string" ? row.details : JSON.stringify(row.details ?? "")}
                  </code>
                </td>
              </tr>
            ))
          )}
        </tbody>
      </table>
    </div>
  );
}