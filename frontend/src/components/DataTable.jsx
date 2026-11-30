export default function DataTable({ colonnes, lignes }) {
  return (
    <table style={{ width: "100%", borderCollapse: "collapse" }}>
      <thead>
        <tr>
          {colonnes.map((c) => (
            <th key={c.cle} style={{ textAlign: "left", borderBottom: "2px solid #ddd", padding: 8 }}>
              {c.titre}
            </th>
          ))}
        </tr>
      </thead>
      <tbody>
        {lignes.map((l, i) => (
          <tr key={l.id ?? i}>
            {colonnes.map((c) => (
              <td key={c.cle} style={{ borderBottom: "1px solid #eee", padding: 8 }}>
                {c.rendu ? c.rendu(l) : l[c.cle]}
              </td>
            ))}
          </tr>
        ))}
      </tbody>
    </table>
  );
}