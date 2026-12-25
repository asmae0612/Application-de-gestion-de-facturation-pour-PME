import { useMemo, useState } from "react";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import DataTable from "../components/DataTable";
import { api } from "../api/client";

const API_BASE = "http://localhost:7070";

const STATUTS_LITIGE = [
  "OUVERT",
  "EN_COURS",
  "EN_ATTENTE_CLIENT",
  "RESOLU",
  "CLOS",
];

const STATUTS_EXCLUS_LITIGE = new Set([
  "BROUILLON",
  "ANNULEE",
  "PAYEE",
  "AVOIR_EMIS",
]);

const SITUATIONS_LITIGE = [
  {
    value: "LIVRAISON_NON_CONFORME",
    label: "Livraison non conforme ou abîmée",
    descriptionDefault: "Produit cassé, incomplet ou différent de la facture.",
  },
  {
    value: "DESACCORD_MONTANT",
    label: "Désaccord sur le montant facturé",
    descriptionDefault: "Contestation du prix, d'une remise manquante ou du reste à payer.",
  },
];

const DECISIONS_LITIGE = [
  { value: "", label: "-- Décision (optionnel) --" },
  { value: "AVOIR_EMIS", label: "Avoir émis" },
  { value: "PAIEMENT_EXIGE", label: "Paiement exigé" },
  { value: "REJETE", label: "Rejeté" },
];

export default function Litiges() {
  const queryClient = useQueryClient();

  const [factureId, setFactureId] = useState("");
  const [clientId, setClientId] = useState("");
  const [motif, setMotif] = useState(SITUATIONS_LITIGE[0].label);
  const [description, setDescription] = useState("");
  const [montantConteste, setMontantConteste] = useState("");

  const [selectedId, setSelectedId] = useState(null);

  const [nouvelEtat, setNouvelEtat] = useState("EN_COURS");
  const [decision, setDecision] = useState("");
  const [commentaireStatut, setCommentaireStatut] = useState("");

  const [fichier, setFichier] = useState(null);

  const [erreur, setErreur] = useState("");
  const [message, setMessage] = useState("");

  const litigesQ = useQuery({
    queryKey: ["litiges"],
    queryFn: () => api("/api/litiges"),
  });

  const detailQ = useQuery({
    queryKey: ["litige", selectedId],
    queryFn: () => api(`/api/litiges/${selectedId}`),
    enabled: Boolean(selectedId),
  });

  const historiqueQ = useQuery({
    queryKey: ["litige-historique", selectedId],
    queryFn: () => api(`/api/litiges/${selectedId}/historique`),
    enabled: Boolean(selectedId),
  });

  const piecesQ = useQuery({
    queryKey: ["litige-pieces", selectedId],
    queryFn: () => api(`/api/litiges/${selectedId}/pieces`),
    enabled: Boolean(selectedId),
  });

  const clientsQ = useQuery({
    queryKey: ["clients"],
    queryFn: () => api("/api/clients"),
  });

  const facturesQ = useQuery({
    queryKey: ["factures"],
    queryFn: () => api("/api/factures"),
  });

  const facturesClient = useMemo(() => {
    if (!clientId) return [];
    return (facturesQ.data ?? []).filter((f) => {
      if (String(f.clientId) !== String(clientId)) return false;
      const statut = String(f.statut ?? "").toUpperCase();
      if (STATUTS_EXCLUS_LITIGE.has(statut) || f.type === "AVOIR") return false;
      const reste =
        f.resteAPayer ??
        Number(f.montantTtc ?? f.totalTtc ?? 0) -
          Number(f.montantPaye ?? 0) -
          Number(f.montantAvoir ?? 0);
      return Number(reste) > 0;
    });
  }, [facturesQ.data, clientId]);

  function handleClientChange(nouveauClientId) {
    setClientId(nouveauClientId);
    setFactureId("");
    setMontantConteste("");
  }

  function handleFactureChange(nouvelleFactureId) {
    setFactureId(nouvelleFactureId);
    const fac = (facturesQ.data ?? []).find(
      (f) => String(f.id) === String(nouvelleFactureId)
    );
    if (fac) {
      const reste = Math.max(
        0,
        Number(fac.montantTtc ?? fac.totalTtc ?? 0) -
          Number(fac.montantPaye ?? 0) -
          Number(fac.montantAvoir ?? 0)
      );
      setMontantConteste(reste.toFixed(2));
    }
  }

  function handleSituationChange(nouveauLabel) {
    setMotif(nouveauLabel);
    const sit = SITUATIONS_LITIGE.find((s) => s.label === nouveauLabel);
    if (sit && !description.trim()) {
      setDescription(sit.descriptionDefault);
    }
  }

  function rafraichir() {
    queryClient.invalidateQueries({ queryKey: ["litiges"] });
    queryClient.invalidateQueries({ queryKey: ["factures"] });
    if (selectedId) {
      queryClient.invalidateQueries({ queryKey: ["litige", selectedId] });
      queryClient.invalidateQueries({ queryKey: ["litige-historique", selectedId] });
      queryClient.invalidateQueries({ queryKey: ["litige-pieces", selectedId] });
    }
  }

  const ouvrir = useMutation({
    mutationFn: () =>
      api("/api/litiges", {
        method: "POST",
        body: {
          factureId: Number(factureId),
          clientId: Number(clientId),
          motif: motif.trim() || null,
          description: description.trim() || null,
          montantConteste: montantConteste !== "" ? Number(montantConteste) : null,
          statut: "OUVERT",
          dateOuverture: new Date().toISOString().slice(0, 10),
        },
      }),
    onSuccess: (created) => {
      setFactureId("");
      setClientId("");
      setMotif(SITUATIONS_LITIGE[0].label);
      setDescription("");
      setMontantConteste("");
      setErreur("");
      setMessage("Litige ouvert");
      if (created?.id) {
        setSelectedId(created.id);
      }
      rafraichir();
    },
    onError: (e) => setErreur(e.message),
  });

  const mettreAJourStatut = useMutation({
    mutationFn: () =>
      api(`/api/litiges/${selectedId}/statut`, {
        method: "PATCH",
        body: {
          statut: nouvelEtat,
          decision: decision.trim() || null,
          commentaire: commentaireStatut.trim() || null,
        },
      }),
    onSuccess: () => {
      setCommentaireStatut("");
      setErreur("");
      setMessage("Statut et décision mis à jour");
      rafraichir();
    },
    onError: (e) => setErreur(e.message),
  });

  const ajouterPiece = useMutation({
    mutationFn: async () => {
      const formData = new FormData();
      formData.append("fichier", fichier);

      const token = localStorage.getItem("token");
      const res = await fetch(`${API_BASE}/api/litiges/${selectedId}/pieces`, {
        method: "POST",
        headers: token ? { Authorization: `Bearer ${token}` } : {},
        body: formData,
      });

      if (!res.ok) {
        const err = await res.json().catch(() => ({}));
        throw new Error(err.error || `Erreur ${res.status}`);
      }
      return res.json();
    },
    onSuccess: () => {
      setFichier(null);
      setErreur("");
      setMessage("Pièce justificative ajoutée");
      rafraichir();
    },
    onError: (e) => setErreur(e.message),
  });

  async function telechargerPiece(litigeId, piece) {
    try {
      setErreur("");
      const token = localStorage.getItem("token");
      const res = await fetch(`${API_BASE}/api/litiges/${litigeId}/pieces/${piece.id}`, {
        headers: token ? { Authorization: `Bearer ${token}` } : {},
      });
      if (!res.ok) {
        const err = await res.json().catch(() => ({}));
        throw new Error(err.error || `Erreur ${res.status}`);
      }
      const blob = await res.blob();
      const url = window.URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = url;
      a.download = piece.nomFichier || `piece-${piece.id}`;
      document.body.appendChild(a);
      a.click();
      a.remove();
      window.URL.revokeObjectURL(url);
    } catch (e) {
      setErreur(e.message);
    }
  }

  if (litigesQ.isLoading) return <p>Chargement...</p>;
  if (litigesQ.error) return <p style={{ color: "red" }}>{litigesQ.error.message}</p>;

  const nomClient = (id) => clientsQ.data?.find((c) => c.id === id)?.nom ?? id;
  const refFacture = (id) =>
    facturesQ.data?.find((f) => f.id === id)?.numero ?? (id ? `#${id}` : "-");

  const rows = (litigesQ.data ?? []).map((l) => ({
    ...l,
    client: nomClient(l.clientId),
    facture: refFacture(l.factureId),
    actions: (
      <button
        onClick={() => {
          setSelectedId(l.id);
          setNouvelEtat(l.statut || "EN_COURS");
          setDecision(l.decision ?? "");
          setCommentaireStatut("");
          setErreur("");
          setMessage("");
        }}
      >
        Détails / Historique
      </button>
    ),
  }));

  const detail = detailQ.data ?? litigesQ.data?.find((l) => l.id === selectedId);
  const decisionConnue = DECISIONS_LITIGE.some((d) => d.value === (detail?.decision ?? ""));
  const piecesItems = piecesQ.data ?? detail?.pieces ?? [];
  const historiqueItems = historiqueQ.data ?? detail?.historique ?? [];

  return (
    <>
      <h1>Litiges</h1>

      <div style={{ marginBottom: 24 }}>
        <h3>Ouvrir un litige</h3>
        <select value={clientId} onChange={(e) => handleClientChange(e.target.value)}>
          <option value="">-- Client --</option>
          {clientsQ.data?.map((c) => (
            <option key={c.id} value={c.id}>
              {c.code ? `${c.code} - ` : ""}
              {c.nom}
            </option>
          ))}
        </select>{" "}
        <select
          value={factureId}
          onChange={(e) => handleFactureChange(e.target.value)}
          disabled={!clientId || facturesClient.length === 0}
        >
          <option value="">
            {!clientId
              ? "-- Choisir un client d'abord --"
              : facturesClient.length === 0
                ? "-- Aucune facture ouverte pour ce client --"
                : "-- Facture du client --"}
          </option>
          {facturesClient.map((f) => (
            <option key={f.id} value={f.id}>
              {f.numero ?? `Facture #${f.id}`} ({f.statut}) —{" "}
              {Number(f.montantTtc ?? f.totalTtc ?? 0).toFixed(2)} DH
            </option>
          ))}
        </select>{" "}
        <select value={motif} onChange={(e) => handleSituationChange(e.target.value)}>
          {SITUATIONS_LITIGE.map((s) => (
            <option key={s.value} value={s.label}>
              {s.label}
            </option>
          ))}
        </select>{" "}
        <input
          type="number"
          step="0.01"
          placeholder="Montant contesté"
          value={montantConteste}
          onChange={(e) => setMontantConteste(e.target.value)}
          style={{ width: 140 }}
        />{" "}
        <input
          type="text"
          placeholder="Description"
          value={description}
          onChange={(e) => setDescription(e.target.value)}
          style={{ width: 240 }}
        />{" "}
        <button
          onClick={() => ouvrir.mutate()}
          disabled={!clientId || !factureId || ouvrir.isPending}
        >
          Créer le litige
        </button>

        {erreur && <p style={{ color: "red" }}>{erreur}</p>}
        {message && <p style={{ color: "green" }}>{message}</p>}
      </div>

      <DataTable
        colonnes={[
          { cle: "id", titre: "ID" },
          { cle: "numero", titre: "Numéro" },
          { cle: "facture", titre: "Facture" },
          { cle: "client", titre: "Client" },
          { cle: "motif", titre: "Motif" },
          { cle: "montantConteste", titre: "Montant contesté" },
          { cle: "statut", titre: "Statut" },
          { cle: "dateOuverture", titre: "Ouverture" },
          { cle: "actions", titre: "Actions" },
        ]}
        lignes={rows}
      />

      {detail && (
        <div style={{ marginTop: 24, padding: 16, border: "1px solid #ccc", borderRadius: 6 }}>
          <h3>
            Détail du litige #{detail.id}
            {detail.numero ? ` (${detail.numero})` : ""}
          </h3>

          <p>
            <strong>Statut :</strong> {detail.statut ?? "-"} |{" "}
            <strong>Décision :</strong> {detail.decision ?? "-"} |{" "}
            <strong>Montant contesté :</strong> {detail.montantConteste ?? "-"} |{" "}
            <strong>Motif :</strong> {detail.motif ?? "-"}
          </p>
          <p>{detail.description}</p>

          <div style={{ marginBottom: 16 }}>
            <h4>Mettre à jour le statut / Décision</h4>
            <select value={nouvelEtat} onChange={(e) => setNouvelEtat(e.target.value)}>
              {STATUTS_LITIGE.map((s) => (
                <option key={s} value={s}>
                  {s}
                </option>
              ))}
            </select>{" "}
            <select value={decision} onChange={(e) => setDecision(e.target.value)}>
              {DECISIONS_LITIGE.map((d) => (
                <option key={d.value} value={d.value}>
                  {d.label}
                </option>
              ))}
              {detail.decision && !decisionConnue && (
                <option value={detail.decision}>{detail.decision}</option>
              )}
            </select>{" "}
            <input
              type="text"
              placeholder="Commentaire"
              value={commentaireStatut}
              onChange={(e) => setCommentaireStatut(e.target.value)}
              style={{ width: 220 }}
            />{" "}
            <button
              onClick={() => mettreAJourStatut.mutate()}
              disabled={mettreAJourStatut.isPending}
            >
              Enregistrer
            </button>
          </div>

          <div style={{ marginBottom: 16 }}>
            <h4>Pièces justificatives</h4>
            <div style={{ marginBottom: 8 }}>
              <input
                key={fichier ? fichier.name : "empty"}
                type="file"
                onChange={(e) => setFichier(e.target.files?.[0] ?? null)}
              />{" "}
              <button
                onClick={() => ajouterPiece.mutate()}
                disabled={!fichier || ajouterPiece.isPending}
              >
                Envoyer la pièce
              </button>
            </div>

            {piecesQ.isLoading ? (
              <p>Chargement des pièces...</p>
            ) : (
              <ul>
                {piecesItems.map((p, i) => (
                  <li key={p.id ?? i} style={{ marginBottom: 4 }}>
                    {p.nomFichier} {p.chemin ? `(${p.chemin})` : ""}{" "}
                    {p.id && (
                      <button onClick={() => telechargerPiece(detail.id, p)}>
                        Télécharger
                      </button>
                    )}
                  </li>
                ))}
              </ul>
            )}
          </div>

          <div>
            <h4>Historique</h4>
            {historiqueQ.isLoading ? (
              <p>Chargement de l&apos;historique...</p>
            ) : historiqueQ.error ? (
              <p style={{ color: "red" }}>{historiqueQ.error.message}</p>
            ) : historiqueItems.length === 0 ? (
              <p style={{ color: "#666" }}>Aucune entrée d&apos;historique pour le moment.</p>
            ) : (
              <ul>
                {historiqueItems.map((h, i) => {
                  const date =
                    h.dateAction ?? h.date_action ?? h.createdAt ?? h.dateCreation ?? "";
                  const avant = h.ancienStatut ?? h.ancienEtat ?? h.ancien_statut;
                  const apres = h.nouveauStatut ?? h.nouvelEtat ?? h.nouveau_statut;
                  const texte = h.commentaire ?? h.texte ?? h.message;

                  return (
                    <li key={h.id ?? i}>
                      {date ? `[${date}] ` : ""}
                      {avant || apres ? `${avant ?? "-"} → ${apres ?? "-"}` : "Action"}
                      {h.decision ? ` | Décision : ${h.decision}` : ""}
                      {texte ? ` — ${texte}` : ""}
                    </li>
                  );
                })}
              </ul>
            )}
          </div>
        </div>
      )}
    </>
  );
}