import { useState } from "react";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import DataTable from "../components/DataTable";
import { api, apiFichier } from "../api/client";
import { peutEcrire } from "../roles";

export default function Factures() {
  const queryClient = useQueryClient();
  const [filtre, setFiltre] = useState("");
  const [detailId, setDetailId] = useState(null);
  const [commandeId, setCommandeId] = useState("");
  const [delai, setDelai] = useState(30);
  const [erreur, setErreur] = useState("");
  const [message, setMessage] = useState("");
  const [envoiId, setEnvoiId] = useState(null); // facture en cours d'envoi
  const [ligne, setLigne] = useState(null); // ligne en cours d'ajout ou de modification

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

  // Envoie la facture au client par e-mail (PDF en pièce jointe)
  const envoyer = useMutation({
    mutationFn: (id) => api(`/api/factures/${id}/envoyer`, { method: "POST" }),
    onSuccess: (r) => {
      setMessage(`Facture envoyée à ${r.destinataire}`);
      setErreur("");
    },
    onError: (e) => { setMessage(""); setErreur(e.message); },
    onSettled: () => setEnvoiId(null),
  });

  function lancerEnvoi(id) {
    setEnvoiId(id);
    envoyer.mutate(id);
  }

  // Télécharge le PDF de la facture (la route demande le token)
  async function telechargerPdf(f) {
    try {
      const blob = await apiFichier(`/api/factures/${f.id}/pdf`);
      const url = URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = url;
      a.download = `${f.numero || "facture-" + f.id}.pdf`;
      a.click();
      URL.revokeObjectURL(url);
      setErreur("");
    } catch (e) {
      setMessage("");
      setErreur(e.message);
    }
  }

  // Ajout, modification ou suppression d'une ligne (facture BROUILLON seulement)
  const changerLigne = useMutation({
    mutationFn: ({ factureId, ligneId, method, body }) =>
      api(`/api/factures/${factureId}/lignes${ligneId ? "/" + ligneId : ""}`, { method, body }),
    onSuccess: () => {
      setLigne(null);
      setErreur("");
      setMessage("Facture mise à jour");
      rafraichir();
    },
    onError: (e) => { setMessage(""); setErreur(e.message); },
  });

  function enregistrerLigne() {
    changerLigne.mutate({
      factureId: detailId,
      ligneId: ligne.id,
      method: ligne.id ? "PUT" : "POST",
      body: {
        designation: ligne.designation,
        quantite: Number(ligne.quantite),
        prixUnitaire: Number(ligne.prixUnitaire),
        remise: Number(ligne.remise || 0),
        tauxTva: Number(ligne.tauxTva),
      },
    });
  }

  // Avoir : quantités saisies par ligne ; rien de saisi = avoir total
  const [quantitesAvoir, setQuantitesAvoir] = useState({});
  const [motif, setMotif] = useState("");
  const avoir = useMutation({
    mutationFn: (factureId) => {
      const lignes = Object.fromEntries(
        Object.entries(quantitesAvoir).filter(([, q]) => Number(q) > 0).map(([id, q]) => [id, Number(q)])
      );
      return api(`/api/factures/${factureId}/avoir`, { method: "POST", body: { motif, lignes } });
    },
    onSuccess: (a) => {
      setMessage(`Avoir ${a.numero} émis`);
      setErreur("");
      setMotif("");
      setQuantitesAvoir({});
      rafraichir();
    },
    onError: (e) => { setMessage(""); setErreur(e.message); },
  });

  function supprimerLigne(l) {
    if (window.confirm(`Supprimer la ligne "${l.designation}" ?`)) {
      changerLigne.mutate({ factureId: detailId, ligneId: l.id, method: "DELETE" });
    }
  }

  const modifiable = detailQ.data?.statut === "BROUILLON" && peutEcrire("factures");

  if (facturesQ.isLoading) return <p>Chargement...</p>;
  if (facturesQ.error) return <p style={{ color: "red" }}>{facturesQ.error.message}</p>;

  const nomClient = (id) => clientsQ.data?.find((c) => c.id === id)?.nom ?? id;
  const aujourdhui = new Date().toISOString().slice(0, 10);
  const reste = (f) => f.type === "AVOIR" ? "0.00"
    : (Number(f.montantTtc ?? 0) - Number(f.montantPaye ?? 0) - Number(f.montantAvoir ?? 0)).toFixed(2);

  // Une facture peut être envoyée si elle est validée (ni brouillon, ni annulée)
  const envoyable = (f) => !["BROUILLON", "ANNULEE", "AVOIR_EMIS"].includes(f.statut);
  const creditable = (f) =>
    peutEcrire("factures") && ["VALIDEE", "PARTIELLEMENT_PAYEE", "EN_RETARD"].includes(f.statut);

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
        <button onClick={() => { setLigne(null); setMotif(""); setQuantitesAvoir({}); setDetailId(f.id); }}>Détail</button>{" "}
        <button onClick={() => telechargerPdf(f)}>PDF</button>{" "}
        {f.statut === "BROUILLON" && (
          <button onClick={() => valider.mutate(f.id)}>Valider</button>
        )}
        {envoyable(f) && (
          <button onClick={() => lancerEnvoi(f.id)} disabled={envoiId === f.id}>
            {envoiId === f.id ? "Envoi..." : "Envoyer par e-mail"}
          </button>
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
            <button onClick={() => telechargerPdf(detailQ.data)}>PDF</button>{" "}
            {envoyable(detailQ.data) && (
              <button onClick={() => lancerEnvoi(detailQ.data.id)} disabled={envoiId === detailQ.data.id}>
                {envoiId === detailQ.data.id ? "Envoi..." : "Envoyer par e-mail"}
              </button>
            )}{" "}
            <button onClick={() => setDetailId(null)}>Fermer</button>
          </h3>
          {!["BROUILLON", "AVOIR_EMIS"].includes(detailQ.data.statut) && (
            <p><i>Facture validée : elle ne peut plus être modifiée. Une correction passe par un avoir.</i></p>
          )}
          <table border="1" cellPadding="6">
            <thead>
              <tr>
                <th>Désignation</th><th>Qté</th><th>Prix</th>
                <th>Remise %</th><th>TVA %</th><th>Total HT</th>
                {modifiable && <th>Actions</th>}
                {creditable(detailQ.data) && <th>Qté à créditer</th>}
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
                  {creditable(detailQ.data) && (
                    <td>
                      <input type="number" min="0" max={l.quantite} style={{ width: 70 }}
                             value={quantitesAvoir[l.id] ?? ""}
                             onChange={(e) => setQuantitesAvoir({ ...quantitesAvoir, [l.id]: e.target.value })} />
                    </td>
                  )}
                  {modifiable && (
                    <td>
                      <button onClick={() => setLigne({ ...l })}>Modifier</button>{" "}
                      <button onClick={() => supprimerLigne(l)}>Supprimer</button>
                    </td>
                  )}
                </tr>
              ))}
            </tbody>
          </table>

          {modifiable && !ligne && (
            <p>
              <button onClick={() => setLigne({ designation: "", quantite: 1, prixUnitaire: "", remise: 0, tauxTva: 20 })}>
                Ajouter une ligne
              </button>
            </p>
          )}
          {modifiable && ligne && (
            <p>
              {[
                ["designation", "Désignation", "text"],
                ["quantite", "Qté", "number"],
                ["prixUnitaire", "Prix", "number"],
                ["remise", "Remise %", "number"],
                ["tauxTva", "TVA %", "number"],
              ].map(([cle, titre, type]) => (
                <label key={cle} style={{ marginRight: 10 }}>
                  {titre}{" "}
                  <input type={type} min="0" value={ligne[cle] ?? ""}
                         style={{ width: type === "text" ? 180 : 80 }}
                         onChange={(e) => setLigne({ ...ligne, [cle]: e.target.value })} />
                </label>
              ))}
              <button onClick={enregistrerLigne}
                      disabled={!ligne.designation || !ligne.quantite || ligne.prixUnitaire === "" || changerLigne.isPending}>
                Enregistrer
              </button>{" "}
              <button onClick={() => setLigne(null)}>Annuler</button>
            </p>
          )}
          {creditable(detailQ.data) && (
            <p>
              <input placeholder="Motif de l'avoir *" value={motif} style={{ width: 260 }}
                     onChange={(e) => setMotif(e.target.value)} />{" "}
              <button disabled={!motif.trim() || avoir.isPending}
                      onClick={() => {
                        const partiel = Object.values(quantitesAvoir).some((q) => Number(q) > 0);
                        if (window.confirm(`Émettre un avoir ${partiel ? "partiel" : "TOTAL"} ? Action définitive.`))
                          avoir.mutate(detailQ.data.id);
                      }}>
                Émettre un avoir
              </button>{" "}
              <small>Sans quantité saisie : avoir total.</small>
            </p>
          )}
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