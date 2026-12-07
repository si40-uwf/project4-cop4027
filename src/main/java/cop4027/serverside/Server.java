package cop4027.serverside;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.*;

import java.util.Arrays;

public class Server {
	
	private static AtomicInteger ID_GENERATOR = new AtomicInteger(0);
	
	static final class ServerRoom{
		private enum Phase {WAITING, RUNNING, FINISHED};
		private Phase currentPhase;
		private final AtomicInteger[] horses;
		private SafeCounter counter;
		private SafeCounter clientCount;
		private RaceEvent race;	
		private int winningHorse;
		private long elapsedTime;
		private int winningClient;
		private final List<Client> clients = new ArrayList<>();
		
		public ServerRoom() throws InterruptedException {
			//set up horses
			horses = new AtomicInteger[6];
			Arrays.setAll(horses, i -> new AtomicInteger(-1));
			
			//initialize variables
			currentPhase = Phase.WAITING;
			winningHorse = -1;
			elapsedTime = -1;
			winningClient = -1;
			this.counter = new SafeCounter();
			clientCount = new SafeCounter();
			clientCount.setValue(0);
			initializeRaceEvent();
			
			String snapshot = state();
			for (Client client : clients) {
                client.outbox.add(snapshot); // Enqueue here; write to sockets elsewhere.
            }
		}
		
		/* SELECTION PHASE */
		
		/**
		 * countDown() makes counter tick down
		 * while counter is ticking, players can select horses
		 * 
		 * setClientHorse(int, int) checks if a horse is selected, then selects it for client
		 * getClientOfHorse(int) returns the client for a particular horse
		 * 
		 * startRace() prematurely puts counter to 0
		 * 
		 * getClient(int) retrieves client for the horse
		 */
		
		public void setClientHorse(int clientNumber, int horseNumber) {
			if (currentPhase != Phase.WAITING) { 
				return; //TODO: some signifier that change failed
				
			}
			
			String horseUpdate;
			
			if(horses[horseNumber].compareAndSet(-1, clientNumber)) {
				//check to see if client already is in other spaces
				for (int i = 0; i < 6; i++) {
					if (i == horseNumber) {
						continue;
					}
					if (horses[i].get() == clientNumber) {
						horses[i].set(-1);
						race.setClient(-1, i);
					}
					
				}
				race.setClient(clientNumber, horseNumber);
				horseUpdate = "HORSE_SELECTED " + (horseNumber + 1);
			} else {
				horseUpdate = "SELECTION_REJECTED";
			}
			
			for (Client client: clients) {
				if (client.getID() == clientNumber) {
					client.outbox.add(horseUpdate);
				}
			}
			
			String snapshot = state();
			for (Client client : clients) {
                client.outbox.add(snapshot); // Enqueue here; write to sockets elsewhere.
            }
		}
		
		public int getClientOfHorse(int horseNumber) { 
			return horses[horseNumber].get(); 
		}
		
		public void deselectHorse(int clientNumber, int horseNumber) {
			if(currentPhase != Phase.WAITING) {
				return;
			}
			for (int i = 0; i < 6; i++) {
				if (horses[i].get() == clientNumber) {
					horses[i].set(-1);
				}
			}
			String snapshot = state();
			for (Client client : clients) {
                client.outbox.add(snapshot); // Enqueue here; write to sockets elsewhere.
            }
		}
		
		public void countDown() throws InterruptedException {
			while (counter.value() > 0) {
				try {
					Thread.sleep(1000);
					counter.decrement();
					System.out.println(counter);
				} catch (InterruptedException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
			}
			currentPhase = Phase.RUNNING;
			
			//client snapshot?
		}
		
		public void zeroCountDown() {
			if (currentPhase != Phase.WAITING) { return; }
			counter.setValue(0);
			String snapshot = state();
			for (Client client : clients) {
                client.outbox.add(snapshot); // Enqueue here; write to sockets elsewhere.
            }
		}
		
		/* END SELECTION PHASE   */
		
		/*    RUNNING PHASE      */
		
		public void initializeRaceEvent() {
			race = new RaceEvent();
			for (int i = 0; i < 6; i++) {
				race.setClient(horses[i].get(), i);
			}
			String snapshot = state();
			for (Client client : clients) {
                client.outbox.add(snapshot); // Enqueue here; write to sockets elsewhere.
            }
		}
		
		public void startRace() {
			if (currentPhase != Phase.RUNNING) { return; }
			race.start();
			String snapshot = state();
			for (Client client : clients) {
                client.outbox.add(snapshot); // Enqueue here; write to sockets elsewhere.
            }
		}
		
		//TODO: while race running, send packets to clients
		
		public void endRace() {
			currentPhase = Phase.FINISHED;
			String snapshot = state();
			for (Client client : clients) {
                client.outbox.add(snapshot); // Enqueue here; write to sockets elsewhere.
            }
		}
		
		/* END RUNNING PHASE */
		
		/* FINISHED PHASE */
		
		public void updateResults() {
			winningHorse = race.getWinningHorse();
			winningClient = race.getWinningClient();
			elapsedTime = race.getElapsedTime();
			String snapshot = state();
			snapshot += "RACE_FINISHED " + winningHorse + "\n";
			snapshot += "ELAPSED_TIME " + elapsedTime + "\n";
			for (Client client : clients) {
                client.outbox.add(snapshot); // Enqueue here; write to sockets elsewhere.
            }
		}
		
		public void requestNewRace() throws InterruptedException {
			if (currentPhase != Phase.FINISHED) { return; }
			currentPhase = Phase.WAITING;
			String snapshot = state();
			for (Client client : clients) {
                client.outbox.add(snapshot); // Enqueue here; write to sockets elsewhere.
            }
			runLoop();
		}
		
		/* END FINISHED PHASE */
		
		public void runLoop() throws InterruptedException {
			initializeRaceEvent();
			
			// WAITING
			counter.setValue(20);
			countDown();
			
			// RUNNING
			startRace();
			while (race.getWinningHorse() == -1) {
				String snapshot = state();
				for (Client client : clients) {
	                client.outbox.add(snapshot); // Enqueue here; write to sockets elsewhere.
				}
				Thread.sleep(250);
				
			}
			//while race not finished, wait
			endRace();
			
			//FINISHED
			updateResults();
		}
		
		/* CLIENT CONNECTION */
		
		synchronized void join(Client client) {
            clients.add(client);
            clientCount.increment();
            String clientAssign = "CONNECTED " + client.getID();
            client.outbox.add(clientAssign);
            client.outbox.add(state()); // Initial snapshot precedes later updates.
        }

        synchronized void leave(Client client) {
            clients.remove(client);
            clientCount.decrement();
        }
        
        //TODO:
        private String state() {
        	String count = "COUNTDOWN " + counter.value() + "\n";
        	String phase = "PHASE " + currentPhase.toString() + "\n";
        	String positions = race.getPositions();
        	String owners = "";
        	
        	for (int i = 0; i < 6; i++) {
        		if (getClientOfHorse(i) != -1) {
        			owners += "HORSE_OWNER " + (i + 1) + " ";
        			owners += getClientOfHorse(i) + "\n";
        		}
        	}
        	
        	return count + phase + positions + owners;
        }
	}
	
	static final class Client {
        private final Socket socket;
        private final ServerRoom room;
        private final BlockingQueue<String> outbox = new LinkedBlockingQueue<>();
        private final int id;

        Client(Socket socket, ServerRoom room) {
        	this.id = ID_GENERATOR.incrementAndGet();
            this.socket = socket;
            this.room = room;
        }
        
        int getID() { return id; }

        void handle() throws InterruptedException {
            Thread sender = new Thread(this::sendUpdates, "counter-sender");
            try (socket;
                 var in = new BufferedReader(new InputStreamReader(socket.getInputStream(), UTF_8))) {
                room.join(this);
                sender.start();
                String command;
                while ((command = in.readLine()) != null) {
                	executeCommand(command);
                }
            } catch (IOException exception) {
                System.out.println("Client disconnected: " + exception.getMessage());
            } finally {
                room.leave(this);
                sender.interrupt();
            }
        }

        private void sendUpdates() {
            try {
                var out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), UTF_8));
                while (true) {
                    String message = outbox.take();
                    out.write(message + "\n");
                    out.flush();
                }
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            } catch (IOException exception) {
                System.out.println("Sender disconnected: " + exception.getMessage());
            } finally {
                // A failed write also releases a handler waiting in readLine().
                try { socket.close(); } catch (IOException ignored) { }
            }
        }
        
        private void executeCommand(String command) throws InterruptedException {
        	System.out.println(command);
        	String[] parts = command.split(" ");
        	System.out.println(parts);
        	
        	
        	switch(parts[0]) {
        		case "SELECT_HORSE":
        			int clientNum = Integer.parseInt(parts[1]);
        			int horseNum = Integer.parseInt(parts[2]) - 1;
        			room.setClientHorse(clientNum, horseNum);
        			break;
        		case "START_RACE":
        			room.startRace();
        			break;
        		case "NEW_RACE":
        			room.requestNewRace();
        			break;
        		case "QUIT":
        			return; 
        		case "CONNECT":
        			if (room.currentPhase.toString() == "WAITING" && room.clientCount.value() == 1) {
        				room.runLoop();
        			}
        			break;
        		default:
        			outbox.add("ERROR: " + command);        	
        	}
        }
	}

	public static void main(String[] args) throws IOException, InterruptedException{
		int port = args.length == 0 ? 55002 : Integer.parseInt(args[0]);
        ServerRoom room = new ServerRoom();
        try (ServerSocket server = new ServerSocket(port)) {
            System.out.println("Listening on " + server.getLocalSocketAddress());
            //System.out.println("Commands: ADD, RESET, QUIT. State: STATE revision value");
            while (true) {
                Socket socket = server.accept();
                Client client = new Client(socket, room);
                Thread handler = new Thread(() -> {
					try {
						client.handle();
					} catch (InterruptedException e) {
						// TODO Auto-generated catch block
						e.printStackTrace();
					}
				}, "counter-handler");
                handler.start();
            }
        } 
	}

}
