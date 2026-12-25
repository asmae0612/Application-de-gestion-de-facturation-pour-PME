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

function toSafeNumber(val, fallback) {
  const n = Number(val);
  return Number.isFinite(n) ? n : fallback;
}

export default function Clients() {
  const queryClient = useQueryClient();
  const ecriture = peutEcrire("clients");

  const [recherche, setRecherche] = useState("");
  const [form, setForm] = useState(VIDE);
  const [editId, setEditId] = useState(null);
  const [ouvert, setOuvert] = useState(false);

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

  const {
    data: contacts = [],
    isLoading: loadingContacts,
    error: errorContacts,
  } = useQuery({
    queryKey: ["client-contacts", activeClientId],
    queryFn: () => api(`/api/clients/${activeClientId}/contacts`),
    enabled: Boolean(activeClientId) && ongletActif === "contacts",
  });

  const {
    data: adresses = [],
    isLoading: loadingAdresses,
    error: errorAdresses,
  } = useQuery({
    queryKey: ["client-adresses", activeClientId],
    queryFn: () => api(`/api/clients/${activeClientId}/adresses`),
    enabled: Boolean(activeClientId) && ongletActif === "adresses",
  });

  const {
    data: historique,
    isLoading: loadingHistorique,
    error: errorHistorique,
  } = useQuery({
    queryKey: ["client-historique", activeClientId],
    queryFn: () => api(`/api/clients/${activeClientId}/historique`),
    enabled: Boolean(activeClientId) && ongletActif === "historique",
  });

  function fermer() {
    setForm(VIDE);
    setEditId(null);
    setOuvert(false);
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

  function ouvrirBloc(client, onglet) {
    setClientActif(client);
    setOngletActif(onglet);
    resetContactForm();
    resetAdresseForm();
    setErreur("");
    setMessage("");
  }

  function fermerBloc() {
    setClientActif(null);
    setOngletActif(null);
    resetContactForm();
    resetAdresseForm();
  }

  const enregistrer = useMutation({
    mutationFn: () => {
      const plafondRaw = String(form.plafondEncours ?? "").trim();
      const plafondNum = plafondRaw === "" ? null : Number(plafondRaw);
      const body = {
        ...form,
        pays: form.pays?.trim() || "Maroc",
        delaiPaiement: toSafeNumber(form.delaiPaiement, 30),
        remise: toSafeNumber(form.remise, 0),
        plafondEncours: plafondNum !== null && Number.isFinite(plafondNum) ? plafondNum : null,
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

  function demanderDesactivation(c) {
    const label = c.code ? `${c.code} — ${c.nom}` : c.nom;
    if (window.confirm(`Désactiver le client ${label} ?`)) {
      desactiver.mutate(c.id);
    }
  }

  const enregistrerContact = useMutation({
    mutationFn: () => {
      const body = { ...contactForm, principal: Boolean(contactForm.principal) };
      return editContactId
        ? api(`/api/clients/${activeClientId}/contacts/${editContactId}`, { method: "PUT", body })
        : api(`/api/clients/${activeClientId}/contacts`, { method: "POST", body });
    },
    onSuccess: () => {
      setMessage(editContactId ? "Contact modifié" : "Contact ajouté");
      setErreur("");
      resetContactForm();
      queryClient.invalidateQueries({ queryKey: ["client-contacts", activeClientId] });
    },
    onError: (e) => {
      setMessage("");
      setErreur(e.message);
    },
  });

  const supprimerContact = useMutation({
    mutationFn: (contactId) =>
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
      api(`/api/clients/${activeClientId}/adresses`, {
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
      queryClient.invalidateQueries({ queryKey: ["client-adresses", activeClientId] });
    },
    onError: (e) => {
      setMessage("");
      setErreur(e.message);
    },
  });

  const supprimerAdresse = useMutation({
    mutationFn: (adresseId) =>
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
        <button type="button" onClick={() => ouvrirBloc(c, "historique")}>Historique</button>{" "}
        <button type="button" onClick={() => ouvrirBloc(c, "contacts")}>Contacts</button>{" "}
        <button type="button" onClick={() => ouvrirBloc(c, "adresses")}>Adresses</button>{" "}
        {ecriture && (
          <>
            <button type="button" onClick={() => modifier(c)}>Modifier</button>{" "}
            {c.actif && (
              <button
                type="button"
                onClick={() => demanderDesactivation(c)}
                disabled={desactiver.isPending}
              >
                Désactiver
              </button>
            )}
          </>
        )}
      </>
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
      {erreur && <p style={{ color: "red" }}>{erreur}</p>}
      {message && <p style={{ color: "green" }}>{message}</p>}

      <div style={{ display: "flex", gap: 12, marginBottom: 20, alignItems: "center" }}>
        {ecriture && !ouvert && (
          <button type="button" onClick={ouvrirCreation}>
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
    </>
  );
}