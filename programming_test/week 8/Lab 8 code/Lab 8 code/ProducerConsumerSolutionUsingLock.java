import java.util.LinkedList; 
import java.util.Queue; 
import java.util.Random; 
import java.util.concurrent.locks.Condition; 
import java.util.concurrent.locks.Lock; 
import java.util.concurrent.locks.ReentrantLock;
import java.util.concurrent.Semaphore;
/** * Java Program to demonstrate how to use Lock and Condition variable in Java by * solving Producer consumer problem. Locks are more flexible way to provide * mutual exclusion and synchronization in Java, a powerful alternative of * synchronized keyword. * * @author Javin Paul */ 
public class ProducerConsumerSolutionUsingLock { 
	public static void main(String[] args) { 
		// Object on which producer and consumer thread will operate 
		ProducerConsumerImpl sharedObject = new ProducerConsumerImpl(); 
		// creating producer and consumer threads 
		Producer p = new Producer(sharedObject); 
		Consumer c = new Consumer(sharedObject); 
		// starting producer and consumer threads 
		p.start(); 
		c.start(); 
	} 
} 

class ProducerConsumerImpl { 
	// producer consumer problem data 
	private static final int CAPACITY = 2; 
	private final Queue<Integer> queue = new LinkedList<Integer>(); 
	private final Random theRandom = new Random(); 
	// lock and condition variables 
	private final Semaphore empty = new Semaphore(CAPACITY);
	private final Semaphore full = new Semaphore(0);
	private final Semaphore mutex = new Semaphore(1);
	
	public void put() throws InterruptedException { 
		empty.acquire();
		mutex.acquire();
		try {
			int number = theRandom.nextInt();
			queue.offer(number);
			System.out.printf("%s added %d into queue %n", Thread .currentThread().getName(), number);
		} finally {
			mutex.release();
			full.release();
		} 
	} 
	
	public void get() throws InterruptedException {
		full.acquire();
		mutex.acquire();
		try {
			Integer value = queue.poll();
			System.out.printf("%s consumed %d from queue %n", Thread .currentThread().getName(), value);
		} finally {
			mutex.release();
			empty.release();
		}
	} 
} 

class Producer extends Thread { 
	ProducerConsumerImpl pc; 
	
	public Producer(ProducerConsumerImpl sharedObject) { 
		super("PRODUCER"); 
		this.pc = sharedObject; 
	} 
	@Override public void run() { 
		try { 
			for(int i=0; i<4; i++)
				pc.put(); 
		} 
		catch (InterruptedException e) { 
			e.printStackTrace(); 
		} 
	} 
} 


class Consumer extends Thread { 
	ProducerConsumerImpl pc; 
	public Consumer(ProducerConsumerImpl sharedObject) { 
		super("CONSUMER"); 
		this.pc = sharedObject; 
	} 
	@Override public void run() { 
		try { 
			for(int i=0; i<4; i++)
				pc.get(); 
		} catch (InterruptedException e) {
			e.printStackTrace(); 
		} 
		
	}
}

