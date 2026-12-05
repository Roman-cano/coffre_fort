
import javax.security.auth.Subject;
import javax.security.auth.callback.*;
import javax.security.auth.login.*;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.util.List;
import java.util.Objects;

public class Serveur {

    public static void main(String[] args) throws IOException {

        ServerSocket serverSocket = new ServerSocket(4444);
        System.out.println("Serveur en attente de connexion...");
        try (Socket clientSocket = serverSocket.accept()) {
            System.out.println("Client connecté !");
            BufferedReader in = new BufferedReader(
                    new InputStreamReader(clientSocket.getInputStream())
            );
            PrintWriter out = new PrintWriter(
                    clientSocket.getOutputStream(), true
            );
            String pseudo = in.readLine();
            String motDePasse = in.readLine();

            if (pseudo == null || motDePasse == null) {
                throw new IOException("Identifiants manquants");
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
                LoginContext contexte = new LoginContext(
                        "CoffreFort",
                        subject,
                        handler
                );
                contexte.login();
                System.out.println("Authentification réussie !");
                out.println("AUTH_OK");
            } catch (LoginException e) {

                System.out.println("Authentification refusée !");
                out.println("AUTH_ECHEC");
                return;
            }
            Fichier fichier = new Fichier();
            BufferedReader stdIn = new BufferedReader(new InputStreamReader((System.in)));
            String userInput = in.readLine();
            Utilisateur utilisateur = (Utilisateur) subject
                    .getPrincipals(Utilisateur.class)
                    .iterator()
                    .next();
            while ((userInput = stdIn.readLine()) != null) {
                String[] requete = userInput.split(":");
                String methode = requete[0];

                switch (methode) {

                    case "LIST":



                        File[] fichiers = fichier.list(utilisateur);

                        if (fichiers != null) {

                            for (File f : fichiers) {
                                if (f.isFile()) {
                                    out.println(f.getName());
                                }
                            }
                        }

                        out.println("FIN");

                        break;
                    case "PUT":
                        String nomFichier = requete[1];
                        StringBuilder contenu = new StringBuilder();
                        String ligne;
                        Fichier fichierPut = new Fichier();
                        while ((ligne = in.readLine()) != null) {
                            contenu.append(ligne).append('\n');
                            if (contenu.length() > 14_000_000) {
                                out.println("ERREUR: fichier trop volumineux");
                                return;
                            }
                        }
                        try {
                            fichierPut.enregistrer(contenu.toString().getBytes(StandardCharsets.UTF_8), nomFichier, utilisateur);
                            out.println("OK");
                        } catch (IOException e) {
                            out.println("ERREUR: " + e.getMessage());
                        }
                        break;
                    case "GET":
                        System.out.println("Demande de récupération de fichier");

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

                        break;
                    case "DELETE":
                        if (requete.length > 1) {
                            String FichierSup = requete[1];
                            System.out.println(
                                    "Demande de suppression : " + FichierSup
                            );
                            fichier.supprimer(FichierSup,utilisateur);
                        }
                        break;
                    default:
                        out.println("Commande inconnue");
                }
            }

        } finally {
            serverSocket.close();
        }
    }
}
