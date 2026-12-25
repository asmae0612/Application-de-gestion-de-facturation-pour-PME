import { useMemo, useState } from "react";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import DataTable from "../components/DataTable";
import { api } from "../api/client";
import { peutEcrire } from "../roles";

const VIDE = {
  type: "PARTICULIER",
  nom: "",
  prenom: "",
  email: "",
  telephone: "",
  adresse: "",
  ville: "",
  pays: "Maroc",
  ice: "",
  delaiPaiement: 30,
  remise: 0,
  plafondEncours: "",
};

const CONTACT_VIDE = {
  nom: "",
  prenom: "",
  fonction: "",
  email: "",
  telephone: "",
  principal: false,
};

const ADRESSE_VIDE = {
  type: "FACTURATION",
  libelle: "",
  rue: "",
  ville: "",
  codePostal: "",
  pays: "Maroc",
  parDefaut: false,
};

function Modal({ titre, onClose, maxWidth = 650, children }) {
  return (
    <div
      onClick={onClose}
      style={{
        position: "fixed",
        inset: 0,
        backgroundColor: "rgba(0, 0, 0, 0.45)",
        display: "flex",
        alignItems: "center",
        justifyContent: "center",
        zIndex: 1000,
        padding: 16,
      }}
    >
      <div
        onClick={(e) => e.stopPropagation()}
        style={{
          background: "#fff",
          borderRadius: 10,
          padding: 20,
          width: "100%",
          maxWidth,
          maxHeight: "90vh",
          overflowY: "auto",
          boxShadow: "0 10px 30px rgba(0,0,0,0.2)",
        }}
      >
        <div
          style={{
            display: "flex",
            justifyContent: "space-between",
            alignItems: "center",
            borderBottom: "1px solid #eee",
            paddingBottom: 10,
            marginBottom: 15,
          }}
        >
          <h3 style={{ margin: 0 }}>{titre}</h3>
          <button
            type="button"
            onClick={onClose}
            style={{
              background: "transparent",
              border: "none",
              fontSize: 20,
              cursor: "pointer",
              lineHeight: 1,
            }}
            aria-label="Fermer"
          >
            ×
          </button>
        </div>
        {children}
      </div>
    </div>
  );
}

const champStyle = {
  width: "100%",
  padding: "7px 10px",
  boxSizing: "border-box",
  border: "1px solid #ccc",
  borderRadius: 6,
  background: "#fff",
};

const grilleResponsive = {
  display: "grid",
  gridTemplateColumns: "repeat(auto-fit, minmax(220px, 1fr))",
  gap: 12,
  marginBottom: 12,
};

const badgeStyle = (bg, color) => ({
  display: "inline-block",
  padding: "2px 8px",
  borderRadius: 999,
  fontSize: 12,
  fontWeight: 600,
  background: bg,
  color,
});

const kpiStyle = {
  padding: "10px 14px",
  borderRadius: 8,
  border: "1px solid #e2e8f0",
  background: "#f8fafc",
  minWidth: 130,
};

function toSafeNumber(val, fallback) {
  const n = Number(val);
  return Number.isFinite(n) ? n : fallback;
}

export default function Clients() {
  const queryClient = useQueryClient();
  const ecriture = peutEcrire("clients");

  const [recherche, setRecherche] = useState("");
  const [filtreType, setFiltreType] = useState("");
  const [filtreEtat, setFiltreEtat] = useState("");

  const [form, setForm] = useState(VIDE);
  const [editId, setEditId] = useState(null);
  const [ouvert, setOuvert] = useState(false);

  const [contactsClientId, setContactsClientId] = useState(null);
  const [contactForm, setContactForm] = useState(CONTACT_VIDE);
  const [editContactId, setEditContactId] = useState(null);

  const [adressesClientId, setAdressesClientId] = useState(null);
  const [adresseForm, setAdresseForm] = useState(ADRESSE_VIDE);

  const [historiqueClientId, setHistoriqueClientId] = useState(null);

  // Bloc unique partagé pour Historique / Contacts / Adresses
  const [clientActif, setClientActif] = useState(null);
  const [ongletActif, setOngletActif] = useState(null); // "historique" | "contacts" | "adresses" | null

  const [contactForm, setContactForm] = useState(CONTACT_VIDE);
  const [editContactId, setEditContactId] = useState(null);
  const [adresseForm, setAdresseForm] = useState(ADRESSE_VIDE);

  const [erreur, setErreur] = useState("");
  const [message, setMessage] = useState("");

  const activeClientId = clientActif?.id ?? null;

  const { data = [], isLoading, error } = useQuery({
    queryKey: ["clients"],
    queryFn: () => api("/api/clients"),
  });

  const clientContacts = useMemo(
    () => data.find((c) => c.id === contactsClientId) ?? null,
    [data, contactsClientId]
  );
  const clientAdresses = useMemo(
    () => data.find((c) => c.id === adressesClientId) ?? null,
    [data, adressesClientId]
  );
  const clientHistorique = useMemo(
    () => data.find((c) => c.id === historiqueClientId) ?? null,
    [data, historiqueClientId]
  );

  const {
    data: contacts = [],
    isLoading: loadingContacts,
    error: errorContacts,
  } = useQuery({
    queryKey: ["client-contacts", contactsClientId],
    queryFn: () => api(`/api/clients/${contactsClientId}/contacts`),
    enabled: Boolean(contactsClientId),
    queryKey: ["client-contacts", activeClientId],
    queryFn: () => api(`/api/clients/${activeClientId}/contacts`),
    enabled: Boolean(activeClientId) && ongletActif === "contacts",
  });

  const {
    data: adresses = [],
    isLoading: loadingAdresses,
    error: errorAdresses,
  } = useQuery({
    queryKey: ["client-adresses", adressesClientId],
    queryFn: () => api(`/api/clients/${adressesClientId}/adresses`),
    enabled: Boolean(adressesClientId),
    queryKey: ["client-adresses", activeClientId],
    queryFn: () => api(`/api/clients/${activeClientId}/adresses`),
    enabled: Boolean(activeClientId) && ongletActif === "adresses",
  });

  const {
    data: historique,
    isLoading: loadingHistorique,
    error: errorHistorique,
  } = useQuery({
    queryKey: ["client-historique", historiqueClientId],
    queryFn: () => api(`/api/clients/${historiqueClientId}/historique`),
    enabled: Boolean(historiqueClientId),
    queryKey: ["client-historique", activeClientId],
    queryFn: () => api(`/api/clients/${activeClientId}/historique`),
    enabled: Boolean(activeClientId) && ongletActif === "historique",
  });

  const notifierSucces = (texte, queryKeys = []) => {
    setMessage(texte);
    setErreur("");
    queryKeys.forEach((key) => queryClient.invalidateQueries({ queryKey: key }));
  };

  const notifierErreur = (e) => {
    setMessage("");
    setErreur(e?.message || "Une erreur est survenue");
  };

  function fermerClientModal() {
    setForm(VIDE);
    setEditId(null);
    setOuvert(false);
    setErreur("");
  }

  function ouvrirCreation() {
    setErreur("");
    setMessage("");
    setForm(VIDE);
    setEditId(null);
    setOuvert(true);
  }

  function resetContactForm() {
    setContactForm(CONTACT_VIDE);
    setEditContactId(null);
  }

  function resetAdresseForm() {
    setAdresseForm(ADRESSE_VIDE);
  }

  function ouvrirNouveau() {
    setForm(VIDE);
    setEditId(null);
    setOuvert(true);
    setErreur("");
    setMessage("");
  }

  function ouvrirContacts(c) {
    setAdressesClientId(null);
    setHistoriqueClientId(null);
    setContactsClientId(c.id);
    resetContactForm();
    setErreur("");
  }

  function ouvrirAdresses(c) {
    setContactsClientId(null);
    setHistoriqueClientId(null);
    setAdressesClientId(c.id);
  function ouvrirBloc(client, onglet) {
    setClientActif(client);
    setOngletActif(onglet);
    resetContactForm();
    resetAdresseForm();
    setErreur("");
    setMessage("");
  }

  function ouvrirHistorique(c) {
    setContactsClientId(null);
    setAdressesClientId(null);
    setHistoriqueClientId(c.id);
    setErreur("");
  function fermerBloc() {
    setClientActif(null);
    setOngletActif(null);
    resetContactForm();
    resetAdresseForm();
  }

  const enregistrer = useMutation({
    mutationFn: () => {
      const estPro = form.type === "PROFESSIONNEL";
      const plafondRaw = String(form.plafondEncours ?? "").trim();
      const plafondNum = plafondRaw === "" ? null : Number(plafondRaw);
      const body = {
        ...form,
        nom: form.nom.trim(),
        prenom: estPro ? "" : form.prenom.trim(),
        ice: estPro ? form.ice.trim() : "",
        pays: form.pays?.trim() || "Maroc",
        delaiPaiement: Number(form.delaiPaiement) || 0,
        remise: Number(form.remise) || 0,
        plafondEncours:
          form.plafondEncours === "" ? null : Number(form.plafondEncours),
        delaiPaiement: toSafeNumber(form.delaiPaiement, 30),
        remise: toSafeNumber(form.remise, 0),
        plafondEncours: plafondNum !== null && Number.isFinite(plafondNum) ? plafondNum : null,
      };
      return editId
        ? api(`/api/clients/${editId}`, { method: "PUT", body })
        : api("/api/clients", { method: "POST", body });
    },
    onSuccess: (c) => {
      fermerClientModal();
      notifierSucces(editId ? `Client ${c.code} modifié` : `Client ${c.code} créé`, [
        ["clients"],
      ]);
    },
    onError: notifierErreur,
  });

  const desactiver = useMutation({
    mutationFn: (id) => api(`/api/clients/${id}`, { method: "DELETE" }),
    onSuccess: () => notifierSucces("Client désactivé", [["clients"]]),
    onError: notifierErreur,
  });

  function demanderDesactivation(c) {
    const label = c.code ? `${c.code} — ${c.nom}` : c.nom;
    if (window.confirm(`Désactiver le client ${label} ?`)) {
      desactiver.mutate(c.id);
    }
  }

  const enregistrerContact = useMutation({
    mutationFn: () => {
      const body = {
        ...contactForm,
        nom: contactForm.nom.trim(),
        principal: Boolean(contactForm.principal),
      };
      return editContactId
        ? api(`/api/clients/${contactsClientId}/contacts/${editContactId}`, {
            method: "PUT",
            body,
          })
        : api(`/api/clients/${contactsClientId}/contacts`, {
            method: "POST",
            body,
          });
        ? api(`/api/clients/${activeClientId}/contacts/${editContactId}`, { method: "PUT", body })
        : api(`/api/clients/${activeClientId}/contacts`, { method: "POST", body });
    },
    onSuccess: () => {
      resetContactForm();
      notifierSucces(editContactId ? "Contact modifié" : "Contact ajouté", [
        ["client-contacts", contactsClientId],
      ]);
      queryClient.invalidateQueries({ queryKey: ["client-contacts", activeClientId] });
    },
    onError: (e) => {
      setMessage("");
      setErreur(e.message);
    },
    onError: notifierErreur,
  });

  const supprimerContact = useMutation({
    mutationFn: (contactId) =>
      api(`/api/clients/${contactsClientId}/contacts/${contactId}`, {
        method: "DELETE",
      }),
    onSuccess: () =>
      notifierSucces("Contact supprimé", [["client-contacts", contactsClientId]]),
    onError: notifierErreur,
      api(`/api/clients/${activeClientId}/contacts/${contactId}`, { method: "DELETE" }),
    onSuccess: () => {
      setMessage("Contact supprimé");
      setErreur("");
      queryClient.invalidateQueries({ queryKey: ["client-contacts", activeClientId] });
    },
    onError: (e) => {
      setMessage("");
      setErreur(e.message);
    },
  });

  const ajouterAdresse = useMutation({
    mutationFn: () =>
      api(`/api/clients/${adressesClientId}/adresses`, {
      api(`/api/clients/${activeClientId}/adresses`, {
        method: "POST",
        body: {
          ...adresseForm,
          rue: adresseForm.rue.trim(),
          pays: adresseForm.pays?.trim() || "Maroc",
          parDefaut: Boolean(adresseForm.parDefaut),
        },
      }),
    onSuccess: () => {
      resetAdresseForm();
      notifierSucces("Adresse ajoutée", [["client-adresses", adressesClientId]]);
      queryClient.invalidateQueries({ queryKey: ["client-adresses", activeClientId] });
    },
    onError: (e) => {
      setMessage("");
      setErreur(e.message);
    },
    onError: notifierErreur,
  });

  const supprimerAdresse = useMutation({
    mutationFn: (adresseId) =>
      api(`/api/clients/${adressesClientId}/adresses/${adresseId}`, {
        method: "DELETE",
      }),
    onSuccess: () =>
      notifierSucces("Adresse supprimée", [["client-adresses", adressesClientId]]),
    onError: notifierErreur,
      api(`/api/clients/${activeClientId}/adresses/${adresseId}`, { method: "DELETE" }),
    onSuccess: () => {
      setMessage("Adresse supprimée");
      setErreur("");
      queryClient.invalidateQueries({ queryKey: ["client-adresses", activeClientId] });
    },
    onError: (e) => {
      setMessage("");
      setErreur(e.message);
    },
  });

  function modifier(c) {
    setErreur("");
    setMessage("");
    setForm({
      type: c.type ?? "PARTICULIER",
      nom: c.nom ?? "",
      prenom: c.prenom ?? "",
      email: c.email ?? "",
      telephone: c.telephone ?? "",
      adresse: c.adresse ?? "",
      ville: c.ville ?? "",
      pays: c.pays ?? "Maroc",
      ice: c.ice ?? "",
      delaiPaiement: c.delaiPaiement ?? 30,
      remise: c.remise ?? 0,
      plafondEncours: c.plafondEncours ?? "",
    });
    setEditId(c.id);
    setOuvert(true);
    setErreur("");
    setMessage("");
  }

  function preparerEditionContact(ct) {
    setErreur("");
    setMessage("");
    setContactForm({
      nom: ct.nom ?? "",
      prenom: ct.prenom ?? "",
      fonction: ct.fonction ?? "",
      email: ct.email ?? "",
      telephone: ct.telephone ?? "",
      principal: Boolean(ct.principal),
    });
    setEditContactId(ct.id);
  }

  const champ = (cle) => ({
    value: form[cle],
    onChange: (e) => setForm({ ...form, [cle]: e.target.value }),
  });

  const champContact = (cle) => ({
    value: contactForm[cle],
    onChange: (e) => setContactForm({ ...contactForm, [cle]: e.target.value }),
  });

  const champAdresse = (cle) => ({
    value: adresseForm[cle],
    onChange: (e) => setAdresseForm({ ...adresseForm, [cle]: e.target.value }),
  });

  if (isLoading) return <p>Chargement...</p>;
  if (error) return <p style={{ color: "#b91c1c" }}>{error.message}</p>;

  const estPro = form.type === "PROFESSIONNEL";
  const q = recherche.trim().toLowerCase();

  const clientsFiltres = data.filter((c) => {
    if (filtreType && c.type !== filtreType) return false;
    if (filtreEtat === "ACTIF" && !c.actif) return false;
    if (filtreEtat === "INACTIF" && c.actif) return false;
    if (!q) return true;
    return [c.code, c.nom, c.prenom, c.ville, c.email, c.telephone, c.ice]
      .filter(Boolean)
      .some((v) => String(v).toLowerCase().includes(q));
  });

  const stats = {
    total: data.length,
    actifs: data.filter((c) => c.actif).length,
    pros: data.filter((c) => c.type === "PROFESSIONNEL").length,
    particuliers: data.filter((c) => c.type !== "PROFESSIONNEL").length,
  };

  const lignes = clientsFiltres.map((c) => ({
    ...c,
    nomComplet:
      c.type === "PROFESSIONNEL"
        ? c.nom
        : c.prenom
        ? `${c.nom} ${c.prenom}`
        : c.nom,
    typeBadge:
      c.type === "PROFESSIONNEL" ? (
        <span style={badgeStyle("#dbeafe", "#1d4ed8")}>Pro</span>
      ) : (
        <span style={badgeStyle("#f1f5f9", "#334155")}>Particulier</span>
      ),
    etat: c.actif ? (
      <span style={badgeStyle("#dcfce7", "#15803d")}>Actif</span>
    ) : (
      <span style={badgeStyle("#fee2e2", "#b91c1c")}>Désactivé</span>
    ),
    actions: (
      <div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>
        <button type="button" onClick={() => ouvrirHistorique(c)}>
          Historique
        </button>
        <button type="button" onClick={() => ouvrirContacts(c)}>
          Contacts
        </button>
        <button type="button" onClick={() => ouvrirAdresses(c)}>
          Adresses
        </button>
      <>
        <button type="button" onClick={() => ouvrirBloc(c, "historique")}>Historique</button>{" "}
        <button type="button" onClick={() => ouvrirBloc(c, "contacts")}>Contacts</button>{" "}
        <button type="button" onClick={() => ouvrirBloc(c, "adresses")}>Adresses</button>{" "}
        {ecriture && (
          <>
            <button type="button" onClick={() => modifier(c)}>
              Modifier
            </button>
            {c.actif && (
              <button
                type="button"
                style={{ color: "#991b1b" }}
                disabled={desactiver.isPending}
                onClick={() => {
                  if (window.confirm(`Désactiver le client ${c.code} ?`)) {
                    desactiver.mutate(c.id);
                  }
                }}
                onClick={() => demanderDesactivation(c)}
                disabled={desactiver.isPending}
              >
                Désactiver
              </button>
            )}
          </>
        )}
      </div>
    ),
  }));

  const tabStyle = (actif) => ({
    padding: "6px 12px",
    fontWeight: actif ? "bold" : "normal",
    borderBottom: actif ? "2px solid #333" : "1px solid transparent",
    background: actif ? "#f3f3f3" : "transparent",
    cursor: "pointer",
  });

  return (
    <>
      <h1>Clients</h1>

      <div style={{ display: "flex", gap: 10, flexWrap: "wrap", marginBottom: 16 }}>
        <div style={kpiStyle}>
          <small style={{ color: "#64748b" }}>Total</small>
          <div><strong>{stats.total}</strong></div>
        </div>
        <div style={kpiStyle}>
          <small style={{ color: "#64748b" }}>Actifs</small>
          <div><strong>{stats.actifs}</strong></div>
        </div>
        <div style={kpiStyle}>
          <small style={{ color: "#64748b" }}>Professionnels</small>
          <div><strong>{stats.pros}</strong></div>
        </div>
        <div style={kpiStyle}>
          <small style={{ color: "#64748b" }}>Particuliers</small>
          <div><strong>{stats.particuliers}</strong></div>
        </div>
      </div>

      {erreur && <p style={{ color: "#b91c1c" }}>{erreur}</p>}
      {message && <p style={{ color: "#15803d" }}>{message}</p>}

      <div
        style={{
          display: "flex",
          gap: 10,
          marginBottom: 18,
          alignItems: "center",
          flexWrap: "wrap",
        }}
      >
        {ecriture && (
          <button type="button" onClick={ouvrirNouveau}>
      <div style={{ display: "flex", gap: 12, marginBottom: 20, alignItems: "center" }}>
        {ecriture && !ouvert && (
          <button type="button" onClick={ouvrirCreation}>
            + Nouveau client
          </button>
        )}
        <input
          placeholder="Rechercher (code, nom, ICE, ville, e-mail...)"
          value={recherche}
          onChange={(e) => setRecherche(e.target.value)}
          style={{ ...champStyle, width: 300 }}
        />
        <select
          value={filtreType}
          onChange={(e) => setFiltreType(e.target.value)}
          style={{ ...champStyle, width: 165 }}
        >
          <option value="">Tous les types</option>
          <option value="PARTICULIER">Particulier</option>
          <option value="PROFESSIONNEL">Professionnel</option>
        </select>
        <select
          value={filtreEtat}
          onChange={(e) => setFiltreEtat(e.target.value)}
          style={{ ...champStyle, width: 150 }}
        >
          <option value="">Tous les états</option>
          <option value="ACTIF">Actifs</option>
          <option value="INACTIF">Désactivés</option>
        </select>
      </div>

      <DataTable
        colonnes={[
          { cle: "code", titre: "Code" },
          { cle: "nomComplet", titre: "Nom / Raison sociale" },
          { cle: "typeBadge", titre: "Type" },
          { cle: "ville", titre: "Ville" },
          { cle: "email", titre: "E-mail" },
          { cle: "telephone", titre: "Téléphone" },
          { cle: "delaiPaiement", titre: "Délai (j)" },
          { cle: "etat", titre: "État" },
          { cle: "actions", titre: "Actions" },
        ]}
        lignes={lignes}
      />

      {/* MODALE : CRÉATION / MODIFICATION CLIENT */}
      {ecriture && ouvert && (
        <Modal
          titre={editId ? "Modifier le client" : "Nouveau client"}
          onClose={fermerClientModal}
          maxWidth={560}
        >
          <form
            onSubmit={(e) => {
              e.preventDefault();
              if (form.nom.trim()) enregistrer.mutate();
            }}
          >
            <div style={{ marginBottom: 12 }}>
              <label>Type de client</label>
              <select
                value={form.type}
                onChange={(e) => {
                  const nouveauType = e.target.value;
                  setForm({
                    ...form,
                    type: nouveauType,
                    prenom: nouveauType === "PROFESSIONNEL" ? "" : form.prenom,
                    ice: nouveauType === "PARTICULIER" ? "" : form.ice,
                  });
                }}
                style={{ ...champStyle, marginTop: 4 }}
              >
                <option value="PARTICULIER">Particulier</option>
                <option value="PROFESSIONNEL">Professionnel</option>
              </select>
            </div>

            <div style={grilleResponsive}>
              <div>
                <label>{estPro ? "Raison sociale *" : "Nom *"}</label>
                <input
                  style={{ ...champStyle, marginTop: 4 }}
                  placeholder={estPro ? "Ex: Atlas Services SARL" : "Nom"}
                  required
                  {...champ("nom")}
                />
              </div>

              {estPro ? (
                <div>
                  <label>ICE</label>
                  <input
                    style={{ ...champStyle, marginTop: 4 }}
                    placeholder="Identifiant Commun de l'Entreprise"
                    {...champ("ice")}
                  />
                </div>
              ) : (
                <div>
                  <label>Prénom</label>
                  <input
                    style={{ ...champStyle, marginTop: 4 }}
                    placeholder="Prénom"
                    {...champ("prenom")}
                  />
                </div>
              )}
            </div>

            <div style={grilleResponsive}>
              <div>
                <label>E-mail</label>
                <input
                  type="email"
                  style={{ ...champStyle, marginTop: 4 }}
                  placeholder="email@exemple.com"
                  {...champ("email")}
                />
              </div>
              <div>
                <label>Téléphone</label>
                <input
                  style={{ ...champStyle, marginTop: 4 }}
                  placeholder="06..."
                  {...champ("telephone")}
                />
              </div>
            </div>

            <div style={{ marginBottom: 12 }}>
              <label>Adresse</label>
              <input
                style={{ ...champStyle, marginTop: 4 }}
                placeholder="Adresse principale"
                {...champ("adresse")}
              />
            </div>

            <div style={grilleResponsive}>
              <div>
                <label>Ville</label>
                <input style={{ ...champStyle, marginTop: 4 }} placeholder="Ville" {...champ("ville")} />
              </div>
              <div>
                <label>Pays</label>
                <input style={{ ...champStyle, marginTop: 4 }} placeholder="Pays" {...champ("pays")} />
              </div>
            </div>

            <div style={{ ...grilleResponsive, marginBottom: 18 }}>
              <div>
                <label>Délai (jours)</label>
                <input
                  type="number"
                  min="0"
                  style={{ ...champStyle, marginTop: 4 }}
                  {...champ("delaiPaiement")}
                />
              </div>
              <div>
                <label>Remise (%)</label>
                <input
                  type="number"
                  min="0"
                  max="100"
                  style={{ ...champStyle, marginTop: 4 }}
                  {...champ("remise")}
                />
              </div>
              <div>
                <label>Plafond (DH)</label>
                <input
                  type="number"
                  min="0"
                  style={{ ...champStyle, marginTop: 4 }}
                  {...champ("plafondEncours")}
                />
              </div>
            </div>

            <div style={{ display: "flex", justifyContent: "flex-end", gap: 8 }}>
              <button type="button" onClick={fermerClientModal}>
                Annuler
              </button>
              <button type="submit" disabled={!form.nom.trim() || enregistrer.isPending}>
                {editId ? "Enregistrer" : "Créer le client"}
              </button>
            </div>
          </form>
        </Modal>
      )}

      {/* MODALE : ADRESSES */}
      {clientAdresses && (
        <Modal
          titre={`Adresses — ${clientAdresses.nom} (${clientAdresses.code})`}
          onClose={() => {
            setAdressesClientId(null);
            setErreur("");
          }}
          maxWidth={700}
        >
          {errorAdresses ? (
            <p style={{ color: "#b91c1c" }}>{errorAdresses.message}</p>
          ) : loadingAdresses ? (
            <p>Chargement des adresses...</p>
          ) : (
            <ul style={{ paddingLeft: 18 }}>
              {adresses.map((ad) => (
                <li key={ad.id} style={{ marginBottom: 8 }}>
                  <strong>{ad.type}</strong>
                  {ad.libelle ? ` — ${ad.libelle}` : ""}
                  {ad.rue ? ` | ${ad.rue}` : ""}
                  {ad.codePostal ? ` ${ad.codePostal}` : ""}
                  {ad.ville ? ` ${ad.ville}` : ""}
                  {ad.pays ? ` (${ad.pays})` : ""}
                  {ad.parDefaut ? " [Par défaut]" : ""}{" "}
                  {ecriture && (
                    <button
                      type="button"
                      disabled={supprimerAdresse.isPending}
                      onClick={() => {
                        if (window.confirm("Supprimer cette adresse ?")) {
                          supprimerAdresse.mutate(ad.id);
                        }
                      }}
                    >
                      Supprimer
                    </button>
                  )}
                </li>
              ))}
              {adresses.length === 0 && <li>Aucune adresse enregistrée.</li>}
            </ul>
          )}

          {ecriture && (
            <div style={{ marginTop: 16, borderTop: "1px solid #eee", paddingTop: 12 }}>
              <h4 style={{ marginTop: 0 }}>Ajouter une adresse</h4>
              <div style={grilleResponsive}>
                <select style={champStyle} {...champAdresse("type")}>
                  <option value="FACTURATION">Facturation</option>
                  <option value="LIVRAISON">Livraison</option>
                </select>
                <input
                  style={champStyle}
                  placeholder="Libellé (ex: Siège, Dépôt)"
                  {...champAdresse("libelle")}
                />
                <input style={champStyle} placeholder="Rue *" {...champAdresse("rue")} />
                <input style={champStyle} placeholder="Ville" {...champAdresse("ville")} />
                <input
                  style={champStyle}
                  placeholder="Code postal"
                  {...champAdresse("codePostal")}
                />
                <input style={champStyle} placeholder="Pays" {...champAdresse("pays")} />
              </div>
              <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
                <label>
                  <input
                    type="checkbox"
                    checked={Boolean(adresseForm.parDefaut)}
                    onChange={(e) =>
                      setAdresseForm({ ...adresseForm, parDefaut: e.target.checked })
                    }
                  />{" "}
                  Par défaut
                </label>
                <button
                  type="button"
                  disabled={!adresseForm.rue.trim() || ajouterAdresse.isPending}
                  onClick={() => ajouterAdresse.mutate()}
                >
                  Ajouter
                </button>
              </div>
            </div>
          )}
        </Modal>
      )}

      {/* MODALE : CONTACTS */}
      {clientContacts && (
        <Modal
          titre={`Contacts — ${clientContacts.nom} (${clientContacts.code})`}
          onClose={() => {
            setContactsClientId(null);
            setErreur("");
          }}
          maxWidth={700}
        >
          {errorContacts ? (
            <p style={{ color: "#b91c1c" }}>{errorContacts.message}</p>
          ) : loadingContacts ? (
            <p>Chargement des contacts...</p>
          ) : (
            <ul style={{ paddingLeft: 18 }}>
              {contacts.map((ct) => (
                <li key={ct.id} style={{ marginBottom: 8 }}>
                  <strong>
                    {ct.nom} {ct.prenom ?? ""}
                  </strong>
                  {ct.fonction ? ` — ${ct.fonction}` : ""}
                  {ct.email ? ` | ${ct.email}` : ""}
                  {ct.telephone ? ` | ${ct.telephone}` : ""}
                  {ct.principal ? " [Principal]" : ""}{" "}
                  {ecriture && (
                    <>
                      <button type="button" onClick={() => preparerEditionContact(ct)}>
                        Modifier
                      </button>{" "}
                      <button
                        type="button"
                        disabled={supprimerContact.isPending}
                        onClick={() => {
                          if (window.confirm(`Supprimer le contact ${ct.nom} ?`)) {
                            supprimerContact.mutate(ct.id);
                          }
                        }}
                      >
                        Supprimer
                      </button>
                    </>
                  )}
                </li>
              ))}
              {contacts.length === 0 && <li>Aucun contact enregistré.</li>}
            </ul>
          )}

          {ecriture && (
            <div style={{ marginTop: 16, borderTop: "1px solid #eee", paddingTop: 12 }}>
              <h4 style={{ marginTop: 0 }}>
                {editContactId ? "Modifier le contact" : "Ajouter un contact"}
              </h4>
              <div style={grilleResponsive}>
                <input style={champStyle} placeholder="Nom *" {...champContact("nom")} />
                <input style={champStyle} placeholder="Prénom" {...champContact("prenom")} />
                <input style={champStyle} placeholder="Fonction" {...champContact("fonction")} />
                <input
                  type="email"
                  style={champStyle}
                  placeholder="E-mail"
                  {...champContact("email")}
                />
                <input style={champStyle} placeholder="Téléphone" {...champContact("telephone")} />
                <label style={{ display: "flex", alignItems: "center", gap: 6 }}>
                  <input
                    type="checkbox"
                    checked={Boolean(contactForm.principal)}
                    onChange={(e) =>
                      setContactForm({ ...contactForm, principal: e.target.checked })
                    }
                  />
                  Contact principal
                </label>
              </div>
              <div style={{ display: "flex", justifyContent: "flex-end", gap: 8 }}>
                {editContactId && (
                  <button type="button" onClick={resetContactForm}>
                    Annuler
                  </button>
                )}
                <button
                  type="button"
                  disabled={!contactForm.nom.trim() || enregistrerContact.isPending}
                  onClick={() => enregistrerContact.mutate()}
                >
                  {editContactId ? "Enregistrer" : "Ajouter"}
                </button>
              </div>
            </div>
          )}
        </Modal>
      )}

      {/* MODALE : HISTORIQUE */}
      {clientHistorique && (
        <Modal
          titre={`Historique — ${clientHistorique.nom} (${clientHistorique.code})`}
          onClose={() => {
            setHistoriqueClientId(null);
            setErreur("");
          }}
          maxWidth={480}
        >
          {errorHistorique ? (
            <p style={{ color: "#b91c1c" }}>{errorHistorique.message}</p>
          ) : loadingHistorique || !historique ? (
            <p>Chargement de l'historique...</p>
          ) : (
            <div style={grilleResponsive}>
              <div>
                <strong>Commandes :</strong> {historique.commandes?.length ?? 0}
              </div>
              <div>
                <strong>Factures :</strong> {historique.factures?.length ?? 0}
              </div>
              <div>
                <strong>Paiements :</strong> {historique.paiements?.length ?? 0}
              </div>
              <div>
                <strong>Litiges :</strong> {historique.litiges?.length ?? 0}
              </div>
            </div>
      {ecriture && ouvert && (
        <div style={{ marginBottom: 25, padding: 15, border: "1px solid #ccc", maxWidth: 520 }}>
          <h3>{editId ? "Modifier le client" : "Nouveau client"}</h3>

          <label>Type </label>
          <select {...champ("type")}>
            <option value="PARTICULIER">Particulier</option>
            <option value="PROFESSIONNEL">Professionnel</option>
          </select>
          <br /><br />

          <input
            placeholder={form.type === "PROFESSIONNEL" ? "Nom de la société *" : "Nom *"}
            {...champ("nom")}
            style={{ width: 300 }}
          /><br /><br />

          <input placeholder="Prénom" {...champ("prenom")} style={{ width: 300 }} /><br /><br />
          <input placeholder="E-mail" {...champ("email")} style={{ width: 300 }} /><br /><br />
          <input placeholder="Téléphone" {...champ("telephone")} style={{ width: 300 }} /><br /><br />
          <input placeholder="Adresse" {...champ("adresse")} style={{ width: 300 }} /><br /><br />
          <input placeholder="Ville" {...champ("ville")} style={{ width: 300 }} /><br /><br />
          <input placeholder="Pays" {...champ("pays")} style={{ width: 300 }} /><br /><br />

          {form.type === "PROFESSIONNEL" && (
            <>
              <input placeholder="ICE" {...champ("ice")} style={{ width: 300 }} /><br /><br />
            </>
          )}

          Délai de paiement :{" "}
          <input type="number" min="0" {...champ("delaiPaiement")} style={{ width: 60 }} /> jours<br /><br />
          Remise :{" "}
          <input type="number" min="0" max="100" {...champ("remise")} style={{ width: 60 }} /> %<br /><br />
          Plafond d'encours :{" "}
          <input type="number" min="0" {...champ("plafondEncours")} style={{ width: 100 }} /> DH<br /><br />

          <button
            type="button"
            onClick={() => enregistrer.mutate()}
            disabled={!form.nom.trim() || enregistrer.isPending}
          >
            {editId ? "Enregistrer" : "Créer le client"}
          </button>{" "}
          <button type="button" onClick={fermer}>Annuler</button>
        </div>
      )}

      {/* Bloc unique au-dessus du tableau : pas de défilement forcé vers le bas */}
      {clientActif && ongletActif && (
        <div
          style={{
            marginBottom: 20,
            padding: 15,
            border: "1px solid #888",
            background: "#fafafa",
            maxHeight: 420,
            overflowY: "auto",
          }}
        >
          <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", gap: 12 }}>
            <h3 style={{ margin: 0 }}>
              {clientActif.nom} ({clientActif.code}) — #{clientActif.id}
            </h3>
            <button type="button" onClick={fermerBloc}>Fermer</button>
          </div>

          <div style={{ display: "flex", gap: 8, marginTop: 12, marginBottom: 14, borderBottom: "1px solid #ddd" }}>
            <button type="button" style={tabStyle(ongletActif === "historique")} onClick={() => setOngletActif("historique")}>
              Historique
            </button>
            <button type="button" style={tabStyle(ongletActif === "contacts")} onClick={() => setOngletActif("contacts")}>
              Contacts
            </button>
            <button type="button" style={tabStyle(ongletActif === "adresses")} onClick={() => setOngletActif("adresses")}>
              Adresses
            </button>
          </div>

          {ongletActif === "historique" && (
            errorHistorique ? (
              <p style={{ color: "red" }}>{errorHistorique.message}</p>
            ) : loadingHistorique || !historique ? (
              <p>Chargement de l'historique...</p>
            ) : (
              <div>
                <p><strong>Commandes :</strong> {historique.commandes?.length ?? 0}</p>
                {historique.commandes?.length > 0 && (
                  <ul>
                    {historique.commandes.map((cmd, idx) => (
                      <li key={cmd.id ?? idx}>
                        {cmd.numero ?? cmd.reference ?? `#${cmd.id ?? idx}`}
                        {cmd.statut ? ` — ${cmd.statut}` : ""}
                        {cmd.montantTtc != null ? ` (${cmd.montantTtc} DH)` : ""}
                      </li>
                    ))}
                  </ul>
                )}

                <p><strong>Factures :</strong> {historique.factures?.length ?? 0}</p>
                {historique.factures?.length > 0 && (
                  <ul>
                    {historique.factures.map((f, idx) => (
                      <li key={f.id ?? idx}>
                        {f.numero ?? `#${f.id ?? idx}`}
                        {f.statut ? ` — ${f.statut}` : ""}
                        {f.montantTtc != null ? ` (${f.montantTtc} DH)` : ""}
                      </li>
                    ))}
                  </ul>
                )}

                <p><strong>Paiements :</strong> {historique.paiements?.length ?? 0}</p>
                {historique.paiements?.length > 0 && (
                  <ul>
                    {historique.paiements.map((p, idx) => (
                      <li key={p.id ?? idx}>
                        {p.mode ?? p.reference ?? `#${p.id ?? idx}`}
                        {p.montant != null ? ` — ${p.montant} DH` : ""}
                        {p.datePaiement ? ` (${p.datePaiement})` : ""}
                      </li>
                    ))}
                  </ul>
                )}

                <p><strong>Litiges :</strong> {historique.litiges?.length ?? 0}</p>
                {historique.litiges?.length > 0 && (
                  <ul>
                    {historique.litiges.map((l, idx) => (
                      <li key={l.id ?? idx}>
                        {l.reference ?? l.motif ?? `#${l.id ?? idx}`}
                        {l.statut ? ` — ${l.statut}` : ""}
                      </li>
                    ))}
                  </ul>
                )}
              </div>
            )
          )}

          {ongletActif === "contacts" && (
            <>
              {errorContacts ? (
                <p style={{ color: "red" }}>{errorContacts.message}</p>
              ) : loadingContacts ? (
                <p>Chargement des contacts...</p>
              ) : (
                <ul>
                  {contacts.map((ct) => (
                    <li key={ct.id} style={{ marginBottom: 8 }}>
                      <strong>{ct.nom} {ct.prenom ?? ""}</strong>
                      {ct.fonction ? ` — ${ct.fonction}` : ""}
                      {ct.email ? ` | ${ct.email}` : ""}
                      {ct.telephone ? ` | ${ct.telephone}` : ""}
                      {ct.principal ? " [Principal]" : ""}{" "}
                      {ecriture && (
                        <>
                          <button type="button" onClick={() => preparerEditionContact(ct)}>Modifier</button>{" "}
                          <button type="button" onClick={() => supprimerContact.mutate(ct.id)}>Supprimer</button>
                        </>
                      )}
                    </li>
                  ))}
                  {contacts.length === 0 && <li>Aucun contact enregistré.</li>}
                </ul>
              )}

              {ecriture && (
                <div style={{ marginTop: 12 }}>
                  <h4>{editContactId ? "Modifier le contact" : "Ajouter un contact"}</h4>
                  <input placeholder="Nom *" {...champContact("nom")} style={{ marginRight: 8, marginBottom: 6 }} />
                  <input placeholder="Prénom" {...champContact("prenom")} style={{ marginRight: 8, marginBottom: 6 }} />
                  <input placeholder="Fonction" {...champContact("fonction")} style={{ marginRight: 8, marginBottom: 6 }} />
                  <input placeholder="E-mail" {...champContact("email")} style={{ marginRight: 8, marginBottom: 6 }} />
                  <input placeholder="Téléphone" {...champContact("telephone")} style={{ marginRight: 8, marginBottom: 6 }} />
                  <label style={{ marginRight: 8 }}>
                    <input
                      type="checkbox"
                      checked={Boolean(contactForm.principal)}
                      onChange={(e) => setContactForm({ ...contactForm, principal: e.target.checked })}
                    />{" "}
                    Principal
                  </label>
                  <button
                    type="button"
                    onClick={() => enregistrerContact.mutate()}
                    disabled={!contactForm.nom.trim() || enregistrerContact.isPending}
                  >
                    {editContactId ? "Enregistrer" : "Ajouter"}
                  </button>
                  {editContactId && (
                    <button type="button" onClick={resetContactForm} style={{ marginLeft: 6 }}>
                      Annuler
                    </button>
                  )}
                </div>
              )}
            </>
          )}

          {ongletActif === "adresses" && (
            <>
              {errorAdresses ? (
                <p style={{ color: "red" }}>{errorAdresses.message}</p>
              ) : loadingAdresses ? (
                <p>Chargement des adresses...</p>
              ) : (
                <ul>
                  {adresses.map((ad) => (
                    <li key={ad.id} style={{ marginBottom: 8 }}>
                      <strong>{ad.type}</strong>
                      {ad.libelle ? ` — ${ad.libelle}` : ""}
                      {ad.rue ? ` | ${ad.rue}` : ""}
                      {ad.codePostal ? ` ${ad.codePostal}` : ""}
                      {ad.ville ? ` ${ad.ville}` : ""}
                      {ad.pays ? ` (${ad.pays})` : ""}
                      {ad.parDefaut ? " [Par défaut]" : ""}{" "}
                      {ecriture && (
                        <button type="button" onClick={() => supprimerAdresse.mutate(ad.id)}>
                          Supprimer
                        </button>
                      )}
                    </li>
                  ))}
                  {adresses.length === 0 && <li>Aucune adresse enregistrée.</li>}
                </ul>
              )}

              {ecriture && (
                <div style={{ marginTop: 12 }}>
                  <h4>Ajouter une adresse</h4>
                  <select {...champAdresse("type")} style={{ marginRight: 8, marginBottom: 6 }}>
                    <option value="FACTURATION">Facturation</option>
                    <option value="LIVRAISON">Livraison</option>
                  </select>
                  <input placeholder="Libellé" {...champAdresse("libelle")} style={{ marginRight: 8, marginBottom: 6 }} />
                  <input placeholder="Rue *" {...champAdresse("rue")} style={{ marginRight: 8, marginBottom: 6 }} />
                  <input placeholder="Ville" {...champAdresse("ville")} style={{ marginRight: 8, marginBottom: 6 }} />
                  <input placeholder="Code postal" {...champAdresse("codePostal")} style={{ marginRight: 8, marginBottom: 6, width: 100 }} />
                  <input placeholder="Pays" {...champAdresse("pays")} style={{ marginRight: 8, marginBottom: 6, width: 110 }} />
                  <label style={{ marginRight: 8 }}>
                    <input
                      type="checkbox"
                      checked={Boolean(adresseForm.parDefaut)}
                      onChange={(e) => setAdresseForm({ ...adresseForm, parDefaut: e.target.checked })}
                    />{" "}
                    Par défaut
                  </label>
                  <button
                    type="button"
                    onClick={() => ajouterAdresse.mutate()}
                    disabled={!adresseForm.rue.trim() || ajouterAdresse.isPending}
                  >
                    Ajouter
                  </button>
                </div>
              )}
            </>
          )}
        </Modal>
      )}

      <DataTable
        colonnes={[
          { cle: "code", titre: "Code" },
          { cle: "nomComplet", titre: "Nom" },
          { cle: "type", titre: "Type" },
          { cle: "ville", titre: "Ville" },
          { cle: "email", titre: "E-mail" },
          { cle: "telephone", titre: "Téléphone" },
          { cle: "delaiPaiement", titre: "Délai (j)" },
          { cle: "etat", titre: "État" },
          { cle: "actions", titre: "Actions" },
        ]}
        lignes={lignes}
      />
    </>
  );
}