import { useEffect, useState } from "react";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import DataTable from "../components/DataTable";
import { api } from "../api/client";

const FORM_INITIAL = {
  nom: "",
  description: "",
  type: "PRODUIT",
  actif: true,
};

export default function Categories() {
  const queryClient = useQueryClient();

  const [form, setForm] = useState(FORM_INITIAL);
  const [edition, setEdition] = useState(null);
  const [filtreType, setFiltreType] = useState("");
  const [activesSeulement, setActivesSeulement] = useState(false);
  const [categorieSelectionneeId, setCategorieSelectionneeId] = useState(null);
  const [message, setMessage] = useState("");
  const [erreur, setErreur] = useState("");

  const { data = [], isLoading, error } = useQuery({
    queryKey: ["categories", filtreType, activesSeulement],
    queryFn: () => {
      const params = new URLSearchParams();
      if (filtreType) params.set("type", filtreType);
      if (activesSeulement) params.set("actives", "true");
      const qs = params.toString();
      return api(qs ? `/api/categories?${qs}` : "/api/categories");
    },
  });

  const { data: produits = [] } = useQuery({
    queryKey: ["produits"],
    queryFn: () => api("/api/produits"),
  });

  const { data: services = [] } = useQuery({
    queryKey: ["services"],
    queryFn: () => api("/api/services"),
  });

  useEffect(() => {
    if (!edition && categorieSelectionneeId === null) return;
    function onKeyDown(e) {
      if (e.key !== "Escape") return;
      setEdition(null);
      setCategorieSelectionneeId(null);
    }
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, [edition, categorieSelectionneeId]);

  function rafraichir() {
    queryClient.invalidateQueries({ queryKey: ["categories"] });
    queryClient.invalidateQueries({ queryKey: ["produits"] });
  }

  const creer = useMutation({
    mutationFn: () =>
      api("/api/categories", {
        method: "POST",
        body: {
          nom: form.nom.trim(),
          description: form.description.trim() || null,
          type: form.type,
          actif: Boolean(form.actif),
        },
      }),
    onSuccess: (res) => {
      setForm(FORM_INITIAL);
      setErreur("");
      setMessage(`Catégorie ${res?.nom ?? ""} ajoutée`);
      rafraichir();
    },
    onError: (e) => setErreur(e.message),
  });

  const modifier = useMutation({
    mutationFn: (payload) =>
      api(`/api/categories/${payload.id}`, {
        method: "PUT",
        body: {
          nom: payload.nom.trim(),
          description: payload.description?.trim() || null,
          type: payload.type,
          actif: Boolean(payload.actif),
        },
      }),
    onSuccess: (res) => {
      setEdition(null);
      setErreur("");
      setMessage(`Catégorie ${res?.nom ?? ""} mise à jour`);
      rafraichir();
    },
    onError: (e) => setErreur(e.message),
  });

  const basculerActif = useMutation({
    mutationFn: (cat) =>
      api(`/api/categories/${cat.id}`, {
        method: "PUT",
        body: {
          nom: cat.nom,
          description: cat.description ?? null,
          type: cat.type,
          actif: !cat.actif,
        },
      }),
    onSuccess: () => {
      setErreur("");
      setMessage("Statut de catégorie mis à jour");
      rafraichir();
    },
    onError: (e) => setErreur(e.message),
  });

  if (isLoading) return <p>Chargement des catégories...</p>;
  if (error) return <p style={{ color: "red" }}>{error.message}</p>;

  const lignes = data.map((c) => {
    const estService = c.type === "SERVICE";
    const nbElements = (estService ? services : produits).filter((x) => x.categorieId === c.id).length;

    return {
      ...c,
      descriptionFmt: c.description || "—",
      etat: (
        <span
          style={{
            padding: "2px 8px",
            borderRadius: 999,
            fontSize: 12,
            fontWeight: 600,
            background: c.actif ? "#dcfce7" : "#f3f4f6",
            color: c.actif ? "#166534" : "#4b5563",
          }}
        >
          {c.actif ? "Actif" : "Désactivé"}
        </span>
      ),
      actions: (
        <div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>
          <button
            type="button"
            onClick={() =>
              setCategorieSelectionneeId((prev) => (prev === c.id ? null : c.id))
            }
          >
            {estService ? "Services" : "Produits"} ({nbElements})
          </button>
          <button
            type="button"
            onClick={() => {
              setErreur("");
              setMessage("");
              setEdition({
                ...c,
                type: c.type === "SERVICE" ? "SERVICE" : "PRODUIT",
                description: c.description ?? "",
              });
            }}
          >
            Modifier
          </button>
          <button
            type="button"
            onClick={() => basculerActif.mutate(c)}
            disabled={basculerActif.isPending}
          >
            {c.actif ? "Désactiver" : "Activer"}
          </button>
        </div>
      ),
    };
  });

  return (
    <>
      <h1>Catégories</h1>

      <div
        style={{
          marginBottom: 18,
          padding: 14,
          border: "1px solid #e5e7eb",
          borderRadius: 8,
        }}
      >
        <h3 style={{ marginTop: 0 }}>Nouvelle catégorie</h3>
        <div style={{ display: "flex", gap: 10, flexWrap: "wrap", alignItems: "flex-end" }}>
          <label style={{ display: "flex", flexDirection: "column", gap: 4, fontSize: 12 }}>
            Nom
            <input
              placeholder="Ex. Informatique"
              value={form.nom}
              onChange={(e) => setForm({ ...form, nom: e.target.value })}
            />
          </label>
          <label style={{ display: "flex", flexDirection: "column", gap: 4, fontSize: 12 }}>
            Type
            <select value={form.type} onChange={(e) => setForm({ ...form, type: e.target.value })}>
              <option value="PRODUIT">PRODUIT</option>
              <option value="SERVICE">SERVICE</option>
            </select>
          </label>
          <label style={{ display: "flex", flexDirection: "column", gap: 4, fontSize: 12 }}>
            Description
            <input
              placeholder="Optionnel"
              value={form.description}
              onChange={(e) => setForm({ ...form, description: e.target.value })}
              style={{ minWidth: 220 }}
            />
          </label>
          <button
            type="button"
            onClick={() => creer.mutate()}
            disabled={!form.nom.trim() || creer.isPending}
          >
            {creer.isPending ? "Ajout..." : "Ajouter"}
          </button>
        </div>

        {erreur && <p style={{ color: "red", marginBottom: 0 }}>{erreur}</p>}
        {message && <p style={{ color: "green", marginBottom: 0 }}>{message}</p>}
      </div>

      <div style={{ display: "flex", gap: 12, flexWrap: "wrap", alignItems: "center", marginBottom: 12 }}>
        <select value={filtreType} onChange={(e) => setFiltreType(e.target.value)}>
          <option value="">Tous les types</option>
          <option value="PRODUIT">PRODUIT</option>
          <option value="SERVICE">SERVICE</option>
        </select>

        <label style={{ display: "flex", gap: 6, alignItems: "center", fontSize: 14 }}>
          <input
            type="checkbox"
            checked={activesSeulement}
            onChange={(e) => setActivesSeulement(e.target.checked)}
          />
          Actives uniquement
        </label>

        <span style={{ fontSize: 13, color: "#6b7280" }}>{lignes.length} catégorie(s)</span>
      </div>

      <DataTable
        colonnes={[
          { cle: "nom", titre: "Nom" },
          { cle: "type", titre: "Type" },
          { cle: "descriptionFmt", titre: "Description" },
          { cle: "etat", titre: "État" },
          { cle: "actions", titre: "Actions" },
        ]}
        lignes={lignes}
      />

      {categorieSelectionneeId !== null && (() => {
        const cat = data.find((c) => c.id === categorieSelectionneeId);
        const estService = cat?.type === "SERVICE";
        const elements = (estService ? services : produits).filter((x) => x.categorieId === categorieSelectionneeId);

        return (
          <div
            onClick={() => setCategorieSelectionneeId(null)}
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
              overflow: "auto",
              padding: 20,
              border: "1px solid #cbd5e1",
              borderRadius: 10,
              background: "#fff",
            }}
          >
            <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: 10 }}>
              <h3 style={{ margin: 0 }}>
                {estService ? "Services" : "Produits"} de la catégorie : {cat?.nom ?? `#${categorieSelectionneeId}`}
              </h3>
              <button type="button" onClick={() => setCategorieSelectionneeId(null)}>
                Fermer
              </button>
            </div>

            {elements.length === 0 ? (
              <p style={{ marginBottom: 0, color: "#6b7280" }}>
                Aucun {estService ? "service" : "produit"} rattaché à cette catégorie.
              </p>
            ) : (
              <DataTable
                colonnes={
                  estService
                    ? [
                        { cle: "code", titre: "Code" },
                        { cle: "designation", titre: "Désignation" },
                        { cle: "tarif", titre: "Tarif HT" },
                      ]
                    : [
                        { cle: "code", titre: "Code" },
                        { cle: "nom", titre: "Nom" },
                        { cle: "prixVente", titre: "Prix HT" },
                        { cle: "tauxTva", titre: "TVA (%)" },
                        { cle: "quantiteStock", titre: "Stock" },
                      ]
                }
                lignes={elements}
              />
            )}
          </div>
          </div>
        );
      })()}

      {edition && (
        <div
          onClick={() => setEdition(null)}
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
              maxWidth: 460,
              padding: 20,
              border: "1px solid #cbd5e1",
              borderRadius: 10,
              background: "#fff",
            }}
          >
            <h3 style={{ marginTop: 0 }}>Modifier la catégorie</h3>

            <div style={{ display: "flex", flexDirection: "column", gap: 10 }}>
              <label style={{ display: "flex", flexDirection: "column", gap: 4, fontSize: 13 }}>
                Nom
                <input
                  value={edition.nom}
                  onChange={(e) => setEdition({ ...edition, nom: e.target.value })}
                />
              </label>
              <label style={{ display: "flex", flexDirection: "column", gap: 4, fontSize: 13 }}>
                Type
                <select
                  value={edition.type}
                  onChange={(e) => setEdition({ ...edition, type: e.target.value })}
                >
                  <option value="PRODUIT">PRODUIT</option>
                  <option value="SERVICE">SERVICE</option>
                </select>
              </label>
              <label style={{ display: "flex", flexDirection: "column", gap: 4, fontSize: 13 }}>
                Description
                <input
                  value={edition.description}
                  onChange={(e) => setEdition({ ...edition, description: e.target.value })}
                />
              </label>
              <label style={{ display: "flex", gap: 6, alignItems: "center", fontSize: 13 }}>
                <input
                  type="checkbox"
                  checked={Boolean(edition.actif)}
                  onChange={(e) => setEdition({ ...edition, actif: e.target.checked })}
                />
                Catégorie active
              </label>
            </div>

            <div style={{ display: "flex", justifyContent: "flex-end", gap: 8, marginTop: 16 }}>
              <button type="button" onClick={() => setEdition(null)}>
                Annuler
              </button>
              <button
                type="button"
                onClick={() => modifier.mutate(edition)}
                disabled={!edition.nom.trim() || modifier.isPending}
              >
                {modifier.isPending ? "Enregistrement..." : "Enregistrer"}
              </button>
            </div>
          </div>
        </div>
      )}
    </>
  );
}