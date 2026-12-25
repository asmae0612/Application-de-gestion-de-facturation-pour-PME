import { useState } from "react";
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
  borderRadius: 4,
};

const grille2 = {
  display: "grid",
  gridTemplateColumns: "1fr 1fr",
  gap: 12,
  marginBottom: 12,
};

export default function Clients() {
  const queryClient = useQueryClient();
  const ecriture = peutEcrire("clients");

  const [recherche, setRecherche] = useState("");
  const [form, setForm] = useState(VIDE);
  const [editId, setEditId] = useState(null);
  const [ouvert, setOuvert] = useState(false);

  const [clientContacts, setClientContacts] = useState(null);
  const [contactForm, setContactForm] = useState(CONTACT_VIDE);
  const [editContactId, setEditContactId] = useState(null);

  const [clientAdresses, setClientAdresses] = useState(null);
  const [adresseForm, setAdresseForm] = useState(ADRESSE_VIDE);

  const [clientHistorique, setClientHistorique] = useState(null);

  const [erreur, setErreur] = useState("");
  const [message, setMessage] = useState("");

  const { data = [], isLoading, error } = useQuery({
    queryKey: ["clients"],
    queryFn: () => api("/api/clients"),
  });

  const {
    data: contacts = [],
    isLoading: loadingContacts,
    error: errorContacts,
  } = useQuery({
    queryKey: ["client-contacts", clientContacts?.id],
    queryFn: () => api(`/api/clients/${clientContacts.id}/contacts`),
    enabled: Boolean(clientContacts?.id),
  });

  const {
    data: adresses = [],
    isLoading: loadingAdresses,
    error: errorAdresses,
  } = useQuery({
    queryKey: ["client-adresses", clientAdresses?.id],
    queryFn: () => api(`/api/clients/${clientAdresses.id}/adresses`),
    enabled: Boolean(clientAdresses?.id),
  });

  const {
    data: historique,
    isLoading: loadingHistorique,
    error: errorHistorique,
  } = useQuery({
    queryKey: ["client-historique", clientHistorique?.id],
    queryFn: () => api(`/api/clients/${clientHistorique.id}/historique`),
    enabled: Boolean(clientHistorique?.id),
  });

  function fermer() {
    setForm(VIDE);
    setEditId(null);
    setOuvert(false);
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
  }

  function ouvrirContacts(c) {
    setClientAdresses(null);
    setClientHistorique(null);
    setClientContacts(c);
    resetContactForm();
    setErreur("");
  }

  function ouvrirAdresses(c) {
    setClientContacts(null);
    setClientHistorique(null);
    setClientAdresses(c);
    resetAdresseForm();
    setErreur("");
  }

  function ouvrirHistorique(c) {
    setClientContacts(null);
    setClientAdresses(null);
    setClientHistorique(c);
    setErreur("");
  }

  const enregistrer = useMutation({
    mutationFn: () => {
      const estPro = form.type === "PROFESSIONNEL";
      const body = {
        ...form,
        prenom: estPro ? "" : form.prenom.trim(),
        ice: estPro ? form.ice.trim() : "",
        pays: form.pays?.trim() || "Maroc",
        delaiPaiement: Number(form.delaiPaiement) || 0,
        remise: Number(form.remise) || 0,
        plafondEncours:
          form.plafondEncours === "" ? null : Number(form.plafondEncours),
      };
      return editId
        ? api(`/api/clients/${editId}`, { method: "PUT", body })
        : api("/api/clients", { method: "POST", body });
    },
    onSuccess: (c) => {
      setMessage(editId ? `Client ${c.code} modifié` : `Client ${c.code} créé`);
      setErreur("");
      fermer();
      queryClient.invalidateQueries({ queryKey: ["clients"] });
    },
    onError: (e) => {
      setMessage("");
      setErreur(e.message);
    },
  });

  const desactiver = useMutation({
    mutationFn: (id) => api(`/api/clients/${id}`, { method: "DELETE" }),
    onSuccess: () => {
      setMessage("Client désactivé");
      setErreur("");
      queryClient.invalidateQueries({ queryKey: ["clients"] });
    },
    onError: (e) => {
      setMessage("");
      setErreur(e.message);
    },
  });

  const enregistrerContact = useMutation({
    mutationFn: () => {
      const body = { ...contactForm, principal: Boolean(contactForm.principal) };
      return editContactId
        ? api(`/api/clients/${clientContacts.id}/contacts/${editContactId}`, {
            method: "PUT",
            body,
          })
        : api(`/api/clients/${clientContacts.id}/contacts`, {
            method: "POST",
            body,
          });
    },
    onSuccess: () => {
      setMessage(editContactId ? "Contact modifié" : "Contact ajouté");
      setErreur("");
      resetContactForm();
      queryClient.invalidateQueries({
        queryKey: ["client-contacts", clientContacts.id],
      });
    },
    onError: (e) => {
      setMessage("");
      setErreur(e.message);
    },
  });

  const supprimerContact = useMutation({
    mutationFn: (contactId) =>
      api(`/api/clients/${clientContacts.id}/contacts/${contactId}`, {
        method: "DELETE",
      }),
    onSuccess: () => {
      setMessage("Contact supprimé");
      setErreur("");
      queryClient.invalidateQueries({
        queryKey: ["client-contacts", clientContacts.id],
      });
    },
    onError: (e) => {
      setMessage("");
      setErreur(e.message);
    },
  });

  const ajouterAdresse = useMutation({
    mutationFn: () =>
      api(`/api/clients/${clientAdresses.id}/adresses`, {
        method: "POST",
        body: {
          ...adresseForm,
          pays: adresseForm.pays?.trim() || "Maroc",
          parDefaut: Boolean(adresseForm.parDefaut),
        },
      }),
    onSuccess: () => {
      setMessage("Adresse ajoutée");
      setErreur("");
      resetAdresseForm();
      queryClient.invalidateQueries({
        queryKey: ["client-adresses", clientAdresses.id],
      });
    },
    onError: (e) => {
      setMessage("");
      setErreur(e.message);
    },
  });

  const supprimerAdresse = useMutation({
    mutationFn: (adresseId) =>
      api(`/api/clients/${clientAdresses.id}/adresses/${adresseId}`, {
        method: "DELETE",
      }),
    onSuccess: () => {
      setMessage("Adresse supprimée");
      setErreur("");
      queryClient.invalidateQueries({
        queryKey: ["client-adresses", clientAdresses.id],
      });
    },
    onError: (e) => {
      setMessage("");
      setErreur(e.message);
    },
  });

  function modifier(c) {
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
  }

  function preparerEditionContact(ct) {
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
  if (error) return <p style={{ color: "red" }}>{error.message}</p>;

  const estPro = form.type === "PROFESSIONNEL";

  const q = recherche.trim().toLowerCase();
  const clientsFiltres = q
    ? data.filter((c) =>
        [c.code, c.nom, c.prenom, c.ville, c.email, c.telephone, c.ice]
          .filter(Boolean)
          .some((v) => String(v).toLowerCase().includes(q))
      )
    : data;

  const lignes = clientsFiltres.map((c) => ({
    ...c,
    nomComplet:
      c.type === "PROFESSIONNEL"
        ? c.nom
        : c.prenom
        ? `${c.nom} ${c.prenom}`
        : c.nom,
    etat: c.actif ? "Actif" : "Désactivé",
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
        {ecriture && (
          <>
            <button type="button" onClick={() => modifier(c)}>
              Modifier
            </button>
            {c.actif && (
              <button type="button" onClick={() => desactiver.mutate(c.id)}>
                Désactiver
              </button>
            )}
          </>
        )}
      </div>
    ),
  }));

  return (
    <>
      <h1>Clients</h1>
      {erreur && <p style={{ color: "red" }}>{erreur}</p>}
      {message && <p style={{ color: "green" }}>{message}</p>}

      <div
        style={{
          display: "flex",
          gap: 12,
          marginBottom: 20,
          alignItems: "center",
          flexWrap: "wrap",
        }}
      >
        {ecriture && (
          <button type="button" onClick={ouvrirNouveau}>
            + Nouveau client
          </button>
        )}
        <input
          placeholder="Rechercher (code, nom, ICE, ville, e-mail...)"
          value={recherche}
          onChange={(e) => setRecherche(e.target.value)}
          style={{ width: 320, padding: "6px 10px" }}
        />
      </div>

      <DataTable
        colonnes={[
          { cle: "code", titre: "Code" },
          { cle: "nomComplet", titre: "Nom / Raison sociale" },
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

      {/* MODALE : CRÉATION / MODIFICATION CLIENT */}
      {ecriture && ouvert && (
        <Modal
          titre={editId ? "Modifier le client" : "Nouveau client"}
          onClose={fermer}
          maxWidth={560}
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

          <div style={grille2}>
            <div>
              <label>{estPro ? "Raison sociale *" : "Nom *"}</label>
              <input
                style={{ ...champStyle, marginTop: 4 }}
                placeholder={estPro ? "Ex: Atlas Services SARL" : "Nom"}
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

          <div style={grille2}>
            <div>
              <label>E-mail</label>
              <input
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

          <div style={grille2}>
            <div>
              <label>Ville</label>
              <input
                style={{ ...champStyle, marginTop: 4 }}
                placeholder="Ville"
                {...champ("ville")}
              />
            </div>
            <div>
              <label>Pays</label>
              <input
                style={{ ...champStyle, marginTop: 4 }}
                placeholder="Pays"
                {...champ("pays")}
              />
            </div>
          </div>

          <div
            style={{
              display: "grid",
              gridTemplateColumns: "1fr 1fr 1fr",
              gap: 12,
              marginBottom: 18,
            }}
          >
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
            <button type="button" onClick={fermer}>
              Annuler
            </button>
            <button
              type="button"
              onClick={() => enregistrer.mutate()}
              disabled={!form.nom.trim() || enregistrer.isPending}
            >
              {editId ? "Enregistrer" : "Créer le client"}
            </button>
          </div>
        </Modal>
      )}

      {/* MODALE : ADRESSES */}
      {clientAdresses && (
        <Modal
          titre={`Adresses — ${clientAdresses.nom} (${clientAdresses.code})`}
          onClose={() => setClientAdresses(null)}
          maxWidth={700}
        >
          {errorAdresses ? (
            <p style={{ color: "red" }}>{errorAdresses.message}</p>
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
                      onClick={() => supprimerAdresse.mutate(ad.id)}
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
              <div style={grille2}>
                <select style={champStyle} {...champAdresse("type")}>
                  <option value="FACTURATION">Facturation</option>
                  <option value="LIVRAISON">Livraison</option>
                </select>
                <input
                  style={champStyle}
                  placeholder="Libellé (ex: Siège, Dépôt)"
                  {...champAdresse("libelle")}
                />
                <input
                  style={champStyle}
                  placeholder="Rue *"
                  {...champAdresse("rue")}
                />
                <input
                  style={champStyle}
                  placeholder="Ville"
                  {...champAdresse("ville")}
                />
                <input
                  style={champStyle}
                  placeholder="Code postal"
                  {...champAdresse("codePostal")}
                />
                <input
                  style={champStyle}
                  placeholder="Pays"
                  {...champAdresse("pays")}
                />
              </div>
              <div
                style={{
                  display: "flex",
                  justifyContent: "space-between",
                  alignItems: "center",
                }}
              >
                <label>
                  <input
                    type="checkbox"
                    checked={Boolean(adresseForm.parDefaut)}
                    onChange={(e) =>
                      setAdresseForm({
                        ...adresseForm,
                        parDefaut: e.target.checked,
                      })
                    }
                  />{" "}
                  Par défaut
                </label>
                <button
                  type="button"
                  onClick={() => ajouterAdresse.mutate()}
                  disabled={!adresseForm.rue.trim()}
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
          onClose={() => setClientContacts(null)}
          maxWidth={700}
        >
          {errorContacts ? (
            <p style={{ color: "red" }}>{errorContacts.message}</p>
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
                      <button
                        type="button"
                        onClick={() => preparerEditionContact(ct)}
                      >
                        Modifier
                      </button>{" "}
                      <button
                        type="button"
                        onClick={() => supprimerContact.mutate(ct.id)}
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
              <div style={grille2}>
                <input
                  style={champStyle}
                  placeholder="Nom *"
                  {...champContact("nom")}
                />
                <input
                  style={champStyle}
                  placeholder="Prénom"
                  {...champContact("prenom")}
                />
                <input
                  style={champStyle}
                  placeholder="Fonction"
                  {...champContact("fonction")}
                />
                <input
                  style={champStyle}
                  placeholder="E-mail"
                  {...champContact("email")}
                />
                <input
                  style={champStyle}
                  placeholder="Téléphone"
                  {...champContact("telephone")}
                />
                <label style={{ display: "flex", alignItems: "center", gap: 6 }}>
                  <input
                    type="checkbox"
                    checked={Boolean(contactForm.principal)}
                    onChange={(e) =>
                      setContactForm({
                        ...contactForm,
                        principal: e.target.checked,
                      })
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
                  onClick={() => enregistrerContact.mutate()}
                  disabled={!contactForm.nom.trim()}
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
          onClose={() => setClientHistorique(null)}
          maxWidth={480}
        >
          {errorHistorique ? (
            <p style={{ color: "red" }}>{errorHistorique.message}</p>
          ) : loadingHistorique || !historique ? (
            <p>Chargement de l'historique...</p>
          ) : (
            <div style={grille2}>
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
          )}
        </Modal>
      )}
    </>
  );
}