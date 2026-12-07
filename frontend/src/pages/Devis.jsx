import { useState } from "react";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import DataTable from "../components/DataTable";
import { api } from "../api/client";

export default function Devis() {
  const queryClient = useQueryClient();
  const [clientId, setClientId] = useState("");
  const [produitId, setProduitId] = useState("");
  const [quantite, setQuantite] = useState(1);
  const [lignes, setLignes] = useState([]);
  const [erreur, setErreur] = useState("");
  const [message, setMessage] = useState("");

  const devisQ = useQuery({ queryKey: ["devis"], queryFn: () => api("/api/devis") });
  const clientsQ = useQuery({ queryKey: ["clients"], queryFn: () => api("/api/clients") });
  const produitsQ = useQuery({ queryKey: ["produits"], queryFn: () => api("/api/produits") });

  function rafraichir() {
    queryClient.invalidateQueries({ queryKey: ["devis"] });
    queryClient.invalidateQueries({ queryKey: ["commandes"] });
  }

  const creer = useMutation({
    mutationFn: () =>
      api("/api/devis", {
        method: "POST",
        body: { clientId: Number(clientId), lignes },
      }),
    onSuccess: () => {
      setLignes([]);
      setClientId("");
      setErreur("");
      setMessage("Devis créé");
      rafraichir();
    },
    onError: (e) => setErreur(e.message),
  });

  const envoyer = useMutation({
    mutationFn: (id) => api(`/api/devis/${id}/envoyer`, { method: "POST" }),
    onSuccess: (res) => {
      setErreur("");
      setMessage(
        res?.destinataire
          ? `Devis envoyé à ${res.destinataire} (état : ${res.etat ?? "ENVOYE"})`
          : "Devis envoyé par e-mail (état : ENVOYE)"
      );
      rafraichir();
    },
    onError: (e) => setErreur(e.message),
  });

  const changerEtat = useMutation({
    mutationFn: ({ id, etat }) =>
      api(`/api/devis/${id}/etat`, { method: "PATCH", body: { etat } }),
    onSuccess: (_, { etat }) => {
      setErreur("");
      setMessage(`Devis mis à jour : ${etat}`);
      rafraichir();
    },
    onError: (e) => setErreur(e.message),
  });

  const transformer = useMutation({
    mutationFn: (id) => api(`/api/commandes/depuis-devis/${id}`, { method: "POST" }),
    onSuccess: (c) => {
      setErreur("");
      setMessage(`Commande ${c.numero} créée`);
      rafraichir();
    },
    onError: (e) => setErreur(e.message),
  });

  function ajouterLigne() {
    if (!produitId || quantite < 1) return;
    setLignes([...lignes, { produitId: Number(produitId), quantite: Number(quantite) }]);
    setProduitId("");
    setQuantite(1);
  }

  if (devisQ.isLoading) return <p>Chargement...</p>;
  if (devisQ.error) return <p style={{ color: "red" }}>{devisQ.error.message}</p>;

  const nomClient = (id) => clientsQ.data?.find((c) => c.id === id)?.nom ?? id;
  const nomProduit = (id) => produitsQ.data?.find((p) => p.id === id)?.nom ?? id;

  const rows = devisQ.data.map((d) => ({
    ...d,
    client: nomClient(d.clientId),
    actions: (
      <div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>
        {d.etat !== "ACCEPTE" && d.etat !== "REFUSE" && (
          <button
            onClick={() => envoyer.mutate(d.id)}
            disabled={envoyer.isPending}
          >
            {d.etat === "ENVOYE" ? "Renvoyer e-mail" : "Envoyer e-mail"}
          </button>
        )}

        {d.etat !== "ACCEPTE" && d.etat !== "REFUSE" && (
          <button
            onClick={() => changerEtat.mutate({ id: d.id, etat: "ACCEPTE" })}
            disabled={changerEtat.isPending}
          >
            Accepter
          </button>
        )}

        {d.etat === "ENVOYE" && (
          <button
            onClick={() => changerEtat.mutate({ id: d.id, etat: "REFUSE" })}
            disabled={changerEtat.isPending}
          >
            Refuser
          </button>
        )}

        {d.etat === "ACCEPTE" && (
          <button
            onClick={() => transformer.mutate(d.id)}
            disabled={transformer.isPending}
          >
            Transformer en commande
          </button>
        )}
      </div>
    ),
  }));

  return (
    <>
      <h1>Devis</h1>

      <div style={{ marginBottom: 20 }}>
        <h3>Nouveau devis</h3>
        <select value={clientId} onChange={(e) => setClientId(e.target.value)}>
          <option value="">-- Client --</option>
          {clientsQ.data?.filter((c) => c.actif).map((c) => (
            <option key={c.id} value={c.id}>{c.code} - {c.nom}</option>
          ))}
        </select>{" "}
        <select value={produitId} onChange={(e) => setProduitId(e.target.value)}>
          <option value="">-- Produit --</option>
          {produitsQ.data?.filter((p) => p.actif).map((p) => (
            <option key={p.id} value={p.id}>{p.code} - {p.nom}</option>
          ))}
        </select>{" "}
        <input
          type="number"
          min="1"
          value={quantite}
          onChange={(e) => setQuantite(e.target.value)}
          style={{ width: 70 }}
        />{" "}
        <button onClick={ajouterLigne}>Ajouter la ligne</button>

        <ul>
          {lignes.map((l, i) => (
            <li key={i}>
              {nomProduit(l.produitId)} x {l.quantite}{" "}
              <button onClick={() => setLignes(lignes.filter((_, j) => j !== i))}>Retirer</button>
            </li>
          ))}
        </ul>

        <button onClick={() => creer.mutate()} disabled={!clientId || lignes.length === 0}>
          Créer le devis
        </button>
        {erreur && <p style={{ color: "red" }}>{erreur}</p>}
        {message && <p style={{ color: "green" }}>{message}</p>}
      </div>

      <DataTable
        colonnes={[
          { cle: "numero", titre: "Numéro" },
          { cle: "client", titre: "Client" },
          { cle: "dateValidite", titre: "Valide jusqu'au" },
          { cle: "etat", titre: "État" },
          { cle: "totalHt", titre: "Total HT" },
          { cle: "totalTtc", titre: "Total TTC" },
          { cle: "actions", titre: "Actions" },
        ]}
        lignes={rows}
      />
    </>
  );
}