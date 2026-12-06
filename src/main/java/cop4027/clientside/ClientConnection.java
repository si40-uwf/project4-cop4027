package cop4027.clientside;

import java.net.Socket; 
import java.io.PrintWriter;
import java.io.IOException;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.function.Consumer;
import java.nio.charset.StandardCharsets;

public class ClientConnection {
	private Socket socket;
	private BufferedReader input;
	private PrintWriter output;
	private volatile boolean connected = false;
	
	public boolean connect(String host, int port) {
		try {
			socket = new Socket(host, port);
			
			input = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
			output = new PrintWriter(new java.io.OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
			
			connected = true;
			return connected;
		} catch (IOException e) {
			System.out.println("Connection failed: " + e.getMessage());
			connected = false;
			return connected;
		}
	}
	
	public synchronized void sendMessage(String message) {
		if (connected && output != null) {
			output.println(message);
			
			if (output.checkError()) {
				System.out.println("Error sending message.");
				connected = false;
			}
		}
	}
	
	public String receiveMessage() {
		try {
			if (connected && input != null) {
				String message = input.readLine();
				
				if (message == null) {
					connected = false;
				}
				return message;
			}
		} catch (IOException e) {
			System.out.println("Error receiving message: " + e.getMessage());
			connected = false;
		}
		return null;
	}
	
	public void startListening(Consumer<String> messageHandler, Runnable disconnectHandler) {
		Thread listenerThread = new Thread(() -> { 
			String message;
			try {
				while (connected && (message = receiveMessage()) != null) {
					messageHandler.accept(message);
				}
			} finally {
				connected = false;
				disconnectHandler.run();
			}
		});
		
		listenerThread.setDaemon(true);
		listenerThread.start();
	}
	
	public void disconnect() {
		connected = false;
		
		try {
			if (socket != null && !socket.isClosed()) {
				socket.close();
			}
			
			System.out.println("Disconnected from server.");
		} catch (IOException e) {
			System.out.println("Error disconnecting: " + e.getMessage());
		}
	}
	
	public boolean isConnected() {
		return connected;
	}
}
