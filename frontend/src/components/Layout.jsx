import { useEffect, useState } from "react";
import { NavLink, Outlet, useLocation, useNavigate } from "react-router-dom";
import { acces, infoRole } from "../roles";

const SECTIONS_MENU = [
  {
    titre: "Pilotage",
    items: [{ to: "/", titre: "Tableau de bord" }],
  },
  {
    titre: "Relations & Catalogue",
    items: [
      { to: "/clients", titre: "Clients", module: "clients" },
      { to: "/fournisseurs", titre: "Fournisseurs", module: "fournisseurs" },
      { to: "/produits", titre: "Produits", module: "produits" },
      { to: "/services", titre: "Services", module: "services", fallbackModule: "produits" },
      { to: "/categories", titre: "Catégories", module: "categories", fallbackModule: "produits" },
      { to: "/stock", titre: "Stock", module: "stock" },
    ],
  },
  {
    titre: "Ventes & Facturation",
    items: [
      { to: "/devis", titre: "Devis", module: "devis" },
      { to: "/commandes", titre: "Commandes", module: "commandes" },
      { to: "/factures", titre: "Factures", module: "factures" },
      { to: "/paiements", titre: "Paiements", module: "paiements" },
      { to: "/relances", titre: "Relances", module: "relances" },
      { to: "/depenses", titre: "Dépenses", module: "depenses" },
      { to: "/litiges", titre: "Litiges", module: "litiges" },
    ],
  },
  {
    titre: "Administration",
    items: [
      { to: "/utilisateurs", titre: "Utilisateurs", module: "utilisateurs" },
      { to: "/audit", titre: "Audit", module: "audit" },
    ],
  },
];

function resoudreAcces(item) {
  if (!item.module) return true;
  return acces(item.module) || (item.fallbackModule ? acces(item.fallbackModule) : null);
}

function initialesNom(nom) {
  const propre = String(nom ?? "").trim();
  if (!propre) return "U";
  const parts = propre.split(/\s+/);
  return parts.length >= 2
    ? `${parts[0][0]}${parts[1][0]}`.toUpperCase()
    : propre.slice(0, 2).toUpperCase();
}

const navStyle = {
  width: 256,
  flexShrink: 0,
  background: "#0f172a",
  color: "#f8fafc",
  padding: 16,
  display: "flex",
  flexDirection: "column",
  gap: 16,
  position: "sticky",
  top: 0,
  height: "100vh",
  overflowY: "auto",
  boxSizing: "border-box",
};

const logoutBtnStyle = {
  width: "100%",
  padding: "8px 12px",
  borderRadius: 8,
  border: "1px solid rgba(248, 250, 252, 0.18)",
  background: "rgba(255, 255, 255, 0.06)",
  color: "#f8fafc",
  fontSize: 13,
  fontWeight: 500,
  cursor: "pointer",
};

export default function Layout() {
  const navigate = useNavigate();
  const location = useLocation();
  const info = infoRole();
  const [menuOuvert, setMenuOuvert] = useState(false);

  const nomUtilisateur = localStorage.getItem("nom") || "Utilisateur";

  useEffect(() => {
    setMenuOuvert(false);
  }, [location.pathname]);

  function deconnecter() {
    localStorage.clear();
    navigate("/login");
  }

  const sectionsVisibles = SECTIONS_MENU.map((section) => ({
    ...section,
    items: section.items.filter((m) => Boolean(resoudreAcces(m))),
  })).filter((section) => section.items.length > 0);

  return (
    <div style={{ display: "flex", minHeight: "100vh", background: "#f8fafc" }}>
      {menuOuvert && (
        <div
          onClick={() => setMenuOuvert(false)}
          style={{
            position: "fixed",
            inset: 0,
            background: "rgba(15, 23, 42, 0.45)",
            zIndex: 40,
          }}
        />
      )}

      <aside
        style={{
          ...navStyle,
          zIndex: 50,
        }}
      >
        <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between", gap: 8 }}>
          <div>
            <div style={{ fontSize: 16, fontWeight: 700, letterSpacing: "-0.01em" }}>
              Facturation PME
            </div>
            <div style={{ fontSize: 11, color: "#94a3b8", marginTop: 2 }}>
              Gestion commerciale &amp; finance
            </div>
          </div>
          {menuOuvert && (
            <button
              type="button"
              onClick={() => setMenuOuvert(false)}
              style={{
                background: "transparent",
                border: "1px solid rgba(255,255,255,0.2)",
                color: "#fff",
                borderRadius: 6,
                padding: "4px 8px",
                cursor: "pointer",
              }}
            >
              ✕
            </button>
          )}
        </div>

        <nav style={{ display: "flex", flexDirection: "column", gap: 14, flex: 1 }}>
          {sectionsVisibles.map((section) => (
            <div key={section.titre}>
              <div
                style={{
                  fontSize: 11,
                  fontWeight: 600,
                  textTransform: "uppercase",
                  letterSpacing: "0.06em",
                  color: "#64748b",
                  padding: "0 10px 6px",
                }}
              >
                {section.titre}
              </div>
              <div style={{ display: "flex", flexDirection: "column", gap: 2 }}>
                {section.items.map((m) => {
                  const niveau = resoudreAcces(m);
                  return (
                    <NavLink
                      key={m.to}
                      to={m.to}
                      end={m.to === "/"}
                      style={({ isActive }) => ({
                        display: "flex",
                        alignItems: "center",
                        justifyContent: "space-between",
                        gap: 8,
                        padding: "8px 10px",
                        borderRadius: 8,
                        color: isActive ? "#ffffff" : "#cbd5e1",
                        background: isActive ? "#2563eb" : "transparent",
                        textDecoration: "none",
                        fontSize: 13.5,
                        fontWeight: isActive ? 600 : 400,
                      })}
                    >
                      <span>{m.titre}</span>
                      {niveau === "lecture" && (
                        <span
                          style={{
                            fontSize: 10,
                            padding: "1px 6px",
                            borderRadius: 999,
                            background: "rgba(255, 255, 255, 0.14)",
                            color: "#e2e8f0",
                          }}
                        >
                          lecture
                        </span>
                      )}
                    </NavLink>
                  );
                })}
              </div>
            </div>
          ))}
        </nav>

        <div
          style={{
            borderTop: "1px solid rgba(148, 163, 184, 0.2)",
            paddingTop: 12,
            display: "flex",
            flexDirection: "column",
            gap: 10,
          }}
        >
          <div style={{ display: "flex", alignItems: "center", gap: 10 }}>
            <div
              style={{
                width: 34,
                height: 34,
                borderRadius: "50%",
                background: "#1e293b",
                border: "1px solid rgba(255,255,255,0.14)",
                display: "flex",
                alignItems: "center",
                justifyContent: "center",
                fontSize: 12,
                fontWeight: 700,
                flexShrink: 0,
              }}
            >
              {initialesNom(nomUtilisateur)}
            </div>
            <div style={{ minWidth: 0 }}>
              <div
                style={{
                  fontSize: 13,
                  fontWeight: 600,
                  whiteSpace: "nowrap",
                  overflow: "hidden",
                  textOverflow: "ellipsis",
                }}
              >
                {nomUtilisateur}
              </div>
              <div style={{ fontSize: 11.5, color: "#94a3b8" }}>
                {info?.libelle || "Utilisateur"}
              </div>
            </div>
          </div>

          <button type="button" style={logoutBtnStyle} onClick={deconnecter}>
            Déconnexion
          </button>
        </div>
      </aside>

      <main style={{ flex: 1, minWidth: 0, padding: "24px 28px" }}>
        <div style={{ maxWidth: 1320, margin: "0 auto" }}>
          <Outlet />
        </div>
      </main>
    </div>
  );
}