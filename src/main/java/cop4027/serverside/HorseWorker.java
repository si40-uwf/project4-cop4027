package cop4027.serverside;

import java.util.Random;

public class HorseWorker extends Thread {
	
	private int client;
	private int counter;
	private Random rand;
	private StopFlag flag;
	private long endTime;
	
	public HorseWorker(StopFlag flag) {
		endTime = -1;
		client = -1;
		counter = 0;
		rand = new Random();
		this.flag = flag;
	}
	
	public void setClientNumber(int client) {
		this.client = client;
	}
	
	@Override
	public void run() {
		while(!flag.shouldStop()) {
			while (counter <= 100) {
				counter += rand.nextInt(1, 4);
				
				try {
					Thread.sleep(150);
				} catch (InterruptedException e) {
					e.printStackTrace();
				}
			}
			endTime = System.currentTimeMillis();
			flag.requestStop();
		}
	}
	
	public int getCounter() { return counter; }
	public int getClient() { return client; }
	public long getEndTime() {return endTime; }
}
