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
		private int roundId;
		private int revision;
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
		

		public synchronized void setClientHorse(int clientNumber, int horseNumber) {
		    if (currentPhase != Phase.WAITING) {
		        return;
		    }
		
		    if (horseNumber < 0 || horseNumber >= 6) {
		        return;
		    }
		
		    // Check whether another player owns the requested horse.
		    int currentOwner = horses[horseNumber].get();
		
		    if (currentOwner != -1 && currentOwner != clientNumber) {
		        for (Client client : clients) {
		            if (client.getID() == clientNumber) {
		                client.outbox.add("SELECTION_REJECTED");
		            }
		        }
		        return;
		    }
		
		    // Release this player's previous horse.
		    for (int i = 0; i < 6; i++) {
		        if (i != horseNumber && horses[i].get() == clientNumber) {
		            horses[i].set(-1);
		            race.setClient(-1, i);
		        }
		    }
		
		    // Assign the requested horse.
		    horses[horseNumber].set(clientNumber);
		    race.setClient(clientNumber, horseNumber);
		
		    // Confirm selection.
		    for (Client client : clients) {
		        if (client.getID() == clientNumber) {
		            client.outbox.add("HORSE_SELECTED " + (horseNumber + 1));
		        }
		    }
		
		    // Broadcast updated ownership.
		    String snapshot = state();
		    for (Client client : clients) {
		        client.outbox.add(snapshot);
		    }
		}

		
		public int getClientOfHorse(int horseNumber) { 
			return horses[horseNumber].get(); 
		}
		

		public synchronized void deselectHorse(int clientNumber) {
		    if (currentPhase != Phase.WAITING) {
		        return;
		    }
		
		    for (int i = 0; i < 6; i++) {
		        if (horses[i].get() == clientNumber) {
		            horses[i].set(-1);
		            race.setClient(-1, i);
		        }
		    }
		
		    for (Client client : clients) {
		        if (client.getID() == clientNumber) {
		            client.outbox.add("HORSE_SELECTED -1");
		        }
		    }
		
		    String snapshot = state();
		    for (Client client : clients) {
		        client.outbox.add(snapshot);
		    }
		}

		

		public void countDown() throws InterruptedException {
			while (counter.value() > 0 && clientCount.value() > 0) {
		        Thread.sleep(1000);
		        counter.decrement();
		
		        System.out.println(counter);
		
		        String snapshot = state();
		        for (Client client : clients) {
		            client.outbox.add(snapshot);
		        }
		    }
		
			if (clientCount.value() > 0 && currentPhase == Phase.WAITING) {
			    beginRace();
			}
		}

		

		public synchronized void beginRace() {
		    if (currentPhase != Phase.WAITING) {
		        return;
		    }
		
		    counter.setValue(0);
		    currentPhase = Phase.RUNNING;
		
		    String snapshot = state();
		    for (Client client : clients) {
		        client.outbox.add(snapshot);
		    }
		
		    race.start();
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
		    beginRace();
		}
		
		synchronized boolean isCurrentRound(int requestedRoundId) {
		    return requestedRoundId == roundId;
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
			for (Client client : clients) {
                client.outbox.add(snapshot); // Enqueue here; write to sockets elsewhere.
            }
		}
		
		public void requestNewRace() throws InterruptedException {
		    if (currentPhase != Phase.FINISHED) {
		        return;
		    }

		    synchronized (this) {
		    	if (currentPhase != Phase.FINISHED) {
		    	    return;
		    	}

		    	roundId++;
		    	revision = 0;
		        currentPhase = Phase.WAITING;

		        // Release all horses.
		        for (int i = 0; i < 6; i++) {
		            horses[i].set(-1);
		        }

		        // Reset previous results.
		        winningHorse = -1;
		        winningClient = -1;
		        elapsedTime = -1;

		        // Clear every client's selection.
		        for (Client client : clients) {
		            client.outbox.add("HORSE_SELECTED -1");
		        }
		    }
		    
		    String snapshot = state();
		    for (Client client : clients) {
		        client.outbox.add(snapshot);
		    }

		    runLoop();
		}
		
		/* END FINISHED PHASE */
		
		public void runLoop() throws InterruptedException {
			initializeRaceEvent();
			
			// WAITING
			counter.setValue(20);
			countDown();
			
			if (currentPhase != Phase.RUNNING) {
			    return;
			}
			
			// RUNNING
			while (race.getWinningHorse() == -1) {
				String snapshot = state();
				for (Client client : clients) {
	                client.outbox.add(snapshot); // Enqueue here; write to sockets elsewhere.
				}
				Thread.sleep(250);
				
			}
			// FINISHED
			updateResults();
			endRace();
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
		
		    // Release the disconnected client's horses.
		    if (currentPhase == Phase.WAITING) {
		        for (int i = 0; i < 6; i++) {
		            if (horses[i].get() == client.getID()) {
		                horses[i].set(-1);
		                race.setClient(-1, i);
		            }
		        }
		    }
		
		    // Broadcast updated ownership to remaining clients.
		    String snapshot = state();
		    for (Client remainingClient : clients) {
		        remainingClient.outbox.add(snapshot);
		    }
		}

        
        //TODO:
		private synchronized String state() {
		    StringBuilder snapshot = new StringBuilder();

		    snapshot.append("SNAPSHOT_BEGIN ")
		            .append(roundId)
		            .append(" ")
		            .append(++revision)
		            .append("\n");

		    snapshot.append("COUNTDOWN ")
		            .append(counter.value())
		            .append("\n");

		    snapshot.append("PHASE ")
		            .append(currentPhase.toString())
		            .append("\n");
		    
		    if (currentPhase == Phase.FINISHED) {
		        snapshot.append("RACE_FINISHED ")
		                .append(winningHorse)
		                .append("\n");

		        snapshot.append("ELAPSED_TIME ")
		                .append(elapsedTime)
		                .append("\n");
		    }

		    snapshot.append(race.getPositions());

		    for (int i = 0; i < 6; i++) {
		        int owner = getClientOfHorse(i);

		        snapshot.append("HORSE_OWNER ")
		                .append(i + 1)
		                .append(" ");

		        if (owner == -1) {
		            snapshot.append("Available\n");
		        } else {
		            snapshot.append(owner).append("\n");
		        }
		    }

		    snapshot.append("SNAPSHOT_END\n");

		    return snapshot.toString();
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
	        	    if (parts.length != 4) {
	        	        outbox.add("ERROR: Invalid SELECT_HORSE command");
	        	        break;
	        	    }
	
	        	    int requestedRoundId = Integer.parseInt(parts[1]);
	
	        	    if (!room.isCurrentRound(requestedRoundId)) {
	        	        outbox.add("ERROR: STALE_ROUND");
	        	        break;
	        	    }
	
	        	    int clientNum = Integer.parseInt(parts[2]);
	        	    int horseNum = Integer.parseInt(parts[3]) - 1;
	        	    room.setClientHorse(clientNum, horseNum);
	        	    break;
	        	case "WATCH_ONLY":
	        	    if (parts.length != 3) {
	        	        outbox.add("ERROR: Invalid WATCH_ONLY command");
	        	        break;
	        	    }

	        	    int watchRoundId = Integer.parseInt(parts[1]);

	        	    if (!room.isCurrentRound(watchRoundId)) {
	        	        outbox.add("ERROR: STALE_ROUND");
	        	        break;
	        	    }

	        	    int watcherID = Integer.parseInt(parts[2]);
	        	    room.deselectHorse(watcherID);
	        	    break;
	        	    
	        	case "START_RACE":
	        	    if (parts.length != 2) {
	        	        outbox.add("ERROR: Invalid START_RACE command");
	        	        break;
	        	    }

	        	    int startRoundId = Integer.parseInt(parts[1]);

	        	    if (!room.isCurrentRound(startRoundId)) {
	        	        outbox.add("ERROR: STALE_ROUND");
	        	        break;
	        	    }

	        	    room.startRace();
	        	    break;

	        	case "NEW_RACE":
	        	    if (parts.length != 2) {
	        	        outbox.add("ERROR: Invalid NEW_RACE command");
	        	        break;
	        	    }

	        	    int newRaceRoundId = Integer.parseInt(parts[1]);

	        	    if (!room.isCurrentRound(newRaceRoundId)) {
	        	        outbox.add("ERROR: STALE_ROUND");
	        	        break;
	        	    }

	        	    Thread newRaceThread = new Thread(() -> {
	        	        try {
	        	            room.requestNewRace();
	        	        } catch (InterruptedException e) {
	        	            Thread.currentThread().interrupt();
	        	        }
	        	    });

	        	    newRaceThread.setDaemon(true);
	        	    newRaceThread.start();
	        	    break;

				case "QUIT":
				    return;

				case "CONNECT":
				    if (room.clientCount.value() == 1) {
				        Thread raceThread = new Thread(() -> {
				            try {
				                room.runLoop();
				            } catch (InterruptedException e) {
				                Thread.currentThread().interrupt();
				            }
				        });

				        raceThread.setDaemon(true);
				        raceThread.start();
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
