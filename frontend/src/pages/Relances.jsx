import { useMemo, useState } from "react";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import DataTable from "../components/DataTable";
import { api } from "../api/client";

const NIVEAUX_RELANCE = [
  { value: 0, label: "Niveau 0 — Rappel" },
  { value: 1, label: "Niveau 1 — 1re relance" },
  { value: 2, label: "Niveau 2 — 2e relance" },
  { value: 3, label: "Niveau 3 — Mise en demeure / Escalade" },
];

function joursDeRetard(dateEcheance) {
  if (!dateEcheance) return 0;
  const [a, m, j] = String(dateEcheance).slice(0, 10).split("-").map(Number);
  if (!a || !m || !j) return 0;
  const auj = new Date();
  const ecart =
    Date.UTC(auj.getFullYear(), auj.getMonth(), auj.getDate()) -
    Date.UTC(a, m - 1, j);
  return Math.round(ecart / 86400000);
}

const getResteAPayer = (f) => Number(f?.resteAPayer ?? f?.reste_a_payer ?? 0);

const formatDH = (v) =>
  `${Number(v ?? 0).toLocaleString("fr-FR", {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  })} DH`;

export default function Relances() {
  const queryClient = useQueryClient();
  const [message, setMessage] = useState("");
  const [erreur, setErreur] = useState("");

  const [factureId, setFactureId] = useState("");
  const [niveauChoisi, setNiveauChoisi] = useState(1);
  const [commentaire, setCommentaire] = useState("");

  const creancesQ = useQuery({
    queryKey: ["creances"],
    queryFn: () => api("/api/factures/creances"),
  });
  const relancesQ = useQuery({
    queryKey: ["relances"],
    queryFn: () => api("/api/relances"),
  });
  const facturesQ = useQuery({
    queryKey: ["factures"],
    queryFn: () => api("/api/factures"),
  });
  const clientsQ = useQuery({
    queryKey: ["clients"],
    queryFn: () => api("/api/clients"),
  });

  const relancer = useMutation({
    mutationFn: ({ facture, niveau, note }) =>
      api(`/api/relances/facture/${facture.id}`, {
        method: "POST",
        body: {
          niveau: Number(niveau),
          commentaire: note?.trim() || null,
        },
      }),
    onSuccess: (r, { facture }) => {
      const ref = facture.numero ?? `#${facture.id}`;
      const nivLabel = r.niveau === 0 ? "Rappel" : `niveau ${r.niveau}`;
      setErreur("");
      setMessage(`Relance (${nivLabel}) enregistrée pour ${ref}`);
      setCommentaire("");
      queryClient.invalidateQueries({ queryKey: ["creances"] });
      queryClient.invalidateQueries({ queryKey: ["relances"] });
      queryClient.invalidateQueries({ queryKey: ["factures"] });
      queryClient.invalidateQueries({ queryKey: ["audit"] });
    },
    onError: (e) => {
      setMessage("");
      setErreur(e.message);
    },
  });

  const facturesImpayees = useMemo(() => {
    const source = creancesQ.data?.length ? creancesQ.data : facturesQ.data ?? [];
    return source.filter(
      (f) =>
        !["BROUILLON", "ANNULEE", "PAYEE"].includes(f.statut) &&
        getResteAPayer(f) > 0
    );
  }, [creancesQ.data, facturesQ.data]);

  const requetes = [creancesQ, relancesQ, facturesQ, clientsQ];
  if (requetes.some((q) => q.isLoading)) return <p>Chargement...</p>;
  const enEchec = requetes.find((q) => q.error);
  if (enEchec) return <p style={{ color: "red" }}>{enEchec.error.message}</p>;

  const nomClient = (id) => {
    const c = clientsQ.data.find((x) => x.id === id);
    return c ? [c.nom, c.prenom].filter(Boolean).join(" ") : `#${id}`;
  };
  const numeroFacture = (id) =>
    facturesQ.data.find((f) => f.id === id)?.numero ?? `#${id}`;

  const lancerRelance = (facture, niveau) => {
    if (!facture) return;
    const ref = facture.numero ?? `#${facture.id}`;
    const nivTexte = niveau === 0 ? "Rappel (niveau 0)" : `niveau ${niveau}`;
    if (window.confirm(`Envoyer une relance ${nivTexte} pour ${ref} ?`)) {
      relancer.mutate({ facture, niveau, note: commentaire });
    }
  };

  const enRetard = (creancesQ.data ?? [])
    .map((f) => ({
      ...f,
      resteNum: getResteAPayer(f),
      jours: joursDeRetard(f.dateEcheance),
    }))
    .filter((f) => f.jours > 0 && f.resteNum > 0)
    .map((f) => {
      const envoyees = (relancesQ.data ?? []).filter(
        (r) => r.factureId === f.id && r.statut === "ENVOYEE"
      );
      const dernierNiveau = envoyees.length
        ? Math.max(...envoyees.map((r) => r.niveau))
        : null;
      const ref = f.numero ?? `#${f.id}`;

      return {
        ...f,
        numero: ref,
        client: nomClient(f.clientId),
        reste: formatDH(f.resteNum),
        retard: `${f.jours} jour(s)`,
        niveau:
          dernierNiveau === null
            ? "Aucune"
            : dernierNiveau === 0
              ? "Rappel"
              : dernierNiveau,
        actions: (
          <button
            type="button"
            disabled={relancer.isPending}
            onClick={() => {
              setFactureId(String(f.id));
              lancerRelance(f, niveauChoisi);
            }}
          >
            Relancer (Niv. {niveauChoisi})
          </button>
        ),
      };
    });

  const factureSelectionnee = facturesImpayees.find(
    (f) => String(f.id) === String(factureId)
  );

  const historique = (relancesQ.data ?? []).map((r) => ({
    ...r,
    facture: numeroFacture(r.factureId),
    niveau: r.niveau === 0 ? "Rappel" : r.niveau,
  }));

  return (
    <>
      <h1>Relances</h1>
      {message && <p style={{ color: "green" }}>{message}</p>}
      {erreur && <p style={{ color: "red" }}>{erreur}</p>}

      <div
        style={{
          marginBottom: 20,
          padding: 12,
          border: "1px solid #ddd",
          borderRadius: 6,
        }}
      >
        <h3>Décision manuelle du financier</h3>
        <select
          value={factureId}
          onChange={(e) => setFactureId(e.target.value)}
        >
          <option value="">-- Choisir une facture impayée --</option>
          {facturesImpayees.map((f) => (
            <option key={f.id} value={f.id}>
              {f.numero ?? `#${f.id}`} — {nomClient(f.clientId)} (reste{" "}
              {formatDH(getResteAPayer(f))}, échéance {f.dateEcheance ?? "-"})
            </option>
          ))}
        </select>{" "}
        <select
          value={niveauChoisi}
          onChange={(e) => setNiveauChoisi(Number(e.target.value))}
        >
          {NIVEAUX_RELANCE.map((n) => (
            <option key={n.value} value={n.value}>
              {n.label}
            </option>
          ))}
        </select>{" "}
        <input
          type="text"
          placeholder="Commentaire (optionnel)"
          value={commentaire}
          onChange={(e) => setCommentaire(e.target.value)}
          style={{ width: 220 }}
        />{" "}
        <button
          type="button"
          disabled={!factureSelectionnee || relancer.isPending}
          onClick={() => lancerRelance(factureSelectionnee, niveauChoisi)}
        >
          Valider la relance
        </button>
      </div>

      <h3>Factures en retard</h3>
      {enRetard.length === 0 ? (
        <p>Aucune facture en retard.</p>
      ) : (
        <DataTable
          colonnes={[
            { cle: "numero", titre: "Facture" },
            { cle: "client", titre: "Client" },
            { cle: "dateEcheance", titre: "Échéance" },
            { cle: "retard", titre: "Retard" },
            { cle: "reste", titre: "Reste à payer" },
            { cle: "niveau", titre: "Dernier niveau" },
            { cle: "actions", titre: "Actions" },
          ]}
          lignes={enRetard}
        />
      )}

      <h3 style={{ marginTop: 28 }}>Historique des relances</h3>
      {historique.length === 0 ? (
        <p>Aucune relance envoyée.</p>
      ) : (
        <DataTable
          colonnes={[
            { cle: "dateRelance", titre: "Date" },
            { cle: "facture", titre: "Facture" },
            { cle: "niveau", titre: "Niveau" },
            { cle: "statut", titre: "Statut" },
            { cle: "commentaire", titre: "Commentaire" },
          ]}
          lignes={historique}
        />
      )}
    </>
  );
}