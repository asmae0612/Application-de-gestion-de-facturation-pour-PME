import { useEffect, useMemo, useState } from "react";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import DataTable from "../components/DataTable";
import { api } from "../api/client";

const FORM_INITIAL = {
  nom: "",
  categorieId: "",
  prixVente: "",
  tauxTva: 20,
  quantiteStock: 0,
  seuilAlerte: 5,
};

function formatDH(val) {
  if (val === null || val === undefined || val === "") return "-";
  const num = Number(val);
  if (Number.isNaN(num)) return String(val);
  return `${num.toLocaleString("fr-FR", {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  })} DH`;
}

function formatDate(val) {
  if (!val) return "—";
  const d = new Date(val);
  if (Number.isNaN(d.getTime())) return String(val);
  return d.toLocaleString("fr-FR");
}

const kpiCardStyle = {
  padding: "12px 16px",
  border: "1px solid #e2e8f0",
  borderRadius: 10,
  background: "#f8fafc",
  minWidth: 150,
};

const cardStyle = {
  padding: 16,
  border: "1px solid #e2e8f0",
  borderRadius: 10,
  background: "#ffffff",
};

const inputStyle = {
  padding: "7px 10px",
  borderRadius: 6,
  border: "1px solid #cbd5e1",
  fontSize: 13,
  background: "#fff",
  boxSizing: "border-box",
};

const btnBase = {
  padding: "6px 10px",
  borderRadius: 6,
  border: "1px solid #cbd5e1",
  background: "#fff",
  color: "#1e293b",
  fontSize: 12,
  fontWeight: 500,
  cursor: "pointer",
};

const btnPrimary = {
  ...btnBase,
  padding: "8px 14px",
  fontSize: 13,
  borderColor: "#0f172a",
  background: "#0f172a",
  color: "#fff",
};

const btnDanger = {
  ...btnBase,
  borderColor: "#fecaca",
  background: "#fef2f2",
  color: "#991b1b",
};

const btnSuccess = {
  ...btnBase,
  borderColor: "#bbf7d0",
  background: "#f0fdf4",
  color: "#166534",
};

export default function Produits() {
  const queryClient = useQueryClient();

  const [form, setForm] = useState(FORM_INITIAL);
  const [edition, setEdition] = useState(null);
  const [recherche, setRecherche] = useState("");
  const [filtreCategorieId, setFiltreCategorieId] = useState("");
  const [filtreStockBas, setFiltreStockBas] = useState(false);
  const [afficherHistorique, setAfficherHistorique] = useState(true);
  const [erreur, setErreur] = useState("");
  const [message, setMessage] = useState("");

  const { data = [], isLoading, error } = useQuery({
    queryKey: ["produits"],
    queryFn: () => api("/api/produits"),
  });

  const { data: categories = [] } = useQuery({
    queryKey: ["categories", "actives"],
    queryFn: () => api("/api/categories?actives=true"),
  });

  const categoriesProduit = useMemo(
    () => categories.filter((c) => c.type === "PRODUIT"),
    [categories]
  );

  const mapCategories = useMemo(
    () => new Map(categoriesProduit.map((c) => [c.id, c.nom])),
    [categoriesProduit]
  );

  // Un produit « supprimé » est désactivé : il reste en base avec son code et son stock
  const produitsSupprimes = useMemo(() => data.filter((p) => p.actif === false), [data]);

  const stats = useMemo(() => {
    const actifs = data.filter((p) => p.actif !== false);
    const stockBas = actifs.filter((p) => {
      const seuil = p.seuilAlerte > 0 ? p.seuilAlerte : 5;
      return Number(p.quantiteStock ?? 0) < seuil;
    }).length;
    return { total: data.length, actifs: actifs.length, stockBas };
  }, [data]);

  useEffect(() => {
    if (!edition) return;
    function onKeyDown(e) {
      if (e.key === "Escape") setEdition(null);
    }
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, [edition]);

  function rafraichir() {
    queryClient.invalidateQueries({ queryKey: ["produits"] });
    queryClient.invalidateQueries({ queryKey: ["categories"] });
    queryClient.invalidateQueries({ queryKey: ["stock"] });
    queryClient.invalidateQueries({ queryKey: ["audit"] });
  }

  const creer = useMutation({
    mutationFn: () =>
      api("/api/produits", {
        method: "POST",
        body: {
          nom: form.nom.trim(),
          categorieId: form.categorieId ? Number(form.categorieId) : null,
          prixVente: Number(form.prixVente),
          tauxTva: Number(form.tauxTva),
          quantiteStock: Math.max(0, Number(form.quantiteStock) || 0),
          seuilAlerte: Math.max(0, Number(form.seuilAlerte) || 0),
        },
      }),
    onSuccess: (res) => {
      setForm(FORM_INITIAL);
      setErreur("");
      setMessage(`Produit ${res?.nom ?? ""} ajouté`);
      rafraichir();
    },
    onError: (e) => setErreur(e.message),
  });

  const modifier = useMutation({
    mutationFn: (payload) =>
      api(`/api/produits/${payload.id}`, {
        method: "PUT",
        body: {
          nom: payload.nom.trim(),
          categorieId: payload.categorieId ? Number(payload.categorieId) : null,
          prixVente: Number(payload.prixVente),
          tauxTva: Number(payload.tauxTva),
          seuilAlerte: Math.max(0, Number(payload.seuilAlerte) || 0),
          actif: Boolean(payload.actif),
        },
      }),
    onSuccess: (res) => {
      setEdition(null);
      setErreur("");
      setMessage(`Produit ${res?.nom ?? ""} mis à jour`);
      rafraichir();
    },
    onError: (e) => setErreur(e.message),
  });

  const changerEtat = useMutation({
    mutationFn: ({ produit, actif }) =>
      api(`/api/produits/${produit.id}`, {
        method: "PUT",
        body: {
          nom: produit.nom,
          categorieId: produit.categorieId ?? null,
          prixVente: Number(produit.prixVente),
          tauxTva: Number(produit.tauxTva ?? 20),
          seuilAlerte: Number(produit.seuilAlerte ?? 5),
          actif,
        },
      }),
    onSuccess: (_res, { produit }) => {
      setErreur("");
      setMessage(`Produit "${produit.nom}" restauré`);
      rafraichir();
    },
    onError: (e) => {
      setMessage("");
      setErreur(e.message);
    },
  });

  const supprimer = useMutation({
    mutationFn: (produit) => api(`/api/produits/${produit.id}`, { method: "DELETE" }),
    onSuccess: (_res, produit) => {
      setErreur("");
      setMessage(`Produit "${produit.nom}" supprimé. Vous pouvez le restaurer dans l'historique.`);
      rafraichir();
    },
    onError: (e) => {
      setMessage("");
      setErreur(e.message);
      window.alert(e.message);
    },
  });

  function demarrerEdition(p) {
    setErreur("");
    setMessage("");
    const catEstProduit = categoriesProduit.some((c) => c.id === p.categorieId);
    setEdition({
      id: p.id,
      code: p.code ?? "",
      nom: p.nom ?? "",
      categorieId: catEstProduit ? p.categorieId : "",
      prixVente: p.prixVente ?? "",
      tauxTva: p.tauxTva ?? 20,
      quantiteStock: Number(p.quantiteStock ?? 0),
      seuilAlerte: p.seuilAlerte ?? 5,
      actif: p.actif !== false,
    });
  }

  function confirmerSuppression(p) {
    if (!window.confirm(`Supprimer le produit "${p.nom}" ?`)) return;
    supprimer.mutate(p);
  }

  const produitsFiltres = useMemo(() => {
    const q = recherche.trim().toLowerCase();
    return data.filter((p) => {
      if (p.actif === false) return false;
      if (filtreCategorieId) {
        if (filtreCategorieId === "NONE") {
          if (p.categorieId != null) return false;
        } else if (String(p.categorieId ?? "") !== filtreCategorieId) {
          return false;
        }
      }

      const seuil = p.seuilAlerte > 0 ? p.seuilAlerte : 5;
      const estBas = Number(p.quantiteStock ?? 0) < seuil;
      if (filtreStockBas && !estBas) return false;
      if (!q) return true;

      const nomCat = mapCategories.get(p.categorieId) ?? p.categorieNom ?? "";
      return (
        String(p.nom ?? "").toLowerCase().includes(q) ||
        String(p.code ?? "").toLowerCase().includes(q) ||
        String(nomCat).toLowerCase().includes(q)
      );
    });
  }, [data, recherche, filtreCategorieId, filtreStockBas, mapCategories]);

  if (isLoading) return <p>Chargement...</p>;
  if (error) return <p style={{ color: "#b91c1c" }}>{error.message}</p>;

  const lignes = produitsFiltres.map((p) => {
    const seuil = p.seuilAlerte > 0 ? p.seuilAlerte : 5;
    const estBas = Number(p.quantiteStock ?? 0) < seuil;
    const categorieNom =
      p.categorieId != null
        ? (mapCategories.get(p.categorieId) ?? p.categorieNom ?? `#${p.categorieId}`)
        : "—";

    return {
      ...p,
      categorieNom,
      prixVente: formatDH(p.prixVente),
      tauxTva: `${p.tauxTva ?? 0}%`,
      stock: estBas ? (
        <span
          style={{
            padding: "2px 8px",
            borderRadius: 999,
            fontSize: 12,
            fontWeight: 600,
            background: "#fee2e2",
            color: "#991b1b",
          }}
        >
          {p.quantiteStock} (stock bas)
        </span>
      ) : (
        p.quantiteStock
      ),
      actions: (
        <div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>
          <button
            type="button"
            style={btnBase}
            onClick={() => demarrerEdition(p)}
            disabled={modifier.isPending || changerEtat.isPending}
          >
            Modifier
          </button>
          <button
            type="button"
            style={btnDanger}
            onClick={() => confirmerSuppression(p)}
            disabled={supprimer.isPending}
          >
            Supprimer
          </button>
        </div>
      ),
    };
  });

  const lignesHistorique = produitsSupprimes.map((p) => ({
    id: p.id,
    code: p.code,
    nom: p.nom,
    prixVente: formatDH(p.prixVente),
    quantiteStock: p.quantiteStock,
    date: formatDate(p.updatedAt),
    actions: (
      <button
        type="button"
        style={btnSuccess}
        onClick={() => changerEtat.mutate({ produit: p, actif: true })}
        disabled={changerEtat.isPending}
      >
        Restaurer
      </button>
    ),
  }));

  const formulaireCreationValide =
    form.nom.trim().length > 0 &&
    form.prixVente !== "" &&
    Number(form.prixVente) >= 0 &&
    Number(form.quantiteStock) >= 0;

  const prixTtcEdition = edition
    ? Number(edition.prixVente || 0) * (1 + Number(edition.tauxTva || 0) / 100)
    : 0;

  return (
    <>
      <h1 style={{ margin: "0 0 14px" }}>Produits</h1>

      <div style={{ display: "flex", gap: 12, flexWrap: "wrap", marginBottom: 18 }}>
        <div style={kpiCardStyle}>
          <div style={{ fontSize: 12, color: "#64748b" }}>Total produits</div>
          <div style={{ fontSize: 20, fontWeight: 700, color: "#0f172a" }}>{stats.total}</div>
        </div>
        <div style={kpiCardStyle}>
          <div style={{ fontSize: 12, color: "#64748b" }}>Actifs</div>
          <div style={{ fontSize: 20, fontWeight: 700, color: "#166534" }}>{stats.actifs}</div>
        </div>
        <div style={kpiCardStyle}>
          <div style={{ fontSize: 12, color: "#64748b" }}>Stock bas</div>
          <div style={{ fontSize: 20, fontWeight: 700, color: stats.stockBas ? "#991b1b" : "#0f172a" }}>
            {stats.stockBas}
          </div>
        </div>
      </div>

      <div style={{ ...cardStyle, marginBottom: 18 }}>
        <h3 style={{ margin: "0 0 12px", fontSize: 15 }}>Nouveau produit</h3>
        <div style={{ display: "flex", gap: 10, flexWrap: "wrap", alignItems: "flex-end" }}>
          <label style={{ display: "flex", flexDirection: "column", gap: 4, fontSize: 12, color: "#475569" }}>
            Nom du produit
            <input
              style={{ ...inputStyle, minWidth: 190 }}
              placeholder="Ex. Clavier"
              value={form.nom}
              onChange={(e) => setForm({ ...form, nom: e.target.value })}
            />
          </label>
          <label style={{ display: "flex", flexDirection: "column", gap: 4, fontSize: 12, color: "#475569" }}>
            Catégorie produit
            <select
              style={{ ...inputStyle, minWidth: 180 }}
              value={form.categorieId}
              onChange={(e) => setForm({ ...form, categorieId: e.target.value })}
            >
              <option value="">— Sans catégorie —</option>
              {categoriesProduit.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.nom}
                </option>
              ))}
            </select>
          </label>
          <label style={{ display: "flex", flexDirection: "column", gap: 4, fontSize: 12, color: "#475569" }}>
            Prix HT (DH)
            <input
              type="number"
              min="0"
              step="0.01"
              placeholder="Ex. 250"
              value={form.prixVente}
              onChange={(e) => setForm({ ...form, prixVente: e.target.value })}
              style={{ ...inputStyle, width: 135 }}
            />
          </label>
          <label style={{ display: "flex", flexDirection: "column", gap: 4, fontSize: 12, color: "#475569" }}>
            TVA (%)
            <input
              type="number"
              min="0"
              max="100"
              value={form.tauxTva}
              onChange={(e) => setForm({ ...form, tauxTva: e.target.value })}
              style={{ ...inputStyle, width: 90 }}
            />
          </label>
          <label style={{ display: "flex", flexDirection: "column", gap: 4, fontSize: 12, color: "#475569" }}>
            Stock initial
            <input
              type="number"
              min="0"
              value={form.quantiteStock}
              onChange={(e) => setForm({ ...form, quantiteStock: e.target.value })}
              style={{ ...inputStyle, width: 120 }}
            />
          </label>
          <label style={{ display: "flex", flexDirection: "column", gap: 4, fontSize: 12, color: "#475569" }}>
            Seuil stock bas
            <input
              type="number"
              min="0"
              value={form.seuilAlerte}
              onChange={(e) => setForm({ ...form, seuilAlerte: e.target.value })}
              style={{ ...inputStyle, width: 115 }}
            />
          </label>
          <button
            type="button"
            style={btnPrimary}
            onClick={() => creer.mutate()}
            disabled={!formulaireCreationValide || creer.isPending}
          >
            {creer.isPending ? "Ajout..." : "+ Ajouter"}
          </button>
        </div>

        {erreur && <p style={{ color: "#b91c1c", margin: "10px 0 0", fontSize: 13 }}>{erreur}</p>}
        {message && <p style={{ color: "#166534", margin: "10px 0 0", fontSize: 13 }}>{message}</p>}
      </div>

      <div style={cardStyle}>
        <div
          style={{
            display: "flex",
            gap: 12,
            flexWrap: "wrap",
            alignItems: "center",
            marginBottom: 14,
          }}
        >
          <input
            style={{ ...inputStyle, minWidth: 230 }}
            placeholder="Rechercher (code, nom, catégorie)..."
            value={recherche}
            onChange={(e) => setRecherche(e.target.value)}
          />
          <select
            style={{ ...inputStyle, minWidth: 190 }}
            value={filtreCategorieId}
            onChange={(e) => setFiltreCategorieId(e.target.value)}
          >
            <option value="">Toutes les catégories produits</option>
            <option value="NONE">Sans catégorie</option>
            {categoriesProduit.map((c) => (
              <option key={c.id} value={String(c.id)}>
                {c.nom}
              </option>
            ))}
          </select>
          <label style={{ display: "flex", gap: 6, alignItems: "center", fontSize: 13 }}>
            <input
              type="checkbox"
              checked={filtreStockBas}
              onChange={(e) => setFiltreStockBas(e.target.checked)}
            />
            Stock bas uniquement
          </label>
          <span style={{ marginLeft: "auto", fontSize: 13, color: "#64748b" }}>
            {lignes.length} produit(s)
          </span>
        </div>

        <DataTable
          colonnes={[
            { cle: "code", titre: "Code" },
            { cle: "nom", titre: "Nom" },
            { cle: "categorieNom", titre: "Catégorie" },
            { cle: "prixVente", titre: "Prix de vente" },
            { cle: "tauxTva", titre: "TVA %" },
            { cle: "stock", titre: "Stock" },
            { cle: "actions", titre: "Actions" },
          ]}
          lignes={lignes}
        />
      </div>

      <div style={{ ...cardStyle, marginTop: 20 }}>
        <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: 10 }}>
          <h3 style={{ margin: 0, fontSize: 15 }}>
            Historique des produits supprimés ({produitsSupprimes.length})
          </h3>
          <button type="button" style={btnBase} onClick={() => setAfficherHistorique((v) => !v)}>
            {afficherHistorique ? "Masquer" : "Afficher"}
          </button>
        </div>
        {afficherHistorique &&
          (produitsSupprimes.length === 0 ? (
            <p style={{ margin: 0, color: "#64748b" }}>Aucun produit supprimé.</p>
          ) : (
            <DataTable
              colonnes={[
                { cle: "code", titre: "Code" },
                { cle: "nom", titre: "Nom" },
                { cle: "prixVente", titre: "Prix de vente" },
                { cle: "quantiteStock", titre: "Stock" },
                { cle: "date", titre: "Supprimé le" },
                { cle: "actions", titre: "Actions" },
              ]}
              lignes={lignesHistorique}
            />
          ))}
      </div>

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
              maxWidth: 540,
              padding: 22,
              border: "1px solid #cbd5e1",
              borderRadius: 12,
              background: "#ffffff",
              boxShadow: "0 20px 45px rgba(15, 23, 42, 0.25)",
            }}
          >
            <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
              <h3 style={{ margin: 0 }}>
                Modifier {edition.code ? `${edition.code} — ` : ""}
                {edition.nom}
              </h3>
              <button type="button" style={btnBase} onClick={() => setEdition(null)}>
                Fermer
              </button>
            </div>

            <div
              style={{
                display: "grid",
                gridTemplateColumns: "repeat(auto-fit, minmax(160px, 1fr))",
                gap: 12,
                marginTop: 16,
              }}
            >
              <label style={{ display: "flex", flexDirection: "column", gap: 4, fontSize: 13 }}>
                Nom du produit
                <input
                  style={inputStyle}
                  value={edition.nom}
                  onChange={(e) => setEdition({ ...edition, nom: e.target.value })}
                />
              </label>
              <label style={{ display: "flex", flexDirection: "column", gap: 4, fontSize: 13 }}>
                Catégorie produit
                <select
                  style={inputStyle}
                  value={edition.categorieId}
                  onChange={(e) => setEdition({ ...edition, categorieId: e.target.value })}
                >
                  <option value="">— Sans catégorie —</option>
                  {categoriesProduit.map((c) => (
                    <option key={c.id} value={c.id}>
                      {c.nom}
                    </option>
                  ))}
                </select>
              </label>
              <label style={{ display: "flex", flexDirection: "column", gap: 4, fontSize: 13 }}>
                Prix de vente HT (DH)
                <input
                  style={inputStyle}
                  type="number"
                  min="0"
                  step="0.01"
                  value={edition.prixVente}
                  onChange={(e) => setEdition({ ...edition, prixVente: e.target.value })}
                />
              </label>
              <label style={{ display: "flex", flexDirection: "column", gap: 4, fontSize: 13 }}>
                TVA (%)
                <input
                  style={inputStyle}
                  type="number"
                  min="0"
                  max="100"
                  value={edition.tauxTva}
                  onChange={(e) => setEdition({ ...edition, tauxTva: e.target.value })}
                />
              </label>
              <label style={{ display: "flex", flexDirection: "column", gap: 4, fontSize: 13 }}>
                Quantité en stock (page Stock)
                <input
                  style={{ ...inputStyle, background: "#f1f5f9", color: "#64748b" }}
                  type="number"
                  value={edition.quantiteStock}
                  readOnly
                  disabled
                />
              </label>
              <label style={{ display: "flex", flexDirection: "column", gap: 4, fontSize: 13 }}>
                Seuil d&apos;alerte stock
                <input
                  style={inputStyle}
                  type="number"
                  min="0"
                  value={edition.seuilAlerte}
                  onChange={(e) => setEdition({ ...edition, seuilAlerte: e.target.value })}
                />
              </label>
            </div>

            <div
              style={{
                display: "flex",
                justifyContent: "space-between",
                alignItems: "center",
                flexWrap: "wrap",
                gap: 10,
                marginTop: 14,
                fontSize: 13,
                color: "#475569",
              }}
            >
              <label style={{ display: "flex", gap: 6, alignItems: "center", color: "#0f172a" }}>
                <input
                  type="checkbox"
                  checked={edition.actif}
                  onChange={(e) => setEdition({ ...edition, actif: e.target.checked })}
                />
                Produit actif
              </label>
              <span>
                Aperçu TTC : <strong>{formatDH(prixTtcEdition)}</strong>
              </span>
            </div>

            <div style={{ display: "flex", justifyContent: "flex-end", gap: 8, marginTop: 18 }}>
              <button type="button" style={btnBase} onClick={() => setEdition(null)}>
                Annuler
              </button>
              <button
                type="button"
                style={btnPrimary}
                onClick={() => modifier.mutate(edition)}
                disabled={
                  !edition.nom.trim() ||
                  edition.prixVente === "" ||
                  Number(edition.quantiteStock) < 0 ||
                  modifier.isPending
                }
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