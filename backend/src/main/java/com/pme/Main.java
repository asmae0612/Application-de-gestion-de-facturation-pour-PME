package com.pme;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.pme.config.Database;
import com.pme.controller.AuditController;
import com.pme.controller.AuthController;
import com.pme.controller.CategorieController;
import com.pme.controller.ClientController;
import com.pme.controller.CommandeController;
import com.pme.controller.DevisController;
import com.pme.controller.FactureController;
import com.pme.controller.LivraisonController;
import com.pme.controller.ProduitController;
import com.pme.controller.ServiceController;
import com.pme.controller.StockController;
import com.pme.exception.AppException;
import com.pme.exception.RepositoryException;
import com.pme.repository.AuditLogRepository;
import com.pme.repository.CategorieRepository;
import com.pme.repository.ClientRepository;
import com.pme.repository.CommandeLigneRepository;
import com.pme.repository.CommandeRepository;
import com.pme.repository.DevisRepository;
import com.pme.repository.FactureLigneRepository;
import com.pme.repository.FactureRepository;
import com.pme.repository.MouvementStockRepository;
import com.pme.repository.ProduitRepository;
import com.pme.repository.ServiceRepository;
import com.pme.repository.UtilisateurRepository;
import com.pme.security.AccessManager;
import com.pme.security.JwtUtil;
import com.pme.service.AuditService;
import com.pme.service.AuthService;
import com.pme.service.CategorieService;
import com.pme.service.ClientService;
import com.pme.service.CommandeService;
import com.pme.service.DevisService;
import com.pme.service.FactureService;
import com.pme.service.LivraisonService;
import com.pme.service.ProduitService;
import com.pme.service.ServiceService;
import com.pme.service.StockService;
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
            // CORS : autorise le frontend React (Vite)
            config.bundledPlugins.enableCors(cors -> cors.addRule(rule -> {
                rule.allowHost("http://localhost:5173", "http://127.0.0.1:5173");
            }));
        });

        // ---------- Gestion des erreurs ----------
        app.exception(AppException.class, (e, ctx) ->
                ctx.status(e.status).json(Map.of("error", e.getMessage() != null ? e.getMessage() : "Erreur")));
        app.exception(RepositoryException.class, (e, ctx) -> {
            e.printStackTrace();
            ctx.status(500).json(Map.of("error", "Erreur interne base de donnees"));
        });

        // ---------- Sécurité : toutes les routes /api/* ----------
        JwtUtil jwt = new JwtUtil();
        app.before("/api/*", new AccessManager(jwt)::check);

        app.get("/api/health", ctx -> ctx.json(Map.of("status", "ok")));

        // ---------- Repositories ----------
        UtilisateurRepository utilisateurRepository = new UtilisateurRepository(ds);
        AuditLogRepository auditLogRepository = new AuditLogRepository(ds);
        CategorieRepository categorieRepository = new CategorieRepository(ds);
        ClientRepository clientRepository = new ClientRepository(ds);
        ProduitRepository produitRepository = new ProduitRepository(ds);
        ServiceRepository serviceRepository = new ServiceRepository(ds);
        MouvementStockRepository mouvementRepository = new MouvementStockRepository(ds);
        DevisRepository devisRepository = new DevisRepository(ds);
        CommandeRepository commandeRepository = new CommandeRepository(ds);
        CommandeLigneRepository commandeLigneRepository = new CommandeLigneRepository(ds);
        FactureRepository factureRepository = new FactureRepository(ds);
        FactureLigneRepository ligneFactureRepository = new FactureLigneRepository(ds);

        // ---------- Services ----------
        AuthService authService = new AuthService(utilisateurRepository, jwt);
        authService.creerAdminSiVide();

        AuditService auditService = new AuditService(auditLogRepository);
        CategorieService categorieService = new CategorieService(categorieRepository, auditService);
        ClientService clientService = new ClientService(clientRepository, ds);
        ProduitService produitService = new ProduitService(produitRepository, auditService);
        ServiceService serviceService = new ServiceService(serviceRepository, categorieRepository, auditService);
        StockService stockService = new StockService(mouvementRepository, ds, auditService);
        DevisService devisService = new DevisService(devisRepository, clientRepository, ds, auditService);
        CommandeService commandeService =
                new CommandeService(commandeRepository, clientRepository, devisService, ds, auditService);
        LivraisonService livraisonService =
                new LivraisonService(ds, commandeRepository, clientRepository, stockService, auditService);
        FactureService factureService = new FactureService(
                factureRepository,
                ligneFactureRepository,
                commandeRepository,
                commandeLigneRepository,
                ds,
                auditService
        );

        // ---------- Contrôleurs ----------
        new AuthController(authService).register(app);
        new AuditController(auditService).register(app);
        new CategorieController(categorieService).register(app);
        new ClientController(clientService, auditService).register(app);
        new ProduitController(produitService).register(app);
        new ServiceController(serviceService).register(app);
        new StockController(stockService).register(app);
        new DevisController(devisService).register(app);
        new CommandeController(commandeService).register(app);
        new LivraisonController(livraisonService).register(app);
        new FactureController(factureService).register(app);

        app.start(7070);
    }

}