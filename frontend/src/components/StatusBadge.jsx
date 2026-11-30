const couleurs = {
  PAYEE: "#16a34a", NON_PAYEE: "#6b7280", PARTIELLEMENT_PAYEE: "#f59e0b",
  EN_RETARD: "#dc2626", ACCEPTE: "#16a34a", ENVOYE: "#3b82f6",
  REFUSE: "#dc2626", LIVREE: "#16a34a", ANNULEE: "#dc2626",
};

export default function StatusBadge({ etat }) {
  return (
    <span style={{
      background: couleurs[etat] || "#6b7280", color: "white",
      padding: "2px 8px", borderRadius: 12, fontSize: 12,
    }}>
      {etat}
    </span>
  );
}