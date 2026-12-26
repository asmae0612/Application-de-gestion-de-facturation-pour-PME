import { useEffect, useState } from "react";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import DataTable from "../components/DataTable";
import { api, apiFichier } from "../api/client";
import { getRole, peutEcrire } from "../roles";

const ROLES_CREATION_FACTURE = new Set([
  "ADMIN",
  "AGENT_FACTURATION",
  "FACTURATION",
]);

const ROLES_BLOQUES_FACTURE = new Set([
  "AGENT_PAIEMENT",
  "PAIEMENT",
  "FINANCIER",
  "GESTIONNAIRE_FINANCIER",
  "COMPTABLE",
]);

function normaliserRole(role) {
  return String(role ?? "")
    .trim()
    .toUpperCase()
    .replace(/^ROLE_/, "");
}

function peutCreerFacture() {
  const role = normaliserRole(getRole());
  if (!role || ROLES_BLOQUES_FACTURE.has(role)) return false;
  if (ROLES_CREATION_FACTURE.has(role)) return true;
  return Boolean(peutEcrire("factures"));
}

function DetailAvoir({ avoir }) {
  const lignes = [
    ["Montant HT", avoir.montantHt],
    ["TVA", avoir.montantTva],
    ["Total TTC", avoir.montantTtc],
  ];
  return (
    <div style={{ background: "#eaf7ee", border: "1px solid #b7e0c2", borderRadius: 8, padding: 16 }}>
      <p style={{ margin: "0 0 12px", color: "#15703a", fontWeight: 700 }}>
        Avoir en faveur du client
      </p>
      {lignes.map(([nom, valeur], i) => (
        <div
          key={nom}
          style={{
            display: "flex",
            justifyContent: "space-between",
            padding: "6px 0",
            fontWeight: i === 2 ? 700 : 400,
            borderTop: i === 2 ? "1px solid #b7e0c2" : "none",
          }}
        >
          <span>{nom}</span>
          <span>{Number(valeur).toFixed(2)} DH</span>
        </div>
      ))}
    </div>
  );
}

export default function Factures() {
  const queryClient = useQueryClient();
  const [filtre, setFiltre] = useState("");
  const [detailId, setDetailId] = useState(null);
  const [commandeId, setCommandeId] = useState("");
  const [delai, setDelai] = useState(30);
  const [erreur, setErreur] = useState("");
  const [message, setMessage] = useState("");
  const [envoiId, setEnvoiId] = useState(null);
  const [quantitesAvoir, setQuantitesAvoir] = useState({});
  const [motif, setMotif] = useState("");
  const [montantHt, setMontantHt] = useState("");

  const autoriseCreation = peutCreerFacture();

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

  function fermerDetail() {
    setDetailId(null);
    setMotif("");
    setMontantHt("");
    setQuantitesAvoir({});
    setErreur("");
  }

  useEffect(() => {
    if (detailId === null) return;
    function onKeyDown(e) {
      if (e.key === "Escape") {
        fermerDetail();
      }
    }
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, [detailId]);

  function rafraichir() {
    ["factures", "facture", "creances", "commandes", "audit"].forEach((k) =>
      queryClient.invalidateQueries({ queryKey: [k] })
    );
  }

  function formaterErreur(e, fallback) {
    const msg = e?.message || fallback;
    if (String(msg).includes("403") || /forbidden|accès refusé/i.test(String(msg))) {
      return "Accès refusé : votre rôle ne permet pas d'effectuer cette action sur les factures.";
    }
    return msg;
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
    onError: (e) => {
      setMessage("");
      setErreur(formaterErreur(e, "Création de facture impossible"));
    },
  });

  const valider = useMutation({
    mutationFn: (id) => api(`/api/factures/${id}/valider`, { method: "POST" }),
    onSuccess: (f) => {
      setMessage(`Facture ${f.numero} validée et verrouillée`);
      setErreur("");
      rafraichir();
    },
    onError: (e) => {
      setMessage("");
      setErreur(formaterErreur(e, "Validation impossible"));
    },
  });

  const envoyer = useMutation({
    mutationFn: (id) => api(`/api/factures/${id}/envoyer`, { method: "POST" }),
    onSuccess: (r) => {
      setMessage(`${r.message} à ${r.destinataire}`);
      setErreur("");
      rafraichir();
    },
    onError: (e) => {
      setMessage("");
      setErreur(formaterErreur(e, "Envoi impossible"));
    },
    onSettled: () => setEnvoiId(null),
  });

  function lancerEnvoi(id) {
    setEnvoiId(id);
    envoyer.mutate(id);
  }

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

  const avoir = useMutation({
    mutationFn: (factureId) => {
      const lignes = Object.fromEntries(
        Object.entries(quantitesAvoir)
          .map(([id, q]) => [id, Number(q)])
          .filter(([, q]) => Number.isInteger(q) && q > 0)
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
    onError: (e) => {
      setMessage("");
      setErreur(formaterErreur(e, "Émission d'avoir impossible"));
    },
  });

  const avoirCredit = useMutation({
    mutationFn: (factureId) =>
      api(`/api/factures/${factureId}/avoirs`, {
        method: "POST",
        body: { montantHt: Number(montantHt) },
      }),
    onSuccess: (a) => {
      setMessage(`Avoir ${a.numero} émis`);
      setErreur("");
      setMontantHt("");
      rafraichir();
      queryClient.invalidateQueries({ queryKey: ["clients"] });
    },
    onError: (e) => { setMessage(""); setErreur(e.message); },
  });

  if (facturesQ.isLoading) return <p>Chargement...</p>;
  if (facturesQ.error) return <p style={{ color: "red" }}>{facturesQ.error.message}</p>;

  const nomClient = (id) => clientsQ.data?.find((c) => c.id === id)?.nom ?? id;
  const aujourdhui = new Date().toISOString().slice(0, 10);
  const reste = (f) => {
    if (f.type === "AVOIR") return "0.00";
    const montant =
      Number(f.montantTtc ?? 0) -
      Number(f.montantPaye ?? 0) -
      Number(f.montantAvoir ?? 0);
    return Math.max(0, montant).toFixed(2); // jamais négatif
  };

  const envoyable = (f) => !["BROUILLON", "ANNULEE"].includes(f.statut);
  const creditable = (f) =>
    autoriseCreation &&
    peutEcrire("factures") &&
    ["VALIDEE", "PARTIELLEMENT_PAYEE", "EN_RETARD"].includes(f.statut);

  const dejaFacturees = new Set((facturesQ.data || []).map((f) => f.commandeId));
  const aFacturer = (commandesQ.data || []).filter(
    (c) => c.etat === "LIVREE" && !dejaFacturees.has(c.id)
  );

  const totalCreances = (creancesQ.data || []).reduce((s, f) => s + Number(reste(f)), 0);

  const rows = facturesQ.data.map((f) => ({
    ...f,
    client: nomClient(f.clientId),
    ttc: f.montantTtc ?? f.totalTtc,
    restant: reste(f),
    retard:
      f.dateEcheance &&
      f.dateEcheance < aujourdhui &&
      ["VALIDEE", "PARTIELLEMENT_PAYEE", "EN_RETARD"].includes(f.statut)
        ? "En retard"
        : "",
    actions: (
      <>
        <button
          type="button"
          onClick={() => {
            setMotif("");
            setQuantitesAvoir({});
            setErreur("");
            setDetailId(f.id);
          }}
        >
          Détail
        </button>{" "}
        <button type="button" onClick={() => telechargerPdf(f)}>
          PDF
        </button>{" "}
        {autoriseCreation && f.statut === "BROUILLON" && (
          <button type="button" onClick={() => valider.mutate(f.id)}>
            Valider
          </button>
        )}
        {envoyable(f) && (
          <button type="button" onClick={() => lancerEnvoi(f.id)} disabled={envoiId === f.id}>
            {envoiId === f.id ? "Envoi..." : "Envoyer par e-mail"}
          </button>
        )}
      </>
    ),
  }));

  const couleur = {
    BROUILLON: "gray",
    VALIDEE: "blue",
    PAYEE: "green",
    PARTIELLEMENT_PAYEE: "orange",
    EN_RETARD: "red",
    ANNULEE: "gray",
    AVOIR_EMIS: "green",
  };

  return (
    <>
      <h1>Factures</h1>
      {erreur && detailId === null && <p style={{ color: "red" }}>{erreur}</p>}
      {message && <p style={{ color: "green" }}>{message}</p>}

      <p>
        Créances en attente : <b>{creancesQ.data?.length ?? 0}</b> facture(s), reste à encaisser :{" "}
        <b>{totalCreances.toFixed(2)} DH</b>
      </p>

      {autoriseCreation && (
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
          <input
            type="number"
            min="0"
            value={delai}
            style={{ width: 60 }}
            onChange={(e) => setDelai(e.target.value)}
          />{" "}
          jours{" "}
          <button type="button" onClick={() => creer.mutate()} disabled={!commandeId}>
            Créer le brouillon
          </button>
        </div>
      )}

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
              border: "1px solid #d1d5db",
              boxShadow: "0 20px 50px rgba(0, 0, 0, 0.2)",
              display: "flex",
              flexDirection: "column",
              gap: 14,
            }}
          >
            <div
              style={{
                display: "flex",
                justifyContent: "space-between",
                alignItems: "center",
                gap: 12,
                flexWrap: "wrap",
              }}
            >
              <h3 style={{ margin: 0 }}>
                Détail {detailQ.data?.numero ?? `#${detailId}`}{" "}
                {detailQ.data?.statut && (
                  <span style={{ color: couleur[detailQ.data.statut] }}>
                    ({detailQ.data.statut})
                  </span>
                )}
              </h3>
              <div style={{ display: "flex", gap: 8, flexWrap: "wrap" }}>
                {detailQ.data && (
                  <>
                    <button type="button" onClick={() => telechargerPdf(detailQ.data)}>
                      PDF
                    </button>
                    {envoyable(detailQ.data) && (
                      <button
                        type="button"
                        onClick={() => lancerEnvoi(detailQ.data.id)}
                        disabled={envoiId === detailQ.data.id}
                      >
                        {envoiId === detailQ.data.id ? "Envoi..." : "Envoyer par e-mail"}
                      </button>
                    )}
                  </>
                )}
                <button type="button" onClick={fermerDetail}>
                  Fermer
                </button>
              </div>
            </div>

            {erreur && <p style={{ color: "red", margin: 0 }}>{erreur}</p>}

            {detailQ.isLoading ? (
              <p>Chargement du détail...</p>
            ) : detailQ.data?.type === "AVOIR" ? (
              <DetailAvoir avoir={detailQ.data} />
            ) : detailQ.data ? (
              <>
                <p style={{ margin: 0 }}>
                  <i>
                    Les lignes d&apos;une facture proviennent de la commande et ne sont pas
                    modifiables.
                    {!["BROUILLON", "AVOIR_EMIS"].includes(detailQ.data.statut)
                      ? " Toute correction passe par un avoir."
                      : ""}
                  </i>
                </p>

                <div style={{ overflowX: "auto" }}>
                  <table
                    border="1"
                    cellPadding="6"
                    style={{ width: "100%", borderCollapse: "collapse" }}
                  >
                    <thead>
                      <tr>
                        <th>Désignation</th>
                        <th>Qté</th>
                        <th>Prix</th>
                        <th>Remise %</th>
                        <th>TVA %</th>
                        <th>Total HT</th>
                        {creditable(detailQ.data) && <th>Qté à créditer</th>}
                      </tr>
                    </thead>
                    <tbody>
                      {detailQ.data.lignes.map((l) => {
                        const maxCreditable =
                          l.quantiteRestante ?? l.resteAcrediter ?? l.quantite;
                        return (
                          <tr key={l.id}>
                            <td>{l.designation}</td>
                            <td>{l.quantite}</td>
                            <td>{l.prixUnitaire}</td>
                            <td>{l.remise}</td>
                            <td>{l.tauxTva}</td>
                            <td>{l.totalHt}</td>
                            {creditable(detailQ.data) && (
                              <td>
                                <input
                                  type="number"
                                  min="0"
                                  max={maxCreditable}
                                  disabled={maxCreditable <= 0}
                                  style={{ width: 70 }}
                                  value={quantitesAvoir[l.id] ?? ""}
                                  onChange={(e) =>
                                    setQuantitesAvoir({
                                      ...quantitesAvoir,
                                      [l.id]: e.target.value,
                                    })
                                  }
                                />
                              </td>
                            )}
                          </tr>
                        );
                      })}
                    </tbody>
                  </table>
                </div>

                {creditable(detailQ.data) && (
                  <div
                    style={{
                      display: "flex",
                      gap: 8,
                      flexWrap: "wrap",
                      alignItems: "center",
                    }}
                  >
                    <input
                      placeholder="Motif de l'avoir *"
                      value={motif}
                      style={{ width: 260 }}
                      onChange={(e) => setMotif(e.target.value)}
                    />
                    <button
                      type="button"
                      disabled={!motif.trim() || avoir.isPending}
                      onClick={() => {
                        const partiel = Object.values(quantitesAvoir).some(
                          (q) => Number(q) > 0
                        );
                        if (
                          window.confirm(
                            `Émettre un avoir ${partiel ? "partiel" : "TOTAL"} ? Action définitive.`
                          )
                        ) {
                          avoir.mutate(detailQ.data.id);
                        }
                      }}
                    >
                      Émettre un avoir
                    </button>
                    <small>
                      Sans quantité saisie : avoir total (sur le reliquat non crédité).
                    </small>
                  </div>
                )}

                {autoriseCreation && detailQ.data.statut === "PAYEE" && (
                  <div style={{ display: "flex", gap: 8, flexWrap: "wrap" }}>
                    <input
                      type="number"
                      min="0.01"
                      step="0.01"
                      placeholder="Montant HT de l'avoir"
                      value={montantHt}
                      onChange={(e) => setMontantHt(e.target.value)}
                    />
                    <button
                      type="button"
                      disabled={!(Number(montantHt) > 0) || avoirCredit.isPending}
                      onClick={() => {
                        if (window.confirm("Émettre cet avoir en crédit client ?")) {
                          avoirCredit.mutate(detailQ.data.id);
                        }
                      }}
                    >
                      Avoir en crédit client
                    </button>
                  </div>
                )}

                <p style={{ margin: 0 }}>
                  HT : <b>{detailQ.data.montantHt ?? detailQ.data.totalHt}</b> | TVA :{" "}
                  <b>{detailQ.data.montantTva ?? detailQ.data.totalTva}</b> | TTC :{" "}
                  <b>{detailQ.data.montantTtc ?? detailQ.data.totalTtc}</b>
                </p>
              </>
            ) : null}
          </div>
        </div>
      )}
    </>
  );
}