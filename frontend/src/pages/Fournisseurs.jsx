import { useState } from "react";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import DataTable from "../components/DataTable";
import StatusBadge from "../components/StatusBadge";
import { api } from "../api/client";
import { peutEcrire } from "../roles";

const FORM_INITIAL = {
  nom: "",
  email: "",
  telephone: "",
  adresse: "",
  ice: "",
};

const CHAMPS = [
  { cle: "nom", libelle: "Nom *", max: 150 },
  { cle: "email", libelle: "Email", type: "email", max: 150 },
  { cle: "telephone", libelle: "Téléphone", max: 30 },
  { cle: "adresse", libelle: "Adresse", max: 255 },
  { cle: "ice", libelle: "ICE", max: 20 },
];

const formatDH = (v) =>
  `${Number(v ?? 0).toLocaleString("fr-FR", { minimumFractionDigits: 2, maximumFractionDigits: 2 })} DH`;

export default function Fournisseurs() {
  const queryClient = useQueryClient();
  const ecriture = peutEcrire("fournisseurs");

  // null = formulaire fermé ; sans id = création ; avec id = modification
  const [form, setForm] = useState(null);
  const [fournisseurDetails, setFournisseurDetails] = useState(null);
  const [recherche, setRecherche] = useState("");
  const [message, setMessage] = useState("");
  const [erreur, setErreur] = useState("");

  const { data = [], isLoading, error } = useQuery({
    queryKey: ["fournisseurs"],
    queryFn: () => api("/api/fournisseurs"),
  });

  const { data: depenses = [], isLoading: chargementDepenses } = useQuery({
    queryKey: ["depenses"],
    queryFn: () => api("/api/depenses"),
  });

  function succes(texte) {
    setForm(null);
    setErreur("");
    setMessage(texte);
    queryClient.invalidateQueries({ queryKey: ["fournisseurs"] });
    queryClient.invalidateQueries({ queryKey: ["audit"] });
  }

  function echec(e) {
    setMessage("");
    setErreur(e.message);
  }

  const enregistrer = useMutation({
    mutationFn: (f) =>
      api(f.id ? `/api/fournisseurs/${f.id}` : "/api/fournisseurs", {
        method: f.id ? "PUT" : "POST",
        body: f,
      }),
    onSuccess: (f) => succes(`Fournisseur ${f.code} enregistré`),
    onError: echec,
  });

  const desactiver = useMutation({
    mutationFn: (f) => api(`/api/fournisseurs/${f.id}`, { method: "DELETE" }),
    onSuccess: () => succes("Fournisseur désactivé"),
    onError: echec,
  });

  function ouvrir(f) {
    setErreur("");
    setMessage("");
    setForm(
      f
        ? Object.fromEntries(Object.entries(f).map(([cle, val]) => [cle, val ?? ""]))
        : FORM_INITIAL
    );
  }

  function soumettre(e) {
    e.preventDefault();
    enregistrer.mutate({
      ...form,
      nom: form.nom.trim(),
      email: form.email?.trim() || null,
      telephone: form.telephone?.trim() || null,
      adresse: form.adresse?.trim() || null,
      ice: form.ice?.trim() || null,
    });
  }

  if (isLoading) return <p>Chargement...</p>;
  if (error) return <p style={{ color: "red" }}>{error.message}</p>;

  const q = recherche.trim().toLowerCase();
  const lignes = data
    .filter((f) =>
      [f.code, f.nom, f.adresse, f.ice].some((v) => String(v ?? "").toLowerCase().includes(q))
    )
    .map((f) => ({
      ...f,
      etat: (
        <span
          style={{
            padding: "2px 8px",
            borderRadius: 999,
            fontSize: 12,
            fontWeight: 600,
            background: f.actif ? "#dcfce7" : "#f3f4f6",
            color: f.actif ? "#166534" : "#4b5563",
          }}
        >
          {f.actif ? "Actif" : "Désactivé"}
        </span>
      ),
      actions: (
        <div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>
          <button type="button" onClick={() => setFournisseurDetails(f)}>
            Dépenses
          </button>
          {ecriture && (
            <>
              <button type="button" onClick={() => ouvrir(f)}>
                Modifier
              </button>
              {f.actif ? (
                <button
                  type="button"
                  disabled={desactiver.isPending}
                  onClick={() => {
                    if (window.confirm(`Désactiver le fournisseur "${f.nom}" ?`)) desactiver.mutate(f);
                  }}
                  style={{ color: "#991b1b" }}
                >
                  Désactiver
                </button>
              ) : (
                <button
                  type="button"
                  disabled={enregistrer.isPending}
                  onClick={() => enregistrer.mutate({ ...f, actif: true })}
                >
                  Réactiver
                </button>
              )}
            </>
          )}
        </div>
      ),
    }));

  const depensesFournisseur = fournisseurDetails
    ? depenses.filter((d) => d.fournisseurId === fournisseurDetails.id)
    : [];

  const totalTtcFournisseur = depensesFournisseur
    .filter((d) => d.statut !== "ANNULEE")
    .reduce((s, d) => s + Number(d.montantTtc), 0);

  const lignesDepenses = depensesFournisseur.map((d) => ({
    ...d,
    ttc: formatDH(d.montantTtc),
    etat: <StatusBadge etat={d.statut} />,
  }));

  return (
    <>
      <h1>Fournisseurs</h1>

      <div style={{ display: "flex", gap: 12, marginBottom: 12, flexWrap: "wrap" }}>
        <input
          placeholder="Rechercher (code, nom, adresse, ICE)..."
          value={recherche}
          onChange={(e) => setRecherche(e.target.value)}
          style={{ minWidth: 260 }}
        />
        {ecriture && (
          <button type="button" onClick={() => ouvrir(null)}>
            Nouveau fournisseur
          </button>
        )}
      </div>

      {message && <p style={{ color: "green" }}>{message}</p>}
      {erreur && !form && <p style={{ color: "red" }}>{erreur}</p>}

      <DataTable
        colonnes={[
          { cle: "code", titre: "Code" },
          { cle: "nom", titre: "Nom" },
          { cle: "email", titre: "Email" },
          { cle: "telephone", titre: "Téléphone" },
          { cle: "adresse", titre: "Adresse" },
          { cle: "ice", titre: "ICE" },
          { cle: "etat", titre: "État" },
          { cle: "actions", titre: "Actions" },
        ]}
        lignes={lignes}
      />

      {form && (
        <div
          style={{
            position: "fixed",
            inset: 0,
            background: "rgba(15, 23, 42, 0.45)",
            display: "flex",
            alignItems: "center",
            justifyContent: "center",
            padding: 16,
            zIndex: 1000,
          }}
        >
          <form
            onSubmit={soumettre}
            style={{
              width: "100%",
              maxWidth: 440,
              maxHeight: "90vh",
              overflowY: "auto",
              padding: 20,
              borderRadius: 10,
              background: "#fff",
              display: "flex",
              flexDirection: "column",
              gap: 10,
            }}
          >
            <h3 style={{ margin: 0 }}>
              {form.id ? `Modifier ${form.code}` : "Nouveau fournisseur"}
            </h3>
            {CHAMPS.map((c) => (
              <label key={c.cle} style={{ display: "flex", flexDirection: "column", gap: 4 }}>
                {c.libelle}
                <input
                  type={c.type ?? "text"}
                  maxLength={c.max}
                  required={c.cle === "nom"}
                  value={form[c.cle]}
                  onChange={(e) => setForm({ ...form, [c.cle]: e.target.value })}
                />
              </label>
            ))}
            {erreur && <p style={{ color: "red", margin: 0 }}>{erreur}</p>}
            <div style={{ display: "flex", justifyContent: "flex-end", gap: 8 }}>
              <button type="button" onClick={() => setForm(null)}>
                Annuler
              </button>
              <button type="submit" disabled={enregistrer.isPending}>
                {enregistrer.isPending ? "Enregistrement..." : "Enregistrer"}
              </button>
            </div>
          </form>
        </div>
      )}

      {fournisseurDetails && (
        <div
          onClick={() => setFournisseurDetails(null)}
          style={{
            position: "fixed",
            inset: 0,
            background: "rgba(15, 23, 42, 0.45)",
            display: "flex",
            alignItems: "center",
            justifyContent: "center",
            padding: 16,
            zIndex: 1000,
          }}
        >
          <div
            onClick={(e) => e.stopPropagation()}
            style={{
              width: "100%",
              maxWidth: 720,
              maxHeight: "85vh",
              overflowY: "auto",
              padding: 20,
              borderRadius: 10,
              background: "#fff",
              display: "flex",
              flexDirection: "column",
              gap: 12,
            }}
          >
            <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
              <h3 style={{ margin: 0 }}>
                Dépenses — {fournisseurDetails.code} ({fournisseurDetails.nom})
              </h3>
              <button type="button" onClick={() => setFournisseurDetails(null)}>
                Fermer
              </button>
            </div>

            <div style={{ display: "flex", gap: 16, fontSize: 14 }}>
              <span>
                Nombre : <strong>{depensesFournisseur.length}</strong>
              </span>
              <span>
                Total TTC (hors annulées) : <strong>{formatDH(totalTtcFournisseur)}</strong>
              </span>
            </div>

            {chargementDepenses ? (
              <p>Chargement des dépenses...</p>
            ) : (
              <DataTable
                colonnes={[
                  { cle: "numero", titre: "Numéro" },
                  { cle: "dateDepense", titre: "Date" },
                  { cle: "categorie", titre: "Catégorie" },
                  { cle: "ttc", titre: "TTC" },
                  { cle: "etat", titre: "Statut" },
                ]}
                lignes={lignesDepenses}
              />
            )}
          </div>
        </div>
      )}
    </>
  );
}