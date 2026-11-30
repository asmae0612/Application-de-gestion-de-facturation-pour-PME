import DataTable from "../components/DataTable";

const donnees = [
  { id: 1, code: "CLI001", nom: "Atlas SARL", type: "PROFESSIONNEL", email: "contact@atlas.ma" },
  { id: 2, code: "CLI002", nom: "Sara Benali", type: "PARTICULIER", email: "sara@mail.com" },
];

export default function Clients() {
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
        lignes={donnees}
      />
    </>
  );
}