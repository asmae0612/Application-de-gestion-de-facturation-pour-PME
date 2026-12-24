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

  const [clientHistoriqueId, setClientHistoriqueId] = useState(null);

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

  function resetAdresseForm() {
    setAdresseForm(ADRESSE_VIDE);
  }

  function ouvrirContacts(c) {
    setClientAdresses(null);
    setClientHistoriqueId(null);
    setClientContacts(c);
    resetContactForm();
    setErreur("");
  }

  function ouvrirAdresses(c) {
    setClientContacts(null);
    setClientHistoriqueId(null);
    setClientAdresses(c);
    resetAdresseForm();
    setErreur("");
  }

  function ouvrirHistorique(id) {
    setClientContacts(null);
    setClientAdresses(null);
    setClientHistoriqueId(id);
    setErreur("");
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
      queryClient.invalidateQueries({ queryKey: ["client-adresses", clientAdresses.id] });
    },
    onError: (e) => {
      setMessage("");
      setErreur(e.message);
    },
  });

  const supprimerAdresse = useMutation({
    mutationFn: (adresseId) =>
      api(`/api/clients/${clientAdresses.id}/adresses/${adresseId}`, { method: "DELETE" }),
    onSuccess: () => {
      setMessage("Adresse supprimée");
      setErreur("");
      queryClient.invalidateQueries({ queryKey: ["client-adresses", clientAdresses.id] });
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

  const q = recherche.trim().toLowerCase();
  const clientsFiltres = q
    ? data.filter((c) =>
        [c.code, c.nom, c.prenom, c.ville, c.email, c.telephone]
          .filter(Boolean)
          .some((v) => String(v).toLowerCase().includes(q))
      )
    : data;

  const lignes = clientsFiltres.map((c) => ({
    ...c,
    nomComplet: c.prenom ? `${c.nom} ${c.prenom}` : c.nom,
    etat: c.actif ? "Actif" : "Désactivé",
    actions: (
      <>
        <button type="button" onClick={() => ouvrirHistorique(c.id)}>Historique</button>{" "}
        <button type="button" onClick={() => ouvrirContacts(c)}>Contacts</button>{" "}
        <button type="button" onClick={() => ouvrirAdresses(c)}>Adresses</button>{" "}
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

      <div style={{ display: "flex", gap: 12, marginBottom: 20, alignItems: "center" }}>
        {ecriture && !ouvert && (
          <button type="button" onClick={() => setOuvert(true)}>
            + Nouveau client
          </button>
        )}
        <input
          placeholder="Rechercher (code, nom, ville, e-mail...)"
          value={recherche}
          onChange={(e) => setRecherche(e.target.value)}
          style={{ width: 300 }}
        />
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

      {clientAdresses && (
        <div style={{ marginTop: 25, padding: 15, border: "1px solid #888" }}>
          <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
            <h3>Adresses — {clientAdresses.nom} ({clientAdresses.code})</h3>
            <button type="button" onClick={() => setClientAdresses(null)}>Fermer</button>
          </div>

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
              <select {...champAdresse("type")} style={{ marginRight: 8 }}>
                <option value="FACTURATION">Facturation</option>
                <option value="LIVRAISON">Livraison</option>
              </select>
              <input placeholder="Libellé" {...champAdresse("libelle")} style={{ marginRight: 8 }} />
              <input placeholder="Rue *" {...champAdresse("rue")} style={{ marginRight: 8 }} />
              <input placeholder="Ville" {...champAdresse("ville")} style={{ marginRight: 8 }} />
              <input placeholder="Code postal" {...champAdresse("codePostal")} style={{ marginRight: 8, width: 100 }} />
              <input placeholder="Pays" {...champAdresse("pays")} style={{ marginRight: 8, width: 110 }} />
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
                disabled={!adresseForm.rue.trim()}
              >
                Ajouter
              </button>
            </div>
          )}
        </div>
      )}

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