import { useState } from "react";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import DataTable from "../components/DataTable";
import { api } from "../api/client";

const ROLES = [
  ["ADMIN", "Administrateur"],
  ["RESPONSABLE_COMMERCIAL", "Responsable commercial"],
  ["AGENT_FACTURATION", "Agent de facturation"],
  ["GESTIONNAIRE_FINANCIER", "Gestionnaire financier"],
];
const VIDE = { username: "", email: "", nom: "", role: "RESPONSABLE_COMMERCIAL", password: "" };

export default function Utilisateurs() {
  const queryClient = useQueryClient();
  const [form, setForm] = useState(VIDE);
  const [editId, setEditId] = useState(null);
  const [ouvert, setOuvert] = useState(false);
  const [erreur, setErreur] = useState("");
  const [message, setMessage] = useState("");

  const { data, isLoading, error } = useQuery({
    queryKey: ["utilisateurs"],
    queryFn: () => api("/api/utilisateurs"),
  });

  function fermer() { setForm(VIDE); setEditId(null); setOuvert(false); }
  const rafraichir = () => queryClient.invalidateQueries({ queryKey: ["utilisateurs"] });

  const enregistrer = useMutation({
    mutationFn: () =>
      editId
        ? api(`/api/utilisateurs/${editId}`, { method: "PUT", body: form })
        : api("/api/utilisateurs", { method: "POST", body: form }),
    onSuccess: (u) => {
      setMessage(editId ? `Compte ${u.username} modifié` : `Compte ${u.username} créé`);
      setErreur(""); fermer(); rafraichir();
    },
    onError: (e) => { setMessage(""); setErreur(e.message); },
  });

  const changerActif = useMutation({
    mutationFn: ({ id, actif }) => api(`/api/utilisateurs/${id}/actif`, { method: "PATCH", body: { actif } }),
    onSuccess: () => { setErreur(""); rafraichir(); },
    onError: (e) => { setMessage(""); setErreur(e.message); },
  });

  function modifier(u) {
    setForm({ username: u.username, email: u.email ?? "", nom: u.nom ?? "", role: u.role, password: "" });
    setEditId(u.id);
    setOuvert(true);
  }

  const champ = (cle) => ({ value: form[cle], onChange: (e) => setForm({ ...form, [cle]: e.target.value }) });

  if (isLoading) return <p>Chargement...</p>;
  if (error) return <p style={{ color: "red" }}>{error.message}</p>;

  const libelleRole = (r) => ROLES.find(([v]) => v === r)?.[1] ?? r;

  const lignes = data.map((u) => ({
    ...u,
    roleLibelle: libelleRole(u.role),
    etat: u.actif ? "Actif" : "Désactivé",
    actions: (
      <>
        <button onClick={() => modifier(u)}>Modifier</button>{" "}
        <button onClick={() => changerActif.mutate({ id: u.id, actif: !u.actif })}>
          {u.actif ? "Désactiver" : "Activer"}
        </button>
      </>
    ),
  }));

  return (
    <>
      <h1>Utilisateurs</h1>
      {erreur && <p style={{ color: "red" }}>{erreur}</p>}
      {message && <p style={{ color: "green" }}>{message}</p>}

      {!ouvert && <button onClick={() => setOuvert(true)} style={{ marginBottom: 20 }}>+ Nouvel utilisateur</button>}

      {ouvert && (
        <div style={{ marginBottom: 25, padding: 15, border: "1px solid #ccc", maxWidth: 420 }}>
          <h3>{editId ? "Modifier le compte" : "Nouveau compte"}</h3>
          <input placeholder="Nom d'utilisateur *" {...champ("username")} disabled={!!editId} /><br /><br />
          <input placeholder="E-mail *" {...champ("email")} style={{ width: 280 }} /><br /><br />
          <input placeholder="Nom complet" {...champ("nom")} style={{ width: 280 }} /><br /><br />
          <select {...champ("role")}>
            {ROLES.map(([v, l]) => <option key={v} value={v}>{l}</option>)}
          </select><br /><br />
          <input type="password" {...champ("password")}
                 placeholder={editId ? "Nouveau mot de passe (facultatif)" : "Mot de passe * (6 caractères min.)"}
                 style={{ width: 280 }} /><br /><br />
          <button onClick={() => enregistrer.mutate()}>{editId ? "Enregistrer" : "Créer le compte"}</button>{" "}
          <button onClick={fermer}>Annuler</button>
        </div>
      )}

      <DataTable
        colonnes={[
          { cle: "username", titre: "Utilisateur" },
          { cle: "nom", titre: "Nom" },
          { cle: "email", titre: "E-mail" },
          { cle: "roleLibelle", titre: "Rôle" },
          { cle: "etat", titre: "État" },
          { cle: "actions", titre: "Actions" },
        ]}
        lignes={lignes}
      />
    </>
  );
}