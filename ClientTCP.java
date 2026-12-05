import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.KeyGenerator;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.io.FileReader;
import java.io.FileWriter;
import java.net.Socket;

import java.nio.charset.StandardCharsets;

import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;

import java.util.Scanner;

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
     * The AES encryption and decryption instance
     */
    private final Cipher cipher;

    // État de la connexion
    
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
     * The client's password (ciphered)
     */
    private String cipheredPassword;

    /**
     * @throws NoSuchAlgorithmException The class encrypts all the data before sending it, but the cipher creation can fail sometimes
     * @throws NoSuchPaddingException when creating an encrypted password
     * @throws InvalidKeyException during the password encryption
     * @throws BadPaddingException during the password encryption
     * @throws IllegalBlockSizeException during the password encryption
     */
    public ClientTCP(String name) throws NoSuchAlgorithmException, NoSuchPaddingException, InvalidKeyException, IllegalBlockSizeException, BadPaddingException {
        kg = KeyGenerator.getInstance("AES");
        key = kg.generateKey();
        cipher = Cipher.getInstance("AES");
        username = name;
        cipher.init(Cipher.ENCRYPT_MODE, key);
        String password;
        try (var scan = new Scanner(System.in)) {
			do {
				System.out.println("Veuillez indiquer un mot de passe fort : \n"
						+ "- Au moins 12 caractères"
						+ "- Au moins 1 majuscule"
						+ "- Au moins 1 minuscule"
						+ "- Au moins 1 caractère spécial");
				password = scan.nextLine();
				} while (!estFort(password));
		}
        cipheredPassword = new String(cipher.doFinal(password.getBytes()));
    }

    /**
     * Établit la connexion au serveur via un couple username/password
     */
    public void connect() throws Exception {
        // Recherche du serveur
        server = new Socket("localhost", 4444);
        out = new PrintWriter(server.getOutputStream(), true, StandardCharsets.UTF_8);
        in = new BufferedReader(new InputStreamReader(server.getInputStream(), StandardCharsets.UTF_8));
        out.println(username);
        out.println(cipheredPassword);
    }

    /**
     * Sends a file to the connected server
     * @param filepath The path leading to the file to send
     * @throws Exception if the connection to the server failed
     */
    public void put(String filepath) throws Exception {
        connect();
        try {
            var cipher = Cipher.getInstance("AES");
            cipher.init(Cipher.ENCRYPT_MODE, key);

            try (var br = new BufferedReader(new FileReader(filepath))) {
                String line;
                var splitPath = filepath.split("/");
                out.println("PUT:"+splitPath[splitPath.length-1]);
                while ((line = br.readLine()) != null) {
                    var result = cipher.doFinal(line.getBytes(StandardCharsets.UTF_8));
                    out.println(new String(result));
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
                	var result = cipher.doFinal(line.getBytes());
                    fw.write(new String(result));
                }
            String reponse = in.readLine();
            System.out.println("Serveur : " + reponse);
            }
        } finally {
            close();
        }
    }

    /**
     * Asks the server to send a list of all the names of the files stored on the server
     * @throws Exception if the connection failed
     */
    public void list() throws Exception {
    	connect();
    	try {
            out.println("LIST:");
            String line;
            while ((line = in.readLine()) != null) {
            	System.out.println(new String(line));
            }
            String reponse = in.readLine();
            System.out.println("Serveur : " + reponse);
        } finally {
            close();
        }
    }

    /**
     * Removes a file from the server
     * @param filename The file to be deleted
     * @throws Exception if the connection failed
     */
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
}