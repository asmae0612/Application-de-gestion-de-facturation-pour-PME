import { NavLink, Outlet } from "react-router-dom";

const menu = [
  { to: "/", label: "Tableau de bord" },
  { to: "/clients", label: "Clients" },
  { to: "/produits", label: "Produits" },
  { to: "/devis", label: "Devis" },
  { to: "/commandes", label: "Commandes" },
  { to: "/factures", label: "Factures" },
  { to: "/paiements", label: "Paiements" },
  { to: "/litiges", label: "Litiges" },
];

export default function Layout() {
  return (
    <div style={{ display: "flex", minHeight: "100vh" }}>
      <nav style={{ width: 220, background: "#1f2937", padding: 16 }}>
        <h3 style={{ color: "white" }}>Facturation PME</h3>
        {menu.map((m) => (
          <NavLink
            key={m.to}
            to={m.to}
            end={m.to === "/"}
            style={({ isActive }) => ({
              display: "block",
              padding: "8px 12px",
              marginBottom: 4,
              borderRadius: 6,
              color: "white",
              textDecoration: "none",
              background: isActive ? "#3b82f6" : "transparent",
            })}
          >
            {m.label}
          </NavLink>
        ))}
      </nav>
      <main style={{ flex: 1, padding: 24 }}>
        <Outlet />
      </main>
    </div>
  );
}