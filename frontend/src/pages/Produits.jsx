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

const STORAGE_RESTAURES_KEY = "produits_audit_restaures_v1";

function chargerIdsRestaures() {
  try {
    const raw = localStorage.getItem(STORAGE_RESTAURES_KEY);
    const parsed = raw ? JSON.parse(raw) : [];
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
}

function sauvegarderIdsRestaures(ids) {
  try {
    localStorage.setItem(STORAGE_RESTAURES_KEY, JSON.stringify(ids));
  } catch {
    // ignore storage errors
  }
}

function cleLogAudit(log, idx) {
  if (log?.id != null) return String(log.id);
  return `${log?.entiteId ?? log?.entityId ?? ""}-${log?.createdAt ?? log?.timestamp ?? idx}`;
}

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

function formaterDetailsHistorique(details) {
  const raw = String(details ?? "").replace(/^"+|"+$/g, "").trim();
  if (!raw) return "—";
  return raw.split("|")[0].trim();
}

function extraireSnapshotDepuisDetails(details) {
  const raw = String(details ?? "");
  const nomMatch = raw.match(/\(([^)]+)\)/);
  const nom =
    nomMatch?.[1]?.trim() ||
    raw
      .split("|")[0]
      .replace(/^"?Suppression produit\s*/i, "")
      .replace(/"?$/g, "")
      .trim() ||
    "Produit restauré";

  const getNum = (key, fallback) => {
    const m = raw.match(new RegExp(`${key}=([^\\s|]+)`));
    if (!m || m[1] === "null") return fallback;
    const n = Number(m[1]);
    return Number.isNaN(n) ? fallback : n;
  };

  const getBool = (key, fallback) => {
    const m = raw.match(new RegExp(`${key}=([^\\s|]+)`));
    if (!m || m[1] === "null") return fallback;
    return m[1] === "true";
  };

  return {
    nom,
    categorieId: getNum("cat", null),
    prixVente: getNum("prix", 0),
    tauxTva: getNum("tva", 20),
    quantiteStock: Math.max(0, getNum("stock", 0)),
    seuilAlerte: Math.max(0, getNum("seuil", 5)),
    gereEnStock: getBool("stockGere", true),
  };
}

export default function Produits() {
  const queryClient = useQueryClient();

  const [form, setForm] = useState(FORM_INITIAL);
  const [edition, setEdition] = useState(null);
  const [recherche, setRecherche] = useState("");
  const [filtreCategorieId, setFiltreCategorieId] = useState("");
  const [filtreStockBas, setFiltreStockBas] = useState(false);
  const [afficherHistorique, setAfficherHistorique] = useState(true);
  const [idsRestaures, setIdsRestaures] = useState(() => chargerIdsRestaures());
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

  const {
    data: auditLogs = [],
    error: auditError,
    isLoading: auditLoading,
  } = useQuery({
    queryKey: ["audit"],
    queryFn: () => api("/api/audit"),
    retry: false,
  });

  const categoriesProduit = useMemo(
    () => categories.filter((c) => c.type === "PRODUIT" || c.type === "SERVICE"),
    [categories]
  );

  const mapCategories = useMemo(
    () => new Map(categories.map((c) => [c.id, c.nom])),
    [categories]
  );

  const setRestaures = useMemo(() => new Set(idsRestaures), [idsRestaures]);

  const historiqueSuppressions = useMemo(() => {
    if (!Array.isArray(auditLogs)) return [];
    return auditLogs
      .filter((log, idx) => {
        const entite = String(log.entite ?? log.entity ?? "").toUpperCase();
        const action = String(log.action ?? "").toUpperCase();
        if (entite !== "PRODUIT" || action !== "DELETE") return false;
        return !setRestaures.has(cleLogAudit(log, idx));
      })
      .slice(0, 20);
  }, [auditLogs, setRestaures]);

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
          quantiteStock: Math.max(0, Number(payload.quantiteStock) || 0),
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

  const reactiver = useMutation({
    mutationFn: (p) =>
      api(`/api/produits/${p.id}`, {
        method: "PUT",
        body: {
          nom: p.nom,
          categorieId: p.categorieId ?? null,
          prixVente: Number(p.prixVente),
          tauxTva: Number(p.tauxTva ?? 20),
          quantiteStock: Math.max(0, Number(p.quantiteStock) || 0),
          seuilAlerte: Math.max(0, Number(p.seuilAlerte) || 5),
          actif: true,
        },
      }),
    onSuccess: (res) => {
      setErreur("");
      setMessage(`Produit ${res?.nom ?? ""} réactivé`);
      rafraichir();
    },
    onError: (e) => setErreur(e.message),
  });

  const restaurerDepuisHistorique = useMutation({
    mutationFn: async ({ log, key }) => {
      const snap = extraireSnapshotDepuisDetails(log.details ?? log.message);
      const res = await api("/api/produits", {
        method: "POST",
        body: {
          ...snap,
          actif: true,
        },
      });
      return { res, key };
    },
    onSuccess: ({ res, key }) => {
      setIdsRestaures((prev) => {
        if (prev.includes(key)) return prev;
        const next = [...prev, key];
        sauvegarderIdsRestaures(next);
        return next;
      });
      setErreur("");
      setMessage(
        `Produit "${res?.nom ?? ""}" réactivé (${res?.code ?? ""}, ${formatDH(res?.prixVente)}, stock ${res?.quantiteStock ?? 0})`
      );
      rafraichir();
    },
    onError: (e) => setErreur(e.message),
  });

  const supprimer = useMutation({
    mutationFn: (id) => api(`/api/produits/${id}`, { method: "DELETE" }),
    onSuccess: () => {
      setErreur("");
      setMessage("Produit supprimé (ajouté à l'historique)");
      rafraichir();
    },
    onError: (e) => {
      setMessage("");
      setErreur(e.message || "Suppression impossible");
      rafraichir();
    },
  });

  function demarrerEdition(p) {
    setErreur("");
    setMessage("");
    setEdition({
      id: p.id,
      code: p.code ?? "",
      nom: p.nom ?? "",
      categorieId: p.categorieId ?? "",
      prixVente: p.prixVente ?? "",
      tauxTva: p.tauxTva ?? 20,
      quantiteStock: Number(p.quantiteStock ?? 0),
      seuilAlerte: p.seuilAlerte ?? 5,
      actif: p.actif !== false,
    });
  }

  function confirmerSuppression(p) {
    if (!window.confirm(`Supprimer le produit "${p.nom}" ?`)) return;
    supprimer.mutate(p.id);
  }

  const produitsFiltres = useMemo(() => {
    const q = recherche.trim().toLowerCase();
    return data.filter((p) => {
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

      const nomCat = p.categorieNom ?? mapCategories.get(p.categorieId) ?? "";
      return (
        String(p.nom ?? "").toLowerCase().includes(q) ||
        String(p.code ?? "").toLowerCase().includes(q) ||
        String(nomCat).toLowerCase().includes(q)
      );
    });
  }, [data, recherche, filtreCategorieId, filtreStockBas, mapCategories]);

  if (isLoading) return <p>Chargement...</p>;
  if (error) return <p style={{ color: "red" }}>{error.message}</p>;

  const lignes = produitsFiltres.map((p) => {
    const seuil = p.seuilAlerte > 0 ? p.seuilAlerte : 5;
    const estBas = Number(p.quantiteStock ?? 0) < seuil;
    const categorieNom =
      p.categorieNom ??
      (p.categorieId != null ? (mapCategories.get(p.categorieId) ?? `#${p.categorieId}`) : "—");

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
      actifLibelle: (
        <span
          style={{
            padding: "2px 8px",
            borderRadius: 999,
            fontSize: 12,
            fontWeight: 600,
            background: p.actif ? "#dcfce7" : "#f3f4f6",
            color: p.actif ? "#166534" : "#4b5563",
          }}
        >
          {p.actif ? "Actif" : "Désactivé"}
        </span>
      ),
      actions: (
        <div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>
          <button
            type="button"
            onClick={() => demarrerEdition(p)}
            disabled={modifier.isPending || supprimer.isPending || reactiver.isPending}
          >
            Modifier
          </button>
          {!p.actif && (
            <button
              type="button"
              onClick={() => reactiver.mutate(p)}
              disabled={reactiver.isPending}
              style={{ color: "#166534" }}
            >
              Réactiver
            </button>
          )}
          <button
            type="button"
            onClick={() => confirmerSuppression(p)}
            disabled={supprimer.isPending}
            style={{ color: "#991b1b" }}
          >
            Supprimer
          </button>
        </div>
      ),
    };
  });

  const lignesHistorique = historiqueSuppressions.map((log, idx) => {
    const key = cleLogAudit(log, idx);
    const detailsBrut = log.details ?? log.message ?? "";
    const enCours =
      restaurerDepuisHistorique.isPending &&
      restaurerDepuisHistorique.variables?.key === key;

    return {
      id: key,
      date: formatDate(log.createdAt ?? log.dateCreation ?? log.timestamp),
      actionBadge: (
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
          Supprimé
        </span>
      ),
      produitId: log.entiteId ?? log.entityId ?? "—",
      details: formaterDetailsHistorique(detailsBrut),
      actions: (
        <button
          type="button"
          onClick={() => restaurerDepuisHistorique.mutate({ log, key })}
          disabled={restaurerDepuisHistorique.isPending}
          style={{ color: "#166534" }}
        >
          {enCours ? "Réactivation..." : "Réactiver"}
        </button>
      ),
    };
  });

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
      <h1>Produits</h1>

      <div
        style={{
          marginBottom: 18,
          padding: 14,
          border: "1px solid #e5e7eb",
          borderRadius: 8,
        }}
      >
        <h3 style={{ marginTop: 0 }}>Nouveau produit</h3>
        <div style={{ display: "flex", gap: 10, flexWrap: "wrap", alignItems: "flex-end" }}>
          <label style={{ display: "flex", flexDirection: "column", gap: 4, fontSize: 12, color: "#4b5563" }}>
            Nom du produit
            <input
              placeholder="Ex. Clavier"
              value={form.nom}
              onChange={(e) => setForm({ ...form, nom: e.target.value })}
            />
          </label>
          <label style={{ display: "flex", flexDirection: "column", gap: 4, fontSize: 12, color: "#4b5563" }}>
            Catégorie
            <select
              value={form.categorieId}
              onChange={(e) => setForm({ ...form, categorieId: e.target.value })}
              style={{ minWidth: 170 }}
            >
              <option value="">— Sans catégorie —</option>
              {categoriesProduit.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.nom}
                </option>
              ))}
            </select>
          </label>
          <label style={{ display: "flex", flexDirection: "column", gap: 4, fontSize: 12, color: "#4b5563" }}>
            Prix HT (DH)
            <input
              type="number"
              min="0"
              step="0.01"
              placeholder="Ex. 250"
              value={form.prixVente}
              onChange={(e) => setForm({ ...form, prixVente: e.target.value })}
              style={{ width: 140 }}
            />
          </label>
          <label style={{ display: "flex", flexDirection: "column", gap: 4, fontSize: 12, color: "#4b5563" }}>
            TVA (%)
            <input
              type="number"
              min="0"
              max="100"
              value={form.tauxTva}
              onChange={(e) => setForm({ ...form, tauxTva: e.target.value })}
              style={{ width: 95 }}
            />
          </label>
          <label style={{ display: "flex", flexDirection: "column", gap: 4, fontSize: 12, color: "#4b5563" }}>
            Quantité en stock
            <input
              type="number"
              min="0"
              value={form.quantiteStock}
              onChange={(e) => setForm({ ...form, quantiteStock: e.target.value })}
              style={{ width: 125 }}
            />
          </label>
          <label style={{ display: "flex", flexDirection: "column", gap: 4, fontSize: 12, color: "#4b5563" }}>
            Seuil stock bas
            <input
              type="number"
              min="0"
              value={form.seuilAlerte}
              onChange={(e) => setForm({ ...form, seuilAlerte: e.target.value })}
              style={{ width: 115 }}
            />
          </label>
          <button
            type="button"
            onClick={() => creer.mutate()}
            disabled={!formulaireCreationValide || creer.isPending}
          >
            {creer.isPending ? "Ajout..." : "Ajouter"}
          </button>
        </div>

        {erreur && <p style={{ color: "red", marginBottom: 0 }}>{erreur}</p>}
        {message && <p style={{ color: "green", marginBottom: 0 }}>{message}</p>}
      </div>

      <div
        style={{
          display: "flex",
          gap: 12,
          flexWrap: "wrap",
          alignItems: "center",
          marginBottom: 12,
        }}
      >
        <input
          placeholder="Rechercher (code, nom, catégorie)..."
          value={recherche}
          onChange={(e) => setRecherche(e.target.value)}
          style={{ minWidth: 220 }}
        />
        <select
          value={filtreCategorieId}
          onChange={(e) => setFiltreCategorieId(e.target.value)}
        >
          <option value="">Toutes les catégories</option>
          <option value="NONE">Sans catégorie</option>
          {categories.map((c) => (
            <option key={c.id} value={String(c.id)}>
              {c.nom}
            </option>
          ))}
        </select>
        <label style={{ display: "flex", gap: 6, alignItems: "center", fontSize: 14 }}>
          <input
            type="checkbox"
            checked={filtreStockBas}
            onChange={(e) => setFiltreStockBas(e.target.checked)}
          />
          Stock bas uniquement
        </label>
        <span style={{ fontSize: 13, color: "#6b7280" }}>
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
          { cle: "actifLibelle", titre: "État" },
          { cle: "actions", titre: "Actions" },
        ]}
        lignes={lignes}
      />

      {!auditError && (
        <div
          style={{
            marginTop: 22,
            padding: 14,
            border: "1px solid #e5e7eb",
            borderRadius: 8,
          }}
        >
          <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: 10 }}>
            <h3 style={{ margin: 0 }}>Historique des produits supprimés</h3>
            <button type="button" onClick={() => setAfficherHistorique((v) => !v)}>
              {afficherHistorique ? "Masquer" : "Afficher"}
            </button>
          </div>
          {afficherHistorique && (
            auditLoading ? (
              <p style={{ margin: 0, color: "#6b7280" }}>Chargement de l&apos;historique...</p>
            ) : (
              <DataTable
                colonnes={[
                  { cle: "date", titre: "Date" },
                  { cle: "actionBadge", titre: "Action" },
                  { cle: "produitId", titre: "ID Produit" },
                  { cle: "details", titre: "Détails" },
                  { cle: "actions", titre: "Actions" },
                ]}
                lignes={lignesHistorique}
              />
            )
          )}
        </div>
      )}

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
              borderRadius: 10,
              background: "#ffffff",
              boxShadow: "0 20px 45px rgba(15, 23, 42, 0.25)",
            }}
          >
            <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
              <h3 style={{ margin: 0 }}>
                Modifier {edition.code ? `${edition.code} — ` : ""}
                {edition.nom}
              </h3>
              <button type="button" onClick={() => setEdition(null)}>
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
                  value={edition.nom}
                  onChange={(e) => setEdition({ ...edition, nom: e.target.value })}
                />
              </label>
              <label style={{ display: "flex", flexDirection: "column", gap: 4, fontSize: 13 }}>
                Catégorie
                <select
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
                  type="number"
                  min="0"
                  max="100"
                  value={edition.tauxTva}
                  onChange={(e) => setEdition({ ...edition, tauxTva: e.target.value })}
                />
              </label>
              <label style={{ display: "flex", flexDirection: "column", gap: 4, fontSize: 13 }}>
                Quantité en stock
                <input
                  type="number"
                  min="0"
                  value={edition.quantiteStock}
                  onChange={(e) => setEdition({ ...edition, quantiteStock: e.target.value })}
                />
              </label>
              <label style={{ display: "flex", flexDirection: "column", gap: 4, fontSize: 13 }}>
                Seuil d&apos;alerte stock
                <input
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
                color: "#4b5563",
              }}
            >
              <label style={{ display: "flex", gap: 6, alignItems: "center", color: "#111827" }}>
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
              <button type="button" onClick={() => setEdition(null)}>
                Annuler
              </button>
              <button
                type="button"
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