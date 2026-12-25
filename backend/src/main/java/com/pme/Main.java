package com.pme;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.pme.controller.RapportController;
import com.pme.rapport.ChiffreAffairesRapport;
import com.pme.rapport.FacturesEnRetardRapport;
import com.pme.rapport.IndicateursRapport;
import com.pme.rapport.MeilleursClientsRapport;
import com.pme.rapport.RapportService;
import java.util.List;
import com.pme.config.Database;
import com.pme.controller.AdresseClientController;
import com.pme.controller.AuditController;
import com.pme.controller.AuthController;
import com.pme.controller.AvoirController;
import com.pme.controller.CategorieController;
import com.pme.controller.ClientController;
import com.pme.controller.CommandeController;
import com.pme.controller.CommandeLigneController;
import com.pme.controller.ContactClientController;
import com.pme.controller.DepenseController;
import com.pme.controller.DevisController;
import com.pme.controller.DevisEnvoiController;
import com.pme.controller.DevisVersionController;
import com.pme.controller.FactureController;
import com.pme.controller.FactureEnvoiController;
import com.pme.controller.FactureLigneController;
import com.pme.controller.FournisseurController;
import com.pme.controller.LitigeController;
import com.pme.controller.LivraisonController;
import com.pme.controller.PaiementController;
import com.pme.controller.PrestationController;
import com.pme.controller.ProduitController;
import com.pme.controller.RelanceController;
import com.pme.controller.ServiceController;
import com.pme.controller.StockController;
import com.pme.controller.UtilisateurController;
import com.pme.exception.AppException;
import com.pme.exception.RepositoryException;
import com.pme.repository.AdresseClientRepository;
import com.pme.repository.AuditLogRepository;
import com.pme.repository.BonLivraisonLigneRepository;
import com.pme.repository.BonLivraisonRepository;
import com.pme.repository.CategorieRepository;
import com.pme.repository.ClientRepository;
import com.pme.repository.CommandeLigneRepository;
import com.pme.repository.CommandeRepository;
import com.pme.repository.ContactClientRepository;
import com.pme.repository.DepenseRepository;
import com.pme.repository.DevisRepository;
import com.pme.repository.DevisVersionRepository;
import com.pme.repository.EmailClientRepository;
import com.pme.repository.FactureLigneRepository;
import com.pme.repository.FactureRepository;
import com.pme.repository.FournisseurRepository;
import com.pme.repository.LitigeHistoriqueRepository;
import com.pme.repository.LitigePieceRepository;
import com.pme.repository.LitigeRepository;
import com.pme.repository.MouvementStockRepository;
import com.pme.repository.PaiementFactureRepository;
import com.pme.repository.PaiementRepository;
import com.pme.repository.PrestationRepository;
import com.pme.repository.ProduitRepository;
import com.pme.repository.RelanceRepository;
import com.pme.repository.ServiceRepository;
import com.pme.repository.UtilisateurRepository;
import com.pme.security.AccessManager;
import com.pme.security.JwtUtil;
import com.pme.service.AdresseClientService;
import com.pme.service.AuditService;
import com.pme.service.AuthService;
import com.pme.service.AvoirService;
import com.pme.service.CategorieService;
import com.pme.service.ClientService;
import com.pme.service.CommandeLigneService;
import com.pme.service.CommandeService;
import com.pme.service.ContactClientService;
import com.pme.service.DepenseService;
import com.pme.service.DevisEnvoiService;
import com.pme.service.DevisPdfService;
import com.pme.service.DevisService;
import com.pme.service.DevisVersionService;
import com.pme.service.FactureEnvoiService;
import com.pme.service.FactureLigneService;
import com.pme.service.FacturePdfService;
import com.pme.service.FactureService;
import com.pme.service.FournisseurService;
import com.pme.service.LitigeService;
import com.pme.service.LivraisonService;
import com.pme.service.MailService;
import com.pme.service.PaiementService;
import com.pme.service.PrestationService;
import com.pme.service.ProduitService;
import com.pme.service.RelanceService;
import com.pme.service.RetardScheduler;
import com.pme.service.ServiceService;
import com.pme.service.StockService;
import com.pme.service.UtilisateurService;
import com.pme.controller.RelanceController;
import com.pme.repository.RelanceRepository;
import com.pme.service.RelanceService;
import io.javalin.Javalin;
import io.javalin.json.JavalinJackson;

import javax.sql.DataSource;
import java.util.Map;

public class Main {

    public static void main(String[] args) {
        Database.migrate();
        DataSource ds = Database.getDataSource();

        ObjectMapper mapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

        Javalin app = Javalin.create(config -> {
            config.jsonMapper(new JavalinJackson(mapper, false));
            config.bundledPlugins.enableCors(cors ->
                    cors.addRule(rule -> rule.anyHost()));
        });

        app.exception(AppException.class, (e, ctx) ->
                ctx.status(e.status).json(Map.of("error", e.getMessage() != null ? e.getMessage() : "Erreur")));

        app.exception(RepositoryException.class, (e, ctx) -> {
            e.printStackTrace();
            ctx.status(500).json(Map.of("error", "Erreur interne base de donnees"));
        });

        app.exception(Exception.class, (e, ctx) -> {
            e.printStackTrace();
            ctx.status(500).json(Map.of("error", e.getMessage() != null ? e.getMessage() : "Erreur serveur"));
        });

        JwtUtil jwt = new JwtUtil();
        app.before("/api/*", new AccessManager(jwt)::check);

        app.get("/api/health", ctx -> ctx.json(Map.of("status", "ok")));

        UtilisateurRepository utilisateurRepository = new UtilisateurRepository(ds);
        AuditLogRepository auditLogRepository = new AuditLogRepository(ds);
        ClientRepository clientRepository = new ClientRepository(ds);
        AdresseClientRepository adresseClientRepository = new AdresseClientRepository(ds);
        ContactClientRepository contactClientRepository = new ContactClientRepository(ds);
        CategorieRepository categorieRepository = new CategorieRepository(ds);
        ProduitRepository produitRepository = new ProduitRepository(ds);
        ServiceRepository serviceRepository = new ServiceRepository(ds);
        DevisRepository devisRepository = new DevisRepository(ds);
        DevisVersionRepository devisVersionRepository = new DevisVersionRepository(ds);
        CommandeRepository commandeRepository = new CommandeRepository(ds);
        CommandeLigneRepository commandeLigneRepository = new CommandeLigneRepository(ds);
        BonLivraisonRepository bonLivraisonRepository = new BonLivraisonRepository(ds);
        BonLivraisonLigneRepository bonLivraisonLigneRepository = new BonLivraisonLigneRepository(ds);
        PrestationRepository prestationRepository = new PrestationRepository(ds);
        FactureRepository factureRepository = new FactureRepository(ds);
        FactureLigneRepository factureLigneRepository = new FactureLigneRepository(ds);
        EmailClientRepository emailClientRepository = new EmailClientRepository(ds);
        LitigeRepository litigeRepository = new LitigeRepository(ds);
        LitigePieceRepository litigePieceRepository = new LitigePieceRepository(ds);
        LitigeHistoriqueRepository litigeHistoriqueRepository = new LitigeHistoriqueRepository(ds);
        PaiementRepository paiementRepository = new PaiementRepository(ds);
        PaiementFactureRepository paiementFactureRepository = new PaiementFactureRepository(ds);
        FournisseurRepository fournisseurRepository = new FournisseurRepository(ds);
        DepenseRepository depenseRepository = new DepenseRepository(ds);
        RelanceRepository relanceRepository = new RelanceRepository(ds);

        AuthService authService = new AuthService(utilisateurRepository, jwt);
        authService.creerAdminSiVide();

        AuditService auditService = new AuditService(auditLogRepository);
        UtilisateurService utilisateurService = new UtilisateurService(utilisateurRepository, auditService);
        FournisseurService fournisseurService = new FournisseurService(fournisseurRepository, auditService);
        DepenseService depenseService = new DepenseService(depenseRepository, auditService);

        ClientService clientService = new ClientService(clientRepository, contactClientRepository, ds);
        AdresseClientService adresseClientService = new AdresseClientService(
                adresseClientRepository, clientRepository, auditService);
        ContactClientService contactClientService = new ContactClientService(
                contactClientRepository, clientRepository, ds, auditService);
        CategorieService categorieService = new CategorieService(categorieRepository, auditService);
        StockService stockService = new StockService(new MouvementStockRepository(ds), ds, auditService);
        ProduitService produitService = new ProduitService(produitRepository, ds, auditService, stockService);
        ServiceService serviceService = new ServiceService(serviceRepository, ds, auditService);

        DevisService devisService = new DevisService(devisRepository, clientRepository, ds, auditService);
        MailService mailService = new MailService();
        DevisPdfService devisPdfService = new DevisPdfService();
        DevisEnvoiService devisEnvoiService = new DevisEnvoiService(
                devisService, devisPdfService, mailService, emailClientRepository, auditService);
        DevisVersionService devisVersionService = new DevisVersionService(
                devisVersionRepository, devisRepository, ds, auditService);

        CommandeService commandeService = new CommandeService(
                commandeRepository, devisService, ds, auditService);
        CommandeLigneService commandeLigneService = new CommandeLigneService(
                commandeRepository, commandeLigneRepository, ds, auditService);
        FactureService factureService = new FactureService(
                factureRepository, factureLigneRepository, commandeRepository, commandeLigneRepository, ds, auditService);
        FactureLigneService factureLigneService = new FactureLigneService(
                factureRepository, factureLigneRepository, ds, auditService);
        FacturePdfService facturePdfService = new FacturePdfService();
        FactureEnvoiService factureEnvoiService = new FactureEnvoiService(
                factureService, facturePdfService, mailService, emailClientRepository, auditService);
        LivraisonService livraisonService = new LivraisonService(
                ds, commandeRepository, bonLivraisonRepository, bonLivraisonLigneRepository,
                prestationRepository, stockService, auditService);
        PrestationService prestationService = new PrestationService(ds, auditService);
        LitigeService litigeService = new LitigeService(
                litigeRepository, litigePieceRepository, litigeHistoriqueRepository, factureRepository, ds, auditService);
        PaiementService paiementService = new PaiementService(
                paiementRepository, paiementFactureRepository, factureRepository, ds, auditService);
        RelanceService relanceService = new RelanceService(
                factureRepository, relanceRepository, emailClientRepository, mailService, auditService);

        new AuthController(authService).register(app);
        new AuditController(auditService).register(app);
        new UtilisateurController(utilisateurService).register(app);
        new ClientController(clientService, auditService).register(app);
        new AdresseClientController(adresseClientService).register(app);
        new ContactClientController(contactClientService).register(app);
        new FournisseurController(fournisseurService).register(app);
        new CategorieController(categorieService).register(app);
        new ProduitController(produitService).register(app);
        new ServiceController(serviceService).register(app);
        new StockController(stockService).register(app);
        new DevisController(devisService).register(app);
        new DevisEnvoiController(devisEnvoiService).register(app);
        new DevisVersionController(devisVersionService).register(app);
        new CommandeController(commandeService).register(app);
        new CommandeLigneController(commandeLigneService).register(app);
        new FactureController(factureService).register(app);
        new FactureLigneController(factureLigneService).register(app);
        new FactureEnvoiController(factureEnvoiService).register(app);
        new LivraisonController(livraisonService).register(app);
        new PrestationController(prestationService).register(app);
        new LitigeController(litigeService).register(app);
        new PaiementController(paiementService).register(app);
        new DepenseController(depenseService).register(app);
        new RelanceController(relanceService).register(app);
        new RapportController(new RapportService(ds, List.of(
                new IndicateursRapport(), new ChiffreAffairesRapport(),
                new MeilleursClientsRapport(), new FacturesEnRetardRapport()))).register(app);
        new AvoirController(new AvoirService(ds, auditService), factureService).register(app);

        // RELANCES_AUTO=false : marque les retards sans envoyer d'e-mails
        boolean envoiActif = !"false".equalsIgnoreCase(System.getenv("RELANCES_AUTO"));
        new RetardScheduler(ds, relanceService, auditService, envoiActif).demarrer();

        app.start(7070);
    }
}