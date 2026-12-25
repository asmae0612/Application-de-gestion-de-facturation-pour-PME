import { useQuery } from "@tanstack/react-query";
import { Link } from "react-router-dom";
import { ResponsiveContainer, BarChart, Bar, XAxis, YAxis, CartesianGrid, Tooltip, LabelList } from "recharts";
import { api } from "../api/client";
import { getRole, infoRole } from "../roles";
import "./Dashboard.css";

const ROLES_RAPPORTS = [
  "ADMIN",
  "GESTIONNAIRE_FINANCIER",
  "RESPONSABLE_COMMERCIAL",
  "AGENT_FACTURATION",
];
const ROLES_CA_CLIENTS = ["ADMIN", "GESTIONNAIRE_FINANCIER", "RESPONSABLE_COMMERCIAL"];
const ROLES_RETARDS = ["ADMIN", "GESTIONNAIRE_FINANCIER", "AGENT_FACTURATION"];
const ROLES_RELANCES = ["ADMIN", "GESTIONNAIRE_FINANCIER"];

const BLEU = "#2a78d6";
const nombre = (v) => Number(v ?? 0).toLocaleString("fr-FR", { maximumFractionDigits: 2 });
const dh = (v) => `${nombre(v)} DH`;
const court = (v) => Number(v).toLocaleString("fr-FR", { notation: "compact" });
const nomMois = (m) => new Date(`${m}-01T00:00:00`).toLocaleDateString("fr-FR", { month: "short", year: "2-digit" });

const useRapport = (code, enabled = true) =>
  useQuery({
    queryKey: ["rapports", code],
    queryFn: () => api(`/api/rapports/${code}`),
    enabled,
    refetchOnMount: "always",
  });

function Kpi({ titre, valeur, detail }) {
  return (
    <div className="tb-carte tb-kpi">
      <small>{titre}</small>
      <strong>{valeur}</strong>
      {detail && <span>{detail}</span>}
    </div>
  );
}

function Responsabilites({ info }) {
  if (!info?.responsabilites?.length) return null;
  return (
    <div className="tb-carte" style={{ maxWidth: 520, marginTop: 20 }}>
      <h3>Vos responsabilités</h3>
      <ul>
        {info.responsabilites.map((r) => (
          <li key={r}>{r}</li>
        ))}
      </ul>
    </div>
  );
}

function Rapports({ role }) {
  const voirCaClients = ROLES_CA_CLIENTS.includes(role);
  const voirRetards = ROLES_RETARDS.includes(role);

  const indicateurs = useRapport("indicateurs", true);
  const ca = useRapport("chiffre-affaires", voirCaClients);
  const clients = useRapport("meilleurs-clients", voirCaClients);
  const retards = useRapport("factures-en-retard", voirRetards);

  const requetesBloquees = [
    indicateurs,
    ...(voirCaClients ? [ca, clients] : []),
    ...(voirRetards ? [retards] : []),
  ];

  if (requetesBloquees.some((r) => r.isLoading)) return <p>Chargement...</p>;
  if (indicateurs.error) return <p style={{ color: "red" }}>{indicateurs.error.message}</p>;

  const k = indicateurs.data;
  const mois = (ca.data ?? []).map((m) => ({ nom: nomMois(m.mois), montant: Number(m.montant) }));
  const top = (clients.data ?? []).map((c) => ({ nom: c.nom, montant: Number(c.montant) }));

  return (
    <>
      <div className="tb-kpis">
        <Kpi titre="Chiffre d'affaires du mois" valeur={dh(k.caMois)} detail="HT, avoirs déduits" />
        <Kpi titre="Encaissé ce mois" valeur={dh(k.encaisseMois)} detail="Paiements reçus" />
        <Kpi titre="Reste à encaisser" valeur={dh(k.resteAEncaisser)} detail="TTC, factures ouvertes" />
        <Kpi titre="En retard" valeur={dh(k.montantEnRetard)} detail={`${k.facturesEnRetard} facture(s) échue(s)`} />
      </div>

      {voirCaClients && (
        ca.error || clients.error ? (
          <p style={{ color: "red" }}>{(ca.error || clients.error).message}</p>
        ) : (
          <div className="tb-graphes">
            <div className="tb-carte">
              <h3>Chiffre d'affaires HT — 12 derniers mois (DH)</h3>
              <ResponsiveContainer width="100%" height={260}>
                <BarChart data={mois} margin={{ top: 8, right: 8, left: 0, bottom: 0 }}>
                  <CartesianGrid vertical={false} stroke="#eee" />
                  <XAxis dataKey="nom" tick={{ fontSize: 11 }} tickLine={false} />
                  <YAxis tickFormatter={court} tick={{ fontSize: 11 }} axisLine={false} tickLine={false} width={48} />
                  <Tooltip formatter={(v) => [dh(v), "CA HT"]} cursor={{ fill: "#f3f4f6" }} />
                  <Bar dataKey="montant" fill={BLEU} radius={[4, 4, 0, 0]} maxBarSize={28} />
                </BarChart>
              </ResponsiveContainer>
              <details>
                <summary>Voir le tableau</summary>
                <table className="tb-table">
                  <tbody>
                    {mois.map((m) => (
                      <tr key={m.nom}>
                        <td>{m.nom}</td>
                        <td className="num">{dh(m.montant)}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </details>
            </div>

            <div className="tb-carte">
              <h3>Meilleurs clients — CA HT sur 12 mois (DH)</h3>
              {top.length === 0 ? (
                <p className="tb-vide">Aucune vente sur la période.</p>
              ) : (
                <ResponsiveContainer width="100%" height={260}>
                  <BarChart data={top} layout="vertical" margin={{ top: 0, right: 80, left: 0, bottom: 0 }}>
                    <XAxis type="number" hide />
                    <YAxis type="category" dataKey="nom" width={130} tick={{ fontSize: 12 }} axisLine={false} tickLine={false} />
                    <Tooltip formatter={(v) => [dh(v), "CA HT"]} cursor={{ fill: "#f3f4f6" }} />
                    <Bar dataKey="montant" fill={BLEU} radius={[0, 4, 4, 0]} maxBarSize={22}>
                      <LabelList dataKey="montant" position="right" formatter={nombre} style={{ fontSize: 12, fill: "#52514e" }} />
                    </Bar>
                  </BarChart>
                </ResponsiveContainer>
              )}
            </div>
          </div>
        )
      )}

      {voirRetards && (
        <div className="tb-carte">
          <h3>Factures en retard</h3>
          {retards.error ? (
            <p style={{ color: "red" }}>{retards.error.message}</p>
          ) : (retards.data ?? []).length === 0 ? (
            <p className="tb-vide">Aucune facture en retard.</p>
          ) : (
            <table className="tb-table">
              <thead>
                <tr>
                  <th>Facture</th>
                  <th>Client</th>
                  <th>Échéance</th>
                  <th>Retard</th>
                  <th className="num">Reste à payer</th>
                </tr>
              </thead>
              <tbody>
                {retards.data.map((f) => (
                  <tr key={f.id}>
                    <td>{f.numero}</td>
                    <td>{f.client}</td>
                    <td>{new Date(`${f.echeance}T00:00:00`).toLocaleDateString("fr-FR")}</td>
                    <td><span className="tb-badge">{f.joursRetard} j</span></td>
                    <td className="num">{dh(f.reste)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
          {ROLES_RELANCES.includes(role) && (
            <p><Link to="/relances">Aller aux relances →</Link></p>
          )}
        </div>
      )}
    </>
  );
}

export default function Dashboard() {
  const role = getRole();
  const info = infoRole();
  const peutVoirRapports = ROLES_RAPPORTS.includes(role);

  return (
    <>
      <div className="tb-entete">
        <h1>Tableau de bord</h1>
        <p>Bonjour {localStorage.getItem("nom")} — {info?.libelle}</p>
      </div>
      {peutVoirRapports ? (
        <>
          <Rapports role={role} />
          {role === "AGENT_FACTURATION" && <Responsabilites info={info} />}
        </>
      ) : (
        <Responsabilites info={info} />
      )}
    </>
  );
}