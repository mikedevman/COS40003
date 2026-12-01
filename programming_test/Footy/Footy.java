import java.util.concurrent.Semaphore;


public class Footy {
	
	public static void main (String args[]) {

		int mikeTime = 1;
		int jackTime = 2;
		int carlTime = 3;
		
		Semaphore mikePermission = new Semaphore(1);
		Semaphore jackPermission = new Semaphore(0);
		Semaphore carlPermission = new Semaphore(0);
		
		Player mike = new Player("Mike", mikeTime, mikePermission, jackPermission); 
		
		Player jack = new Player("Jack", jackTime, jackPermission, carlPermission);
		
		Player carl = new Player("Carl", carlTime, carlPermission, mikePermission);
		
		mike.start();
		jack.start();
		carl.start();
		
	}

}