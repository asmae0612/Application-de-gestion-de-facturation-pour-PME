import { useEffect, useMemo, useState } from "react";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import DataTable from "../components/DataTable";
import { api } from "../api/client";

const ETAT_BADGES = {
  EN_PREPARATION: { bg: "#eef2ff", color: "#3730a3", label: "En préparation" },
  ENVOYE: { bg: "#e0f2fe", color: "#075985", label: "Envoyé" },
  ACCEPTE: { bg: "#dcfce7", color: "#166534", label: "Accepté" },
  REFUSE: { bg: "#fee2e2", color: "#991b1b", label: "Refusé" },
  EXPIRE: { bg: "#f3f4f6", color: "#4b5563", label: "Expiré" },
};

const cardStyle = {
  padding: 16,
  border: "1px solid #e2e8f0",
  borderRadius: 10,
  background: "#ffffff",
  boxShadow: "0 1px 3px rgba(15, 23, 42, 0.04)",
};

const kpiCardStyle = {
  padding: "12px 16px",
  border: "1px solid #e2e8f0",
  borderRadius: 10,
  background: "#f8fafc",
  minWidth: 155,
};

const inputStyle = {
  padding: "7px 10px",
  borderRadius: 6,
  border: "1px solid #cbd5e1",
  fontSize: 13,
  background: "#fff",
  boxSizing: "border-box",
};

const labelStyle = {
  display: "flex",
  flexDirection: "column",
  gap: 4,
  fontSize: 12,
  fontWeight: 500,
  color: "#475569",
};

const btnBase = {
  padding: "5px 10px",
  borderRadius: 6,
  border: "1px solid #cbd5e1",
  background: "#fff",
  color: "#1e293b",
  fontSize: 12,
  fontWeight: 500,
  cursor: "pointer",
  whiteSpace: "nowrap",
};

const btnPrimary = {
  ...btnBase,
  padding: "8px 14px",
  fontSize: 13,
  borderColor: "#0f172a",
  background: "#0f172a",
  color: "#fff",
};

const btnSuccess = {
  ...btnBase,
  borderColor: "#bbf7d0",
  background: "#f0fdf4",
  color: "#166534",
};

const btnDanger = {
  ...btnBase,
  borderColor: "#fecaca",
  background: "#fef2f2",
  color: "#991b1b",
};

const modalBackdropStyle = {
  position: "fixed",
  inset: 0,
  background: "rgba(15, 23, 42, 0.45)",
  display: "flex",
  alignItems: "center",
  justifyContent: "center",
  padding: 16,
  overflowY: "auto",
  zIndex: 1000,
};

const modalCardStyle = {
  width: "100%",
  maxWidth: 620,
  maxHeight: "90vh",
  overflowY: "auto",
  padding: 22,
  borderRadius: 12,
  border: "1px solid #cbd5e1",
  background: "#ffffff",
  boxShadow: "0 20px 50px rgba(15, 23, 42, 0.25)",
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
  if (Number.isNaN(d.getTime())) return String(val).replace("T", " ").slice(0, 16);
  return d.toLocaleString("fr-FR");
}

export default function Devis() {
  const queryClient = useQueryClient();

  // Création
  const [clientId, setClientId] = useState("");
  const [typeLigne, setTypeLigne] = useState("PRODUIT");
  const [produitId, setProduitId] = useState("");
  const [serviceId, setServiceId] = useState("");
  const [quantite, setQuantite] = useState(1);
  const [notes, setNotes] = useState("");
  const [lignes, setLignes] = useState([]);

  // Filtres liste
  const [recherche, setRecherche] = useState("");
  const [filtreEtat, setFiltreEtat] = useState("");

  // Édition (modale centrée)
  const [edition, setEdition] = useState(null);
  const [editTypeLigne, setEditTypeLigne] = useState("PRODUIT");
  const [editProduitId, setEditProduitId] = useState("");
  const [editServiceId, setEditServiceId] = useState("");
  const [editQuantite, setEditQuantite] = useState(1);

  // Versions (modale centrée)
  const [devisVersions, setDevisVersions] = useState(null);
  const [commentaireVersion, setCommentaireVersion] = useState("");

  // Devis déjà transformés en commande
  const [transformes, setTransformes] = useState({});

  const [erreur, setErreur] = useState("");
  const [message, setMessage] = useState("");

  const devisQ = useQuery({ queryKey: ["devis"], queryFn: () => api("/api/devis") });
  const clientsQ = useQuery({ queryKey: ["clients"], queryFn: () => api("/api/clients") });
  const produitsQ = useQuery({ queryKey: ["produits"], queryFn: () => api("/api/produits") });
  const servicesQ = useQuery({ queryKey: ["services"], queryFn: () => api("/api/services") });
  const commandesQ = useQuery({
    queryKey: ["commandes"],
    queryFn: () => api("/api/commandes"),
  });

  const versionsQ = useQuery({
    queryKey: ["devis-versions", devisVersions?.id],
    queryFn: () => api(`/api/devis/${devisVersions.id}/versions`),
    enabled: Boolean(devisVersions?.id),
  });

  useEffect(() => {
    if (!edition && !devisVersions) return;
    function onKeyDown(e) {
      if (e.key === "Escape") {
        setEdition(null);
        setDevisVersions(null);
      }
    }
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, [edition, devisVersions]);

  function rafraichir() {
    queryClient.invalidateQueries({ queryKey: ["devis"] });
    queryClient.invalidateQueries({ queryKey: ["commandes"] });
    queryClient.invalidateQueries({ queryKey: ["services"] });
    if (devisVersions?.id) {
      queryClient.invalidateQueries({ queryKey: ["devis-versions", devisVersions.id] });
    }
  }

  const creer = useMutation({
    mutationFn: () =>
      api("/api/devis", {
        method: "POST",
        body: {
          clientId: Number(clientId),
          notes: notes.trim() || null,
          lignes,
        },
      }),
    onSuccess: (res) => {
      setLignes([]);
      setClientId("");
      setNotes("");
      setErreur("");
      setMessage(`Devis ${res?.numero ?? ""} créé`);
      rafraichir();
    },
    onError: (e) => {
      setMessage("");
      setErreur(e.message);
    },
  });

  const modifier = useMutation({
    mutationFn: (payload) =>
      api(`/api/devis/${payload.id}`, {
        method: "PUT",
        body: {
          dateValidite: payload.dateValidite || null,
          notes: payload.notes?.trim() || null,
          lignes: payload.lignes,
        },
      }),
    onSuccess: (res) => {
      setEdition(null);
      setErreur("");
      setMessage(`Devis ${res?.numero ?? ""} mis à jour`);
      rafraichir();
    },
    onError: (e) => {
      setMessage("");
      setErreur(e.message);
    },
  });

  const creerVersion = useMutation({
    mutationFn: () =>
      api(`/api/devis/${devisVersions.id}/versions`, {
        method: "POST",
        body: { commentaire: commentaireVersion.trim() || null },
      }),
    onSuccess: (v) => {
      setCommentaireVersion("");
      setErreur("");
      setMessage(`Version v${v?.numeroVersion ?? ""} enregistrée`);
      rafraichir();
    },
    onError: (e) => {
      setMessage("");
      setErreur(e.message);
    },
  });

  const envoyer = useMutation({
    mutationFn: (id) => api(`/api/devis/${id}/envoyer`, { method: "POST" }),
    onSuccess: (res, id) => {
      const dev = (devisQ.data ?? []).find((item) => item.id === id);
      setErreur("");
      setMessage(
        res?.destinataire
          ? `E-mail envoyé avec succès (${res.destinataire})`
          : `E-mail envoyé avec succès${dev?.numero ? ` (${dev.numero})` : ""}`
      );
      rafraichir();
    },
    onError: (e) => {
      setMessage("");
      setErreur(e.message);
    },
  });

  const changerEtat = useMutation({
    mutationFn: ({ id, etat }) =>
      api(`/api/devis/${id}/etat`, { method: "PATCH", body: { etat } }),
    onSuccess: (_, { etat }) => {
      setErreur("");
      setMessage(`Devis mis à jour : ${etat}`);
      rafraichir();
    },
    onError: (e) => {
      setMessage("");
      setErreur(e.message);
    },
  });

  const transformer = useMutation({
    mutationFn: (id) => api(`/api/commandes/depuis-devis/${id}`, { method: "POST" }),
    onSuccess: (c, id) => {
      setTransformes((prev) => ({
        ...prev,
        [id]: c?.numero ?? "Commandé",
      }));
      if (c) {
        queryClient.setQueryData(["commandes"], (old) => {
          const list = Array.isArray(old) ? old : [];
          const exists = list.some((item) => item.id === c.id);
          return exists ? list : [...list, c];
        });
      }
      setErreur("");
      setMessage(`Commande ${c?.numero ?? ""} créée`);
      rafraichir();
    },
    onError: (e) => {
      setMessage("");
      setErreur(e.message);
    },
  });

  const produitsActifs = (produitsQ.data ?? []).filter((p) => p.actif !== false);
  const servicesActifs = (servicesQ.data ?? []).filter((s) => s.actif !== false);

  const nomClient = (id) => clientsQ.data?.find((c) => c.id === id)?.nom ?? id;
  const nomProduit = (id) => produitsQ.data?.find((p) => p.id === id)?.nom ?? `#${id}`;
  const nomService = (id) => servicesQ.data?.find((s) => s.id === id)?.designation ?? `#${id}`;

  const stats = useMemo(() => {
    const list = devisQ.data ?? [];
    const total = list.length;
    const acceptes = list.filter((d) => d.etat === "ACCEPTE").length;
    const enAttente = list.filter(
      (d) => d.etat === "EN_PREPARATION" || d.etat === "ENVOYE"
    ).length;
    return { total, acceptes, enAttente };
  }, [devisQ.data]);

  function libelleLigne(l) {
    if (l.serviceId != null) {
      return `[Service] ${l.designation ?? nomService(l.serviceId)}`;
    }
    return `[Produit] ${l.designation ?? nomProduit(l.produitId)}`;
  }

  function ajouterLigne() {
    const qte = Math.max(1, Number(quantite) || 1);
    if (typeLigne === "PRODUIT") {
      if (!produitId) return;
      const p = produitsActifs.find((item) => String(item.id) === String(produitId));
      setLignes([
        ...lignes,
        {
          produitId: Number(produitId),
          serviceId: null,
          designation: p?.nom ?? "",
          prixUnitaire: Number(p?.prixVente ?? 0),
          tauxTva: Number(p?.tauxTva ?? 20),
          quantite: qte,
        },
      ]);
      setProduitId("");
    } else {
      if (!serviceId) return;
      const s = servicesActifs.find((item) => String(item.id) === String(serviceId));
      setLignes([
        ...lignes,
        {
          produitId: null,
          serviceId: Number(serviceId),
          designation: s?.designation ?? "",
          prixUnitaire: Number(s?.tarif ?? 0),
          tauxTva: Number(s?.tauxTva ?? 20),
          quantite: qte,
        },
      ]);
      setServiceId("");
    }
    setQuantite(1);
  }

  async function ouvrirEdition(d) {
    setErreur("");
    setDevisVersions(null);
    try {
      const detail = await api(`/api/devis/${d.id}`);
      const lignesInit = Array.isArray(detail.lignes)
        ? detail.lignes
            .filter((l) => l.produitId != null || l.serviceId != null)
            .map((l) => ({
              produitId: l.produitId ?? null,
              serviceId: l.serviceId ?? null,
              quantite: l.quantite,
              designation: l.designation,
              prixUnitaire: l.prixUnitaire,
              tauxTva: l.tauxTva,
              remise: l.remise ?? 0,
            }))
        : [];
      setEdition({
        id: detail.id,
        numero: detail.numero,
        dateValidite: detail.dateValidite ?? "",
        notes: detail.notes ?? "",
        lignes: lignesInit,
      });
      setEditTypeLigne("PRODUIT");
      setEditProduitId("");
      setEditServiceId("");
      setEditQuantite(1);
    } catch (e) {
      setErreur(e.message);
    }
  }

  function ouvrirVersions(d) {
    setEdition(null);
    setDevisVersions(d);
    setCommentaireVersion("");
    setErreur("");
  }

  function ajouterLigneEdition() {
    const qte = Math.max(1, Number(editQuantite) || 1);
    if (!edition) return;

    if (editTypeLigne === "PRODUIT") {
      if (!editProduitId) return;
      const p = produitsActifs.find((item) => String(item.id) === String(editProduitId));
      setEdition({
        ...edition,
        lignes: [
          ...edition.lignes,
          {
            produitId: Number(editProduitId),
            serviceId: null,
            designation: p?.nom ?? "",
            prixUnitaire: Number(p?.prixVente ?? 0),
            tauxTva: Number(p?.tauxTva ?? 20),
            quantite: qte,
          },
        ],
      });
      setEditProduitId("");
    } else {
      if (!editServiceId) return;
      const s = servicesActifs.find((item) => String(item.id) === String(editServiceId));
      setEdition({
        ...edition,
        lignes: [
          ...edition.lignes,
          {
            produitId: null,
            serviceId: Number(editServiceId),
            designation: s?.designation ?? "",
            prixUnitaire: Number(s?.tarif ?? 0),
            tauxTva: Number(s?.tauxTva ?? 20),
            quantite: qte,
          },
        ],
      });
      setEditServiceId("");
    }
    setEditQuantite(1);
  }

  if (devisQ.isLoading) return <p>Chargement...</p>;
  if (devisQ.error) return <p style={{ color: "#b91c1c" }}>{devisQ.error.message}</p>;

  const commandesParDevis = {};
  for (const cmd of commandesQ.data ?? []) {
    const devId =
      cmd.devisId ?? cmd.devis_id ?? cmd.sourceDevisId ?? cmd.source_devis_id;
    if (devId != null) {
      commandesParDevis[Number(devId)] = cmd;
    }
  }

  const q = recherche.trim().toLowerCase();
  const devisFiltres = (devisQ.data ?? []).filter((d) => {
    if (filtreEtat && d.etat !== filtreEtat) return false;
    if (!q) return true;
    const clientNom = String(nomClient(d.clientId) ?? "").toLowerCase();
    return (
      String(d.numero ?? "").toLowerCase().includes(q) ||
      clientNom.includes(q) ||
      String(d.etat ?? "").toLowerCase().includes(q)
    );
  });

  const rows = devisFiltres.map((d) => {
    const badge = ETAT_BADGES[d.etat] ?? {
      bg: "#f3f4f6",
      color: "#374151",
      label: d.etat,
    };

    const cmdLiee = commandesParDevis[d.id];

    const estCommande =
      Boolean(transformes[d.id]) ||
      Boolean(cmdLiee) ||
      Boolean(d.commandeId) ||
      Boolean(d.transformeEnCommande) ||
      d.etat === "COMMANDE";

    const refCommande =
      transformes[d.id] || cmdLiee?.numero || d.numeroCommande || null;

    return {
      ...d,
      client: nomClient(d.clientId),
      version: `v${d.versionCourante ?? 1}`,
      etat: (
        <span
          style={{
            padding: "2px 8px",
            borderRadius: 999,
            fontSize: 12,
            fontWeight: 600,
            background: badge.bg,
            color: badge.color,
            whiteSpace: "nowrap",
          }}
        >
          {badge.label}
        </span>
      ),
      totalHt: formatDH(d.totalHt),
      totalTtc: formatDH(d.totalTtc),
      actions: (
        <div style={{ display: "flex", gap: 6, flexWrap: "wrap", alignItems: "center" }}>
          <button type="button" style={btnBase} onClick={() => ouvrirVersions(d)}>
            Versions
          </button>

          {d.etat !== "ACCEPTE" && d.etat !== "REFUSE" && !estCommande && (
            <button
              type="button"
              style={btnBase}
              onClick={() => ouvrirEdition(d)}
              disabled={modifier.isPending}
            >
              Modifier
            </button>
          )}

          {d.etat !== "ACCEPTE" && d.etat !== "REFUSE" && !estCommande && (
            <button
              type="button"
              style={btnBase}
              onClick={() => envoyer.mutate(d.id)}
              disabled={envoyer.isPending}
            >
              {d.etat === "ENVOYE" ? "Renvoyer e-mail" : "Envoyer e-mail"}
            </button>
          )}

          {d.etat !== "ACCEPTE" && d.etat !== "REFUSE" && !estCommande && (
            <button
              type="button"
              style={btnSuccess}
              onClick={() => changerEtat.mutate({ id: d.id, etat: "ACCEPTE" })}
              disabled={changerEtat.isPending}
            >
              Accepter
            </button>
          )}

          {d.etat === "ENVOYE" && !estCommande && (
            <button
              type="button"
              style={btnDanger}
              onClick={() => changerEtat.mutate({ id: d.id, etat: "REFUSE" })}
              disabled={changerEtat.isPending}
            >
              Refuser
            </button>
          )}

          {d.etat === "ACCEPTE" && !estCommande && (
            <button
              type="button"
              style={btnPrimary}
              onClick={() => transformer.mutate(d.id)}
              disabled={transformer.isPending}
            >
              Transformer en commande
            </button>
          )}

          {estCommande && (
            <span
              style={{
                padding: "2px 8px",
                borderRadius: 999,
                fontSize: 12,
                fontWeight: 600,
                background: "#fef3c7",
                color: "#92400e",
                whiteSpace: "nowrap",
              }}
            >
              Commandé{refCommande ? ` (${refCommande})` : ""}
            </span>
          )}
        </div>
      ),
    };
  });

  return (
    <>
      <div style={{ marginBottom: 16 }}>
        <h1 style={{ margin: 0 }}>Devis</h1>
      </div>

      <div style={{ display: "flex", gap: 12, flexWrap: "wrap", marginBottom: 18 }}>
        <div style={kpiCardStyle}>
          <div style={{ fontSize: 12, color: "#64748b" }}>Total devis</div>
          <div style={{ fontSize: 20, fontWeight: 700, color: "#0f172a" }}>{stats.total}</div>
        </div>
        <div style={kpiCardStyle}>
          <div style={{ fontSize: 12, color: "#64748b" }}>En attente</div>
          <div style={{ fontSize: 20, fontWeight: 700, color: "#075985" }}>{stats.enAttente}</div>
        </div>
        <div style={kpiCardStyle}>
          <div style={{ fontSize: 12, color: "#64748b" }}>Acceptés</div>
          <div style={{ fontSize: 20, fontWeight: 700, color: "#166534" }}>{stats.acceptes}</div>
        </div>
      </div>

      <div style={{ ...cardStyle, marginBottom: 20 }}>
        <h3 style={{ margin: "0 0 12px", fontSize: 15 }}>Nouveau devis</h3>
        <div style={{ display: "flex", gap: 10, flexWrap: "wrap", alignItems: "flex-end" }}>
          <label style={labelStyle}>
            Client *
            <select
              style={{ ...inputStyle, minWidth: 190 }}
              value={clientId}
              onChange={(e) => setClientId(e.target.value)}
            >
              <option value="">-- Client --</option>
              {clientsQ.data?.filter((c) => c.actif).map((c) => (
                <option key={c.id} value={c.id}>{c.code} - {c.nom}</option>
              ))}
            </select>
          </label>

          <label style={labelStyle}>
            Type
            <select
              style={inputStyle}
              value={typeLigne}
              onChange={(e) => {
                setTypeLigne(e.target.value);
                setProduitId("");
                setServiceId("");
              }}
            >
              <option value="PRODUIT">Produit</option>
              <option value="SERVICE">Service</option>
            </select>
          </label>

          <label style={labelStyle}>
            {typeLigne === "PRODUIT" ? "Produit" : "Service"}
            {typeLigne === "PRODUIT" ? (
              <select
                style={{ ...inputStyle, minWidth: 190 }}
                value={produitId}
                onChange={(e) => setProduitId(e.target.value)}
              >
                <option value="">-- Produit --</option>
                {produitsActifs.map((p) => (
                  <option key={p.id} value={p.id}>{p.code} - {p.nom}</option>
                ))}
              </select>
            ) : (
              <select
                style={{ ...inputStyle, minWidth: 220 }}
                value={serviceId}
                onChange={(e) => setServiceId(e.target.value)}
              >
                <option value="">-- Service --</option>
                {servicesActifs.map((s) => (
                  <option key={s.id} value={s.id}>
                    {s.code} - {s.designation} ({formatDH(s.tarif)})
                  </option>
                ))}
              </select>
            )}
          </label>

          <label style={labelStyle}>
            Qté
            <input
              type="number"
              min="1"
              value={quantite}
              onChange={(e) => setQuantite(e.target.value)}
              style={{ ...inputStyle, width: 78 }}
            />
          </label>

          <label style={labelStyle}>
            Notes
            <input
              type="text"
              placeholder="Optionnel"
              value={notes}
              onChange={(e) => setNotes(e.target.value)}
              style={{ ...inputStyle, minWidth: 180 }}
            />
          </label>

          <button type="button" style={btnBase} onClick={ajouterLigne}>
            + Ligne
          </button>
        </div>

        {lignes.length > 0 && (
          <ul
            style={{
              marginTop: 12,
              padding: "10px 14px 10px 28px",
              borderRadius: 8,
              background: "#f8fafc",
              border: "1px solid #e2e8f0",
            }}
          >
            {lignes.map((l, i) => (
              <li key={i} style={{ marginBottom: 4, fontSize: 13 }}>
                {libelleLigne(l)} x {l.quantite}{" "}
                <button
                  type="button"
                  style={btnDanger}
                  onClick={() => setLignes(lignes.filter((_, j) => j !== i))}
                >
                  Retirer
                </button>
              </li>
            ))}
          </ul>
        )}

        <div style={{ marginTop: 12 }}>
          <button
            type="button"
            style={btnPrimary}
            onClick={() => creer.mutate()}
            disabled={!clientId || lignes.length === 0 || creer.isPending}
          >
            {creer.isPending ? "Création..." : "Créer le devis"}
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
            style={{ ...inputStyle, minWidth: 240 }}
            placeholder="Rechercher (numéro, client, état)..."
            value={recherche}
            onChange={(e) => setRecherche(e.target.value)}
          />
          <select
            style={{ ...inputStyle, minWidth: 170 }}
            value={filtreEtat}
            onChange={(e) => setFiltreEtat(e.target.value)}
          >
            <option value="">Tous les états</option>
            {Object.entries(ETAT_BADGES).map(([key, cfg]) => (
              <option key={key} value={key}>
                {cfg.label}
              </option>
            ))}
          </select>
          <span style={{ marginLeft: "auto", fontSize: 13, color: "#64748b" }}>
            {rows.length} devis
          </span>
        </div>

        <DataTable
          colonnes={[
            { cle: "numero", titre: "Numéro" },
            { cle: "client", titre: "Client" },
            { cle: "version", titre: "Version" },
            { cle: "dateValidite", titre: "Valide jusqu'au" },
            { cle: "etat", titre: "État" },
            { cle: "totalHt", titre: "Total HT" },
            { cle: "totalTtc", titre: "Total TTC" },
            { cle: "actions", titre: "Actions" },
          ]}
          lignes={rows}
        />
      </div>

      {devisVersions && (
        <div onClick={() => setDevisVersions(null)} style={modalBackdropStyle}>
          <div onClick={(e) => e.stopPropagation()} style={modalCardStyle}>
            <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
              <h3 style={{ margin: 0, fontSize: 17 }}>Versions — {devisVersions.numero}</h3>
              <button type="button" style={btnBase} onClick={() => setDevisVersions(null)}>
                Fermer
              </button>
            </div>

            {devisVersions.etat !== "ACCEPTE" && (
              <div style={{ display: "flex", gap: 8, marginTop: 14, flexWrap: "wrap" }}>
                <input
                  type="text"
                  placeholder="Motif / commentaire du snapshot (optionnel)"
                  value={commentaireVersion}
                  onChange={(e) => setCommentaireVersion(e.target.value)}
                  style={{ ...inputStyle, flex: 1, minWidth: 220 }}
                />
                <button
                  type="button"
                  style={btnPrimary}
                  onClick={() => creerVersion.mutate()}
                  disabled={creerVersion.isPending}
                >
                  {creerVersion.isPending ? "Enregistrement..." : "Enregistrer une version"}
                </button>
              </div>
            )}

            {versionsQ.isLoading ? (
              <p style={{ marginTop: 14 }}>Chargement des versions...</p>
            ) : versionsQ.error ? (
              <p style={{ color: "#b91c1c", marginTop: 14 }}>{versionsQ.error.message}</p>
            ) : (
              <ul style={{ marginTop: 14, paddingLeft: 18 }}>
                {(versionsQ.data ?? []).map((v) => (
                  <li key={v.id} style={{ marginBottom: 6, fontSize: 13 }}>
                    <strong>v{v.numeroVersion}</strong> — {formatDH(v.totalTtc)}
                    {v.motif ? ` — ${v.motif}` : ""}
                    {v.createdAt ? ` (${formatDate(v.createdAt)})` : ""}
                  </li>
                ))}
                {(versionsQ.data ?? []).length === 0 && <li>Aucune version enregistrée.</li>}
              </ul>
            )}
          </div>
        </div>
      )}

      {edition && (
        <div onClick={() => setEdition(null)} style={modalBackdropStyle}>
          <div onClick={(e) => e.stopPropagation()} style={modalCardStyle}>
            <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
              <h3 style={{ margin: 0, fontSize: 17 }}>Modifier {edition.numero}</h3>
              <button type="button" style={btnBase} onClick={() => setEdition(null)}>
                Fermer
              </button>
            </div>

            <div style={{ display: "flex", gap: 12, flexWrap: "wrap", marginTop: 14 }}>
              <label style={labelStyle}>
                Validité
                <input
                  type="date"
                  style={inputStyle}
                  value={edition.dateValidite}
                  onChange={(e) => setEdition({ ...edition, dateValidite: e.target.value })}
                />
              </label>
              <label style={{ ...labelStyle, flex: 1, minWidth: 220 }}>
                Notes
                <input
                  type="text"
                  style={inputStyle}
                  value={edition.notes}
                  onChange={(e) => setEdition({ ...edition, notes: e.target.value })}
                />
              </label>
            </div>

            <div style={{ display: "flex", gap: 8, flexWrap: "wrap", marginTop: 14, alignItems: "flex-end" }}>
              <select
                style={inputStyle}
                value={editTypeLigne}
                onChange={(e) => {
                  setEditTypeLigne(e.target.value);
                  setEditProduitId("");
                  setEditServiceId("");
                }}
              >
                <option value="PRODUIT">Produit</option>
                <option value="SERVICE">Service</option>
              </select>

              {editTypeLigne === "PRODUIT" ? (
                <select
                  style={{ ...inputStyle, flex: 1, minWidth: 180 }}
                  value={editProduitId}
                  onChange={(e) => setEditProduitId(e.target.value)}
                >
                  <option value="">-- Ajouter un produit --</option>
                  {produitsActifs.map((p) => (
                    <option key={p.id} value={p.id}>{p.code} - {p.nom}</option>
                  ))}
                </select>
              ) : (
                <select
                  style={{ ...inputStyle, flex: 1, minWidth: 200 }}
                  value={editServiceId}
                  onChange={(e) => setEditServiceId(e.target.value)}
                >
                  <option value="">-- Ajouter un service --</option>
                  {servicesActifs.map((s) => (
                    <option key={s.id} value={s.id}>
                      {s.code} - {s.designation} ({formatDH(s.tarif)})
                    </option>
                  ))}
                </select>
              )}

              <input
                type="number"
                min="1"
                value={editQuantite}
                onChange={(e) => setEditQuantite(e.target.value)}
                style={{ ...inputStyle, width: 78 }}
              />
              <button type="button" style={btnBase} onClick={ajouterLigneEdition}>
                Ajouter
              </button>
            </div>

            <ul
              style={{
                marginTop: 14,
                padding: "10px 14px 10px 28px",
                borderRadius: 8,
                background: "#f8fafc",
                border: "1px solid #e2e8f0",
              }}
            >
              {edition.lignes.map((l, i) => (
                <li key={i} style={{ marginBottom: 6, fontSize: 13 }}>
                  {libelleLigne(l)} x {l.quantite}{" "}
                  <button
                    type="button"
                    style={btnDanger}
                    onClick={() =>
                      setEdition({
                        ...edition,
                        lignes: edition.lignes.filter((_, j) => j !== i),
                      })
                    }
                  >
                    Retirer
                  </button>
                </li>
              ))}
              {edition.lignes.length === 0 && (
                <li style={{ fontSize: 13, color: "#64748b" }}>Aucune ligne dans ce devis.</li>
              )}
            </ul>

            <div style={{ display: "flex", justifyContent: "flex-end", gap: 8, marginTop: 16 }}>
              <button type="button" style={btnBase} onClick={() => setEdition(null)}>
                Annuler
              </button>
              <button
                type="button"
                style={btnPrimary}
                onClick={() => modifier.mutate(edition)}
                disabled={modifier.isPending || edition.lignes.length === 0}
              >
                {modifier.isPending ? "Enregistrement..." : "Enregistrer les modifications"}
              </button>
            </div>
          </div>
        </div>
      )}
    </>
  );
}