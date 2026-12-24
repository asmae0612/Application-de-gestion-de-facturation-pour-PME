import { useState } from "react";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import DataTable from "../components/DataTable";
import { api } from "../api/client";

function joursDeRetard(dateEcheance) {
  if (!dateEcheance) return 0;
  const [a, m, j] = dateEcheance.split("-").map(Number);
  const auj = new Date();
  const ecart = Date.UTC(auj.getFullYear(), auj.getMonth(), auj.getDate()) - Date.UTC(a, m - 1, j);
  return Math.round(ecart / 86400000);
}

const formatDH = (v) =>
  `${Number(v ?? 0).toLocaleString("fr-FR", { minimumFractionDigits: 2, maximumFractionDigits: 2 })} DH`;

export default function Relances() {
  const queryClient = useQueryClient();
  const [message, setMessage] = useState("");
  const [erreur, setErreur] = useState("");

  const creancesQ = useQuery({ queryKey: ["creances"], queryFn: () => api("/api/factures/creances") });
  const relancesQ = useQuery({ queryKey: ["relances"], queryFn: () => api("/api/relances") });
  const facturesQ = useQuery({ queryKey: ["factures", ""], queryFn: () => api("/api/factures") });
  const clientsQ = useQuery({ queryKey: ["clients"], queryFn: () => api("/api/clients") });

  const relancer = useMutation({
    mutationFn: (f) => api(`/api/relances/facture/${f.id}`, { method: "POST" }),
    onSuccess: (r, f) => {
      setErreur("");
      setMessage(`Relance niveau ${r.niveau} envoyée pour ${f.numero}`);
      queryClient.invalidateQueries({ queryKey: ["relances"] });
      queryClient.invalidateQueries({ queryKey: ["audit"] });
    },
    onError: (e) => {
      setMessage("");
      setErreur(e.message);
    },
  });

  const requetes = [creancesQ, relancesQ, facturesQ, clientsQ];
  if (requetes.some((q) => q.isLoading)) return <p>Chargement...</p>;
  const enEchec = requetes.find((q) => q.error);
  if (enEchec) return <p style={{ color: "red" }}>{enEchec.error.message}</p>;

  const nomClient = (id) => {
    const c = clientsQ.data.find((x) => x.id === id);
    return c ? [c.nom, c.prenom].filter(Boolean).join(" ") : `#${id}`;
  };
  const numeroFacture = (id) => facturesQ.data.find((f) => f.id === id)?.numero ?? `#${id}`;

  const enRetard = creancesQ.data
    .map((f) => ({ ...f, jours: joursDeRetard(f.dateEcheance) }))
    .filter((f) => f.jours > 0 && Number(f.resteAPayer) > 0)
    .map((f) => {
      const envoyees = relancesQ.data.filter((r) => r.factureId === f.id && r.statut === "ENVOYEE");
      const niveau = envoyees.length ? Math.max(...envoyees.map((r) => r.niveau)) : 0;
      return {
        ...f,
        client: nomClient(f.clientId),
        reste: formatDH(f.resteAPayer),
        retard: `${f.jours} jour(s)`,
        niveau: niveau || "Aucune",
        actions: (
          <button
            type="button"
            disabled={relancer.isPending}
            onClick={() => {
              if (window.confirm(`Envoyer une relance pour la facture ${f.numero} ?`)) relancer.mutate(f);
            }}
          >
            Relancer
          </button>
        ),
      };
    });

  const historique = relancesQ.data.map((r) => ({
    ...r,
    facture: numeroFacture(r.factureId),
    niveau: r.niveau === 0 ? "Rappel" : r.niveau,
  }));

  return (
    <>
      <h1>Relances</h1>
      {message && <p style={{ color: "green" }}>{message}</p>}
      {erreur && <p style={{ color: "red" }}>{erreur}</p>}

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
