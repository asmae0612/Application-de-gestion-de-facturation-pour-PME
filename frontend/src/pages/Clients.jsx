import { useQuery } from "@tanstack/react-query";
import DataTable from "../components/DataTable";
import { api } from "../api/client";

export default function Clients() {
  const { data, isLoading, error } = useQuery({
    queryKey: ["clients"],
    queryFn: () => api("/api/clients"),
  });

  if (isLoading) return <p>Chargement...</p>;
  if (error) return <p style={{ color: "red" }}>{error.message}</p>;

  return (
    <>
      <h1>Clients</h1>
      <DataTable
        colonnes={[
          { cle: "code", titre: "Code" },
          { cle: "nom", titre: "Nom" },
          { cle: "type", titre: "Type" },
          { cle: "email", titre: "E-mail" },
        ]}
        lignes={data}
      />
    </>
  );
}