import { useEffect, useMemo, useState } from "react";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import DataTable from "../components/DataTable";
import { api } from "../api/client";

const FORM_INITIAL = {
  designation: "",
  categorieId: "",
  tarif: "",
  description: "",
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

export default function Services() {
  const queryClient = useQueryClient();

  const [form, setForm] = useState(FORM_INITIAL);
  const [brouillons, setBrouillons] = useState([]);
  const [edition, setEdition] = useState(null);
  const [detail, setDetail] = useState(null);
  const [recherche, setRecherche] = useState("");
  const [filtreCategorieId, setFiltreCategorieId] = useState("");
  const [afficherHistorique, setAfficherHistorique] = useState(true);
  const [erreur, setErreur] = useState("");
  const [message, setMessage] = useState("");

  const { data = [], isLoading, error } = useQuery({
    queryKey: ["services"],
    queryFn: () => api("/api/services"),
  });

  const { data: categories = [] } = useQuery({
    queryKey: ["categories", "actives"],
    queryFn: () => api("/api/categories?actives=true"),
  });

  const categoriesService = useMemo(
    () => categories.filter((c) => !c.type || c.type === "SERVICE"),
    [categories]
  );

  const mapCategories = useMemo(
    () => new Map(categories.map((c) => [c.id, c.nom])),
    [categories]
  );

  // Un service « supprimé » est désactivé : il reste en base avec son code
  const servicesSupprimes = useMemo(() => data.filter((s) => s.actif === false), [data]);

  useEffect(() => {
    if (!edition && !detail) return;
    function onKeyDown(e) {
      if (e.key === "Escape") {
        setEdition(null);
        setDetail(null);
      }
    }
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, [edition, detail]);

  function rafraichir() {
    queryClient.invalidateQueries({ queryKey: ["services"] });
    queryClient.invalidateQueries({ queryKey: ["categories"] });
    queryClient.invalidateQueries({ queryKey: ["audit"] });
  }

  function construirePayload(source) {
    return {
      designation: source.designation.trim(),
      categorieId: source.categorieId ? Number(source.categorieId) : null,
      tarif: source.tarif === "" ? 0 : Number(source.tarif),
      description: source.description?.trim() || null,
      modaliteFacturation: source.modaliteFacturation || "FORFAIT",
      tauxTva: Number(source.tauxTva ?? 20),
    };
  }

  function ajouterAuLot() {
    if (!form.designation.trim()) return;
    setBrouillons((prev) => [...prev, { ...form, _key: `${Date.now()}-${prev.length}` }]);
    setForm(FORM_INITIAL);
    setErreur("");
  }

  const creerUn = useMutation({
    mutationFn: () =>
      api("/api/services", {
        method: "POST",
        body: construirePayload(form),
      }),
    onSuccess: (res) => {
      setForm(FORM_INITIAL);
      setErreur("");
      setMessage(`Service ${res?.designation ?? ""} ajouté`);
      rafraichir();
    },
    onError: (e) => setErreur(e.message),
  });

  const creerLot = useMutation({
    mutationFn: async () => {
      const items = form.designation.trim() ? [...brouillons, form] : brouillons;
      const crees = [];
      for (const item of items) {
        const res = await api("/api/services", {
          method: "POST",
          body: construirePayload(item),
        });
        crees.push(res);
      }
      return crees;
    },
    onSuccess: (crees) => {
      setBrouillons([]);
      setForm(FORM_INITIAL);
      setErreur("");
      setMessage(`${crees.length} service(s) ajouté(s)`);
      rafraichir();
    },
    onError: (e) => setErreur(e.message),
  });

  const modifier = useMutation({
    mutationFn: (payload) =>
      api(`/api/services/${payload.id}`, {
        method: "PUT",
        body: {
          ...construirePayload(payload),
          actif: Boolean(payload.actif),
        },
      }),
    onSuccess: (res) => {
      setEdition(null);
      setErreur("");
      setMessage(`Service ${res?.designation ?? ""} mis à jour`);
      rafraichir();
    },
    onError: (e) => setErreur(e.message),
  });

  const restaurer = useMutation({
    mutationFn: (service) =>
      api(`/api/services/${service.id}`, {
        method: "PUT",
        body: { ...construirePayload(service), actif: true },
      }),
    onSuccess: (_res, service) => {
      setErreur("");
      setMessage(`Service "${service.designation}" restauré`);
      rafraichir();
    },
    onError: (e) => setErreur(e.message),
  });

  const supprimer = useMutation({
    mutationFn: (service) => api(`/api/services/${service.id}`, { method: "DELETE" }),
    onSuccess: (_res, service) => {
      setErreur("");
      setMessage(`Service "${service.designation}" supprimé. Vous pouvez le restaurer dans l'historique.`);
      rafraichir();
    },
    onError: (e) => {
      setMessage("");
      setErreur(e.message);
    },
  });

  const servicesFiltres = useMemo(() => {
    const q = recherche.trim().toLowerCase();
    return data.filter((s) => {
      if (s.actif === false) return false;
      if (filtreCategorieId) {
        if (filtreCategorieId === "NONE") {
          if (s.categorieId != null) return false;
        } else if (String(s.categorieId ?? "") !== filtreCategorieId) {
          return false;
        }
      }
      if (!q) return true;
      const nomCat = s.categorieNom ?? mapCategories.get(s.categorieId) ?? "";
      return (
        String(s.designation ?? "").toLowerCase().includes(q) ||
        String(s.code ?? "").toLowerCase().includes(q) ||
        String(nomCat).toLowerCase().includes(q)
      );
    });
  }, [data, recherche, filtreCategorieId, mapCategories]);

  if (isLoading) return <p>Chargement...</p>;
  if (error) return <p style={{ color: "red" }}>{error.message}</p>;

  const lignes = servicesFiltres.map((s) => ({
    ...s,
    categorieNom:
      s.categorieNom ??
      (s.categorieId != null ? (mapCategories.get(s.categorieId) ?? `#${s.categorieId}`) : "—"),
    tarifFormate: formatDH(s.tarif),
    explication: s.description || "—",
    actions: (
      <div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>
        <button type="button" onClick={() => setDetail(s)}>
          Détail
        </button>
        <button
          type="button"
          onClick={() =>
            setEdition({
              id: s.id,
              code: s.code ?? "",
              designation: s.designation ?? "",
              categorieId: s.categorieId ?? "",
              tarif: s.tarif ?? 0,
              description: s.description ?? "",
              modaliteFacturation: s.modaliteFacturation ?? "FORFAIT",
              tauxTva: s.tauxTva ?? 20,
              actif: s.actif !== false,
            })
          }
        >
          Modifier
        </button>
        <button
          type="button"
          onClick={() => {
            if (window.confirm(`Supprimer le service "${s.designation}" ?`)) {
              supprimer.mutate(s);
            }
          }}
          style={{ color: "#991b1b" }}
        >
          Supprimer
        </button>
      </div>
    ),
  }));

  const lignesHistorique = servicesSupprimes.map((s) => ({
    id: s.id,
    code: s.code,
    designation: s.designation,
    tarifFormate: formatDH(s.tarif),
    date: formatDate(s.updatedAt),
    actions: (
      <button
        type="button"
        onClick={() => restaurer.mutate(s)}
        disabled={restaurer.isPending}
        style={{ color: "#166534" }}
      >
        Restaurer
      </button>
    ),
  }));

  const totalLotCount = brouillons.length + (form.designation.trim() ? 1 : 0);

  return (
    <>
      <h1>Services</h1>

      <div style={{ marginBottom: 18, padding: 14, border: "1px solid #e5e7eb", borderRadius: 8 }}>
        <h3 style={{ marginTop: 0 }}>Nouveau(x) service(s)</h3>
        <div style={{ display: "flex", gap: 10, flexWrap: "wrap", alignItems: "flex-end" }}>
          <input
            placeholder="Nom du service *"
            value={form.designation}
            onChange={(e) => setForm({ ...form, designation: e.target.value })}
          />
          <input
            type="number"
            min="0"
            step="0.01"
            placeholder="Prix"
            value={form.tarif}
            onChange={(e) => setForm({ ...form, tarif: e.target.value })}
            style={{ width: 120 }}
          />
          <select
            value={form.categorieId}
            onChange={(e) => setForm({ ...form, categorieId: e.target.value })}
          >
            <option value="">-- Catégorie --</option>
            {categoriesService.map((c) => (
              <option key={c.id} value={c.id}>
                {c.nom}
              </option>
            ))}
          </select>
          <input
            placeholder="Explication"
            value={form.description}
            onChange={(e) => setForm({ ...form, description: e.target.value })}
            style={{ width: 220 }}
          />
          <button
            type="button"
            onClick={() => creerUn.mutate()}
            disabled={!form.designation.trim() || creerUn.isPending || creerLot.isPending}
          >
            {creerUn.isPending ? "Ajout..." : "Ajouter"}
          </button>
          <button
            type="button"
            onClick={ajouterAuLot}
            disabled={!form.designation.trim() || creerLot.isPending}
          >
            Ajouter au lot
          </button>
          {totalLotCount > 1 && (
            <button
              type="button"
              onClick={() => creerLot.mutate()}
              disabled={creerLot.isPending}
            >
              {creerLot.isPending ? "Enregistrement..." : `Créer le lot (${totalLotCount})`}
            </button>
          )}
        </div>

        {brouillons.length > 0 && (
          <div style={{ marginTop: 12 }}>
            <strong>Liste à créer ({brouillons.length}) :</strong>
            <ul style={{ margin: "6px 0 0", paddingLeft: 18 }}>
              {brouillons.map((b, i) => (
                <li key={b._key} style={{ marginBottom: 4 }}>
                  {b.designation} — {formatDH(b.tarif || 0)}{" "}
                  <button
                    type="button"
                    onClick={() => setBrouillons((prev) => prev.filter((_, j) => j !== i))}
                  >
                    Retirer
                  </button>
                </li>
              ))}
            </ul>
          </div>
        )}

        {erreur && <p style={{ color: "red", marginBottom: 0 }}>{erreur}</p>}
        {message && <p style={{ color: "green", marginBottom: 0 }}>{message}</p>}
      </div>

      <div style={{ display: "flex", gap: 12, marginBottom: 12, flexWrap: "wrap" }}>
        <input
          placeholder="Rechercher (code, nom, catégorie)..."
          value={recherche}
          onChange={(e) => setRecherche(e.target.value)}
          style={{ minWidth: 240 }}
        />
        <select
          value={filtreCategorieId}
          onChange={(e) => setFiltreCategorieId(e.target.value)}
        >
          <option value="">Toutes les catégories</option>
          <option value="NONE">Sans catégorie</option>
          {categoriesService.map((c) => (
            <option key={c.id} value={String(c.id)}>
              {c.nom}
            </option>
          ))}
        </select>
        <span style={{ marginLeft: "auto", fontSize: 13, color: "#6b7280" }}>
          {lignes.length} service(s)
        </span>
      </div>

      <DataTable
        colonnes={[
          { cle: "code", titre: "Code" },
          { cle: "designation", titre: "Nom du service" },
          { cle: "tarifFormate", titre: "Prix" },
          { cle: "categorieNom", titre: "Catégorie" },
          { cle: "explication", titre: "Explication" },
          { cle: "actions", titre: "Actions" },
        ]}
        lignes={lignes}
      />

      <div style={{ marginTop: 22, padding: 14, border: "1px solid #e5e7eb", borderRadius: 8 }}>
        <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: 10 }}>
          <h3 style={{ margin: 0 }}>
            Historique des services supprimés ({lignesHistorique.length})
          </h3>
          <button type="button" onClick={() => setAfficherHistorique((v) => !v)}>
            {afficherHistorique ? "Masquer" : "Afficher"}
          </button>
        </div>
        {afficherHistorique &&
          (lignesHistorique.length === 0 ? (
            <p style={{ margin: 0, color: "#6b7280", fontSize: 13 }}>Aucun service supprimé.</p>
          ) : (
            <DataTable
              colonnes={[
                { cle: "code", titre: "Code" },
                { cle: "designation", titre: "Nom du service" },
                { cle: "tarifFormate", titre: "Prix" },
                { cle: "date", titre: "Supprimé le" },
                { cle: "actions", titre: "Actions" },
              ]}
              lignes={lignesHistorique}
            />
          ))}
      </div>

      {detail && (
        <div
          onClick={() => setDetail(null)}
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
              borderRadius: 10,
              background: "#fff",
              display: "flex",
              flexDirection: "column",
              gap: 8,
            }}
          >
            <h3 style={{ margin: 0 }}>Détail {detail.code}</h3>
            <p style={{ margin: 0 }}><strong>Nom du service :</strong> {detail.designation}</p>
            <p style={{ margin: 0 }}><strong>Prix :</strong> {formatDH(detail.tarif)}</p>
            <p style={{ margin: 0 }}>
              <strong>Catégorie :</strong>{" "}
              {detail.categorieId != null ? (mapCategories.get(detail.categorieId) ?? `#${detail.categorieId}`) : "—"}
            </p>
            <p style={{ margin: 0 }}><strong>Explication :</strong> {detail.description || "—"}</p>
            <div style={{ display: "flex", justifyContent: "flex-end", marginTop: 8 }}>
              <button type="button" onClick={() => setDetail(null)}>Fermer</button>
            </div>
          </div>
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
              maxWidth: 480,
              padding: 20,
              borderRadius: 10,
              background: "#fff",
              display: "flex",
              flexDirection: "column",
              gap: 10,
            }}
          >
            <h3 style={{ margin: 0 }}>Modifier {edition.code}</h3>
            <input
              placeholder="Nom du service *"
              value={edition.designation}
              onChange={(e) => setEdition({ ...edition, designation: e.target.value })}
            />
            <input
              type="number"
              min="0"
              step="0.01"
              placeholder="Prix"
              value={edition.tarif}
              onChange={(e) => setEdition({ ...edition, tarif: e.target.value })}
            />
            <select
              value={edition.categorieId}
              onChange={(e) => setEdition({ ...edition, categorieId: e.target.value })}
            >
              <option value="">-- Catégorie --</option>
              {categoriesService.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.nom}
                </option>
              ))}
            </select>
            <textarea
              rows={3}
              placeholder="Explication"
              value={edition.description}
              onChange={(e) => setEdition({ ...edition, description: e.target.value })}
            />
            <label style={{ display: "flex", gap: 6, alignItems: "center" }}>
              <input
                type="checkbox"
                checked={edition.actif}
                onChange={(e) => setEdition({ ...edition, actif: e.target.checked })}
              />
              Service actif
            </label>
            <div style={{ display: "flex", justifyContent: "flex-end", gap: 8 }}>
              <button type="button" onClick={() => setEdition(null)}>
                Annuler
              </button>
              <button
                type="button"
                onClick={() => modifier.mutate(edition)}
                disabled={!edition.designation.trim() || modifier.isPending}
              >
                Enregistrer
              </button>
            </div>
          </div>
        </div>
      )}
    </>
  );
}