import { useEffect, useState } from "react";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import DataTable from "../components/DataTable";
import StatusBadge from "../components/StatusBadge";
import { api } from "../api/client";
import { peutEcrire } from "../roles";

const FORM_INITIAL = {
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
  actif: true,
};

const CONTACT_INITIAL = {
  nom: "",
  prenom: "",
  fonction: "",
  email: "",
  telephone: "",
  principal: true,
};

const ADRESSE_INITIAL = {
  type: "FACTURATION",
  libelle: "",
  rue: "",
  codePostal: "",
  ville: "",
  pays: "Maroc",
  parDefaut: true,
};

const formatDH = (v) =>
  `${Number(v ?? 0).toLocaleString("fr-FR", {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  })} DH`;

export default function Clients() {
  const queryClient = useQueryClient();
  const ecriture = peutEcrire("clients");

  // null = fermé ; {} sans id = création ; objet avec id = modification
  const [form, setForm] = useState(null);
  const [recherche, setRecherche] = useState("");
  const [clientSelectionne, setClientSelectionne] = useState(null);
  const [onglet, setOnglet] = useState("HISTORIQUE");
  const [contactForm, setContactForm] = useState(CONTACT_INITIAL);
  const [adresseForm, setAdresseForm] = useState(ADRESSE_INITIAL);
  const [message, setMessage] = useState("");
  const [erreur, setErreur] = useState("");

  const clientId = clientSelectionne?.id ?? null;

  const { data = [], isLoading, error } = useQuery({
    queryKey: ["clients"],
    queryFn: () => api("/api/clients"),
  });

  const historiqueQ = useQuery({
    queryKey: ["client-historique", clientId],
    queryFn: () => api(`/api/clients/${clientId}/historique`),
    enabled: clientId !== null && onglet === "HISTORIQUE",
  });

  const contactsQ = useQuery({
    queryKey: ["client-contacts", clientId],
    queryFn: () => api(`/api/clients/${clientId}/contacts`),
    enabled: clientId !== null && onglet === "CONTACTS",
  });

  const adressesQ = useQuery({
    queryKey: ["client-adresses", clientId],
    queryFn: () => api(`/api/clients/${clientId}/adresses`),
    enabled: clientId !== null && onglet === "ADRESSES",
  });

  useEffect(() => {
    if (!form && !clientSelectionne) return;
    function onKeyDown(e) {
      if (e.key === "Escape") {
        setForm(null);
        setClientSelectionne(null);
      }
    }
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, [form, clientSelectionne]);

  function invaliderClient(id) {
    queryClient.invalidateQueries({ queryKey: ["clients"] });
    queryClient.invalidateQueries({ queryKey: ["audit"] });
    if (id != null) {
      queryClient.invalidateQueries({ queryKey: ["client-historique", id] });
      queryClient.invalidateQueries({ queryKey: ["client-contacts", id] });
      queryClient.invalidateQueries({ queryKey: ["client-adresses", id] });
    }
  }

  const enregistrer = useMutation({
    mutationFn: (payload) =>
      api(payload.id ? `/api/clients/${payload.id}` : "/api/clients", {
        method: payload.id ? "PUT" : "POST",
        body: payload,
      }),
    onSuccess: (c) => {
      setForm(null);
      setErreur("");
      setMessage(`Client ${c.code} enregistré`);
      invaliderClient(c.id);
      if (clientId === c.id) setClientSelectionne(c);
    },
    onError: (e) => {
      setMessage("");
      setErreur(e.message);
    },
  });

  const desactiver = useMutation({
    mutationFn: (c) => api(`/api/clients/${c.id}`, { method: "DELETE" }),
    onSuccess: (_, c) => {
      setErreur("");
      setMessage(`Client ${c.code} désactivé`);
      invaliderClient(c.id);
    },
    onError: (e) => {
      setMessage("");
      setErreur(e.message);
    },
  });

  const ajouterContact = useMutation({
    mutationFn: (payload) =>
      api(`/api/clients/${clientId}/contacts`, { method: "POST", body: payload }),
    onSuccess: () => {
      setContactForm(CONTACT_INITIAL);
      setErreur("");
      setMessage("Contact ajouté");
      invaliderClient(clientId);
    },
    onError: (e) => {
      setMessage("");
      setErreur(e.message);
    },
  });

  const ajouterAdresse = useMutation({
    mutationFn: (payload) =>
      api(`/api/clients/${clientId}/adresses`, { method: "POST", body: payload }),
    onSuccess: () => {
      setAdresseForm({
        ...ADRESSE_INITIAL,
        ville: clientSelectionne?.ville ?? "",
        pays: clientSelectionne?.pays || "Maroc",
      });
      setErreur("");
      setMessage("Adresse ajoutée");
      invaliderClient(clientId);
    },
    onError: (e) => {
      setMessage("");
      setErreur(e.message);
    },
  });

  function ouvrirForm(c) {
    setErreur("");
    setMessage("");
    if (!c) {
      setForm(FORM_INITIAL);
      return;
    }
    setForm({
      ...FORM_INITIAL,
      ...c,
      prenom: c.prenom ?? "",
      email: c.email ?? "",
      telephone: c.telephone ?? "",
      adresse: c.adresse ?? "",
      ville: c.ville ?? "",
      pays: c.pays || "Maroc",
      ice: c.ice ?? "",
      delaiPaiement: c.delaiPaiement ?? 30,
      remise: c.remise ?? 0,
      plafondEncours: c.plafondEncours ?? "",
    });
  }

  function soumettre(e) {
    e.preventDefault();
    enregistrer.mutate({
      ...form,
      nom: form.nom.trim(),
      prenom: form.prenom?.trim() || null,
      email: form.email?.trim() || null,
      telephone: form.telephone?.trim() || null,
      adresse: form.adresse?.trim() || null,
      ville: form.ville?.trim() || null,
      pays: form.pays?.trim() || "Maroc",
      ice: form.ice?.trim() || null,
      delaiPaiement: Number(form.delaiPaiement ?? 30),
      remise: Number(form.remise ?? 0),
      plafondEncours:
        form.plafondEncours === "" || form.plafondEncours == null
          ? null
          : Number(form.plafondEncours),
    });
  }

  if (isLoading) return <p>Chargement...</p>;
  if (error) return <p style={{ color: "red" }}>{error.message}</p>;

  const q = recherche.trim().toLowerCase();
  const lignes = data
    .filter((c) =>
      [c.code, c.nom, c.prenom, c.ville, c.email, c.telephone].some((v) =>
        String(v ?? "").toLowerCase().includes(q)
      )
    )
    .map((c) => ({
      ...c,
      etat: <StatusBadge etat={c.actif ? "ACTIF" : "INACTIF"} />,
      actions: (
        <div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>
          <button
            type="button"
            onClick={() => {
              setForm(null);
              setClientSelectionne(c);
              setOnglet("HISTORIQUE");
              setErreur("");
              setMessage("");
            }}
          >
            Fiche
          </button>
          {ecriture && (
            <>
              <button type="button" onClick={() => ouvrirForm(c)}>
                Modifier
              </button>
              {c.actif ? (
                <button
                  type="button"
                  disabled={desactiver.isPending}
                  onClick={() => {
                    if (window.confirm(`Désactiver le client "${c.nom}" ?`)) {
                      desactiver.mutate(c);
                    }
                  }}
                  style={{ color: "#991b1b" }}
                >
                  Désactiver
                </button>
              ) : (
                <button
                  type="button"
                  disabled={enregistrer.isPending}
                  onClick={() => enregistrer.mutate({ ...c, actif: true })}
                >
                  Réactiver
                </button>
              )}
            </>
          )}
        </div>
      ),
    }));

  const hist = historiqueQ.data ?? {};
  const contacts = contactsQ.data ?? [];
  const adresses = adressesQ.data ?? [];

  return (
    <>
      <h1>Clients</h1>

      <div style={{ display: "flex", gap: 12, marginBottom: 14, flexWrap: "wrap" }}>
        <input
          placeholder="Rechercher (code, nom, ville, e-mail...)"
          value={recherche}
          onChange={(e) => setRecherche(e.target.value)}
          style={{ minWidth: 280 }}
        />
        {ecriture && (
          <button type="button" onClick={() => ouvrirForm(null)}>
            Nouveau client
          </button>
        )}
      </div>

      {message && <p style={{ color: "green" }}>{message}</p>}
      {erreur && !form && !clientSelectionne && <p style={{ color: "red" }}>{erreur}</p>}

      <DataTable
        colonnes={[
          { cle: "code", titre: "Code" },
          { cle: "type", titre: "Type" },
          { cle: "nom", titre: "Nom" },
          { cle: "email", titre: "E-mail" },
          { cle: "telephone", titre: "Téléphone" },
          { cle: "ville", titre: "Ville" },
          { cle: "etat", titre: "État" },
          { cle: "actions", titre: "Actions" },
        ]}
        lignes={lignes}
      />

      {form && (
        <div
          onClick={() => setForm(null)}
          style={{
            position: "fixed",
            inset: 0,
            background: "rgba(15, 23, 42, 0.45)",
            display: "flex",
            alignItems: "flex-start",
            justifyContent: "center",
            padding: "28px 16px",
            overflowY: "auto",
            zIndex: 1000,
          }}
        >
          <form
            onClick={(e) => e.stopPropagation()}
            onSubmit={soumettre}
            style={{
              width: "100%",
              maxWidth: 480,
              maxHeight: "90vh",
              overflowY: "auto",
              padding: 20,
              borderRadius: 10,
              background: "#fff",
              display: "flex",
              flexDirection: "column",
              gap: 10,
              boxShadow: "0 20px 50px rgba(0, 0, 0, 0.2)",
            }}
          >
            <h3 style={{ margin: 0 }}>
              {form.id ? `Modifier ${form.code}` : "Nouveau client"}
            </h3>

            <label style={{ display: "flex", flexDirection: "column", gap: 4 }}>
              Type
              <select
                value={form.type}
                onChange={(e) => setForm({ ...form, type: e.target.value })}
              >
                <option value="PARTICULIER">Particulier</option>
                <option value="PROFESSIONNEL">Professionnel</option>
              </select>
            </label>

            <label style={{ display: "flex", flexDirection: "column", gap: 4 }}>
              Nom *
              <input
                required
                value={form.nom}
                onChange={(e) => setForm({ ...form, nom: e.target.value })}
              />
            </label>

            <label style={{ display: "flex", flexDirection: "column", gap: 4 }}>
              Prénom
              <input
                value={form.prenom}
                onChange={(e) => setForm({ ...form, prenom: e.target.value })}
              />
            </label>

            <label style={{ display: "flex", flexDirection: "column", gap: 4 }}>
              E-mail
              <input
                type="email"
                value={form.email}
                onChange={(e) => setForm({ ...form, email: e.target.value })}
              />
            </label>

            <label style={{ display: "flex", flexDirection: "column", gap: 4 }}>
              Téléphone
              <input
                value={form.telephone}
                onChange={(e) => setForm({ ...form, telephone: e.target.value })}
              />
            </label>

            <label style={{ display: "flex", flexDirection: "column", gap: 4 }}>
              Adresse
              <input
                value={form.adresse}
                onChange={(e) => setForm({ ...form, adresse: e.target.value })}
              />
            </label>

            <label style={{ display: "flex", flexDirection: "column", gap: 4 }}>
              Ville
              <input
                value={form.ville}
                onChange={(e) => setForm({ ...form, ville: e.target.value })}
              />
            </label>

            <label style={{ display: "flex", flexDirection: "column", gap: 4 }}>
              Pays
              <input
                value={form.pays}
                onChange={(e) => setForm({ ...form, pays: e.target.value })}
              />
            </label>

            {form.type === "PROFESSIONNEL" && (
              <label style={{ display: "flex", flexDirection: "column", gap: 4 }}>
                ICE
                <input
                  value={form.ice}
                  onChange={(e) => setForm({ ...form, ice: e.target.value })}
                />
              </label>
            )}

            <label style={{ display: "flex", flexDirection: "column", gap: 4 }}>
              Délai de paiement (jours)
              <input
                type="number"
                min="0"
                value={form.delaiPaiement}
                onChange={(e) => setForm({ ...form, delaiPaiement: e.target.value })}
              />
            </label>

            <label style={{ display: "flex", flexDirection: "column", gap: 4 }}>
              Remise (%)
              <input
                type="number"
                min="0"
                max="100"
                step="0.01"
                value={form.remise}
                onChange={(e) => setForm({ ...form, remise: e.target.value })}
              />
            </label>

            <label style={{ display: "flex", flexDirection: "column", gap: 4 }}>
              Plafond d&apos;encours (DH)
              <input
                type="number"
                min="0"
                step="0.01"
                value={form.plafondEncours}
                onChange={(e) => setForm({ ...form, plafondEncours: e.target.value })}
              />
            </label>

            {erreur && <p style={{ color: "red", margin: 0 }}>{erreur}</p>}

            <div style={{ display: "flex", justifyContent: "flex-end", gap: 8 }}>
              <button type="button" onClick={() => setForm(null)}>
                Annuler
              </button>
              <button type="submit" disabled={enregistrer.isPending}>
                {enregistrer.isPending ? "Enregistrement..." : "Enregistrer"}
              </button>
            </div>
          </form>
        </div>
      )}

      {clientSelectionne && (
        <div
          onClick={() => setClientSelectionne(null)}
          style={{
            position: "fixed",
            inset: 0,
            background: "rgba(15, 23, 42, 0.45)",
            display: "flex",
            alignItems: "flex-start",
            justifyContent: "center",
            padding: "28px 16px",
            overflowY: "auto",
            zIndex: 1000,
          }}
        >
          <div
            onClick={(e) => e.stopPropagation()}
            style={{
              width: "100%",
              maxWidth: 820,
              maxHeight: "90vh",
              overflowY: "auto",
              padding: 20,
              borderRadius: 10,
              background: "#fff",
              border: "1px solid #d1d5db",
              boxShadow: "0 20px 50px rgba(0, 0, 0, 0.2)",
            }}
          >
            <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
              <h3 style={{ margin: 0 }}>
                {clientSelectionne.nom} ({clientSelectionne.code}) — #{clientSelectionne.id}
              </h3>
              <button type="button" onClick={() => setClientSelectionne(null)}>
                Fermer
              </button>
            </div>

            <div style={{ display: "flex", gap: 8, marginTop: 12, marginBottom: 14 }}>
              <button type="button" onClick={() => setOnglet("HISTORIQUE")}>
                Historique
              </button>
              <button type="button" onClick={() => setOnglet("CONTACTS")}>
                Contacts
              </button>
              <button type="button" onClick={() => setOnglet("ADRESSES")}>
                Adresses
              </button>
            </div>

            {erreur && <p style={{ color: "red", marginTop: 0 }}>{erreur}</p>}

            {onglet === "HISTORIQUE" && (
              historiqueQ.isLoading ? (
                <p>Chargement de l&apos;historique...</p>
              ) : (
                <div style={{ display: "flex", gap: 24, flexWrap: "wrap", fontSize: 14 }}>
                  <span>Commandes : <strong>{(hist.commandes ?? []).length}</strong></span>
                  <span>Factures : <strong>{(hist.factures ?? []).length}</strong></span>
                  <span>Paiements : <strong>{(hist.paiements ?? []).length}</strong></span>
                  <span>Litiges : <strong>{(hist.litiges ?? []).length}</strong></span>
                </div>
              )
            )}

            {onglet === "CONTACTS" && (
              <>
                {contactsQ.isLoading ? (
                  <p>Chargement des contacts...</p>
                ) : contacts.length === 0 ? (
                  <p>Aucun contact enregistré.</p>
                ) : (
                  <ul style={{ paddingLeft: 18 }}>
                    {contacts.map((ct) => (
                      <li key={ct.id}>
                        <strong>{ct.nom}</strong> {ct.prenom ?? ""}
                        {ct.fonction ? ` — ${ct.fonction}` : ""}
                        {ct.email ? ` — ${ct.email}` : ""}
                        {ct.telephone ? ` — ${ct.telephone}` : ""}
                        {ct.principal ? " [Principal]" : ""}
                      </li>
                    ))}
                  </ul>
                )}

                {ecriture && (
                  <form
                    onSubmit={(e) => {
                      e.preventDefault();
                      ajouterContact.mutate({
                        ...contactForm,
                        nom: contactForm.nom.trim(),
                        prenom: contactForm.prenom.trim() || null,
                        fonction: contactForm.fonction.trim() || null,
                        email: contactForm.email.trim() || null,
                        telephone: contactForm.telephone.trim() || null,
                      });
                    }}
                    style={{ display: "flex", gap: 8, flexWrap: "wrap", marginTop: 10 }}
                  >
                    <input
                      placeholder="Nom *"
                      required
                      value={contactForm.nom}
                      onChange={(e) => setContactForm({ ...contactForm, nom: e.target.value })}
                    />
                    <input
                      placeholder="Prénom"
                      value={contactForm.prenom}
                      onChange={(e) => setContactForm({ ...contactForm, prenom: e.target.value })}
                    />
                    <input
                      placeholder="Fonction"
                      value={contactForm.fonction}
                      onChange={(e) => setContactForm({ ...contactForm, fonction: e.target.value })}
                    />
                    <input
                      type="email"
                      placeholder="E-mail"
                      value={contactForm.email}
                      onChange={(e) => setContactForm({ ...contactForm, email: e.target.value })}
                    />
                    <input
                      placeholder="Téléphone"
                      value={contactForm.telephone}
                      onChange={(e) => setContactForm({ ...contactForm, telephone: e.target.value })}
                    />
                    <label style={{ display: "flex", alignItems: "center", gap: 4 }}>
                      <input
                        type="checkbox"
                        checked={contactForm.principal}
                        onChange={(e) =>
                          setContactForm({ ...contactForm, principal: e.target.checked })
                        }
                      />
                      Principal
                    </label>
                    <button type="submit" disabled={ajouterContact.isPending}>
                      Ajouter
                    </button>
                  </form>
                )}
              </>
            )}

            {onglet === "ADRESSES" && (
              <>
                {adressesQ.isLoading ? (
                  <p>Chargement des adresses...</p>
                ) : adresses.length === 0 ? (
                  <p>Aucune adresse enregistrée.</p>
                ) : (
                  <ul style={{ paddingLeft: 18 }}>
                    {adresses.map((ad) => (
                      <li key={ad.id}>
                        <strong>{ad.type}</strong>
                        {ad.libelle ? ` (${ad.libelle})` : ""} — {ad.rue ?? ""}
                        {ad.codePostal ? `, ${ad.codePostal}` : ""}
                        {ad.ville ? ` ${ad.ville}` : ""}
                        {ad.pays ? ` — ${ad.pays}` : ""}
                        {ad.parDefaut ? " [Défaut]" : ""}
                      </li>
                    ))}
                  </ul>
                )}

                {ecriture && (
                  <form
                    onSubmit={(e) => {
                      e.preventDefault();
                      ajouterAdresse.mutate({
                        ...adresseForm,
                        libelle: adresseForm.libelle.trim() || null,
                        rue: adresseForm.rue.trim(),
                        codePostal: adresseForm.codePostal.trim() || null,
                        ville: adresseForm.ville.trim() || null,
                        pays: adresseForm.pays.trim() || "Maroc",
                      });
                    }}
                    style={{ display: "flex", gap: 8, flexWrap: "wrap", marginTop: 10 }}
                  >
                    <select
                      value={adresseForm.type}
                      onChange={(e) => setAdresseForm({ ...adresseForm, type: e.target.value })}
                    >
                      <option value="FACTURATION">Facturation</option>
                      <option value="LIVRAISON">Livraison</option>
                    </select>
                    <input
                      placeholder="Libellé"
                      value={adresseForm.libelle}
                      onChange={(e) => setAdresseForm({ ...adresseForm, libelle: e.target.value })}
                    />
                    <input
                      placeholder="Rue *"
                      required
                      value={adresseForm.rue}
                      onChange={(e) => setAdresseForm({ ...adresseForm, rue: e.target.value })}
                    />
                    <input
                      placeholder="Code postal"
                      value={adresseForm.codePostal}
                      onChange={(e) => setAdresseForm({ ...adresseForm, codePostal: e.target.value })}
                    />
                    <input
                      placeholder="Ville"
                      value={adresseForm.ville}
                      onChange={(e) => setAdresseForm({ ...adresseForm, ville: e.target.value })}
                    />
                    <input
                      placeholder="Pays"
                      value={adresseForm.pays}
                      onChange={(e) => setAdresseForm({ ...adresseForm, pays: e.target.value })}
                    />
                    <label style={{ display: "flex", alignItems: "center", gap: 4 }}>
                      <input
                        type="checkbox"
                        checked={adresseForm.parDefaut}
                        onChange={(e) =>
                          setAdresseForm({ ...adresseForm, parDefaut: e.target.checked })
                        }
                      />
                      Par défaut
                    </label>
                    <button type="submit" disabled={ajouterAdresse.isPending}>
                      Ajouter
                    </button>
                  </form>
                )}
              </>
            )}

            {clientSelectionne.plafondEncours != null && (
              <p style={{ marginTop: 12, marginBottom: 0, fontSize: 13, color: "#4b5563" }}>
                Plafond d&apos;encours : {formatDH(clientSelectionne.plafondEncours)}
              </p>
            )}
          </div>
        </div>
      )}
    </>
  );
}