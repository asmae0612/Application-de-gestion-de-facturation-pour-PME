import { useState } from "react";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import DataTable from "../components/DataTable";
import StatusBadge from "../components/StatusBadge";
import { api } from "../api/client";
import { peutEcrire } from "../roles";

const formVide = () => ({
  categorie: "",
  dateDepense: new Date().toLocaleDateString("en-CA"), // AAAA-MM-JJ, heure locale
  montantHt: "",
  montantTva: "",
  statut: "EN_ATTENTE",
  fournisseurId: "",
  factureId: "",
  description: "",
});

const formatDH = (v) =>
  `${Number(v ?? 0).toLocaleString("fr-FR", { minimumFractionDigits: 2, maximumFractionDigits: 2 })} DH`;

export default function Depenses() {
  const queryClient = useQueryClient();
  const ecriture = peutEcrire("depenses");

  const [form, setForm] = useState(formVide);
  const [editionId, setEditionId] = useState(null);
  const [filtreStatut, setFiltreStatut] = useState("");
  const [erreur, setErreur] = useState("");

  const { data = [], isLoading, error } = useQuery({
    queryKey: ["depenses"],
    queryFn: () => api("/api/depenses"),
  });
  const { data: fournisseurs = [] } = useQuery({
    queryKey: ["fournisseurs"],
    queryFn: () => api("/api/fournisseurs"),
  });
  const { data: factures = [] } = useQuery({
    queryKey: ["factures"],
    queryFn: () => api("/api/factures"),
  });

  function reinitialiser() {
    setForm(formVide());
    setEditionId(null);
    setErreur("");
  }

  function rafraichir() {
    queryClient.invalidateQueries({ queryKey: ["depenses"] });
  }

  const enregistrer = useMutation({
    mutationFn: () =>
      api(editionId ? `/api/depenses/${editionId}` : "/api/depenses", {
        method: editionId ? "PUT" : "POST",
        body: {
          ...form,
          categorie: form.categorie.trim(),
          montantHt: Number(form.montantHt),
          montantTva: Number(form.montantTva || 0),
          fournisseurId: form.fournisseurId ? Number(form.fournisseurId) : null,
          factureId: form.factureId ? Number(form.factureId) : null,
        },
      }),
    onSuccess: () => {
      reinitialiser();
      rafraichir();
    },
    onError: (e) => setErreur(e.message),
  });

  const annuler = useMutation({
    mutationFn: (id) => api(`/api/depenses/${id}`, { method: "DELETE" }),
    onSuccess: () => {
      reinitialiser();
      rafraichir();
    },
    onError: (e) => setErreur(e.message),
  });

  function modifier(d) {
    setEditionId(d.id);
    setErreur("");
    setForm({
      categorie: d.categorie ?? "",
      dateDepense: d.dateDepense,
      montantHt: d.montantHt,
      montantTva: d.montantTva,
      statut: d.statut,
      fournisseurId: d.fournisseurId ?? "",
      factureId: d.factureId ?? "",
      description: d.description ?? "",
    });
  }

  const champ = (nom) => ({
    value: form[nom],
    onChange: (e) => setForm({ ...form, [nom]: e.target.value }),
  });

  if (isLoading) return <p>Chargement...</p>;
  if (error) return <p style={{ color: "red" }}>{error.message}</p>;

  const visibles = data.filter((d) => !filtreStatut || d.statut === filtreStatut);
  const total = visibles
    .filter((d) => d.statut !== "ANNULEE")
    .reduce((s, d) => s + Number(d.montantTtc), 0);

  const lignes = visibles.map((d) => ({
    ...d,
    fournisseurNom: fournisseurs.find((f) => f.id === d.fournisseurId)?.nom ?? "—",
    ht: formatDH(d.montantHt),
    tva: formatDH(d.montantTva),
    ttc: formatDH(d.montantTtc),
    etat: <StatusBadge etat={d.statut} />,
    actions: ecriture && d.statut !== "ANNULEE" && (
      <div style={{ display: "flex", gap: 6 }}>
        <button type="button" onClick={() => modifier(d)}>Modifier</button>
        <button
          type="button"
          style={{ color: "#991b1b" }}
          disabled={annuler.isPending}
          onClick={() => {
            if (window.confirm(`Annuler la dépense ${d.numero} ?`)) annuler.mutate(d.id);
          }}
        >
          Annuler
        </button>
      </div>
    ),
  }));

  return (
    <>
      <h1>Dépenses</h1>

      {ecriture && (
        <form
          onSubmit={(e) => {
            e.preventDefault();
            enregistrer.mutate();
          }}
          style={{ marginBottom: 18, padding: 14, border: "1px solid #e5e7eb", borderRadius: 8 }}
        >
          <h3 style={{ marginTop: 0 }}>{editionId ? "Modifier la dépense" : "Nouvelle dépense"}</h3>
          <div style={{ display: "flex", gap: 10, flexWrap: "wrap" }}>
            <input placeholder="Catégorie *" required {...champ("categorie")} />
            <input type="date" required {...champ("dateDepense")} />
            <input type="number" min="0.01" step="0.01" placeholder="Montant HT *" required {...champ("montantHt")} />
            <input type="number" min="0" step="0.01" placeholder="Montant TVA" {...champ("montantTva")} />
            <select {...champ("statut")}>
              <option value="EN_ATTENTE">En attente</option>
              <option value="PAYEE">Payée</option>
            </select>
            <select {...champ("fournisseurId")}>
              <option value="">-- Fournisseur --</option>
              {fournisseurs
                .filter((f) => f.actif || f.id === form.fournisseurId)
                .map((f) => (
                  <option key={f.id} value={f.id}>{f.nom}</option>
                ))}
            </select>
            <select {...champ("factureId")}>
              <option value="">-- Facture liée --</option>
              {factures.map((f) => (
                <option key={f.id} value={f.id}>{f.numero ?? `#${f.id}`}</option>
              ))}
            </select>
            <input placeholder="Description" style={{ width: 240 }} {...champ("description")} />
            <button type="submit" disabled={enregistrer.isPending}>
              {editionId ? "Enregistrer" : "Ajouter"}
            </button>
            {editionId && <button type="button" onClick={reinitialiser}>Fermer</button>}
          </div>
          {erreur && <p style={{ color: "red", marginBottom: 0 }}>{erreur}</p>}
        </form>
      )}

      <div style={{ display: "flex", gap: 12, marginBottom: 12, alignItems: "center" }}>
        <select value={filtreStatut} onChange={(e) => setFiltreStatut(e.target.value)}>
          <option value="">Tous les statuts</option>
          <option value="EN_ATTENTE">En attente</option>
          <option value="PAYEE">Payée</option>
          <option value="ANNULEE">Annulée</option>
        </select>
        <strong>Total TTC (hors annulées) : {formatDH(total)}</strong>
      </div>

      <DataTable
        colonnes={[
          { cle: "numero", titre: "Numéro" },
          { cle: "dateDepense", titre: "Date" },
          { cle: "categorie", titre: "Catégorie" },
          { cle: "fournisseurNom", titre: "Fournisseur" },
          { cle: "ht", titre: "HT" },
          { cle: "tva", titre: "TVA" },
          { cle: "ttc", titre: "TTC" },
          { cle: "etat", titre: "Statut" },
          { cle: "actions", titre: "Actions" },
        ]}
        lignes={lignes}
      />
    </>
  );
}
