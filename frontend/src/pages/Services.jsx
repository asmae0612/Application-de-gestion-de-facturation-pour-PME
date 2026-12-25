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

const STORAGE_RESTAURES_KEY = "services_audit_restaures_v1";
const STORAGE_SUPPRIMES_LOCAL_KEY = "services_supprimes_local_v1";

function chargerArray(key) {
  try {
    const raw = localStorage.getItem(key);
    const parsed = raw ? JSON.parse(raw) : [];
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
}

function sauvegarderArray(key, arr) {
  try {
    localStorage.setItem(key, JSON.stringify(arr));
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

function extraireSnapshotDepuisDetails(details, categories = []) {
  const raw = String(details ?? "").replace(/^"+|"+$/g, "").trim();
  const match = raw.match(/\(([^)]+)\)/);
  const designation =
    match?.[1]?.trim() ||
    raw
      .split("|")[0]
      .replace(/^Suppression service\s*/i, "")
      .trim() ||
    "Service restauré";

  const tarifMatch = raw.match(/tarif=([^\s|"]+)/);
  const tvaMatch = raw.match(/tva=([^\s|"]+)/);
  const modMatch = raw.match(/modalite=([^\s|"]+)/);
  const catIdMatch = raw.match(/catId=([^\s|"]+)/);
  const catNomMatch = raw.match(/categorie=([^|"]+)/);
  const descMatch = raw.match(/description=([^|"]+)/);

  const tarif = tarifMatch && tarifMatch[1] !== "null" ? Number(tarifMatch[1]) : 0;
  const tauxTva = tvaMatch && tvaMatch[1] !== "null" ? Number(tvaMatch[1]) : 20;
  const modClean = modMatch?.[1]?.replace(/[^A-Z_]/gi, "").toUpperCase();
  const modaliteFacturation = ["FORFAIT", "HEURE", "JOUR"].includes(modClean)
    ? modClean
    : "FORFAIT";

  let categorieId = null;
  if (catIdMatch && catIdMatch[1] !== "null" && !Number.isNaN(Number(catIdMatch[1]))) {
    categorieId = Number(catIdMatch[1]);
  } else if (catNomMatch) {
    const catRaw = catNomMatch[1].trim();
    if (catRaw.startsWith("#") && !Number.isNaN(Number(catRaw.slice(1)))) {
      categorieId = Number(catRaw.slice(1));
    } else if (catRaw && catRaw.toLowerCase() !== "aucune") {
      const found = categories.find(
        (c) => String(c.nom ?? "").toLowerCase() === catRaw.toLowerCase()
      );
      if (found) categorieId = found.id;
    }
  }

  const descRaw = descMatch?.[1]?.trim();
  const description = descRaw && descRaw !== "-" ? descRaw : null;

  return {
    designation,
    description,
    categorieId,
    tarif: Number.isNaN(tarif) ? 0 : tarif,
    tauxTva: Number.isNaN(tauxTva) ? 20 : tauxTva,
    modaliteFacturation,
    actif: true,
  };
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
  const [idsRestaures, setIdsRestaures] = useState(() =>
    chargerArray(STORAGE_RESTAURES_KEY)
  );
  const [supprimesLocal, setSupprimesLocal] = useState(() =>
    chargerArray(STORAGE_SUPPRIMES_LOCAL_KEY)
  );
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

  const {
    data: auditLogs = [],
    error: auditError,
    isLoading: auditLoading,
  } = useQuery({
    queryKey: ["audit"],
    queryFn: () => api("/api/audit"),
    retry: false,
  });

  const categoriesService = useMemo(
    () => categories.filter((c) => !c.type || c.type === "SERVICE"),
    [categories]
  );

  const mapCategories = useMemo(
    () => new Map(categories.map((c) => [c.id, c.nom])),
    [categories]
  );

  const setRestaures = useMemo(() => new Set(idsRestaures), [idsRestaures]);

  const historiqueSuppressions = useMemo(() => {
    const fromAudit = Array.isArray(auditLogs)
      ? auditLogs.filter((log) => {
          const entite = String(log.entite ?? log.entity ?? "").toUpperCase();
          const action = String(log.action ?? "").toUpperCase();
          return entite === "SERVICE" && action === "DELETE";
        })
      : [];

    const merged = [...fromAudit, ...supprimesLocal];
    return merged
      .filter((log, idx) => !setRestaures.has(cleLogAudit(log, idx)))
      .slice(0, 30);
  }, [auditLogs, supprimesLocal, setRestaures]);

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

  const restaurerDepuisHistorique = useMutation({
    mutationFn: async ({ log, key }) => {
      const snap = extraireSnapshotDepuisDetails(log.details ?? log.message, categories);
      const res = await api("/api/services", {
        method: "POST",
        body: snap,
      });
      return { res, key };
    },
    onSuccess: ({ res, key }) => {
      setIdsRestaures((prev) => {
        if (prev.includes(key)) return prev;
        const next = [...prev, key];
        sauvegarderArray(STORAGE_RESTAURES_KEY, next);
        return next;
      });
      setSupprimesLocal((prev) => {
        const next = prev.filter((item) => String(item.id) !== key);
        sauvegarderArray(STORAGE_SUPPRIMES_LOCAL_KEY, next);
        return next;
      });
      setErreur("");
      setMessage(`Service "${res?.designation ?? ""}" restauré (${res?.code ?? ""})`);
      rafraichir();
    },
    onError: (e) => setErreur(e.message),
  });

  const supprimer = useMutation({
    mutationFn: (service) =>
      api(`/api/services/${service.id}`, { method: "DELETE" }).then(() => service),
    onSuccess: (service) => {
      const catNom =
        service.categorieNom ??
        (service.categorieId != null
          ? (mapCategories.get(service.categorieId) ?? `#${service.categorieId}`)
          : "aucune");
      const entry = {
        id: `local-${service.id}-${Date.now()}`,
        entite: "SERVICE",
        action: "DELETE",
        entiteId: service.id,
        createdAt: new Date().toISOString(),
        details: `Suppression service (${service.designation}) | tarif=${service.tarif ?? 0} tva=${service.tauxTva ?? 20} modalite=${service.modaliteFacturation ?? "FORFAIT"} catId=${service.categorieId ?? "null"} categorie=${catNom} description=${service.description || "-"}`,
      };
      setSupprimesLocal((prev) => {
        const next = [entry, ...prev].slice(0, 40);
        sauvegarderArray(STORAGE_SUPPRIMES_LOCAL_KEY, next);
        return next;
      });
      setErreur("");
      setMessage(`Service "${service.designation}" supprimé (ajouté à l'historique)`);
      rafraichir();
    },
    onError: (e) => {
      setMessage("");
      setErreur(e.message || "Suppression impossible");
      rafraichir();
    },
  });

  const servicesFiltres = useMemo(() => {
    const q = recherche.trim().toLowerCase();
    return data.filter((s) => {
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
    actifLibelle: (
      <span
        style={{
          padding: "2px 8px",
          borderRadius: 999,
          fontSize: 12,
          fontWeight: 600,
          background: s.actif ? "#dcfce7" : "#f3f4f6",
          color: s.actif ? "#166534" : "#4b5563",
        }}
      >
        {s.actif ? "Actif" : "Désactivé"}
      </span>
    ),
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
      serviceId: log.entiteId ?? log.entityId ?? "—",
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
          { cle: "actifLibelle", titre: "État" },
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
          (auditLoading && supprimesLocal.length === 0 ? (
            <p style={{ margin: 0, color: "#6b7280" }}>Chargement de l&apos;historique...</p>
          ) : lignesHistorique.length === 0 ? (
            <p style={{ margin: 0, color: "#6b7280", fontSize: 13 }}>
              Aucun service supprimé enregistré.
              {auditError ? " (Journal d'audit indisponible, affichage local actif.)" : ""}
            </p>
          ) : (
            <DataTable
              colonnes={[
                { cle: "date", titre: "Date" },
                { cle: "actionBadge", titre: "Action" },
                { cle: "serviceId", titre: "ID Service" },
                { cle: "details", titre: "Détails" },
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