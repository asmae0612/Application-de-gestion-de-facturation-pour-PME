import { useState } from "react";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import DataTable from "../components/DataTable";
import { api } from "../api/client";

const SUIVANTS = {
  EN_ATTENTE: [["CONFIRMEE", "Confirmer"], ["ANNULEE", "Annuler"]],
  CONFIRMEE: [["EN_PREPARATION", "Préparer"], ["ANNULEE", "Annuler"]],
  EN_PREPARATION: [["ANNULEE", "Annuler"]],
};

export default function Commandes() {
  const queryClient = useQueryClient();
  const [clientId, setClientId] = useState("");
  const [produitId, setProduitId] = useState("");
  const [quantite, setQuantite] = useState(1);
  const [lignes, setLignes] = useState([]);
  const [detailId, setDetailId] = useState(null);
  const [livraisonId, setLivraisonId] = useState(null);
  const [adresse, setAdresse] = useState("");
  const [quantites, setQuantites] = useState({});
  const [erreur, setErreur] = useState("");
  const [message, setMessage] = useState("");

  const commandesQ = useQuery({ queryKey: ["commandes"], queryFn: () => api("/api/commandes") });
  const clientsQ = useQuery({ queryKey: ["clients"], queryFn: () => api("/api/clients") });
  const produitsQ = useQuery({ queryKey: ["produits"], queryFn: () => api("/api/produits") });
  const detailQ = useQuery({
    queryKey: ["commande", detailId],
    queryFn: () => api(`/api/commandes/${detailId}`),
    enabled: detailId !== null,
  });
  const bonsQ = useQuery({
    queryKey: ["bons", detailId],
    queryFn: () => api(`/api/commandes/${detailId}/livraisons`),
    enabled: detailId !== null,
  });

  function rafraichir() {
    ["commandes", "commande", "bons", "produits"].forEach((k) =>
      queryClient.invalidateQueries({ queryKey: [k] })
    );
  }

  const creer = useMutation({
    mutationFn: () =>
      api("/api/commandes", { method: "POST", body: { clientId: Number(clientId), lignes } }),
    onSuccess: () => { setLignes([]); setClientId(""); setErreur(""); rafraichir(); },
    onError: (e) => setErreur(e.message),
  });

  const changerEtat = useMutation({
    mutationFn: ({ id, etat }) =>
      api(`/api/commandes/${id}/etat`, { method: "PATCH", body: { etat } }),
    onSuccess: () => { setErreur(""); rafraichir(); },
    onError: (e) => setErreur(e.message),
  });

  const livrer = useMutation({
    mutationFn: () =>
      api(`/api/commandes/${livraisonId}/livraisons`, {
        method: "POST",
        body: {
          adresseLivraison: adresse || undefined,
          lignes: Object.entries(quantites)
            .filter(([, q]) => Number(q) > 0)
            .map(([id, q]) => ({ commandeLigneId: Number(id), quantiteLivree: Number(q) })),
        },
      }),
    onSuccess: (bl) => {
      setMessage(`Bon ${bl.numero} créé`);
      setErreur("");
      setLivraisonId(null);
      setQuantites({});
      setAdresse("");
      rafraichir();
    },
    onError: (e) => setErreur(e.message),
  });

  function ajouterLigne() {
    if (!produitId || quantite < 1) return;
    setLignes([...lignes, { produitId: Number(produitId), quantiteCommandee: Number(quantite) }]);
    setProduitId("");
    setQuantite(1);
  }

  if (commandesQ.isLoading) return <p>Chargement...</p>;
  if (commandesQ.error) return <p style={{ color: "red" }}>{commandesQ.error.message}</p>;

  const nomClient = (id) => clientsQ.data?.find((c) => c.id === id)?.nom ?? id;
  const nomProduit = (id) => produitsQ.data?.find((p) => p.id === id)?.nom ?? id;

  const rows = commandesQ.data.map((c) => ({
    ...c,
    client: nomClient(c.clientId),
    actions: (
      <>
        <button onClick={() => setDetailId(c.id)}>Détail</button>{" "}
        {(SUIVANTS[c.etat] || []).map(([etat, libelle]) => (
          <button key={etat} onClick={() => changerEtat.mutate({ id: c.id, etat })}>{libelle}</button>
        ))}
        {(c.etat === "EN_PREPARATION" || c.etat === "PARTIELLEMENT_LIVREE") && (
          <button onClick={() => { setLivraisonId(c.id); setDetailId(c.id); }}>Livrer</button>
        )}
      </>
    ),
  }));

  const couleurEtat = { DISPONIBLE: "green", PARTIELLE: "orange", INDISPONIBLE: "red" };

  return (
    <>
      <h1>Commandes</h1>
      {erreur && <p style={{ color: "red" }}>{erreur}</p>}
      {message && <p style={{ color: "green" }}>{message}</p>}

      <div style={{ marginBottom: 20 }}>
        <h3>Nouvelle commande directe</h3>
        <select value={clientId} onChange={(e) => setClientId(e.target.value)}>
          <option value="">-- Client --</option>
          {clientsQ.data?.filter((c) => c.actif).map((c) => (
            <option key={c.id} value={c.id}>{c.code} - {c.nom}</option>
          ))}
        </select>{" "}
        <select value={produitId} onChange={(e) => setProduitId(e.target.value)}>
          <option value="">-- Produit --</option>
          {produitsQ.data?.filter((p) => p.actif).map((p) => (
            <option key={p.id} value={p.id}>{p.code} - {p.nom} (stock {p.quantiteStock})</option>
          ))}
        </select>{" "}
        <input type="number" min="1" value={quantite}
               onChange={(e) => setQuantite(e.target.value)} style={{ width: 70 }} />{" "}
        <button onClick={ajouterLigne}>Ajouter la ligne</button>
        <ul>
          {lignes.map((l, i) => (
            <li key={i}>
              {nomProduit(l.produitId)} x {l.quantiteCommandee}{" "}
              <button onClick={() => setLignes(lignes.filter((_, j) => j !== i))}>Retirer</button>
            </li>
          ))}
        </ul>
        <button onClick={() => creer.mutate()} disabled={!clientId || lignes.length === 0}>
          Créer la commande
        </button>
      </div>

      <DataTable
        colonnes={[
          { cle: "numero", titre: "Numéro" },
          { cle: "client", titre: "Client" },
          { cle: "dateCommande", titre: "Date" },
          { cle: "etat", titre: "État" },
          { cle: "totalTtc", titre: "Total TTC" },
          { cle: "actions", titre: "Actions" },
        ]}
        lignes={rows}
      />

      {detailId !== null && detailQ.data && (
        <div style={{ marginTop: 30 }}>
          <h3>
            Détail {detailQ.data.numero}{" "}
            <button onClick={() => { setDetailId(null); setLivraisonId(null); }}>Fermer</button>
          </h3>
          <table border="1" cellPadding="6">
            <thead>
              <tr>
                <th>Produit</th><th>Commandé</th><th>Livré</th>
                <th>Prix</th><th>Remise %</th><th>Total HT</th><th>Stock</th>
              </tr>
            </thead>
            <tbody>
              {detailQ.data.lignes.map((l) => (
                <tr key={l.id}>
                  <td>{l.designation}</td>
                  <td>{l.quantiteCommandee}</td>
                  <td>{l.quantiteLivree}</td>
                  <td>{l.prixUnitaire}</td>
                  <td>{l.remise}</td>
                  <td>{l.totalHt}</td>
                  <td style={{ color: couleurEtat[l.etat], fontWeight: "bold" }}>{l.etat}</td>
                </tr>
              ))}
            </tbody>
          </table>

          {livraisonId === detailId && (
            <div style={{ marginTop: 15 }}>
              <h4>Livrer des produits</h4>
              <input placeholder="Adresse de livraison (facultatif)" value={adresse}
                     onChange={(e) => setAdresse(e.target.value)} style={{ width: 300 }} />
              <table border="1" cellPadding="6" style={{ marginTop: 10 }}>
                <thead><tr><th>Produit</th><th>Reste</th><th>À livrer</th></tr></thead>
                <tbody>
                  {detailQ.data.lignes
                    .filter((l) => l.produitId && l.quantiteLivree < l.quantiteCommandee)
                    .map((l) => (
                      <tr key={l.id}>
                        <td>{l.designation}</td>
                        <td>{l.quantiteCommandee - l.quantiteLivree}</td>
                        <td>
                          <input type="number" min="0" style={{ width: 70 }}
                                 value={quantites[l.id] ?? ""}
                                 onChange={(e) => setQuantites({ ...quantites, [l.id]: e.target.value })} />
                        </td>
                      </tr>
                    ))}
                </tbody>
              </table>
              <button onClick={() => livrer.mutate()}>Valider la livraison</button>{" "}
              <button onClick={() => setLivraisonId(null)}>Annuler</button>
            </div>
          )}

          {bonsQ.data?.length > 0 && (
            <>
              <h4>Bons de livraison</h4>
              <ul>
                {bonsQ.data.map((b) => (
                  <li key={b.id}>
                    {b.numero} - {b.dateLivraison} - {b.adresseLivraison}{" "}
                    ({b.lignes.map((l) => `ligne ${l.commandeLigneId} : ${l.quantiteLivree}`).join(", ")})
                  </li>
                ))}
              </ul>
            </>
          )}
        </div>
      )}
    </>
  );
}