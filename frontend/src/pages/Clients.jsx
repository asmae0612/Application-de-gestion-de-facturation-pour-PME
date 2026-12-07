import { useState } from "react";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import DataTable from "../components/DataTable";
import { api } from "../api/client";
import { peutEcrire } from "../roles";

const VIDE = {
  type: "PARTICULIER", nom: "", email: "", telephone: "",
  adresse: "", ice: "", delaiPaiement: 30, remise: 0, plafondEncours: "",
};

export default function Clients() {
  const queryClient = useQueryClient();
  const ecriture = peutEcrire("clients");
  const [form, setForm] = useState(VIDE);
  const [editId, setEditId] = useState(null);
  const [ouvert, setOuvert] = useState(false);
  const [erreur, setErreur] = useState("");
  const [message, setMessage] = useState("");

  const { data, isLoading, error } = useQuery({
    queryKey: ["clients"],
    queryFn: () => api("/api/clients"),
  });

  function fermer() {
    setForm(VIDE);
    setEditId(null);
    setOuvert(false);
  }

  const enregistrer = useMutation({
    mutationFn: () => {
      const body = {
        ...form,
        delaiPaiement: Number(form.delaiPaiement),
        remise: Number(form.remise),
        plafondEncours: form.plafondEncours === "" ? null : Number(form.plafondEncours),
      };
      return editId
        ? api(`/api/clients/${editId}`, { method: "PUT", body })
        : api("/api/clients", { method: "POST", body });
    },
    onSuccess: (c) => {
      setMessage(editId ? `Client ${c.code} modifié` : `Client ${c.code} créé`);
      setErreur("");
      fermer();
      queryClient.invalidateQueries({ queryKey: ["clients"] });
    },
    onError: (e) => { setMessage(""); setErreur(e.message); },
  });

  const desactiver = useMutation({
    mutationFn: (id) => api(`/api/clients/${id}`, { method: "DELETE" }),
    onSuccess: () => {
      setMessage("Client désactivé");
      setErreur("");
      queryClient.invalidateQueries({ queryKey: ["clients"] });
    },
    onError: (e) => { setMessage(""); setErreur(e.message); },
  });

  function modifier(c) {
    setForm({
      type: c.type ?? "PARTICULIER",
      nom: c.nom ?? "",
      email: c.email ?? "",
      telephone: c.telephone ?? "",
      adresse: c.adresse ?? "",
      ice: c.ice ?? "",
      delaiPaiement: c.delaiPaiement ?? 30,
      remise: c.remise ?? 0,
      plafondEncours: c.plafondEncours ?? "",
    });
    setEditId(c.id);
    setOuvert(true);
  }

  const champ = (cle) => ({
    value: form[cle],
    onChange: (e) => setForm({ ...form, [cle]: e.target.value }),
  });

  if (isLoading) return <p>Chargement...</p>;
  if (error) return <p style={{ color: "red" }}>{error.message}</p>;

  const lignes = data.map((c) => ({
    ...c,
    etat: c.actif ? "Actif" : "Désactivé",
    actions: ecriture ? (
      <>
        <button onClick={() => modifier(c)}>Modifier</button>{" "}
        {c.actif && (
          <button onClick={() => desactiver.mutate(c.id)}>Désactiver</button>
        )}
      </>
    ) : null,
  }));

  return (
    <>
      <h1>Clients</h1>
      {erreur && <p style={{ color: "red" }}>{erreur}</p>}
      {message && <p style={{ color: "green" }}>{message}</p>}

      {ecriture && !ouvert && (
        <button onClick={() => setOuvert(true)} style={{ marginBottom: 20 }}>
          + Nouveau client
        </button>
      )}

      {ecriture && ouvert && (
        <div style={{ marginBottom: 25, padding: 15, border: "1px solid #ccc", maxWidth: 520 }}>
          <h3>{editId ? "Modifier le client" : "Nouveau client"}</h3>

          <label>Type </label>
          <select {...champ("type")}>
            <option value="PARTICULIER">Particulier</option>
            <option value="PROFESSIONNEL">Professionnel</option>
          </select>
          <br /><br />

          <input placeholder={form.type === "PROFESSIONNEL" ? "Nom de la société *" : "Nom complet *"}
                 {...champ("nom")} style={{ width: 300 }} /><br /><br />
          <input placeholder="E-mail" {...champ("email")} style={{ width: 300 }} /><br /><br />
          <input placeholder="Téléphone" {...champ("telephone")} style={{ width: 300 }} /><br /><br />
          <input placeholder="Adresse" {...champ("adresse")} style={{ width: 300 }} /><br /><br />

          {form.type === "PROFESSIONNEL" && (
            <>
              <input placeholder="ICE" {...champ("ice")} style={{ width: 300 }} /><br /><br />
            </>
          )}

          Délai de paiement :{" "}
          <input type="number" min="0" {...champ("delaiPaiement")} style={{ width: 60 }} /> jours<br /><br />
          Remise :{" "}
          <input type="number" min="0" max="100" {...champ("remise")} style={{ width: 60 }} /> %<br /><br />
          Plafond d'encours :{" "}
          <input type="number" min="0" {...champ("plafondEncours")} style={{ width: 100 }} /> DH<br /><br />

          <button onClick={() => enregistrer.mutate()} disabled={!form.nom.trim()}>
            {editId ? "Enregistrer" : "Créer le client"}
          </button>{" "}
          <button onClick={fermer}>Annuler</button>
        </div>
      )}

      <DataTable
        colonnes={[
          { cle: "code", titre: "Code" },
          { cle: "nom", titre: "Nom" },
          { cle: "type", titre: "Type" },
          { cle: "email", titre: "E-mail" },
          { cle: "telephone", titre: "Téléphone" },
          { cle: "delaiPaiement", titre: "Délai (j)" },
          { cle: "etat", titre: "État" },
          ...(ecriture ? [{ cle: "actions", titre: "Actions" }] : []),
        ]}
        lignes={lignes}
      />
    </>
  );
}