import { NavLink, Outlet, useNavigate } from "react-router-dom";
import { acces, infoRole } from "../roles";

const MENU = [
  { to: "/", titre: "Tableau de bord" },
  { to: "/clients", titre: "Clients", module: "clients" },
  { to: "/produits", titre: "Produits", module: "produits" },
  { to: "/devis", titre: "Devis", module: "devis" },
  { to: "/commandes", titre: "Commandes", module: "commandes" },
  { to: "/factures", titre: "Factures", module: "factures" },
  { to: "/paiements", titre: "Paiements", module: "paiements" },
  { to: "/litiges", titre: "Litiges", module: "litiges" },
  { to: "/utilisateurs", titre: "Utilisateurs", module: "utilisateurs" },
  { to: "/audit", titre: "Audit", module: "audit" },
];

export default function Layout() {
  const navigate = useNavigate();
  const info = infoRole();

  function deconnecter() {
    localStorage.clear();
    navigate("/login");
  }

  return (
    <div style={{ display: "flex", minHeight: "100vh" }}>
      <nav style={{ width: 240, background: "#1f2937", color: "white", padding: 16 }}>
        <h3>Facturation PME</h3>
        {MENU.filter((m) => !m.module || acces(m.module)).map((m) => (
          <div key={m.to} style={{ margin: "8px 0" }}>
            <NavLink to={m.to} end style={{ color: "white", textDecoration: "none" }}>
              {m.titre}
              {m.module && acces(m.module) === "lecture" && (
                <small style={{ opacity: 0.6 }}> (lecture)</small>
              )}
            </NavLink>
          </div>
        ))}
        <hr />
        <small>{localStorage.getItem("nom")}<br />{info?.libelle}</small>
        <br /><br />
        <button onClick={deconnecter}>Déconnexion</button>
      </nav>
      <main style={{ flex: 1, padding: 24 }}>
        <Outlet />
      </main>
    </div>
  );
}