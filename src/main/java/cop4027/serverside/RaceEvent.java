package cop4027.serverside;

/**
 * RaceEvent has 6 horses
 * setClient(int, int) clients can be set for each horse
 * 
 * start() begins the race
 * -> an Atomic StopFlag is shared by all workers
 * 
 * after the race is over, run:
 * getWinningHorse()
 * getWinningClient()
 * getElapsedTime()
 */

public class RaceEvent {
	
	private HorseWorker[] horses = new HorseWorker[6];
	private StopFlag flag;
	private long startTime;
	
	public RaceEvent(){
		startTime = System.currentTimeMillis();
		flag = new StopFlag();
		for (int i = 0; i < 6; i++) {
			horses[i] = new HorseWorker(flag);
		}
	}
	
	public void setClient(int clientNumber, int horseNumber) {
		horses[horseNumber].setClientNumber(clientNumber);
	}
	
	public synchronized void start() {
		for (int i = 0; i < 6; i++) {
			horses[i].start();
		}
		notifyAll();
//		while (getWinningHorse() == -1) {
//			for (int i = 0; i < 6; i++) {
//				System.out.println("Horse #" + (i + 1) + "is at" + horses[i].getCounter());
//			}
//			try {
//				Thread.sleep(1000);
//			} catch (InterruptedException e) {
//				// TODO Auto-generated catch block
//				e.printStackTrace();
//			}
//		}
	}
	
	public int getWinningHorse() {
		long elapsed = 0;
		for (int i = 0; i < 6; i++) {
			elapsed = horses[i].getEndTime() - startTime;
			if (elapsed > 0) { return i + 1; }
		}
		return -1;
	}
	
	//-2 = no horse, -1 = unselected horse
	public int getWinningClient() {
		int result = getWinningHorse();
		if (result == -1) {
			return -2;
		}
		else {
			return horses[result - 1].getClient();
		}
	}
	
	public long getElapsedTime() {
		int result = getWinningHorse();
		if( result == -1) {
			return 0;
		} else 
			return horses[result - 1].getEndTime() - startTime;
	}
	
	public String getPositions() {
		String output = "";
		
		for (int i = 0; i < 6; i++) {
			output += "HORSE_POSITION " + (i + 1) + " " + horses[i].getCounter();
			output += "\n";
		}
		
		return output;
	}
}


	

