import { useState } from "react";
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

function formatDH(val) {
  if (val === null || val === undefined || val === "") return "-";
  const num = Number(val);
  if (Number.isNaN(num)) return String(val);
  return `${num.toLocaleString("fr-FR", {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  })} DH`;
}

export default function Devis() {
  const queryClient = useQueryClient();

  // Création
  const [clientId, setClientId] = useState("");
  const [typeLigne, setTypeLigne] = useState("PRODUIT"); // "PRODUIT" | "SERVICE"
  const [produitId, setProduitId] = useState("");
  const [serviceId, setServiceId] = useState("");
  const [quantite, setQuantite] = useState(1);
  const [notes, setNotes] = useState("");
  const [lignes, setLignes] = useState([]);

  // Édition
  const [edition, setEdition] = useState(null);
  const [editTypeLigne, setEditTypeLigne] = useState("PRODUIT");
  const [editProduitId, setEditProduitId] = useState("");
  const [editServiceId, setEditServiceId] = useState("");
  const [editQuantite, setEditQuantite] = useState(1);

  // Versions
  const [devisVersions, setDevisVersions] = useState(null);
  const [commentaireVersion, setCommentaireVersion] = useState("");

  // Devis déjà transformés en commande (clé: id devis -> numéro commande)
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
    onSuccess: () => {
      setLignes([]);
      setClientId("");
      setNotes("");
      setErreur("");
      setMessage("Devis créé");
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
    onSuccess: (res) => {
      setErreur("");
      setMessage(
        res?.destinataire
          ? `Email a envoyer avec succes (${res.destinataire})`
          : "Email a envoyer avec succes"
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
  if (devisQ.error) return <p style={{ color: "red" }}>{devisQ.error.message}</p>;

  const commandesParDevis = {};
  for (const cmd of commandesQ.data ?? []) {
    const devId =
      cmd.devisId ?? cmd.devis_id ?? cmd.sourceDevisId ?? cmd.source_devis_id;
    if (devId != null) {
      commandesParDevis[Number(devId)] = cmd;
    }
  }

  const rows = devisQ.data.map((d) => {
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
          <button
            type="button"
            onClick={() => ouvrirVersions(d)}
            style={{ whiteSpace: "nowrap" }}
          >
            Versions
          </button>

          {d.etat !== "ACCEPTE" && d.etat !== "REFUSE" && !estCommande && (
            <button
              onClick={() => ouvrirEdition(d)}
              disabled={modifier.isPending}
              style={{ whiteSpace: "nowrap" }}
            >
              Modifier
            </button>
          )}

          {d.etat !== "ACCEPTE" && d.etat !== "REFUSE" && !estCommande && (
            <button
              onClick={() => envoyer.mutate(d.id)}
              disabled={envoyer.isPending}
              style={{ whiteSpace: "nowrap" }}
            >
              {d.etat === "ENVOYE" ? "Renvoyer e-mail" : "Envoyer e-mail"}
            </button>
          )}

          {d.etat !== "ACCEPTE" && d.etat !== "REFUSE" && !estCommande && (
            <button
              onClick={() => changerEtat.mutate({ id: d.id, etat: "ACCEPTE" })}
              disabled={changerEtat.isPending}
              style={{ whiteSpace: "nowrap" }}
            >
              Accepter
            </button>
          )}

          {d.etat === "ENVOYE" && !estCommande && (
            <button
              onClick={() => changerEtat.mutate({ id: d.id, etat: "REFUSE" })}
              disabled={changerEtat.isPending}
              style={{ whiteSpace: "nowrap" }}
            >
              Refuser
            </button>
          )}

          {d.etat === "ACCEPTE" && !estCommande && (
            <button
              onClick={() => transformer.mutate(d.id)}
              disabled={transformer.isPending}
              style={{ whiteSpace: "nowrap" }}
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
      <h1>Devis</h1>

      <div style={{ marginBottom: 20, padding: 14, border: "1px solid #e5e7eb", borderRadius: 8 }}>
        <h3 style={{ marginTop: 0 }}>Nouveau devis</h3>
        <div style={{ display: "flex", gap: 8, flexWrap: "wrap", alignItems: "center" }}>
          <select value={clientId} onChange={(e) => setClientId(e.target.value)}>
            <option value="">-- Client --</option>
            {clientsQ.data?.filter((c) => c.actif).map((c) => (
              <option key={c.id} value={c.id}>{c.code} - {c.nom}</option>
            ))}
          </select>

          <select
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

          {typeLigne === "PRODUIT" ? (
            <select value={produitId} onChange={(e) => setProduitId(e.target.value)}>
              <option value="">-- Produit --</option>
              {produitsActifs.map((p) => (
                <option key={p.id} value={p.id}>{p.code} - {p.nom}</option>
              ))}
            </select>
          ) : (
            <select value={serviceId} onChange={(e) => setServiceId(e.target.value)}>
              <option value="">-- Service --</option>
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
            value={quantite}
            onChange={(e) => setQuantite(e.target.value)}
            style={{ width: 75 }}
          />

          <input
            type="text"
            placeholder="Notes (optionnel)"
            value={notes}
            onChange={(e) => setNotes(e.target.value)}
            style={{ minWidth: 180 }}
          />

          <button type="button" onClick={ajouterLigne}>Ajouter la ligne</button>
        </div>

        {lignes.length > 0 && (
          <ul style={{ marginTop: 10 }}>
            {lignes.map((l, i) => (
              <li key={i}>
                {libelleLigne(l)} x {l.quantite}{" "}
                <button type="button" onClick={() => setLignes(lignes.filter((_, j) => j !== i))}>
                  Retirer
                </button>
              </li>
            ))}
          </ul>
        )}

        <div style={{ marginTop: 10 }}>
          <button
            type="button"
            onClick={() => creer.mutate()}
            disabled={!clientId || lignes.length === 0 || creer.isPending}
          >
            {creer.isPending ? "Création..." : "Créer le devis"}
          </button>
        </div>

        {erreur && <p style={{ color: "red", marginBottom: 0 }}>{erreur}</p>}
        {message && <p style={{ color: "green", marginBottom: 0 }}>{message}</p>}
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

      {devisVersions && (
        <div
          style={{
            marginTop: 20,
            padding: 16,
            border: "1px solid #cbd5e1",
            borderRadius: 8,
            background: "#f8fafc",
          }}
        >
          <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
            <h3 style={{ margin: 0 }}>Versions — {devisVersions.numero}</h3>
            <button type="button" onClick={() => setDevisVersions(null)}>Fermer</button>
          </div>

          <div style={{ display: "flex", gap: 8, marginTop: 12, flexWrap: "wrap" }}>
            <input
              type="text"
              placeholder="Motif / commentaire du snapshot (optionnel)"
              value={commentaireVersion}
              onChange={(e) => setCommentaireVersion(e.target.value)}
              style={{ minWidth: 280 }}
            />
            <button
              type="button"
              onClick={() => creerVersion.mutate()}
              disabled={creerVersion.isPending}
            >
              {creerVersion.isPending ? "Enregistrement..." : "Enregistrer une version"}
            </button>
          </div>

          {versionsQ.isLoading ? (
            <p style={{ marginTop: 12 }}>Chargement des versions...</p>
          ) : versionsQ.error ? (
            <p style={{ color: "red", marginTop: 12 }}>{versionsQ.error.message}</p>
          ) : (
            <ul style={{ marginTop: 12 }}>
              {(versionsQ.data ?? []).map((v) => (
                <li key={v.id} style={{ marginBottom: 6 }}>
                  <strong>v{v.numeroVersion}</strong> — {formatDH(v.totalTtc)}
                  {v.motif ? ` — ${v.motif}` : ""}
                  {v.createdAt ? ` (${String(v.createdAt).replace("T", " ").slice(0, 16)})` : ""}
                </li>
              ))}
              {(versionsQ.data ?? []).length === 0 && <li>Aucune version enregistrée.</li>}
            </ul>
          )}
        </div>
      )}

      {edition && (
        <div
          style={{
            marginTop: 20,
            padding: 16,
            border: "1px solid #cbd5e1",
            borderRadius: 8,
            background: "#f8fafc",
          }}
        >
          <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
            <h3 style={{ margin: 0 }}>Modifier {edition.numero}</h3>
            <button type="button" onClick={() => setEdition(null)}>Fermer</button>
          </div>

          <div style={{ display: "flex", gap: 10, flexWrap: "wrap", marginTop: 12 }}>
            <label>
              Validité :{" "}
              <input
                type="date"
                value={edition.dateValidite}
                onChange={(e) => setEdition({ ...edition, dateValidite: e.target.value })}
              />
            </label>
            <label>
              Notes :{" "}
              <input
                type="text"
                value={edition.notes}
                onChange={(e) => setEdition({ ...edition, notes: e.target.value })}
                style={{ minWidth: 220 }}
              />
            </label>
          </div>

          <div style={{ display: "flex", gap: 8, flexWrap: "wrap", marginTop: 12 }}>
            <select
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
              <select value={editProduitId} onChange={(e) => setEditProduitId(e.target.value)}>
                <option value="">-- Ajouter un produit --</option>
                {produitsActifs.map((p) => (
                  <option key={p.id} value={p.id}>{p.code} - {p.nom}</option>
                ))}
              </select>
            ) : (
              <select value={editServiceId} onChange={(e) => setEditServiceId(e.target.value)}>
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
              style={{ width: 75 }}
            />
            <button type="button" onClick={ajouterLigneEdition}>Ajouter</button>
          </div>

          <ul style={{ marginTop: 10 }}>
            {edition.lignes.map((l, i) => (
              <li key={i}>
                {libelleLigne(l)} x {l.quantite}{" "}
                <button
                  type="button"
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
          </ul>

          <button
            type="button"
            onClick={() => modifier.mutate(edition)}
            disabled={modifier.isPending || edition.lignes.length === 0}
          >
            {modifier.isPending ? "Enregistrement..." : "Enregistrer les modifications"}
          </button>
        </div>
      )}
    </>
  );
}