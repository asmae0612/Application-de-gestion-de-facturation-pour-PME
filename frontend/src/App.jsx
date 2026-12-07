import { BrowserRouter, Routes, Route, Navigate } from "react-router-dom";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import Layout from "./components/Layout";
import Login from "./pages/Login";
import Dashboard from "./pages/Dashboard";
import Clients from "./pages/Clients";
import Produits from "./pages/Produits";
import Devis from "./pages/Devis";
import Commandes from "./pages/Commandes";
import Factures from "./pages/Factures";
import Paiements from "./pages/Paiements";
import Litiges from "./pages/Litiges";

const queryClient = new QueryClient();

// Redirige vers /login si aucun token n'est stocké
function Protege({ children }) {
  return localStorage.getItem("token") ? children : <Navigate to="/login" replace />;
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
            <Route path="/" element={<Dashboard />} />
            <Route path="/clients" element={<Clients />} />
            <Route path="/produits" element={<Produits />} />
            <Route path="/devis" element={<Devis />} />
            <Route path="/commandes" element={<Commandes />} />
            <Route path="/factures" element={<Factures />} />
            <Route path="/paiements" element={<Paiements />} />
            <Route path="/litiges" element={<Litiges />} />
          </Route>

          {/* Toute autre adresse renvoie à l'accueil */}
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </BrowserRouter>
    </QueryClientProvider>
  );
}