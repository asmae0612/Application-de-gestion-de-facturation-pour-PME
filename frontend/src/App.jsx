import { BrowserRouter, Routes, Route, Navigate } from "react-router-dom";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import Layout from "./components/Layout";
import Login from "./pages/Login";
import Dashboard from "./pages/Dashboard";
import Clients from "./pages/Clients";
import Fournisseurs from "./pages/Fournisseurs";
import Relances from "./pages/Relances";
import Produits from "./pages/Produits";
import Services from "./pages/Services";
import Categories from "./pages/Categories";
import Devis from "./pages/Devis";
import Commandes from "./pages/Commandes";
import Factures from "./pages/Factures";
import Paiements from "./pages/Paiements";
import Utilisateurs from "./pages/Utilisateurs";
import AuditPage from "./pages/AuditPage";
import { acces } from "./roles";
import Litiges from "./pages/Litiges";
import Depenses from "./pages/Depenses";
import Stock from "./pages/Stock";

const queryClient = new QueryClient();

// Redirige vers /login si aucun token n'est stocké
function Protege({ children }) {
  return localStorage.getItem("token") ? children : <Navigate to="/login" replace />;
}

// Redirige vers l'accueil si le rôle n'a pas accès au module
function AvecRole({ module, fallbackModule, children }) {
  const autorise = acces(module) || (fallbackModule ? acces(fallbackModule) : false);
  return autorise ? children : <Navigate to="/" replace />;
}

export default function App() {
  return (
    <QueryClientProvider client={queryClient}>
      <BrowserRouter>
        <Routes>
          <Route path="/login" element={<Login />} />

          <Route
            element={
              <Protege>
                <Layout />
              </Protege>
            }
          >
            <Route path="/clients" element={<AvecRole module="clients"><Clients /></AvecRole>} />
            <Route path="/fournisseurs" element={<AvecRole module="fournisseurs"><Fournisseurs /></AvecRole>} />
            <Route path="/" element={<Dashboard />} />
            <Route path="/produits" element={<AvecRole module="produits"><Produits /></AvecRole>} />
            <Route
              path="/services"
              element={
                <AvecRole module="services" fallbackModule="produits">
                  <Services />
                </AvecRole>
              }
            />
            <Route
              path="/categories"
              element={
                <AvecRole module="categories" fallbackModule="produits">
                  <Categories />
                </AvecRole>
              }
            />
            <Route path="/stock" element={<AvecRole module="stock"><Stock /></AvecRole>} />
            <Route path="/devis" element={<AvecRole module="devis"><Devis /></AvecRole>} />
            <Route path="/commandes" element={<AvecRole module="commandes"><Commandes /></AvecRole>} />
            <Route path="/factures" element={<AvecRole module="factures"><Factures /></AvecRole>} />
            <Route path="/paiements" element={<AvecRole module="paiements"><Paiements /></AvecRole>} />
            <Route path="/relances" element={<AvecRole module="relances"><Relances /></AvecRole>} />
            <Route path="/litiges" element={<AvecRole module="litiges"><Litiges /></AvecRole>} />
            <Route path="/depenses" element={<AvecRole module="depenses"><Depenses /></AvecRole>} />
            <Route path="/utilisateurs" element={<AvecRole module="utilisateurs"><Utilisateurs /></AvecRole>} />
            <Route path="/audit" element={<AvecRole module="audit"><AuditPage /></AvecRole>} />
          </Route>

          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </BrowserRouter>
    </QueryClientProvider>
  );
}