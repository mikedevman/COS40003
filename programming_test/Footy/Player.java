import java.util.concurrent.Semaphore;


public class Player extends Thread{

	
	private String name; // name to print
	private int time; //seconds 
	Semaphore myPermission;
	Semaphore nextThreadPermission;
	
	public Player(String name, int delayTime, Semaphore myPermisson, Semaphore nextThreadPermission){
		this.name = name;
		this.time = delayTime;
		this.myPermission = myPermisson;
		this.nextThreadPermission = nextThreadPermission;
	}
	
	public void run()
	{
		try{
			while(true)
			{
				myPermission.acquire();
				
				System.out.println(name + " takes the ball, runs for " + time + " seconds;");
				Thread.sleep(time * 1000);
				
				nextThreadPermission.release();				
			}			
			
		}catch(Exception ex){return;}
		
	}
}