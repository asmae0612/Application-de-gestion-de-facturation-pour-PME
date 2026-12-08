import { infoRole } from "../roles";

export default function Dashboard() {
  const info = infoRole();
  return (
    <>
      <h1>Tableau de bord</h1>
      {info ? (
        <div style={{ padding: 15, border: "1px solid #ccc", maxWidth: 520 }}>
          <h3>Votre rôle : {info.libelle}</h3>
          <ul>
            {(info.responsabilites || []).map((r) => <li key={r}>{r}</li>)}
          </ul>
        </div>
      ) : (
        <p>Bienvenue.</p>
      )}
    </>
  );
}