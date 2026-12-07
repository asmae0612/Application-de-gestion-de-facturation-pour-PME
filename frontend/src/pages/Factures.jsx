import { useState } from "react";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import DataTable from "../components/DataTable";
import { api } from "../api/client";

export default function Factures() {
  const queryClient = useQueryClient();
  const [filtre, setFiltre] = useState("");
  const [detailId, setDetailId] = useState(null);
  const [commandeId, setCommandeId] = useState("");
  const [delai, setDelai] = useState(30);
  const [erreur, setErreur] = useState("");
  const [message, setMessage] = useState("");

  const facturesQ = useQuery({
    queryKey: ["factures", filtre],
    queryFn: () => api("/api/factures" + (filtre ? `?statut=${filtre}` : "")),
  });
  const creancesQ = useQuery({ queryKey: ["creances"], queryFn: () => api("/api/factures/creances") });
  const clientsQ = useQuery({ queryKey: ["clients"], queryFn: () => api("/api/clients") });
  const commandesQ = useQuery({ queryKey: ["commandes"], queryFn: () => api("/api/commandes") });
  const detailQ = useQuery({
    queryKey: ["facture", detailId],
    queryFn: () => api(`/api/factures/${detailId}`),
    enabled: detailId !== null,
  });

  function rafraichir() {
    ["factures", "facture", "creances", "commandes"].forEach((k) =>
      queryClient.invalidateQueries({ queryKey: [k] })
    );
  }

  const creer = useMutation({
    mutationFn: () =>
      api(`/api/factures/depuis-commande/${commandeId}?delaiJours=${delai}`, { method: "POST" }),
    onSuccess: (f) => {
      setMessage(`Brouillon ${f.numero} créé`);
      setErreur("");
      setCommandeId("");
      rafraichir();
    },
    onError: (e) => { setMessage(""); setErreur(e.message); },
  });

  const valider = useMutation({
    mutationFn: (id) => api(`/api/factures/${id}/valider`, { method: "POST" }),
    onSuccess: (f) => {
      setMessage(`Facture ${f.numero} validée et verrouillée`);
      setErreur("");
      rafraichir();
    },
    onError: (e) => { setMessage(""); setErreur(e.message); },
  });

  if (facturesQ.isLoading) return <p>Chargement...</p>;
  if (facturesQ.error) return <p style={{ color: "red" }}>{facturesQ.error.message}</p>;

  const nomClient = (id) => clientsQ.data?.find((c) => c.id === id)?.nom ?? id;
  const aujourdhui = new Date().toISOString().slice(0, 10);
  const reste = (f) => (Number(f.montantTtc ?? f.totalTtc ?? 0) - Number(f.montantPaye ?? 0)).toFixed(2);

  // Commandes livrées qui n'ont pas encore de facture
  const dejaFacturees = new Set((facturesQ.data || []).map((f) => f.commandeId));
  const aFacturer = (commandesQ.data || []).filter(
    (c) => c.etat === "LIVREE" && !dejaFacturees.has(c.id)
  );

  const totalCreances = (creancesQ.data || []).reduce(
    (s, f) => s + Number(reste(f)), 0
  );

  const rows = facturesQ.data.map((f) => ({
    ...f,
    client: nomClient(f.clientId),
    ttc: f.montantTtc ?? f.totalTtc,
    restant: reste(f),
    retard:
      f.dateEcheance && f.dateEcheance < aujourdhui &&
      ["VALIDEE", "PARTIELLEMENT_PAYEE", "EN_RETARD"].includes(f.statut)
        ? "En retard" : "",
    actions: (
      <>
        <button onClick={() => setDetailId(f.id)}>Détail</button>{" "}
        {f.statut === "BROUILLON" && (
          <button onClick={() => valider.mutate(f.id)}>Valider</button>
        )}
      </>
    ),
  }));

  const couleur = { BROUILLON: "gray", VALIDEE: "blue", PAYEE: "green",
                    PARTIELLEMENT_PAYEE: "orange", EN_RETARD: "red", ANNULEE: "gray" };

  return (
    <>
      <h1>Factures</h1>
      {erreur && <p style={{ color: "red" }}>{erreur}</p>}
      {message && <p style={{ color: "green" }}>{message}</p>}

      <p>
        Créances en attente : <b>{creancesQ.data?.length ?? 0}</b> facture(s), reste à encaisser :{" "}
        <b>{totalCreances.toFixed(2)} DH</b>
      </p>

      <div style={{ marginBottom: 20 }}>
        <h3>Facturer une commande livrée</h3>
        <select value={commandeId} onChange={(e) => setCommandeId(e.target.value)}>
          <option value="">-- Commande LIVREE --</option>
          {aFacturer.map((c) => (
            <option key={c.id} value={c.id}>
              {c.numero} - {nomClient(c.clientId)} - {c.totalTtc} DH
            </option>
          ))}
        </select>{" "}
        Délai de paiement :{" "}
        <input type="number" min="0" value={delai} style={{ width: 60 }}
               onChange={(e) => setDelai(e.target.value)} /> jours{" "}
        <button onClick={() => creer.mutate()} disabled={!commandeId}>
          Créer le brouillon
        </button>
      </div>

      <div style={{ marginBottom: 10 }}>
        Filtrer :{" "}
        <select value={filtre} onChange={(e) => setFiltre(e.target.value)}>
          <option value="">Toutes</option>
          <option value="BROUILLON">Brouillon</option>
          <option value="VALIDEE">Validée</option>
          <option value="PARTIELLEMENT_PAYEE">Partiellement payée</option>
          <option value="PAYEE">Payée</option>
          <option value="EN_RETARD">En retard</option>
        </select>
      </div>

      <DataTable
        colonnes={[
          { cle: "numero", titre: "Numéro" },
          { cle: "client", titre: "Client" },
          { cle: "dateEmission", titre: "Émission" },
          { cle: "dateEcheance", titre: "Échéance" },
          { cle: "statut", titre: "Statut" },
          { cle: "ttc", titre: "Total TTC" },
          { cle: "restant", titre: "Reste à payer" },
          { cle: "retard", titre: "Alerte" },
          { cle: "actions", titre: "Actions" },
        ]}
        lignes={rows}
      />

      {detailId !== null && detailQ.data && (
        <div style={{ marginTop: 30 }}>
          <h3>
            Détail {detailQ.data.numero}{" "}
            <span style={{ color: couleur[detailQ.data.statut] }}>({detailQ.data.statut})</span>{" "}
            <button onClick={() => setDetailId(null)}>Fermer</button>
          </h3>
          {detailQ.data.statut !== "BROUILLON" && (
            <p><i>Facture validée : elle ne peut plus être modifiée. Une correction passe par un avoir.</i></p>
          )}
          <table border="1" cellPadding="6">
            <thead>
              <tr>
                <th>Désignation</th><th>Qté</th><th>Prix</th>
                <th>Remise %</th><th>TVA %</th><th>Total HT</th>
              </tr>
            </thead>
            <tbody>
              {detailQ.data.lignes.map((l) => (
                <tr key={l.id}>
                  <td>{l.designation}</td>
                  <td>{l.quantite}</td>
                  <td>{l.prixUnitaire}</td>
                  <td>{l.remise}</td>
                  <td>{l.tauxTva}</td>
                  <td>{l.totalHt}</td>
                </tr>
              ))}
            </tbody>
          </table>
          <p>
            HT : <b>{detailQ.data.montantHt ?? detailQ.data.totalHt}</b> | TVA :{" "}
            <b>{detailQ.data.montantTva ?? detailQ.data.totalTva}</b> | TTC :{" "}
            <b>{detailQ.data.montantTtc ?? detailQ.data.totalTtc}</b>
          </p>
        </div>
      )}
    </>
  );
}