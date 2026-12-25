// "ecriture" = peut créer/modifier, "lecture" = consultation seule, absent = page masquée
export const ROLES = {
  ADMIN: {
    libelle: "Administrateur",
    responsabilites: [
      "Gérer les comptes utilisateurs et leurs rôles",
      "Configuration générale et supervision du système",
      "Consulter le journal d'audit",
      "Accès à tous les modules",
    ],
    acces: {
      clients: "ecriture",
      produits: "ecriture",
      stock: "ecriture",
      devis: "ecriture",
      commandes: "ecriture",
      factures: "ecriture",
      paiements: "ecriture",
      relances: "ecriture",
      fournisseurs: "ecriture",
      depenses: "ecriture",
      litiges: "ecriture",
      utilisateurs: "ecriture",
      audit: "lecture",
    },
  },
  RESPONSABLE_COMMERCIAL: {
    libelle: "Responsable commercial",
    responsabilites: [
      "Gérer les clients et le catalogue (produits, stock)",
      "Créer et suivre les devis",
      "Gérer les commandes et les livraisons",
      "Suivre les ventes",
    ],
    acces: {
      clients: "ecriture",
      produits: "ecriture",
      stock: "ecriture",
      devis: "ecriture",
      commandes: "ecriture",
    },
  },
  AGENT_FACTURATION: {
    libelle: "Agent de facturation",
    responsabilites: [
      "Préparer et émettre les factures et avoirs",
      "Valider les factures (elles sont alors verrouillées)",
      "Suivre les livraisons liées à la facturation",
    ],
    acces: {
      clients: "lecture",
      commandes: "lecture",
      factures: "ecriture",
    },
  },
  GESTIONNAIRE_FINANCIER: {
    libelle: "Gestionnaire financier",
    responsabilites: [
      "Suivre les paiements et les échéances",
      "Surveiller les retards, relances et litiges",
      "Suivre les créances et la situation financière",
    ],
    acces: {
      clients: "lecture",
      commandes: "lecture",
      factures: "ecriture",
      paiements: "ecriture",
      relances: "ecriture",
      fournisseurs: "ecriture",
      depenses: "ecriture",
      litiges: "ecriture",
    },
  },
};

export const getRole = () => localStorage.getItem("role");
export const infoRole = () => ROLES[getRole()];
export const acces = (module) => infoRole()?.acces?.[module];
export const peutEcrire = (module) => acces(module) === "ecriture";