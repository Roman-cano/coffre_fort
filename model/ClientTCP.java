package model;

import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.KeyGenerator;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;

import java.io.*;
import java.net.Socket;

import java.nio.charset.StandardCharsets;

import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;

import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Scanner;

/**
 * This class handles all server interactions to store encrypted files in a distant safe
 */
public final class ClientTCP {
    /**
     * An AES key generator for the encryption
     */
    private final KeyGenerator kg;

    /**
     * The AES key from the generator
     */
    private final SecretKey key;

    /**
     * The AES encryption and decryption instance
     */
    private final Cipher cipher;

    /**
     * The server to connect to
     */
    private Socket server;

    /**
     * The output that sends to the server
     */
    private PrintWriter out;

    /**
     * The input that reads from the server
     */
    private BufferedReader in;

    /**
     * The client's username
     */
    private String username;

    /**
     * The client's password
     */
    private String password;

    /**
     * The client's password (ciphered)
     */
    private String cipheredPassword;

    public ClientTCP(String name, String password) throws NoSuchAlgorithmException, NoSuchPaddingException, InvalidKeyException, IllegalBlockSizeException, BadPaddingException {
        kg = KeyGenerator.getInstance("AES");
        key = kg.generateKey();
        cipher = Cipher.getInstance("AES");
        username = name;
        this.password = password;
        cipher.init(Cipher.ENCRYPT_MODE, key);

        cipheredPassword = Base64.getEncoder()
                .encodeToString(cipher.doFinal(password.getBytes(StandardCharsets.UTF_8)));
    }

    public ClientTCP(String name, String password, String clee)
            throws NoSuchAlgorithmException, NoSuchPaddingException,
            InvalidKeyException, IllegalBlockSizeException, BadPaddingException {

        kg = null;

        byte[] keyBytes = Base64.getDecoder().decode(clee.trim());
        key = new javax.crypto.spec.SecretKeySpec(keyBytes, "AES");

        cipher = Cipher.getInstance("AES");

        username = name;
        this.password = password;

        cipher.init(Cipher.ENCRYPT_MODE, key);

        cipheredPassword = Base64.getEncoder()
                .encodeToString(cipher.doFinal(password.getBytes(StandardCharsets.UTF_8)));
    }

    /**
     * Établit la connexion au serveur via un couple username/password
     */
    public void connect() throws Exception {
        server = new Socket("localhost", 4444);
        out = new PrintWriter(server.getOutputStream(), true, StandardCharsets.UTF_8);
        in = new BufferedReader(new InputStreamReader(server.getInputStream(), StandardCharsets.UTF_8));
        cipher.init(Cipher.ENCRYPT_MODE, key);
        cipheredPassword = Base64.getEncoder()
                .encodeToString(cipher.doFinal(password.getBytes(StandardCharsets.UTF_8)));

        out.println("LOGIN:" + username + ":" + cipheredPassword);
    }

    /**
     * Inscrit un nouvel utilisateur sur le serveur
     */
    public String inscription() throws Exception {
        if(!estFort(password)){
            throw new Exception("le mot de passe n'est pas assez fort");
        }
        server = new Socket("localhost", 4444);
        out = new PrintWriter(server.getOutputStream(), true, StandardCharsets.UTF_8);
        in = new BufferedReader(new InputStreamReader(server.getInputStream(), StandardCharsets.UTF_8));
        cipher.init(Cipher.ENCRYPT_MODE, key);
        cipheredPassword = Base64.getEncoder()
                .encodeToString(cipher.doFinal(password.getBytes(StandardCharsets.UTF_8)));
        System.out.println("Clé AES (Base64) : " + Base64.getEncoder().encodeToString(key.getEncoded()));
        out.println("INSCRIPTION:" + username + ":" + cipheredPassword);

        String reponse = in.readLine();
        close();
        return reponse;
    }

    /**
     * Sends a file to the connected server
     * @param filepath The path leading to the file to send
     * @throws Exception if the connection to the server failed
     */
    public void put(String filepath) throws Exception {
        var cipher = Cipher.getInstance("AES");
        cipher.init(Cipher.ENCRYPT_MODE, key);

        try (var br = new BufferedReader(new FileReader(filepath))) {
            String line;
            var splitPath = filepath.split("/");
            out.println("PUT:" + splitPath[splitPath.length - 1]);
            while ((line = br.readLine()) != null) {
                var result = cipher.doFinal(line.getBytes(StandardCharsets.UTF_8));
                out.println(Base64.getEncoder().encodeToString(result));
            }
            out.println("FIN_PUT");
        }
        String reponse = in.readLine();
        System.out.println("Serveur : " + reponse);
    }

    /**
     * Asks the server to send the file then decrypts it
     * @param filename the file to get from the server
     * @throws Exception if the connection failed
     */
    public File get(String filename) throws Exception {
        var cipher = Cipher.getInstance("AES");
        cipher.init(Cipher.DECRYPT_MODE, key);
        out.println("GET:" + filename);
        String firstLine = in.readLine();
        if (firstLine == null || "ERREUR".equals(firstLine)) {
            System.out.println("Serveur : " + (firstLine == null ? "ERREUR" : firstLine));
            return null;
        }
        File fichierLocal = new File(filename);
        System.out.println("--- Contenu de " + filename + " ---");
        try (var fw = new FileWriter(fichierLocal)) {
            String line = firstLine;
            while (line != null && !"FIN_GET".equals(line)) {
                var result = cipher.doFinal(Base64.getDecoder().decode(line));
                String texteClair = new String(result, StandardCharsets.UTF_8);
                System.out.println(texteClair);
                fw.write(texteClair + System.lineSeparator());
                line = in.readLine();
            }
        }
        System.out.println("--------------------------------");
        System.out.println("Fichier récupéré et déchiffré : " + filename);
        return fichierLocal;
    }

    /**
     * Asks the server to send a list of all the names of the files stored on the server
     * @throws Exception if the connection failed
     */
    public List<String> list() throws Exception {
        ArrayList<String> fichier = new ArrayList<>();
        out.println("LIST:");
        String line;
        while ((line = in.readLine()) != null && !"FIN".equals(line)) {
            System.out.println(line);
            fichier.add(line);
        }
        return fichier;
    }

    /**
     * Removes a file from the server
     * @param filename The file to be deleted
     * @throws Exception if the connection failed
     */
    public void delete(String filename) throws Exception {
        out.println("DELETE:" + filename);
        String reponse = in.readLine();
        System.out.println("Serveur : " + reponse);
    }

    /**
     * Ends the connection with the server
     */
    private void close() {
        try {
            if (in != null) in.close();
            if (out != null) out.close();
            if (server != null) server.close();
        } catch (IOException ignored) {}
    }

    private boolean estFort(String mdp) {
        if (mdp == null || mdp.length() < 12) {
            return false;
        }
        int spec = 0;
        int min = 0;
        int maj = 0;
        int chiffre = 0;

        for (int i = 0; i < mdp.length(); i++) {
            char c = mdp.charAt(i);
            if (Character.isDigit(c)) {
                chiffre++;
            } else {
                if (!Character.isLetterOrDigit(c)) {
                    spec++;
                } else {
                    if (Character.isUpperCase(c)) {
                        maj++;
                    } else if (Character.isLowerCase(c)) {
                        min++;
                    }
                }
            }
        }
        return chiffre >= 1 && maj >= 1 && min >= 1 && spec >= 1;
    }

    public static void main(String[] args) throws Exception {
        Scanner scanner = new Scanner(System.in);

        System.out.print("Action (CONNEXION / INSCRIPTION) : ");
        String action = scanner.nextLine().trim().toUpperCase();

        System.out.print("Nom d'utilisateur : ");
        String pseudo = scanner.nextLine().trim();

        System.out.print("Mot de passe : ");
        String mdp = scanner.nextLine();

        ClientTCP client;

        if ("INSCRIPTION".equals(action)) {
            client = new ClientTCP(pseudo, mdp);
            System.out.println("Serveur : " + client.inscription());
            return;
        } else if ("CONNEXION".equals(action)) {
            System.out.print("Clé AES (Base64) : ");
            String cle = scanner.nextLine().trim();

            client = new ClientTCP(pseudo, mdp, cle);
            client.connect();

            String statut = client.in.readLine();
            System.out.println("Serveur : " + statut);

            if (!"AUTH_OK".equals(statut)) {
                client.close();
                return;
            }
        } else {
            System.out.println("Action inconnue.");
            return;
        }

        try {
            while (true) {
                System.out.print(
                        "Commande (LIST, PUT <chemin>, GET <fichier>, DELETE <fichier>, EXIT) : "
                );

                String ligne = scanner.nextLine().trim();

                if (ligne.isEmpty()) {
                    continue;
                }

                String[] parts = ligne.split(":");
                String cmd = parts[0].toUpperCase();

                if ("EXIT".equals(cmd) || "QUIT".equals(cmd)) {
                    break;
                }

                switch (cmd) {
                    case "LIST" -> client.list();
                    case "PUT" -> {
                        if (parts.length < 2 || parts[1].isBlank()) {
                            System.out.println("Usage : PUT <chemin_fichier>");
                        } else {
                            client.put(parts[1].trim());
                        }
                    }
                    case "GET" -> {
                        if (parts.length < 2 || parts[1].isBlank()) {
                            System.out.println("Usage : GET <nom_fichier>");
                        } else {
                            client.get(parts[1].trim());
                        }
                    }
                    case "DELETE" -> {
                        if (parts.length < 2 || parts[1].isBlank()) {
                            System.out.println("Usage : DELETE <nom_fichier>");
                        } else {
                            client.delete(parts[1].trim());
                        }
                    }
                    default -> System.out.println("Commande inconnue : " + cmd);
                }
            }
        } finally {
            client.close();
        }
    }
}