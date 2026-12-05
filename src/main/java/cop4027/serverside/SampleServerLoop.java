package cop4027.serverside;

public class SampleServerLoop {

	public static void main(String[] args) {
		// TODO Auto-generated method stub
		
		SelectionEvent selection;
		RaceEvent race;
		
		//selection event
		
		//Selection event is initialized
		selection = new SelectionEvent();
		selection.setClientHorse(25, 1);
		selection.countDown();
		
		//all players to make selections during countdown
		
		//race event
		race = new RaceEvent();
		for (int i = 0; i < 6; i++)
		{
			race.setClient(selection.getClient(i), i);
		}
		
		race.start();
		
		while (race.getWinningHorse() == -1) {
			try {
				Thread.sleep(100);
			} catch (InterruptedException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
		}
		
		System.out.println("winning horse num: " + race.getWinningHorse());
		System.out.println("winning client num: " + race.getWinningClient());
		System.out.println("elapsed time: " + race.getElapsedTime());
		//getWinningHorse()
		//getWinningClient()
		//getElapsedTime()
		
		
		//results event
		
	}

}
