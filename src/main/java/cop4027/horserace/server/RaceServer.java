package cop4027.horserace.server;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

import cop4027.horserace.protocol.Protocol;

public final class RaceServer implements AutoCloseable{
	private final RaceEngine engine;
	private final ServerSocket listener = new ServerSocket();
	private final Set<ClientSession> sessions = ConcurrentHashMap.newKeySet();
	private final AtomicBoolean closed = new AtomicBoolean();
	private Thread acceptThread;
	
	public RaceServer(int port, RaceEngine.Settings settings) throws IOException {
		this("127.0.0.1", port, settings);
	}

	public RaceServer(String bindAddress, int port, RaceEngine.Settings settings) throws IOException {
		listener.bind(new InetSocketAddress(InetAddress.getByName(bindAddress), port));
		engine = new RaceEngine(settings);
	}
	
	public void start() {
		
	}
}
