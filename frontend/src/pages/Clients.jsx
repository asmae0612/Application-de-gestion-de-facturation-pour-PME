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

export default function Clients() {
  const queryClient = useQueryClient();
  const ecriture = peutEcrire("clients");

  const [form, setForm] = useState(VIDE);
  const [editId, setEditId] = useState(null);
  const [ouvert, setOuvert] = useState(false);

  const [clientContacts, setClientContacts] = useState(null);
  const [contactForm, setContactForm] = useState(CONTACT_VIDE);
  const [editContactId, setEditContactId] = useState(null);

  const [clientHistoriqueId, setClientHistoriqueId] = useState(null);

  const [erreur, setErreur] = useState("");
  const [message, setMessage] = useState("");

  const { data, isLoading, error } = useQuery({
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
    data: historique,
    isLoading: loadingHistorique,
    error: errorHistorique,
  } = useQuery({
    queryKey: ["client-historique", clientHistoriqueId],
    queryFn: () => api(`/api/clients/${clientHistoriqueId}/historique`),
    enabled: Boolean(clientHistoriqueId),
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

  const enregistrer = useMutation({
    mutationFn: () => {
      const body = {
        ...form,
        pays: form.pays?.trim() || "Maroc",
        delaiPaiement: Number(form.delaiPaiement),
        remise: Number(form.remise),
        plafondEncours: form.plafondEncours === "" ? null : Number(form.plafondEncours),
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
        ? api(`/api/clients/${clientContacts.id}/contacts/${editContactId}`, { method: "PUT", body })
        : api(`/api/clients/${clientContacts.id}/contacts`, { method: "POST", body });
    },
    onSuccess: () => {
      setMessage(editContactId ? "Contact modifié" : "Contact ajouté");
      setErreur("");
      resetContactForm();
      queryClient.invalidateQueries({ queryKey: ["client-contacts", clientContacts.id] });
    },
    onError: (e) => {
      setMessage("");
      setErreur(e.message);
    },
  });

  const supprimerContact = useMutation({
    mutationFn: (contactId) =>
      api(`/api/clients/${clientContacts.id}/contacts/${contactId}`, { method: "DELETE" }),
    onSuccess: () => {
      setMessage("Contact supprimé");
      setErreur("");
      queryClient.invalidateQueries({ queryKey: ["client-contacts", clientContacts.id] });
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
  }

  function ouvrirContacts(c) {
    setClientContacts(c);
    resetContactForm();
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

  if (isLoading) return <p>Chargement...</p>;
  if (error) return <p style={{ color: "red" }}>{error.message}</p>;

  const lignes = data.map((c) => ({
    ...c,
    nomComplet: c.prenom ? `${c.nom} ${c.prenom}` : c.nom,
    etat: c.actif ? "Actif" : "Désactivé",
    actions: (
      <>
        <button type="button" onClick={() => setClientHistoriqueId(c.id)}>Historique</button>{" "}
        <button type="button" onClick={() => ouvrirContacts(c)}>Contacts</button>{" "}
        {ecriture && (
          <>
            <button type="button" onClick={() => modifier(c)}>Modifier</button>{" "}
            {c.actif && (
              <button type="button" onClick={() => desactiver.mutate(c.id)}>Désactiver</button>
            )}
          </>
        )}
      </>
    ),
  }));

  return (
    <>
      <h1>Clients</h1>
      {erreur && <p style={{ color: "red" }}>{erreur}</p>}
      {message && <p style={{ color: "green" }}>{message}</p>}

      {ecriture && !ouvert && (
        <button type="button" onClick={() => setOuvert(true)} style={{ marginBottom: 20 }}>
          + Nouveau client
        </button>
      )}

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

          <button type="button" onClick={() => enregistrer.mutate()} disabled={!form.nom.trim()}>
            {editId ? "Enregistrer" : "Créer le client"}
          </button>{" "}
          <button type="button" onClick={fermer}>Annuler</button>
        </div>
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

      {clientContacts && (
        <div style={{ marginTop: 25, padding: 15, border: "1px solid #888" }}>
          <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
            <h3>Contacts — {clientContacts.nom} ({clientContacts.code})</h3>
            <button type="button" onClick={() => setClientContacts(null)}>Fermer</button>
          </div>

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
              <input placeholder="Nom *" {...champContact("nom")} style={{ marginRight: 8 }} />
              <input placeholder="Prénom" {...champContact("prenom")} style={{ marginRight: 8 }} />
              <input placeholder="Fonction" {...champContact("fonction")} style={{ marginRight: 8 }} />
              <input placeholder="E-mail" {...champContact("email")} style={{ marginRight: 8 }} />
              <input placeholder="Téléphone" {...champContact("telephone")} style={{ marginRight: 8 }} />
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
                disabled={!contactForm.nom.trim()}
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
        </div>
      )}

      {clientHistoriqueId && (
        <div style={{ marginTop: 25, padding: 15, border: "1px solid #888" }}>
          <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
            <h3>Historique client #{clientHistoriqueId}</h3>
            <button type="button" onClick={() => setClientHistoriqueId(null)}>Fermer</button>
          </div>

          {errorHistorique ? (
            <p style={{ color: "red" }}>{errorHistorique.message}</p>
          ) : loadingHistorique || !historique ? (
            <p>Chargement de l'historique...</p>
          ) : (
            <div>
              <p><strong>Commandes :</strong> {historique.commandes?.length ?? 0}</p>
              <p><strong>Factures :</strong> {historique.factures?.length ?? 0}</p>
              <p><strong>Paiements :</strong> {historique.paiements?.length ?? 0}</p>
              <p><strong>Litiges :</strong> {historique.litiges?.length ?? 0}</p>
            </div>
          )}
        </div>
      )}
    </>
  );
}