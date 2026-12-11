package graphic;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;

import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

import model.ClientTCP;

public class App extends JFrame {

    private JTabbedPane contentPanel;
    private ClientTCP user;
    private JButton login, signup, put, get, list, delete;
    private JPanel loginPage, safePage;
    private JTextField idField, pwField, keyField;
    private JLabel idLabel, pwLabel, keyLabel;
    private JTextArea fileArea; // <-- nouveau : zone d'affichage des fichiers

    public App() {
        super("Coffre-fort numérique");
        user = null;
        contentPanel = new JTabbedPane();
        getContentPane().add(contentPanel);

        // --- Onglet de connexion (inchangé) ---
        loginPage = new JPanel(new GridLayout(0, 2, 0, 0));
        contentPanel.addTab("Connexion", loginPage);

        loginPage.add(Box.createVerticalGlue());
        loginPage.add(Box.createVerticalGlue());

        idLabel = new JLabel("Identifiant");
        idLabel.setHorizontalAlignment(SwingConstants.CENTER);
        loginPage.add(idLabel);
        idField = new JTextField();
        loginPage.add(idField);

        loginPage.add(Box.createVerticalGlue());
        loginPage.add(Box.createVerticalGlue());

        pwLabel = new JLabel("Mot de passe");
        pwLabel.setHorizontalAlignment(SwingConstants.CENTER);
        loginPage.add(pwLabel);
        pwField = new JTextField();
        loginPage.add(pwField);

        loginPage.add(Box.createVerticalGlue());
        loginPage.add(Box.createVerticalGlue());

        keyLabel = new JLabel("Clé de chiffrement (à laisser vide lors d'une inscription)");
        keyLabel.setHorizontalAlignment(SwingConstants.CENTER);
        loginPage.add(keyLabel);
        keyField = new JTextField();
        loginPage.add(keyField);

        loginPage.add(Box.createVerticalGlue());
        loginPage.add(Box.createVerticalGlue());

        login = new JButton("Se connecter");
        login.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                var username = idField.getText();
                if (username == null) return;
                var pw = pwField.getText();
                if (pw == null) return;
                var key = keyField.getText();
                if (key == null) return;
                try {
                    user = new ClientTCP(username, pw, key);
                    if (user.connect()) {
                        showSafePage();
                    } else {
                        JOptionPane.showMessageDialog(null, "L'un des champs renseignés est incorrect.");
                        refresh();
                    }
                } catch (Exception e2) {
                    JOptionPane.showMessageDialog(null, "Nous sommes désolés mais une erreur est survenue, veuillez réessayer.");
                    refresh();
                }
            }
        });

        signup = new JButton("S'inscrire");
        signup.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                var username = idField.getText();
                if (username == null) return;
                var pw = pwField.getText();
                if (pw == null) return;
                try {
                    user = new ClientTCP(username, pw, null);
                    if (user.inscription()) {
                        if (user.connect()) {
                            showSafePage();
                        } else {
                            JOptionPane.showMessageDialog(null, "Inscription réussie, mais connexion impossible.");
                            refresh();
                        }
                    } else {
                        JOptionPane.showMessageDialog(null, "L'inscription a échoué.");
                        refresh();
                    }
                } catch (Exception e2) {
                    JOptionPane.showMessageDialog(null, "Erreur : " + e2.getMessage());
                    refresh();
                }
            }
        });

        loginPage.add(login);
        loginPage.add(signup);

        // --- Onglet du coffre-fort (restructuré) ---
        safePage = new JPanel(new BorderLayout());

        // En-tête : titre + boutons d'action regroupés au NORTH
        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.add(new JLabel("Bienvenue dans votre coffre-fort numérique !"), BorderLayout.NORTH);

        JPanel actionPanel = new JPanel(new FlowLayout());

        put = new JButton("Stocker un fichier");
        put.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                FileBrowserDialog browser = new FileBrowserDialog(App.this);
                String filepath = browser.showAndSelect();
                if (filepath == null) return;
                try {
                    user.put(filepath);
                    JOptionPane.showMessageDialog(App.this, "Fichier stocké avec succès :\n" + filepath);
                } catch (Exception e1) {
                    JOptionPane.showMessageDialog(App.this,
                        "Erreur : " + e1.getClass().getSimpleName() + "\n" + e1.getMessage());
                }
            }
        });

        get = new JButton("Récupérer un fichier");
        get.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                var filename = JOptionPane.showInputDialog("Veuillez entrer le nom du fichier recherché.");
                if (filename == null) return;
                try {
                    displayFile(user.get(filename), filename);
                } catch (Exception e1) {
                    JOptionPane.showMessageDialog(null, "Une erreur est survenue, veuillez réessayer.");
                }
            }
        });

        list = new JButton("Lister les fichiers");
        list.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                try {
                    ArrayList<String> files = user.list();
                    displayFileList(files);
                } catch (Exception e1) {
                    JOptionPane.showMessageDialog(App.this, "Une erreur est survenue, veuillez réessayer.");
                }
            }
        });

        delete = new JButton("Supprimer un fichier");
        delete.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                var filename = JOptionPane.showInputDialog("Veuillez entrer le nom du fichier à supprimer.");
                if (filename == null) return;
                try {
                    user.delete(filename);
                    displayFileList(null); // vide l'affichage après suppression
                } catch (Exception e1) {
                    JOptionPane.showMessageDialog(null, "Une erreur est survenue, veuillez réessayer.");
                }
            }
        });

        actionPanel.add(put);
        actionPanel.add(get);
        actionPanel.add(list);
        actionPanel.add(delete);
        topPanel.add(actionPanel, BorderLayout.SOUTH);

        safePage.add(topPanel, BorderLayout.NORTH);

        // Zone d'affichage des fichiers (lecture seule, défilable) au CENTER
        fileArea = new JTextArea();
        fileArea.setEditable(false);
        fileArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        fileArea.setLineWrap(true);
        fileArea.setWrapStyleWord(true);
        safePage.add(new JScrollPane(fileArea), BorderLayout.CENTER);

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);
        setSize(800, 600);
        setVisible(true);
    }

    /**
     * Displays a file's content in the fileArea
     * @param lines the lines of the file
     * @param filename the name of the file
     */
    private void displayFile(ArrayList<String> lines, String filename) {
        if (lines == null || lines.isEmpty()) {
            fileArea.setText("Aucun fichier dans votre coffre-fort.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append(filename).append("\n\n");
        for (var line : lines) {
            sb.append(line).append("\n");
        }
        fileArea.setText(sb.toString());
        fileArea.setCaretPosition(0); // remonte en haut
    }
    
    /**
     * Displays a list of files names
     * @param files the names of the files
     */
    private void displayFileList(ArrayList<String> files) {
        if (files == null || files.isEmpty()) {
            fileArea.setText("Aucun fichier dans votre coffre-fort.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Fichiers stockés (").append(files.size()).append(") :\n\n");
        for (String name : files) {
            sb.append("  • ").append(name).append("\n");
        }
        fileArea.setText(sb.toString());
        fileArea.setCaretPosition(0); // remonte en haut
    }

    /**
     * Shows the query page on the app
     */
    private void showSafePage() {
        contentPanel.addTab("Votre coffre-fort", safePage);
        contentPanel.setSelectedComponent(safePage);
    }

    
    /**
     * Disconnects the user and goes back to the login tab
     */
    private void refresh() {
        contentPanel.setSelectedComponent(loginPage);
        contentPanel.removeTabAt(1);
        idField.setText("");
        pwField.setText("");
        keyField.setText("");
    }

    public static void main(String[] args) {
        new App();
    }
}