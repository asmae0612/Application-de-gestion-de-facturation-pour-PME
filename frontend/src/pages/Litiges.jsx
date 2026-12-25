import { useMemo, useState } from "react";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import DataTable from "../components/DataTable";
import { api } from "../api/client";

const API_BASE = "http://localhost:7070";

export default function Litiges() {
  const queryClient = useQueryClient();

  const [factureId, setFactureId] = useState("");
  const [clientId, setClientId] = useState("");
  const [motif, setMotif] = useState("");
  const [description, setDescription] = useState("");
  const [montantConteste, setMontantConteste] = useState("");

  const [selectedId, setSelectedId] = useState(null);

  const [nouvelEtat, setNouvelEtat] = useState("EN_COURS_ANALYSE");
  const [decision, setDecision] = useState("");
  const [commentaireStatut, setCommentaireStatut] = useState("");

  const [texteCommentaire, setTexteCommentaire] = useState("");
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
    return (facturesQ.data ?? []).filter(
      (f) =>
        String(f.clientId) === String(clientId) &&
        !["BROUILLON", "ANNULEE"].includes(f.statut)
    );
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

  function rafraichir() {
    queryClient.invalidateQueries({ queryKey: ["litiges"] });
    if (selectedId) {
      queryClient.invalidateQueries({ queryKey: ["litige", selectedId] });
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
      setMotif("");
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
      setDecision("");
      setCommentaireStatut("");
      setErreur("");
      setMessage("Statut et décision mis à jour");
      rafraichir();
    },
    onError: (e) => setErreur(e.message),
  });

  const ajouterCommentaire = useMutation({
    mutationFn: () =>
      api(`/api/litiges/${selectedId}/commentaires`, {
        method: "POST",
        body: {
          texte: texteCommentaire.trim(),
        },
      }),
    onSuccess: () => {
      setTexteCommentaire("");
      setErreur("");
      setMessage("Commentaire ajouté");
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
          if (l.statut) setNouvelEtat(l.statut);
          setErreur("");
          setMessage("");
        }}
      >
        Détails / Historique
      </button>
    ),
  }));

  const detail = detailQ.data ?? litigesQ.data?.find((l) => l.id === selectedId);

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
                ? "-- Aucune facture pour ce client --"
                : "-- Facture du client --"}
          </option>
          {facturesClient.map((f) => (
            <option key={f.id} value={f.id}>
              {f.numero ?? `Facture #${f.id}`} ({f.statut}) —{" "}
              {Number(f.montantTtc ?? f.totalTtc ?? 0).toFixed(2)} DH
            </option>
          ))}
        </select>{" "}
        <input
          type="text"
          placeholder="Motif"
          value={motif}
          onChange={(e) => setMotif(e.target.value)}
        />{" "}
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
              <option value="OUVERT">OUVERT</option>
              <option value="EN_COURS_ANALYSE">EN_COURS_ANALYSE</option>
              <option value="RESOLU">RESOLU</option>
              <option value="CLOS">CLOS</option>
            </select>{" "}
            <input
              type="text"
              placeholder="Décision (ex. PAIEMENT_EXIGE, AVOIR...)"
              value={decision}
              onChange={(e) => setDecision(e.target.value)}
            />{" "}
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
            <h4>Ajouter un commentaire</h4>
            <input
              type="text"
              placeholder="Écrire un commentaire..."
              value={texteCommentaire}
              onChange={(e) => setTexteCommentaire(e.target.value)}
              style={{ width: 320 }}
            />{" "}
            <button
              onClick={() => ajouterCommentaire.mutate()}
              disabled={!texteCommentaire.trim() || ajouterCommentaire.isPending}
            >
              Ajouter le commentaire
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

            <ul>
              {(detail.pieces ?? []).map((p, i) => (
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
          </div>

          <div>
            <h4>Historique</h4>
            <ul>
              {(detail.historique ?? []).map((h, i) => (
                <li key={h.id ?? i}>
                  [{h.dateAction ?? ""}]{" "}
                  {(h.ancienStatut ?? h.ancienEtat) || (h.nouveauStatut ?? h.nouvelEtat)
                    ? `${h.ancienStatut ?? h.ancienEtat ?? "-"} → ${
                        h.nouveauStatut ?? h.nouvelEtat ?? "-"
                      }`
                    : "Action"}
                  {h.decision ? ` | Décision : ${h.decision}` : ""}
                  {h.commentaire ? ` — ${h.commentaire}` : ""}
                </li>
              ))}
            </ul>
          </div>
        </div>
      )}
    </>
  );
}