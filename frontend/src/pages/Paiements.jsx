import { useState } from "react";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import DataTable from "../components/DataTable";
import { api } from "../api/client";
import { peutEcrire } from "../roles";

const MODES = [
  ["ESPECES", "Espèces"],
  ["VIREMENT", "Virement"],
  ["CHEQUE", "Chèque"],
  ["CARTE", "Carte / en ligne"],
];

export default function Paiements() {
  const queryClient = useQueryClient();
  const ecriture = peutEcrire("paiements");
  const [factureId, setFactureId] = useState("");
  const [montant, setMontant] = useState("");
  const [mode, setMode] = useState("VIREMENT");
  const [reference, setReference] = useState("");
  const [erreur, setErreur] = useState("");
  const [message, setMessage] = useState("");

  const paiementsQ = useQuery({ queryKey: ["paiements"], queryFn: () => api("/api/paiements") });
  const creancesQ = useQuery({ queryKey: ["creances"], queryFn: () => api("/api/factures/creances") });
  const clientsQ = useQuery({ queryKey: ["clients"], queryFn: () => api("/api/clients") });

  const nomClient = (id) => clientsQ.data?.find((c) => c.id === id)?.nom ?? id;
  const ttc = (f) => Number(f.montantTtc ?? 0);
  const reste = (f) => ttc(f) - Number(f.montantPaye ?? 0) - Number(f.montantAvoir ?? 0);

  const factureChoisie = creancesQ.data?.find((f) => String(f.id) === String(factureId));

  const payer = useMutation({
    mutationFn: () =>
      api("/api/paiements", {
        method: "POST",
        // MODIFICATION 1 : noms attendus par le backend
        body: { factureId: Number(factureId), montant: Number(montant), modePaiement: mode, notes: reference },
      }),
    onSuccess: () => {
      setMessage("Paiement enregistré");
      setErreur("");
      setFactureId(""); setMontant(""); setReference("");
      ["paiements", "creances", "factures"].forEach((k) =>
        queryClient.invalidateQueries({ queryKey: [k] })
      );
    },
    onError: (e) => { setMessage(""); setErreur(e.message); },
  });

  if (paiementsQ.isLoading) return <p>Chargement...</p>;
  if (paiementsQ.error) return <p style={{ color: "red" }}>{paiementsQ.error.message}</p>;

  const totalCreances = (creancesQ.data || []).reduce((s, f) => s + reste(f), 0);
  const montantInvalide =
    !montant || Number(montant) <= 0 || (factureChoisie && Number(montant) > reste(factureChoisie));

  // MODIFICATION 2 : modeLibelle calculé depuis modePaiement
  const lignes = paiementsQ.data.map((p) => ({
    ...p,
    modeLibelle: MODES.find(([v]) => v === p.modePaiement)?.[1] ?? p.modePaiement,
  }));

  return (
    <>
      <h1>Paiements</h1>
      {erreur && <p style={{ color: "red" }}>{erreur}</p>}
      {message && <p style={{ color: "green" }}>{message}</p>}

      <p>
        Créances en attente : <b>{creancesQ.data?.length ?? 0}</b> facture(s), reste à encaisser :{" "}
        <b>{totalCreances.toFixed(2)} DH</b>
      </p>

      {ecriture && (
        <div style={{ marginBottom: 25, padding: 15, border: "1px solid #ccc", maxWidth: 520 }}>
          <h3>Enregistrer un paiement</h3>
          <select
            value={factureId}
            onChange={(e) => {
              setFactureId(e.target.value);
              const f = creancesQ.data?.find((x) => String(x.id) === e.target.value);
              setMontant(f ? reste(f).toFixed(2) : "");
            }}
          >
            <option value="">-- Facture --</option>
            {(creancesQ.data || []).map((f) => (
              <option key={f.id} value={f.id}>
                {f.numero} - {nomClient(f.clientId)} - reste {reste(f).toFixed(2)} DH
              </option>
            ))}
          </select>
          <br /><br />
          Montant :{" "}
          <input type="number" min="0" step="0.01" value={montant}
                 onChange={(e) => setMontant(e.target.value)} style={{ width: 120 }} /> DH
          {factureChoisie && <small> (max {reste(factureChoisie).toFixed(2)})</small>}
          <br /><br />
          <select value={mode} onChange={(e) => setMode(e.target.value)}>
            {MODES.map(([v, l]) => <option key={v} value={v}>{l}</option>)}
          </select>{" "}
          <input placeholder="Référence (n° chèque, virement...)" value={reference}
                 onChange={(e) => setReference(e.target.value)} style={{ width: 240 }} />
          <br /><br />
          <button onClick={() => payer.mutate()} disabled={!factureId || montantInvalide}>
            Enregistrer le paiement
          </button>
        </div>
      )}

      <h3>Historique</h3>
      <DataTable
        // MODIFICATION 3 : colonnes alignées sur le backend
        colonnes={[
          { cle: "datePaiement", titre: "Date" },
          { cle: "reference", titre: "Paiement" },
          { cle: "factures", titre: "Factures" },
          { cle: "montant", titre: "Montant" },
          { cle: "modeLibelle", titre: "Mode" },
          { cle: "notes", titre: "Référence saisie" },
        ]}
        lignes={lignes}
      />
    </>
  );
}