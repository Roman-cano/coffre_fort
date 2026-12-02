import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.io.FileReader;
import java.io.FileWriter;
import java.net.Socket;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.NoSuchAlgorithmException;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.Signature;

import java.security.spec.X509EncodedKeySpec;

import java.util.Arrays;
import java.util.Base64;
import java.util.Base64.Decoder;
import java.util.Base64.Encoder;

/**
 * This class handles all server interactions to store encrypted files in a distant safe
 */
public final class ClientTCP {
	/**
	 * A key generator for the encryption
	 */
    private final KeyGenerator kg;
    
    /**
     * The key from the generator
     */
    private final SecretKey key;
    
    /**
     * The RSA key used for authentication
     */
    private final KeyFactory factory;
    private final Decoder decoder;
    private final Encoder encoder;

    // État de la connexion
    private Socket server;
    private PrintWriter out;
    private BufferedReader in;

    /**
     * @throws NoSuchAlgorithmException The class encrypts all the data before sending it, but the cipher creation can fail sometimes
     */
    public ClientTCP() throws NoSuchAlgorithmException {
        kg = KeyGenerator.getInstance("AES");
        key = kg.generateKey();
        factory = KeyFactory.getInstance("RSA");
        decoder = Base64.getDecoder();
        encoder = Base64.getEncoder();
    }

    /**
     * Établit la connexion au serveur et authentifie le serveur
     * via un échange de défi/signature RSA.
     */
    public void connect() throws Exception {
        // Recherche du serveur
        server = new Socket("localhost", 4444);
        out = new PrintWriter(server.getOutputStream(), true, StandardCharsets.UTF_8);
        in = new BufferedReader(new InputStreamReader(server.getInputStream(), StandardCharsets.UTF_8));

        // Récupération de la clé publique du serveur
        var clePubliqueBase64 = in.readLine();
        var clePubliqueDecodee = decoder.decode(clePubliqueBase64);

        // Récupération de la clé publique enregistrée
        var clePubliqueConnueDecodee = decoder.decode(
            new String(Files.readAllBytes(Paths.get("serveur_publique.key")), StandardCharsets.UTF_8)
        );

        // Comparaison
        if (!Arrays.equals(clePubliqueDecodee, clePubliqueConnueDecodee)) {
            System.out.println("Attention : la clé publique du serveur est inconnue !");
            close();
            throw new SecurityException("Clé publique du serveur inconnue");
        }

        PublicKey clePublique = factory.generatePublic(new X509EncodedKeySpec(clePubliqueDecodee));

        // Envoi d'un défi au serveur
        var defi = new byte[32];
        var random = new SecureRandom();
        random.nextBytes(defi);
        out.println(encoder.encodeToString(defi));

        // Réception de la signature
        var signatureRecue = in.readLine();
        var signatureDecodee = decoder.decode(signatureRecue);

        // Vérification de la signature
        var verifier = Signature.getInstance("SHA256withRSA");
        verifier.initVerify(clePublique);
        verifier.update(defi);
        if (!verifier.verify(signatureDecodee)) {
            close();
            throw new SecurityException("Authentification échouée !");
        }

        System.out.println("Serveur authentifié !");
    }

    /**
     * Envoie un fichier chiffré en AES au serveur déjà connecté.
     */
    public void put(String filepath) throws Exception {
        connect();
        try {
            var cipher = Cipher.getInstance("AES");
            cipher.init(Cipher.ENCRYPT_MODE, key);

            try (var br = new BufferedReader(new FileReader(filepath))) {
                String line;
                out.println("PUT:");
                while ((line = br.readLine()) != null) {
                    var result = cipher.doFinal(line.getBytes(StandardCharsets.UTF_8));
                    var messageChiffre = encoder.encodeToString(result);
                    out.println(messageChiffre);
                }
            }
            String reponse = in.readLine();
            System.out.println("Serveur : " + reponse);
        } finally {
            close();
        }
    }

    /**
     * Asks the server to send the file then decrypts it
     * @param filename the file to get from the server
     * @throws Exception if the connection failed
     */
    public void get (String filename) throws Exception {
    	connect();
    	try {
            var cipher = Cipher.getInstance("AES");
            cipher.init(Cipher.DECRYPT_MODE, key);

            out.println("GET:"+filename);
            try (var fw = new FileWriter(filename)){
                String line;
                while ((line = in.readLine()) != null) {
                	var message = decoder.decode(line.getBytes(StandardCharsets.UTF_8));
                	var result = cipher.doFinal(message);
                    fw.write(new String(result));
                }
            String reponse = in.readLine();
            System.out.println("Serveur : " + reponse);
            }
        } finally {
            close();
        }
    }

    public void list() throws Exception {
    	connect();
    	try {
            out.println("LIST:");
            String line;
            while ((line = in.readLine()) != null) {
            	var titre = decoder.decode(line.getBytes(StandardCharsets.UTF_8));
            	System.out.println(new String(titre));
            }
            String reponse = in.readLine();
            System.out.println("Serveur : " + reponse);
        } finally {
            close();
        }
    }

    public void delete (String filename) throws Exception {
    	connect();
    	try {
            out.println("DELETE:"+filename);
            String reponse = in.readLine();
            System.out.println("Serveur : " + reponse);
        } finally {
            close();
        }
    }
    
    private void close() {
        try {
            if (in != null) in.close();
            if (out != null) out.close();
            if (server != null) server.close();
        } catch (IOException ignored) {}
    }
}