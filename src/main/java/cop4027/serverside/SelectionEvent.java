package cop4027.serverside;

import java.util.concurrent.atomic.*;
import java.util.Arrays;

/**
 * Selection Event is initialized
 * 
 * countDown() makes counter tick down
 * while counter is ticking, players can select horses
 * 
 * setClientHorse(int, int) checks if a horse is selected, then selects it for client
 * 
 * startRace() prematurely puts counter to 0
 * 
 * getClient(int) retrieves client for the horse
 */

public class SelectionEvent {
	private int counter;
	private final AtomicInteger[] horses;
	private boolean allowSelection;
	
	public SelectionEvent() {
		allowSelection = true;
		counter = 5;
		horses = new AtomicInteger[6];
		Arrays.setAll(horses, i -> new AtomicInteger(-1));
	}
	
	public void setClientHorse(int clientNumber, int horseNumber) {
		if (!allowSelection) { return; }
		if(horses[horseNumber].compareAndSet(-1, clientNumber)) {
			//check to see if client already is in other spaces
			for (int i = 0; i < 6; i++) {
				if (i == horseNumber) {
					continue;
				}
				if (horses[i].get() == clientNumber) {
					horses[i].set(-1);
				}
			}
		}	
	}
	
	public void countDown() {
		while (counter > 0) {
			try {
				Thread.sleep(1000);
				counter--;
				System.out.println(counter);
			} catch (InterruptedException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
		}
		allowSelection = false;
	}
	
	public void startRace() {
		counter = 0;
	}
	
	public int getClient(int horseNumber) { 
		return horses[horseNumber].get(); 
	}
	
}
