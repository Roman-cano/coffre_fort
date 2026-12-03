
import javax.security.auth.Subject;
import javax.security.auth.callback.*;
import javax.security.auth.login.*;

import java.io.*;
import java.net.*;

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
            String userInput = in.readLine();

            if (userInput != null) {
                String[] requete = userInput.split(":");
                String methode = requete[0];

                switch (methode) {
                    case "LIST":
                        Fichier fichier = new Fichier();
                        Utilisateur utilisateur = (Utilisateur) subject
                                .getPrincipals(Utilisateur.class)
                                .iterator()
                                .next();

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
                        System.out.println("Demande d'envoi de fichier");
                        break;
                    case "GET":
                        System.out.println("Demande de récupération de fichier");
                        break;
                    case "DELETE":
                        if (requete.length > 1) {
                            String nomFichier = requete[1];
                            System.out.println(
                                    "Demande de suppression : " + nomFichier
                            );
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
