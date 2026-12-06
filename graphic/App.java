package graphic;

import java.awt.Container;

import javax.swing.JFrame;

import model.ClientTCP;

public class App extends JFrame{

	private Container cp;
	private ClientTCP user;
	
	public App() {
		super("Coffre-fort numérique");
		cp = getContentPane();
		authenticate();
		setDefaultCloseOperation(DISPOSE_ON_CLOSE);
		setLocationRelativeTo(null);
		setSize(800,600);
		setVisible(true);
	}

	private void authenticate() {
		
	}

	private void setupGUI() {
		
	}
}
