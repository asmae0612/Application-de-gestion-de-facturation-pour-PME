import { useState } from "react";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import DataTable from "../components/DataTable";
import { api } from "../api/client";
import { peutEcrire } from "../roles";

const formVide = () => ({ produitId: "", nature: "ENTREE", quantite: "", commentaire: "" });

const NATURES = {
  ENTREE: "Entrée",
  SORTIE: "Sortie",
  RETOUR: "Retour",
  AJUSTEMENT: "Ajustement",
};

// Variation réelle du stock (un ajustement est déjà signé)
const variation = (m) => (m.nature === "SORTIE" ? -m.quantite : m.quantite);

export default function Stock() {
  const queryClient = useQueryClient();
  const ecriture = peutEcrire("stock");

  const [form, setForm] = useState(formVide);
  const [filtreProduit, setFiltreProduit] = useState("");
  const [erreur, setErreur] = useState("");

  const produits = useQuery({
    queryKey: ["stock", "produits"],
    queryFn: () => api("/api/produits"),
  });
  const mouvements = useQuery({
    queryKey: ["stock", "mouvements"],
    queryFn: () => api("/api/stock/mouvements"),
  });
  const alertes = useQuery({
    queryKey: ["stock", "alertes"],
    queryFn: () => api("/api/produits/alertes-stock"),
  });

  const enregistrer = useMutation({
    mutationFn: () =>
      api("/api/stock/mouvements", {
        method: "POST",
        body: {
          produitId: Number(form.produitId),
          nature: form.nature,
          quantite: Number(form.quantite),
          commentaire: form.commentaire.trim() || null,
        },
      }),
    onSuccess: () => {
      setForm(formVide());
      setErreur("");
      queryClient.invalidateQueries({ queryKey: ["stock"] });
      queryClient.invalidateQueries({ queryKey: ["produits"] });
    },
    onError: (e) => setErreur(e.message),
  });

  const champ = (nom) => ({
    value: form[nom],
    onChange: (e) => setForm({ ...form, [nom]: e.target.value }),
  });

  const requetes = [produits, mouvements, alertes];
  if (requetes.some((r) => r.isLoading)) return <p>Chargement...</p>;
  const echec = requetes.find((r) => r.error);
  if (echec) return <p style={{ color: "red" }}>{echec.error.message}</p>;

  const enStock = produits.data.filter((p) => p.gereEnStock);
  const idsAlerte = new Set(alertes.data.map((p) => p.id));
  const nomProduit = (id) => produits.data.find((p) => p.id === id)?.nom ?? `#${id}`;

  // Total entré et sorti par produit
  const totaux = {};
  for (const m of mouvements.data) {
    const t = (totaux[m.produitId] ??= { entrees: 0, sorties: 0 });
    const v = variation(m);
    if (v > 0) t.entrees += v;
    else t.sorties -= v;
  }

  const visible = (id) => !filtreProduit || id === Number(filtreProduit);

  const resume = enStock
    .filter((p) => visible(p.id))
    .map((p) => ({
      id: p.id,
      code: p.code,
      nom: p.nom,
      entrees: totaux[p.id]?.entrees ?? 0,
      sorties: totaux[p.id]?.sorties ?? 0,
      stock: p.quantiteStock ?? 0,
      alerte: idsAlerte.has(p.id) ? (
        <span style={{ color: "#991b1b", fontWeight: 700 }}>Stock bas</span>
      ) : "—",
    }));

  const historique = mouvements.data
    .filter((m) => visible(m.produitId))
    .sort((a, b) => b.dateMouvement.localeCompare(a.dateMouvement) || b.id - a.id)
    .map((m) => ({
      id: m.id,
      date: new Date(m.dateMouvement).toLocaleString("fr-FR"),
      produit: nomProduit(m.produitId),
      nature: NATURES[m.nature] ?? m.nature,
      quantite: (
        <strong style={{ color: variation(m) > 0 ? "#166534" : "#991b1b" }}>
          {variation(m) > 0 ? `+${variation(m)}` : variation(m)}
        </strong>
      ),
      origine: m.referenceType ? `${m.referenceType} #${m.referenceId ?? "—"}` : "Manuel",
      commentaire: m.commentaire ?? "",
    }));

  return (
    <>
      <h1>Stock</h1>

      {ecriture && (
        <form
          onSubmit={(e) => {
            e.preventDefault();
            enregistrer.mutate();
          }}
          style={{ marginBottom: 18, padding: 14, border: "1px solid #e5e7eb", borderRadius: 8 }}
        >
          <h3 style={{ marginTop: 0 }}>Nouveau mouvement</h3>
          <div style={{ display: "flex", gap: 10, flexWrap: "wrap" }}>
            <select required {...champ("produitId")}>
              <option value="">-- Produit * --</option>
              {enStock.filter((p) => p.actif).map((p) => (
                <option key={p.id} value={p.id}>{p.nom} (stock : {p.quantiteStock ?? 0})</option>
              ))}
            </select>
            <select {...champ("nature")}>
              {Object.entries(NATURES).map(([v, libelle]) => (
                <option key={v} value={v}>{libelle}</option>
              ))}
            </select>
            <input
              type="number"
              step="1"
              min={form.nature === "AJUSTEMENT" ? undefined : 1}
              placeholder={form.nature === "AJUSTEMENT" ? "Écart (+ ou -) *" : "Quantité *"}
              required
              {...champ("quantite")}
            />
            <input placeholder="Commentaire" maxLength={255} style={{ width: 240 }} {...champ("commentaire")} />
            <button type="submit" disabled={enregistrer.isPending}>Ajouter</button>
          </div>
          {erreur && <p style={{ color: "red", marginBottom: 0 }}>{erreur}</p>}
        </form>
      )}

      <select value={filtreProduit} onChange={(e) => setFiltreProduit(e.target.value)}>
        <option value="">Tous les produits</option>
        {enStock.map((p) => (
          <option key={p.id} value={p.id}>{p.nom}</option>
        ))}
      </select>

      <h2>État du stock</h2>
      <DataTable
        colonnes={[
          { cle: "code", titre: "Code" },
          { cle: "nom", titre: "Produit" },
          { cle: "entrees", titre: "Total entrées" },
          { cle: "sorties", titre: "Total sorties" },
          { cle: "stock", titre: "Stock actuel" },
          { cle: "alerte", titre: "Alerte" },
        ]}
        lignes={resume}
      />

      <h2>Historique des mouvements</h2>
      <DataTable
        colonnes={[
          { cle: "date", titre: "Date" },
          { cle: "produit", titre: "Produit" },
          { cle: "nature", titre: "Nature" },
          { cle: "quantite", titre: "Quantité" },
          { cle: "origine", titre: "Origine" },
          { cle: "commentaire", titre: "Commentaire" },
        ]}
        lignes={historique}
      />
    </>
  );
}
