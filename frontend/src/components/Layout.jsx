import { NavLink, Outlet, useNavigate } from "react-router-dom";
import { acces, infoRole } from "../roles";

const MENU = [
  { to: "/", titre: "Tableau de bord" },
  { to: "/clients", titre: "Clients", module: "clients" },
  { to: "/fournisseurs", titre: "Fournisseurs", module: "fournisseurs" },
  { to: "/produits", titre: "Produits", module: "produits" },
  { to: "/services", titre: "Services", module: "services", fallbackModule: "produits" },
  { to: "/categories", titre: "Catégories", module: "categories", fallbackModule: "produits" },
  { to: "/stock", titre: "Stock", module: "stock" },
  { to: "/devis", titre: "Devis", module: "devis" },
  { to: "/commandes", titre: "Commandes", module: "commandes" },
  { to: "/factures", titre: "Factures", module: "factures" },
  { to: "/paiements", titre: "Paiements", module: "paiements" },
  { to: "/relances", titre: "Relances", module: "relances" },
  { to: "/depenses", titre: "Dépenses", module: "depenses" },
  { to: "/litiges", titre: "Litiges", module: "litiges" },
  { to: "/utilisateurs", titre: "Utilisateurs", module: "utilisateurs" },
  { to: "/audit", titre: "Audit", module: "audit" },
];

function resoudreAcces(item) {
  if (!item.module) return true;
  return acces(item.module) || (item.fallbackModule ? acces(item.fallbackModule) : null);
}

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
        {MENU.filter((m) => Boolean(resoudreAcces(m))).map((m) => {
          const niveau = resoudreAcces(m);
          return (
            <div key={m.to} style={{ margin: "8px 0" }}>
              <NavLink
                to={m.to}
                end={m.to === "/"}
                style={({ isActive }) => ({
                  color: "white",
                  textDecoration: "none",
                  fontWeight: isActive ? 700 : 400,
                  opacity: isActive ? 1 : 0.85,
                })}
              >
                {m.titre}
                {niveau === "lecture" && (
                  <small style={{ opacity: 0.6 }}> (lecture)</small>
                )}
              </NavLink>
            </div>
          );
        })}
        <hr />
        <small>{localStorage.getItem("nom")}<br />{info?.libelle}</small>
        <br /><br />
        <button type="button" onClick={deconnecter}>Déconnexion</button>
      </nav>
      <main style={{ flex: 1, padding: 24 }}>
        <Outlet />
      </main>
    </div>
  );
}