import { useState } from "react";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import DataTable from "../components/DataTable";
import { api } from "../api/client";

export default function Produits() {
  const queryClient = useQueryClient();
  const [form, setForm] = useState({ nom: "", prixVente: "", tauxTva: 20 });
  const [erreur, setErreur] = useState("");

  const { data, isLoading, error } = useQuery({
    queryKey: ["produits"],
    queryFn: () => api("/api/produits"),
  });

  const creer = useMutation({
    mutationFn: () =>
      api("/api/produits", {
        method: "POST",
        body: {
          nom: form.nom,
          prixVente: Number(form.prixVente),
          tauxTva: Number(form.tauxTva),
        },
      }),
    onSuccess: () => {
      setForm({ nom: "", prixVente: "", tauxTva: 20 });
      setErreur("");
      queryClient.invalidateQueries({ queryKey: ["produits"] });
    },
    onError: (e) => setErreur(e.message),
  });

  if (isLoading) return <p>Chargement...</p>;
  if (error) return <p style={{ color: "red" }}>{error.message}</p>;

  // Stock bas : en dessous du seuil d'alerte (5 par défaut)
  const lignes = data.map((p) => ({
    ...p,
    stock: p.quantiteStock < (p.seuilAlerte > 0 ? p.seuilAlerte : 5)
      ? `${p.quantiteStock} (stock bas)`
      : p.quantiteStock,
    actifLibelle: p.actif ? "Actif" : "Désactivé",
  }));

  return (
    <>
      <h1>Produits</h1>

      <div style={{ marginBottom: 20 }}>
        <input
          placeholder="Nom"
          value={form.nom}
          onChange={(e) => setForm({ ...form, nom: e.target.value })}
        />{" "}
        <input
          type="number"
          placeholder="Prix de vente"
          value={form.prixVente}
          onChange={(e) => setForm({ ...form, prixVente: e.target.value })}
        />{" "}
        <input
          type="number"
          placeholder="TVA %"
          value={form.tauxTva}
          onChange={(e) => setForm({ ...form, tauxTva: e.target.value })}
        />{" "}
        <button onClick={() => creer.mutate()} disabled={!form.nom || !form.prixVente}>
          Ajouter
        </button>
        {erreur && <p style={{ color: "red" }}>{erreur}</p>}
      </div>

      <DataTable
        colonnes={[
          { cle: "code", titre: "Code" },
          { cle: "nom", titre: "Nom" },
          { cle: "prixVente", titre: "Prix de vente" },
          { cle: "tauxTva", titre: "TVA %" },
          { cle: "stock", titre: "Stock" },
          { cle: "actifLibelle", titre: "État" },
        ]}
        lignes={lignes}
      />
    </>
  );
}