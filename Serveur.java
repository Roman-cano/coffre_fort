
import javax.security.auth.Subject;
import javax.security.auth.callback.*;
import javax.security.auth.login.*;

import java.io.*;
import java.net.*;

import java.util.Map;

public class Serveur {

    public static void main(String[] args) {

        try {
            ServerSocket serveur = new ServerSocket(4444);
            System.out.println("Serveur démarré...");

            Socket client = serveur.accept();
            System.out.println("Client connecté !");

            DataInputStream in = new DataInputStream(client.getInputStream());
            DataOutputStream out = new DataOutputStream(client.getOutputStream());

            // Récupération des identifiants
            String pseudo = in.readUTF();
            String mdp = in.readUTF();

            // Configuration JAAS
            Configuration configuration = new Configuration() {
                @Override
                public AppConfigurationEntry[] getAppConfigurationEntry(String nom) {

                    return new AppConfigurationEntry[]{
                            new AppConfigurationEntry(
                                    LoginModule.class.getName(),
                                    AppConfigurationEntry.LoginModuleControlFlag.REQUIRED,
                                    Map.of()
                            )
                    };
                }
            };

            // CallbackHandler
            CallbackHandler handler = callbacks -> {
                for (Callback callback : callbacks) {

                    if (callback instanceof NameCallback) {
                        ((NameCallback) callback).setName(pseudo);
                    }

                    if (callback instanceof PasswordCallback) {
                        ((PasswordCallback) callback).setPassword(mdp.toCharArray());
                    }
                }
            };

            // Authentification JAAS
            LoginContext contexte = new LoginContext(
                    "CoffreFort",
                    new Subject(),
                    handler,
                    configuration
            );

            try {
                contexte.login();

                System.out.println("Authentification réussie !");

                // Récupération de l'utilisateur
                Subject sujet = contexte.getSubject();

                Utilisateur utilisateur =
                        sujet.getPrincipals(Utilisateur.class).iterator().next();

                out.writeUTF("AUTH_OK");
                out.flush();

                System.out.println("Utilisateur connecté : " + utilisateur.getName());

                // Communication avec le client
                boolean continuer = true;

                while (continuer) {

                    String commande = in.readUTF();

                    switch (commande) {

                        case "TEST":
                            System.out.println("Commande reçue : TEST");
                            out.writeUTF("Réponse du serveur");
                            out.flush();
                            break;

                        case "EXIT":
                            out.writeUTF("BYE");
                            out.flush();
                            continuer = false;
                            break;

                        default:
                            out.writeUTF("Commande inconnue");
                            out.flush();
                    }
                }

                contexte.logout();

            } catch (LoginException e) {

                out.writeUTF("AUTH_FAIL");
                out.flush();

                System.out.println("Échec de l'authentification !");
            }

            client.close();
            serveur.close();

        } catch (IOException | LoginException e) {
            e.printStackTrace();
        }
    }
}
