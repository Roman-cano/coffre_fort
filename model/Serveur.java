package model;
import javax.net.ssl.SSLServerSocket;
import javax.net.ssl.SSLServerSocketFactory;
import javax.net.ssl.SSLSocket;
import javax.security.auth.Subject;
import javax.security.auth.callback.Callback;
import javax.security.auth.callback.CallbackHandler;
import javax.security.auth.callback.NameCallback;
import javax.security.auth.callback.PasswordCallback;
import javax.security.auth.login.AppConfigurationEntry;
import javax.security.auth.login.Configuration;
import javax.security.auth.login.LoginContext;
import javax.security.auth.login.LoginException;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.util.Map;
/**
 * Serveur sécurisé permettant l'inscription, l'authentification
 * et la gestion des fichiers des utilisateurs via une connexion SSL.
 */
public class Serveur {
    /**
     * Configuration JAAS utilisée pour authentifier les utilisateurs
     * avec le LoginModule.
     */
    private static final Configuration JAAS_CONFIG = new Configuration() {
        @Override
        public AppConfigurationEntry[] getAppConfigurationEntry(String name) {
            return new AppConfigurationEntry[]{
                    new AppConfigurationEntry(
                            LoginModule.class.getName(),
                            AppConfigurationEntry.LoginModuleControlFlag.REQUIRED,
                            Map.of()
                    )
            };
        }
    };

    /**
     * Authentifie un utilisateur à l'aide de JAAS.
     * @param pseudo pseudonyme de l'utilisateur
     * @param motDePasse mot de passe de l'utilisateur
     * @return Subject authentifié ou null si l'authentification échoue
     */
    private static Subject connexion(String pseudo, String motDePasse) {
        if (pseudo == null || motDePasse == null) {
            return null;
        }

        CallbackHandler handler = callbacks -> {
            for (Callback callback : callbacks) {
                if (callback instanceof NameCallback nc) {
                    nc.setName(pseudo);
                }
                if (callback instanceof PasswordCallback pc) {
                    pc.setPassword(motDePasse.toCharArray());
                }
            }
        };

        Subject subject = new Subject();

        try {
            LoginContext contexte = new LoginContext("CoffreFort", subject, handler, JAAS_CONFIG);
            contexte.login();
            System.out.println("Authentification réussie pour : " + pseudo);
            return subject;
        } catch (LoginException e) {
            System.out.println("Authentification refusée : " + e.getMessage());
            return null;
        }
    }
    /**
     * Démarre le serveur SSL sur le port 4444.
     * Gère les inscriptions, les connexions et les commandes
     * de gestion des fichiers des utilisateurs.
     * @param args arguments de lancement
     * @throws IOException en cas d'erreur lors du démarrage du serveur
     *                     ou de la création de la socket SSL
     */
    public static void main(String[] args) throws IOException {
        System.setProperty("javax.net.ssl.keyStore", "serveur.p12");
        System.setProperty("javax.net.ssl.keyStorePassword", "motdepasse123");
        SSLServerSocketFactory sslFactory = (SSLServerSocketFactory) SSLServerSocketFactory.getDefault();
        try (SSLServerSocket serverSocket = (SSLServerSocket) sslFactory.createServerSocket(4444)) {
            System.out.println("Serveur en attente de connexion...");

            while (true) {
                try (SSLSocket clientSocket = (SSLSocket) serverSocket.accept()) {

                    System.out.println("Client connecté !");
                    clientSocket.startHandshake();
                    System.out.println("Protocole : " + clientSocket.getSession().getProtocol());
                    System.out.println("Chiffrement : " + clientSocket.getSession().getCipherSuite());
                    System.out.println("Tunnel valide : " + clientSocket.getSession().isValid());
                    BufferedReader in = new BufferedReader(
                            new InputStreamReader(clientSocket.getInputStream(), StandardCharsets.UTF_8)
                    );
                    PrintWriter out = new PrintWriter(
                            clientSocket.getOutputStream(), true, StandardCharsets.UTF_8
                    );

                    String commande = in.readLine();
                    if (commande == null) {
                        continue;
                    }

                    String[] parties = commande.split(":", 3);
                    String action = parties[0].toUpperCase();

                    switch (action) {
                        case "INSCRIPTION" -> {
                            if (parties.length < 3) {
                                out.println("INSCRIPTION_ECHEC");
                                break;
                            }
                            Conn conn = new Conn();
                            boolean cree = conn.inscription(parties[1], parties[2]);
                            out.println(cree ? "INSCRIPTION_OK" : "INSCRIPTION_ECHEC");
                        }

                        case "LOGIN" -> {
                            if (parties.length < 3) {
                                out.println("AUTH_ECHEC");
                                break;
                            }
                            Subject subject = connexion(parties[1], parties[2]);
                            if (subject == null) {
                                out.println("AUTH_ECHEC");
                                break;
                            }
                            out.println("AUTH_OK");

                            Fichier fichier = new Fichier();
                            Utilisateur utilisateur = subject.getPrincipals(Utilisateur.class)
                                    .iterator()
                                    .next();

                            String userInput;
                            while ((userInput = in.readLine()) != null) {
                                String[] requete = userInput.split(":", 2);
                                String methode = requete[0];

                                switch (methode) {
                                    case "LIST" -> {
                                        File[] fichiers = fichier.list(utilisateur);
                                        if (fichiers != null) {
                                            for (File f : fichiers) {
                                                if (f.isFile()) {
                                                    out.println(f.getName());
                                                }
                                            }
                                        }
                                        out.println("FIN");
                                    }

                                    case "PUT" -> {
                                        if (requete.length < 2 || requete[1].isBlank()) {
                                            out.println("ERREUR: nom de fichier manquant");
                                            break;
                                        }
                                        String nomFichier = Paths.get(requete[1]).getFileName().toString();
                                        StringBuilder contenu = new StringBuilder();
                                        String ligne;
                                        while ((ligne = in.readLine()) != null && !"FIN_PUT".equals(ligne)) {
                                            contenu.append(ligne).append('\n');
                                        }
                                        try {
                                            fichier.enregistrer(
                                                    contenu.toString().getBytes(StandardCharsets.UTF_8),
                                                    nomFichier,
                                                    utilisateur
                                            );
                                            out.println("OK");
                                        } catch (IOException e) {
                                            out.println("ERREUR: " + e.getMessage());
                                        }
                                    }

                                    case "GET" -> {
                                        if (requete.length < 2 || requete[1].isBlank()) {
                                            out.println("ERREUR");
                                            break;
                                        }
                                        String nomFichierGet = Paths.get(requete[1]).getFileName().toString();
                                        File dossier = new File("utilisateur/" + utilisateur.getName());
                                        File fichierCourant = new File(dossier, nomFichierGet);

                                        if (!fichierCourant.exists() || !fichierCourant.isFile()) {
                                            out.println("ERREUR");
                                            break;
                                        }

                                        try (BufferedReader br = new BufferedReader(
                                                new InputStreamReader(new FileInputStream(fichierCourant), StandardCharsets.UTF_8))) {
                                            String ligneCourante;
                                            while ((ligneCourante = br.readLine()) != null) {
                                                out.println(ligneCourante);
                                            }
                                        }
                                        out.println("FIN_GET");
                                    }


                                    case "DELETE" -> {
                                        if (requete.length < 2 || requete[1].isBlank()) {
                                            out.println("ERREUR: nom de fichier manquant");
                                        } else {
                                            try {
                                                String fichierSup = Paths.get(requete[1])
                                                        .getFileName().toString();

                                                fichier.supprimer(fichierSup, utilisateur);
                                                out.println("OK");

                                            } catch (IOException e) {
                                                out.println("ERREUR: " + e.getMessage());
                                            }
                                        }
                                    }


                                    default -> out.println("Commande inconnue");
                                }
                            }
                        }

                        default -> out.println("Commande inconnue");
                    }
                } catch (Exception e) {
                    System.err.println("Erreur avec un client : " + e.getMessage());
                }
            }
        }
    }
}