import { useEffect, useState } from "react";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import DataTable from "../components/DataTable";
import { api } from "../api/client";

const SUIVANTS = {
  EN_ATTENTE: [["CONFIRMEE", "Confirmer"], ["ANNULEE", "Annuler"]],
  CONFIRMEE: [["EN_PREPARATION", "Préparer"], ["ANNULEE", "Annuler"]],
  EN_PREPARATION: [["ANNULEE", "Annuler"]],
};

function formaterAdresse(a) {
  return [a.type, a.libelle, a.rue, a.codePostal, a.ville, a.pays]
    .filter(Boolean)
    .join(" — ");
}

export default function Commandes() {
  const queryClient = useQueryClient();
  const [clientId, setClientId] = useState("");
  const [typeLigne, setTypeLigne] = useState("PRODUIT");
  const [produitId, setProduitId] = useState("");
  const [serviceId, setServiceId] = useState("");
  const [quantite, setQuantite] = useState(1);
  const [lignes, setLignes] = useState([]);
  const [detailId, setDetailId] = useState(null);
  const [livraisonId, setLivraisonId] = useState(null);
  const [adresse, setAdresse] = useState("");
  const [quantites, setQuantites] = useState({});
  const [quantitesPrestation, setQuantitesPrestation] = useState({});
  const [descriptionsPrestation, setDescriptionsPrestation] = useState({});
  const [erreur, setErreur] = useState("");
  const [message, setMessage] = useState("");

  const commandesQ = useQuery({ queryKey: ["commandes"], queryFn: () => api("/api/commandes") });
  const clientsQ = useQuery({ queryKey: ["clients"], queryFn: () => api("/api/clients") });
  const produitsQ = useQuery({ queryKey: ["produits"], queryFn: () => api("/api/produits") });
  const servicesQ = useQuery({ queryKey: ["services"], queryFn: () => api("/api/services") });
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
  const prestationsQ = useQuery({
    queryKey: ["prestations", detailId],
    queryFn: () => api(`/api/commandes/${detailId}/prestations`),
    enabled: detailId !== null,
  });

  const commandeLivraison = commandesQ.data?.find((c) => c.id === livraisonId);
  const clientLivraisonId = commandeLivraison?.clientId ?? detailQ.data?.clientId;

  const adressesQ = useQuery({
    queryKey: ["client-adresses", clientLivraisonId],
    queryFn: () => api(`/api/clients/${clientLivraisonId}/adresses`),
    enabled: livraisonId !== null && Boolean(clientLivraisonId),
  });

  useEffect(() => {
    if (livraisonId === null) return;
    const liste = adressesQ.data;
    if (liste?.length) {
      const defaut = liste.find((a) => a.parDefaut) || liste[0];
      setAdresse((prev) => prev || formaterAdresse(defaut));
    } else if (clientLivraisonId) {
      const cl = clientsQ.data?.find((c) => c.id === clientLivraisonId);
      const fallback = [cl?.adresse, cl?.ville, cl?.pays].filter(Boolean).join(", ");
      setAdresse((prev) => prev || fallback);
    }
  }, [livraisonId, adressesQ.data, clientLivraisonId, clientsQ.data]);

  useEffect(() => {
    if (detailId === null) return;
    function onKeyDown(e) {
      if (e.key === "Escape") {
        setDetailId(null);
        setLivraisonId(null);
      }
    }
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, [detailId]);

  function rafraichir() {
    ["commandes", "commande", "bons", "prestations", "produits", "services", "audit"].forEach((k) =>
      queryClient.invalidateQueries({ queryKey: [k] })
    );
  }

  function fermerDetail() {
    setDetailId(null);
    setLivraisonId(null);
  }

  const creer = useMutation({
    mutationFn: () =>
      api("/api/commandes", { method: "POST", body: { clientId: Number(clientId), lignes } }),
    onSuccess: () => {
      setLignes([]);
      setClientId("");
      setErreur("");
      setMessage("Commande créée");
      rafraichir();
    },
    onError: (e) => { setMessage(""); setErreur(e.message); },
  });

  const changerEtat = useMutation({
    mutationFn: ({ id, etat }) =>
      api(`/api/commandes/${id}/etat`, { method: "PATCH", body: { etat } }),
    onSuccess: () => { setErreur(""); rafraichir(); },
    onError: (e) => { setMessage(""); setErreur(e.message); },
  });

  const lignesLivraison = Object.entries(quantites)
    .filter(([, q]) => Number(q) > 0)
    .map(([id, q]) => ({ commandeLigneId: Number(id), quantiteLivree: Number(q) }));

  const livrer = useMutation({
    mutationFn: () =>
      api(`/api/commandes/${livraisonId}/livraisons`, {
        method: "POST",
        body: {
          adresseLivraison: adresse.trim() || undefined,
          lignes: lignesLivraison,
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
    onError: (e) => { setMessage(""); setErreur(e.message); },
  });

  const validerPrestation = useMutation({
    mutationFn: ({ commandeId, commandeLigneId, quantite, description }) =>
      api(`/api/commandes/${commandeId}/prestations`, {
        method: "POST",
        body: {
          commandeLigneId,
          quantite,
          description: description?.trim() || undefined,
        },
      }),
    onSuccess: (res) => {
      setErreur("");
      setMessage(
        res?.etatCommande
          ? `Prestation enregistrée (commande : ${res.etatCommande})`
          : "Prestation enregistrée"
      );
      rafraichir();
    },
    onError: (e) => { setMessage(""); setErreur(e.message); },
  });

  function ajouterLigne() {
    if (quantite < 1) return;

    if (typeLigne === "PRODUIT") {
      if (!produitId) return;
      setLignes([...lignes, { produitId: Number(produitId), quantiteCommandee: Number(quantite) }]);
      setProduitId("");
    } else {
      if (!serviceId) return;
      setLignes([...lignes, { serviceId: Number(serviceId), quantiteCommandee: Number(quantite) }]);
      setServiceId("");
    }
    setQuantite(1);
  }

  if (commandesQ.isLoading) return <p>Chargement...</p>;
  if (commandesQ.error) return <p style={{ color: "red" }}>{commandesQ.error.message}</p>;

  const nomClient = (id) => clientsQ.data?.find((c) => c.id === id)?.nom ?? id;
  const nomProduit = (id) => produitsQ.data?.find((p) => p.id === id)?.nom ?? id;
  const nomService = (id) => servicesQ.data?.find((s) => s.id === id)?.designation ?? id;

  const rows = commandesQ.data.map((c) => {
    const etatActif = c.etat === "EN_PREPARATION" || c.etat === "PARTIELLEMENT_LIVREE";

    const lignesCmd = Array.isArray(c.lignes) ? c.lignes : [];
    const produitsDepuisLignes = lignesCmd.some(
      (l) => l.produitId != null && (l.quantiteLivree ?? 0) < l.quantiteCommandee
    );
    const servicesDepuisLignes = lignesCmd.some(
      (l) => l.serviceId != null && (l.quantiteLivree ?? 0) < l.quantiteCommandee
    );

    const aProduits =
      c.aProduitsLivrables ?? c.aproduitsLivrables ?? produitsDepuisLignes;
    const aServices =
      c.aServicesRestants ?? c.aservicesRestants ?? servicesDepuisLignes;

    const afficherLivrer = etatActif && Boolean(aProduits);
    const afficherPrestations = etatActif && Boolean(aServices);

    return {
      ...c,
      client: nomClient(c.clientId),
      actions: (
        <>
          <button type="button" onClick={() => setDetailId(c.id)}>Détail</button>{" "}
          {(SUIVANTS[c.etat] || []).map(([etat, libelle]) => (
            <button key={etat} type="button" onClick={() => changerEtat.mutate({ id: c.id, etat })}>
              {libelle}
            </button>
          ))}
          {afficherLivrer && (
            <>
              <button
                type="button"
                onClick={() => {
                  setAdresse("");
                  setQuantites({});
                  setErreur("");
                  setLivraisonId(c.id);
                  setDetailId(c.id);
                }}
              >
                Livrer
              </button>{" "}
            </>
          )}
          {afficherPrestations && (
            <button
              type="button"
              onClick={() => {
                setLivraisonId(null);
                setErreur("");
                setDetailId(c.id);
              }}
            >
              Prestations
            </button>
          )}
        </>
      ),
    };
  });

  const couleurEtat = { DISPONIBLE: "green", PARTIELLE: "orange", INDISPONIBLE: "red" };

  const lignesDetail = detailQ.data?.lignes ?? [];
  const lignesProduitsLivrables = lignesDetail.filter(
    (l) => l.produitId != null && (l.quantiteLivree ?? 0) < l.quantiteCommandee
  );
  const lignesServices = lignesDetail.filter((l) => l.serviceId != null);

  const designationLigne = (ligneId) =>
    lignesDetail.find((l) => l.id === ligneId)?.designation ?? `Ligne ${ligneId}`;

  return (
    <>
      <h1>Commandes</h1>
      {erreur && !detailId && <p style={{ color: "red" }}>{erreur}</p>}
      {message && <p style={{ color: "green" }}>{message}</p>}

      <div style={{ marginBottom: 20 }}>
        <h3>Nouvelle commande directe</h3>
        <select value={clientId} onChange={(e) => setClientId(e.target.value)}>
          <option value="">-- Client --</option>
          {clientsQ.data?.filter((c) => c.actif).map((c) => (
            <option key={c.id} value={c.id}>{c.code} - {c.nom}</option>
          ))}
        </select>{" "}

        <select
          value={typeLigne}
          onChange={(e) => {
            setTypeLigne(e.target.value);
            setProduitId("");
            setServiceId("");
          }}
        >
          <option value="PRODUIT">Produit</option>
          <option value="SERVICE">Service</option>
        </select>{" "}

        {typeLigne === "PRODUIT" ? (
          <select value={produitId} onChange={(e) => setProduitId(e.target.value)}>
            <option value="">-- Produit --</option>
            {produitsQ.data?.filter((p) => p.actif).map((p) => (
              <option key={p.id} value={p.id}>{p.code} - {p.nom} (stock {p.quantiteStock})</option>
            ))}
          </select>
        ) : (
          <select value={serviceId} onChange={(e) => setServiceId(e.target.value)}>
            <option value="">-- Service --</option>
            {servicesQ.data?.filter((s) => s.actif).map((s) => (
              <option key={s.id} value={s.id}>{s.code} - {s.designation} ({s.tarif} DH)</option>
            ))}
          </select>
        )}{" "}

        <input
          type="number"
          min="1"
          value={quantite}
          onChange={(e) => setQuantite(e.target.value)}
          style={{ width: 70 }}
        />{" "}
        <button type="button" onClick={ajouterLigne}>Ajouter la ligne</button>

        <ul>
          {lignes.map((l, i) => (
            <li key={i}>
              {l.produitId
                ? `[Produit] ${nomProduit(l.produitId)}`
                : `[Service] ${nomService(l.serviceId)}`}{" "}
              x {l.quantiteCommandee}{" "}
              <button type="button" onClick={() => setLignes(lignes.filter((_, j) => j !== i))}>
                Retirer
              </button>
            </li>
          ))}
        </ul>

        <button type="button" onClick={() => creer.mutate()} disabled={!clientId || lignes.length === 0}>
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

      {detailId !== null && (
        <div
          onClick={fermerDetail}
          style={{
            position: "fixed",
            inset: 0,
            background: "rgba(15, 23, 42, 0.45)",
            display: "flex",
            alignItems: "flex-start",
            justifyContent: "center",
            padding: "28px 16px",
            overflowY: "auto",
            zIndex: 1000,
          }}
        >
          <div
            onClick={(e) => e.stopPropagation()}
            style={{
              width: "100%",
              maxWidth: 980,
              maxHeight: "90vh",
              overflowY: "auto",
              padding: 20,
              borderRadius: 10,
              background: "#fff",
              boxShadow: "0 20px 50px rgba(0, 0, 0, 0.2)",
              display: "flex",
              flexDirection: "column",
              gap: 14,
            }}
          >
            <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
              <h3 style={{ margin: 0 }}>
                Détail {detailQ.data?.numero ?? `#${detailId}`}
                {detailQ.data?.etat ? ` — ${detailQ.data.etat}` : ""}
              </h3>
              <button type="button" onClick={fermerDetail}>Fermer</button>
            </div>

            {erreur && <p style={{ color: "red", margin: 0 }}>{erreur}</p>}

            {detailQ.isLoading ? (
              <p>Chargement du détail...</p>
            ) : detailQ.data ? (
              <>
                <div style={{ overflowX: "auto" }}>
                  <table border="1" cellPadding="6" style={{ width: "100%", borderCollapse: "collapse" }}>
                    <thead>
                      <tr>
                        <th>Type</th><th>Désignation</th><th>Commandé</th><th>Réalisé / Livré</th>
                        <th>Prix</th><th>Remise %</th><th>Total HT</th><th>État</th><th>Prestation</th>
                      </tr>
                    </thead>
                    <tbody>
                      {lignesDetail.map((l) => {
                        const estService = Boolean(l.serviceId);
                        const realise = l.quantiteLivree ?? 0;
                        const reste = l.quantiteCommandee - realise;
                        const peutValiderPrestation =
                          estService &&
                          reste > 0 &&
                          (detailQ.data.etat === "EN_PREPARATION" ||
                            detailQ.data.etat === "PARTIELLEMENT_LIVREE");

                        return (
                          <tr key={l.id}>
                            <td>{estService ? "Service" : "Produit"}</td>
                            <td>{l.designation}</td>
                            <td>{l.quantiteCommandee}</td>
                            <td>{realise}</td>
                            <td>{l.prixUnitaire}</td>
                            <td>{l.remise}</td>
                            <td>{l.totalHt}</td>
                            <td
                              style={{
                                color: estService ? (reste === 0 ? "green" : "inherit") : couleurEtat[l.etat],
                                fontWeight: "bold",
                              }}
                            >
                              {estService ? (reste === 0 ? "Réalisée" : "À réaliser") : l.etat}
                            </td>
                            <td>
                              {peutValiderPrestation ? (
                                <div style={{ display: "flex", gap: 6, alignItems: "center" }}>
                                  <input
                                    type="number"
                                    min="1"
                                    max={reste}
                                    value={quantitesPrestation[l.id] ?? reste}
                                    onChange={(e) =>
                                      setQuantitesPrestation({
                                        ...quantitesPrestation,
                                        [l.id]: e.target.value,
                                      })
                                    }
                                    style={{ width: 65 }}
                                  />
                                  <input
                                    type="text"
                                    placeholder="Compte-rendu / note"
                                    value={descriptionsPrestation[l.id] ?? ""}
                                    onChange={(e) =>
                                      setDescriptionsPrestation({
                                        ...descriptionsPrestation,
                                        [l.id]: e.target.value,
                                      })
                                    }
                                    style={{ width: 160 }}
                                  />
                                  <button
                                    type="button"
                                    disabled={validerPrestation.isPending}
                                    onClick={() => {
                                      const qte = Math.min(
                                        reste,
                                        Math.max(1, Number(quantitesPrestation[l.id] ?? reste))
                                      );
                                      validerPrestation.mutate({
                                        commandeId: detailQ.data.id,
                                        commandeLigneId: l.id,
                                        quantite: qte,
                                        description: descriptionsPrestation[l.id],
                                      });
                                    }}
                                  >
                                    Valider prestation
                                  </button>
                                </div>
                              ) : estService ? (
                                "Prestation validée"
                              ) : (
                                "—"
                              )}
                            </td>
                          </tr>
                        );
                      })}
                    </tbody>
                  </table>
                </div>

                {livraisonId === detailId && lignesProduitsLivrables.length > 0 && (
                  <div style={{ padding: 12, border: "1px solid #e5e7eb", borderRadius: 8, background: "#f9fafb" }}>
                    <h4 style={{ marginTop: 0 }}>Livrer des produits</h4>

                    {adressesQ.data?.length > 0 && (
                      <div style={{ marginBottom: 8 }}>
                        <select
                          value={adresse}
                          onChange={(e) => setAdresse(e.target.value)}
                          style={{ width: "100%", maxWidth: 520 }}
                        >
                          <option value="">-- Choisir une adresse du client --</option>
                          {adressesQ.data.map((a) => {
                            const txt = formaterAdresse(a);
                            return (
                              <option key={a.id} value={txt}>
                                {txt}{a.parDefaut ? " [Défaut]" : ""}
                              </option>
                            );
                          })}
                        </select>
                      </div>
                    )}

                    <input
                      placeholder="Adresse de livraison *"
                      value={adresse}
                      onChange={(e) => setAdresse(e.target.value)}
                      style={{ width: "100%", maxWidth: 520 }}
                    />

                    <table border="1" cellPadding="6" style={{ marginTop: 10, width: "100%", borderCollapse: "collapse" }}>
                      <thead><tr><th>Produit</th><th>Reste</th><th>À livrer</th></tr></thead>
                      <tbody>
                        {lignesProduitsLivrables.map((l) => {
                          const reste = l.quantiteCommandee - (l.quantiteLivree ?? 0);
                          return (
                            <tr key={l.id}>
                              <td>{l.designation}</td>
                              <td>{reste}</td>
                              <td>
                                <input
                                  type="number"
                                  min="0"
                                  max={reste}
                                  style={{ width: 70 }}
                                  value={quantites[l.id] ?? ""}
                                  onChange={(e) => setQuantites({ ...quantites, [l.id]: e.target.value })}
                                />
                              </td>
                            </tr>
                          );
                        })}
                      </tbody>
                    </table>

                    <div style={{ marginTop: 10, display: "flex", gap: 8 }}>
                      <button
                        type="button"
                        onClick={() => livrer.mutate()}
                        disabled={lignesLivraison.length === 0 || !adresse.trim() || livrer.isPending}
                      >
                        Valider la livraison
                      </button>
                      <button type="button" onClick={() => setLivraisonId(null)}>Annuler</button>
                    </div>
                  </div>
                )}

                {bonsQ.data?.length > 0 && (
                  <div>
                    <h4 style={{ margin: "0 0 6px" }}>Bons de livraison</h4>
                    <ul style={{ margin: 0, paddingLeft: 18 }}>
                      {bonsQ.data.map((b) => (
                        <li key={b.id}>
                          {b.numero} - {b.dateLivraison} - {b.adresseLivraison}{" "}
                          ({b.lignes.map((l) => `ligne ${l.commandeLigneId} : ${l.quantiteLivree}`).join(", ")})
                        </li>
                      ))}
                    </ul>
                  </div>
                )}

                {lignesServices.length > 0 && prestationsQ.data?.length > 0 && (
                  <div>
                    <h4 style={{ margin: "0 0 6px" }}>Prestations réalisées</h4>
                    <ul style={{ margin: 0, paddingLeft: 18 }}>
                      {prestationsQ.data.map((p) => (
                        <li key={p.id}>
                          <strong>{designationLigne(p.commandeLigneId)}</strong> — {p.datePrestation} — qté{" "}
                          {p.quantite}
                          {p.description ? ` — ${p.description}` : ""}
                          {p.statut ? ` (${p.statut})` : ""}
                        </li>
                      ))}
                    </ul>
                  </div>
                )}
              </>
            ) : null}
          </div>
        </div>
      )}
    </>
  );
}