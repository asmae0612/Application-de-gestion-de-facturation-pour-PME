import { BrowserRouter, Routes, Route } from "react-router-dom";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import Layout from "./components/Layout";
import Dashboard from "./pages/Dashboard";
import Clients from "./pages/Clients";
import Produits from "./pages/Produits";
import Devis from "./pages/Devis";
import Commandes from "./pages/Commandes";
import Factures from "./pages/Factures";
import Paiements from "./pages/Paiements";

const queryClient = new QueryClient();

export default function App() {
  return (
    <QueryClientProvider client={queryClient}>
      <BrowserRouter>
        <Routes>
          <Route element={<Layout />}>
            <Route path="/" element={<Dashboard />} />
            <Route path="/clients" element={<Clients />} />
            <Route path="/produits" element={<Produits />} />
            <Route path="/devis" element={<Devis />} />
            <Route path="/commandes" element={<Commandes />} />
            <Route path="/factures" element={<Factures />} />
            <Route path="/paiements" element={<Paiements />} />
          </Route>
        </Routes>
      </BrowserRouter>
    </QueryClientProvider>
  );
}