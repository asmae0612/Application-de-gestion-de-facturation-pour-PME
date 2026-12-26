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
  delaiPaiement: 0,
  remise: 0,
  plafondEncours: null,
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

const btnBase = {
  padding: "4px 10px",
  fontSize: 12,
  fontWeight: 500,
  borderRadius: 6,
  border: "1px solid #cbd5e1",
  background: "#fff",
  color: "#1e293b",
  cursor: "pointer",
  whiteSpace: "nowrap",
};

const btnDanger = {
  ...btnBase,
  borderColor: "#fecaca",
  background: "#fef2f2",
  color: "#b91c1c",
};

const btnPrimary = {
  ...btnBase,
  borderColor: "#0f172a",
  background: "#0f172a",
  color: "#fff",
  padding: "7px 14px",
  fontSize: 13,
};

const inputStyle = {
  padding: "7px 10px",
  borderRadius: 6,
  border: "1px solid #cbd5e1",
  fontSize: 13,
  width: "100%",
  boxSizing: "border-box",
};

export default function Clients() {
  const queryClient = useQueryClient();
  const ecriture = peutEcrire("clients");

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
      delaiPaiement: 0,
      remise: c.remise ?? 0,
      plafondEncours: null,
    });
  }

  function ouvrirFiche(c, tab = "HISTORIQUE") {
    setForm(null);
    setClientSelectionne(c);
    setOnglet(tab);
    setErreur("");
    setMessage("");
  }

  function soumettre(e) {
    e.preventDefault();
    const estPro = form.type === "PROFESSIONNEL";
    enregistrer.mutate({
      ...form,
      nom: form.nom.trim(),
      prenom: estPro ? null : form.prenom?.trim() || null,
      email: form.email?.trim() || null,
      telephone: form.telephone?.trim() || null,
      adresse: form.adresse?.trim() || null,
      ville: form.ville?.trim() || null,
      pays: form.pays?.trim() || "Maroc",
      ice: estPro ? form.ice?.trim() || null : null,
      delaiPaiement: 0,
      remise: Number(form.remise ?? 0),
      plafondEncours: null,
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
      nomAffiche:
        c.type === "PROFESSIONNEL"
          ? c.nom
          : [c.nom, c.prenom].filter(Boolean).join(" "),
      creditAff: `${Number(c.soldeCredit ?? 0).toFixed(2)} DH`,
      etat: <StatusBadge etat={c.actif ? "ACTIF" : "INACTIF"} />,
      actions: (
        <div
          style={{
            display: "flex",
            flexDirection: "row",
            gap: 6,
            flexWrap: "wrap",
            alignItems: "center",
          }}
        >
          <button type="button" style={btnBase} onClick={() => ouvrirFiche(c, "HISTORIQUE")}>
            Historique
          </button>
          <button type="button" style={btnBase} onClick={() => ouvrirFiche(c, "CONTACTS")}>
            Contacts
          </button>
          <button type="button" style={btnBase} onClick={() => ouvrirFiche(c, "ADRESSES")}>
            Adresses
          </button>
          {ecriture && (
            <>
              <button type="button" style={btnBase} onClick={() => ouvrirForm(c)}>
                Modifier
              </button>
              {c.actif ? (
                <button
                  type="button"
                  style={btnDanger}
                  disabled={desactiver.isPending}
                  onClick={() => {
                    if (window.confirm(`Désactiver le client "${c.nom}" ?`)) {
                      desactiver.mutate(c);
                    }
                  }}
                >
                  Désactiver
                </button>
              ) : (
                <button
                  type="button"
                  style={btnBase}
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
  const estPro = form?.type === "PROFESSIONNEL";
  const creditDisponible = Number(
    hist.client?.soldeCredit ??
      hist.soldeCredit ??
      clientSelectionne?.soldeCredit ??
      0
  ).toFixed(2);

  return (
    <>
      <h1>Clients</h1>

      <div
        style={{
          display: "flex",
          gap: 12,
          marginBottom: 16,
          flexWrap: "wrap",
          alignItems: "center",
        }}
      >
        <input
          placeholder="Rechercher (code, nom, ville, e-mail...)"
          value={recherche}
          onChange={(e) => setRecherche(e.target.value)}
          style={{ ...inputStyle, width: 300 }}
        />
        {ecriture && (
          <button type="button" style={btnPrimary} onClick={() => ouvrirForm(null)}>
            + Nouveau client
          </button>
        )}
      </div>

      {message && <p style={{ color: "#15803d", marginTop: 0 }}>{message}</p>}
      {erreur && !form && !clientSelectionne && (
        <p style={{ color: "#b91c1c", marginTop: 0 }}>{erreur}</p>
      )}

      <DataTable
        colonnes={[
          { cle: "code", titre: "Code" },
          { cle: "type", titre: "Type" },
          { cle: "nomAffiche", titre: "Nom / Société" },
          { cle: "email", titre: "E-mail" },
          { cle: "telephone", titre: "Téléphone" },
          { cle: "ville", titre: "Ville" },
          { cle: "creditAff", titre: "Crédit client" },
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
              maxWidth: 500,
              maxHeight: "90vh",
              overflowY: "auto",
              padding: 22,
              borderRadius: 12,
              background: "#fff",
              display: "flex",
              flexDirection: "column",
              gap: 12,
              boxShadow: "0 20px 50px rgba(0, 0, 0, 0.2)",
            }}
          >
            <h3 style={{ margin: 0, fontSize: 18 }}>
              {form.id ? `Modifier ${form.code}` : "Nouveau client"}
            </h3>

            <label style={{ display: "flex", flexDirection: "column", gap: 4, fontSize: 13, fontWeight: 500 }}>
              Type
              <select
                style={inputStyle}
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
              >
                <option value="PARTICULIER">Particulier</option>
                <option value="PROFESSIONNEL">Professionnel</option>
              </select>
            </label>

            <label style={{ display: "flex", flexDirection: "column", gap: 4, fontSize: 13, fontWeight: 500 }}>
              {estPro ? "Nom de société *" : "Nom *"}
              <input
                style={inputStyle}
                required
                placeholder={estPro ? "Ex. Atlas Services SARL" : "Nom"}
                value={form.nom}
                onChange={(e) => setForm({ ...form, nom: e.target.value })}
              />
            </label>

            {!estPro && (
              <label style={{ display: "flex", flexDirection: "column", gap: 4, fontSize: 13, fontWeight: 500 }}>
                Prénom
                <input
                  style={inputStyle}
                  value={form.prenom}
                  onChange={(e) => setForm({ ...form, prenom: e.target.value })}
                />
              </label>
            )}

            {estPro && (
              <label style={{ display: "flex", flexDirection: "column", gap: 4, fontSize: 13, fontWeight: 500 }}>
                ICE
                <input
                  style={inputStyle}
                  placeholder="Identifiant Commun de l'Entreprise"
                  value={form.ice}
                  onChange={(e) => setForm({ ...form, ice: e.target.value })}
                />
              </label>
            )}

            <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: 10 }}>
              <label style={{ display: "flex", flexDirection: "column", gap: 4, fontSize: 13, fontWeight: 500 }}>
                E-mail
                <input
                  style={inputStyle}
                  type="email"
                  value={form.email}
                  onChange={(e) => setForm({ ...form, email: e.target.value })}
                />
              </label>

              <label style={{ display: "flex", flexDirection: "column", gap: 4, fontSize: 13, fontWeight: 500 }}>
                Téléphone
                <input
                  style={inputStyle}
                  value={form.telephone}
                  onChange={(e) => setForm({ ...form, telephone: e.target.value })}
                />
              </label>
            </div>

            <label style={{ display: "flex", flexDirection: "column", gap: 4, fontSize: 13, fontWeight: 500 }}>
              Adresse
              <input
                style={inputStyle}
                value={form.adresse}
                onChange={(e) => setForm({ ...form, adresse: e.target.value })}
              />
            </label>

            <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: 10 }}>
              <label style={{ display: "flex", flexDirection: "column", gap: 4, fontSize: 13, fontWeight: 500 }}>
                Ville
                <input
                  style={inputStyle}
                  value={form.ville}
                  onChange={(e) => setForm({ ...form, ville: e.target.value })}
                />
              </label>

              <label style={{ display: "flex", flexDirection: "column", gap: 4, fontSize: 13, fontWeight: 500 }}>
                Pays
                <input
                  style={inputStyle}
                  value={form.pays}
                  onChange={(e) => setForm({ ...form, pays: e.target.value })}
                />
              </label>
            </div>

            <label style={{ display: "flex", flexDirection: "column", gap: 4, fontSize: 13, fontWeight: 500 }}>
              Remise (%)
              <input
                style={inputStyle}
                type="number"
                min="0"
                max="100"
                step="0.01"
                value={form.remise}
                onChange={(e) => setForm({ ...form, remise: e.target.value })}
              />
            </label>

            {erreur && <p style={{ color: "#b91c1c", margin: 0, fontSize: 13 }}>{erreur}</p>}

            <div style={{ display: "flex", justifyContent: "flex-end", gap: 8, marginTop: 6 }}>
              <button type="button" style={btnBase} onClick={() => setForm(null)}>
                Annuler
              </button>
              <button type="submit" style={btnPrimary} disabled={enregistrer.isPending}>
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
              borderRadius: 12,
              background: "#fff",
              border: "1px solid #d1d5db",
              boxShadow: "0 20px 50px rgba(0, 0, 0, 0.2)",
            }}
          >
            <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
              <h3 style={{ margin: 0 }}>
                {clientSelectionne.nom} ({clientSelectionne.code}) — #{clientSelectionne.id}
              </h3>
              <button type="button" style={btnBase} onClick={() => setClientSelectionne(null)}>
                Fermer
              </button>
            </div>

            <div style={{ display: "flex", gap: 8, marginTop: 12, marginBottom: 14 }}>
              {["HISTORIQUE", "CONTACTS", "ADRESSES"].map((t) => (
                <button
                  key={t}
                  type="button"
                  onClick={() => setOnglet(t)}
                  style={onglet === t ? { ...btnPrimary, padding: "5px 12px", fontSize: 12 } : btnBase}
                >
                  {t === "HISTORIQUE" ? "Historique" : t === "CONTACTS" ? "Contacts" : "Adresses"}
                </button>
              ))}
            </div>

            {erreur && <p style={{ color: "#b91c1c", marginTop: 0 }}>{erreur}</p>}

            {onglet === "HISTORIQUE" && (
              historiqueQ.isLoading ? (
                <p>Chargement de l&apos;historique...</p>
              ) : (
                <div style={{ display: "flex", gap: 24, flexWrap: "wrap", fontSize: 14 }}>
                  <span>Commandes : <strong>{(hist.commandes ?? []).length}</strong></span>
                  <span>Factures : <strong>{(hist.factures ?? []).length}</strong></span>
                  <span>Paiements : <strong>{(hist.paiements ?? []).length}</strong></span>
                  <span>Litiges : <strong>{(hist.litiges ?? []).length}</strong></span>
                  <span>Crédit client : <strong>{creditDisponible} DH</strong></span>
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
                      <li key={ct.id} style={{ marginBottom: 6 }}>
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
                    style={{ display: "flex", gap: 8, flexWrap: "wrap", marginTop: 12, alignItems: "center" }}
                  >
                    <input
                      style={{ ...inputStyle, width: 140 }}
                      placeholder="Nom *"
                      required
                      value={contactForm.nom}
                      onChange={(e) => setContactForm({ ...contactForm, nom: e.target.value })}
                    />
                    <input
                      style={{ ...inputStyle, width: 130 }}
                      placeholder="Prénom"
                      value={contactForm.prenom}
                      onChange={(e) => setContactForm({ ...contactForm, prenom: e.target.value })}
                    />
                    <input
                      style={{ ...inputStyle, width: 140 }}
                      placeholder="Fonction"
                      value={contactForm.fonction}
                      onChange={(e) => setContactForm({ ...contactForm, fonction: e.target.value })}
                    />
                    <input
                      style={{ ...inputStyle, width: 180 }}
                      type="email"
                      placeholder="E-mail"
                      value={contactForm.email}
                      onChange={(e) => setContactForm({ ...contactForm, email: e.target.value })}
                    />
                    <input
                      style={{ ...inputStyle, width: 130 }}
                      placeholder="Téléphone"
                      value={contactForm.telephone}
                      onChange={(e) => setContactForm({ ...contactForm, telephone: e.target.value })}
                    />
                    <label style={{ display: "flex", alignItems: "center", gap: 4, fontSize: 13 }}>
                      <input
                        type="checkbox"
                        checked={contactForm.principal}
                        onChange={(e) =>
                          setContactForm({ ...contactForm, principal: e.target.checked })
                        }
                      />
                      Principal
                    </label>
                    <button type="submit" style={btnPrimary} disabled={ajouterContact.isPending}>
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
                      <li key={ad.id} style={{ marginBottom: 6 }}>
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
                    style={{ display: "flex", gap: 8, flexWrap: "wrap", marginTop: 12, alignItems: "center" }}
                  >
                    <select
                      style={{ ...inputStyle, width: 130 }}
                      value={adresseForm.type}
                      onChange={(e) => setAdresseForm({ ...adresseForm, type: e.target.value })}
                    >
                      <option value="FACTURATION">Facturation</option>
                      <option value="LIVRAISON">Livraison</option>
                    </select>
                    <input
                      style={{ ...inputStyle, width: 130 }}
                      placeholder="Libellé"
                      value={adresseForm.libelle}
                      onChange={(e) => setAdresseForm({ ...adresseForm, libelle: e.target.value })}
                    />
                    <input
                      style={{ ...inputStyle, width: 180 }}
                      placeholder="Rue *"
                      required
                      value={adresseForm.rue}
                      onChange={(e) => setAdresseForm({ ...adresseForm, rue: e.target.value })}
                    />
                    <input
                      style={{ ...inputStyle, width: 110 }}
                      placeholder="Code postal"
                      value={adresseForm.codePostal}
                      onChange={(e) => setAdresseForm({ ...adresseForm, codePostal: e.target.value })}
                    />
                    <input
                      style={{ ...inputStyle, width: 120 }}
                      placeholder="Ville"
                      value={adresseForm.ville}
                      onChange={(e) => setAdresseForm({ ...adresseForm, ville: e.target.value })}
                    />
                    <input
                      style={{ ...inputStyle, width: 110 }}
                      placeholder="Pays"
                      value={adresseForm.pays}
                      onChange={(e) => setAdresseForm({ ...adresseForm, pays: e.target.value })}
                    />
                    <label style={{ display: "flex", alignItems: "center", gap: 4, fontSize: 13 }}>
                      <input
                        type="checkbox"
                        checked={adresseForm.parDefaut}
                        onChange={(e) =>
                          setAdresseForm({ ...adresseForm, parDefaut: e.target.checked })
                        }
                      />
                      Par défaut
                    </label>
                    <button type="submit" style={btnPrimary} disabled={ajouterAdresse.isPending}>
                      Ajouter
                    </button>
                  </form>
                )}
              </>
            )}
          </div>
        </div>
      )}
    </>
  );
}