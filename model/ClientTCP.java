package model;

import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.KeyGenerator;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

import java.awt.Toolkit;

import java.awt.datatransfer.StringSelection;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.*;

import java.nio.charset.StandardCharsets;

import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;

import java.util.ArrayList;
import java.util.Base64;
import java.util.Scanner;

/**
 * This class handles all server interactions to store encrypted files in a distant safe
 */
public final class ClientTCP {
	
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
    private SSLSocket server;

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
     * The client's password (ciphered)
     */
    private String cipheredPassword;

    /**
     * Sole constructor because there's no reason to have more
     * @param name The username of the client
     * @param password The password of the client
     * @param cle Can be null for a new client, must be given by the client otherwise
     * @throws NoSuchAlgorithmException
     * @throws NoSuchPaddingException
     * @throws InvalidKeyException
     * @throws IllegalBlockSizeException
     * @throws BadPaddingException
     */
    public ClientTCP(String name, String password, String cle)

            throws NoSuchAlgorithmException, NoSuchPaddingException,
            InvalidKeyException, IllegalBlockSizeException, BadPaddingException {
        if (cle != null) {
            byte[] keyBytes = Base64.getDecoder().decode(cle.trim());
            key = new javax.crypto.spec.SecretKeySpec(keyBytes, "AES");
        } else {
            KeyGenerator kg;
            kg = KeyGenerator.getInstance("AES");
            key = kg.generateKey();
        }
        username = name;
        cipher = Cipher.getInstance("AES");
        cipher.init(Cipher.ENCRYPT_MODE, key);
        cipheredPassword = Base64.getEncoder()
                .encodeToString(cipher.doFinal(password.getBytes(StandardCharsets.UTF_8)));
    }

    /**
     * Creates the TLS tunnel to secure the exchange threads with the server
     * @return A socket secured with TLS
     * @throws IOException
     */
    private SSLSocket creerSocketTLS() throws IOException {
        System.setProperty("javax.net.ssl.trustStore", "serveur.p12");
        System.setProperty("javax.net.ssl.trustStorePassword", "motdepasse123");
        SSLSocketFactory factory = (SSLSocketFactory) SSLSocketFactory.getDefault();
        SSLSocket socket = (SSLSocket) factory.createSocket("localhost", 4444);
        socket.setEnabledProtocols(new String[]{"TLSv1.3", "TLSv1.2"});
        socket.startHandshake();
        return socket;
    }

    /**
     * Creates a connection between the client and a server through username/password exchange
     * @return true if the connection was successful ,false otherwise
     * @throws Exception
     */
    public boolean connect() throws Exception {
        server = creerSocketTLS();
        out = new PrintWriter(server.getOutputStream(), true, StandardCharsets.UTF_8);
        in = new BufferedReader(new InputStreamReader(server.getInputStream(), StandardCharsets.UTF_8));
        cipher.init(Cipher.ENCRYPT_MODE, key);
        out.println("LOGIN:" + username + ":" + cipheredPassword);
        var answer = in.readLine();
        return answer.equalsIgnoreCase("AUTH_OK");
    }

    /**
     * Adds a new user to the server
     * @return True if the inscription was successful, false otherwise
     * @throws Exception
     */
    public boolean inscription() throws Exception {
        server = creerSocketTLS();
        out = new PrintWriter(
                server.getOutputStream(), true, StandardCharsets.UTF_8
        );
        in = new BufferedReader(
                new InputStreamReader(
                        server.getInputStream(), StandardCharsets.UTF_8
                )
        );
        String keyText = Base64.getEncoder().encodeToString(key.getEncoded());

        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        JTextField keyField = new JTextField(keyText);
        keyField.setEditable(false);
        keyField.selectAll();
        panel.add(keyField);

        JButton copyBtn = new JButton("Copier");
        copyBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                StringSelection selection = new StringSelection(keyText);
                Toolkit.getDefaultToolkit().getSystemClipboard().setContents(selection, null);
                copyBtn.setText("Copié !");
            }
        });
        panel.add(copyBtn);

        JOptionPane.showMessageDialog(null, panel, "Clé AES (Base64)", JOptionPane.INFORMATION_MESSAGE);
        out.println("INSCRIPTION:" + username + ":" + cipheredPassword);
        System.out.println(Base64.getEncoder().encodeToString(key.getEncoded()));
        String reponse = in.readLine();
        close();
        return reponse != null && reponse.equalsIgnoreCase("INSCRIPTION_OK");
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
     * @return The list of all the names
     * @throws Exception
     */
    public ArrayList<String> list() throws Exception {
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

    public String getUsername() {
		return username;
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
            client = new ClientTCP(pseudo, mdp,null);
            System.out.println("Serveur : " + client.inscription());
        } else if ("CONNEXION".equals(action)) {
            System.out.print("Clé AES (Base64) : ");
            String cle = scanner.nextLine().trim();

            client = new ClientTCP(pseudo, mdp, cle);
            client.connect();

            String statut = client.in.readLine();
            System.out.println("Serveur : " + statut);

            if (!"AUTH_OK".equals(statut)) {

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
