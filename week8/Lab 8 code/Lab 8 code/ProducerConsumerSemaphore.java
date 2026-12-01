import java.io.InterruptedIOException;
import java.util.LinkedList;
import java.util.Queue;
import java.util.Random;
import java.util.concurrent.Semaphore;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

public class ProducerConsumerSemaphore {
    public static void main(String[] args) {
        ProducerConsumerImpl sharedObject = new ProducerConsumerImpl();
    }

}

class ProducerConsumerImplA {
    // producer consumer problem data
    private static final int CAPACITY = 2;
    private final Queue<Integer> queue = new LinkedList<Integer>();
    private final Random theRandom = new Random();
    // lock and condition variables
    private final Lock aLock = new ReentrantLock();
    private final Condition bufferNotFull = aLock.newCondition();
    private final Condition bufferNotEmpty = aLock.newCondition();

    public void put() throws InterruptedException {
        aLock.lock();
        try {
            while (queue.size() == CAPACITY) {
                System.out.println(Thread.currentThread().getName() + " : Buffer is full, waiting");
                bufferNotFull.await();
            }
            int number = theRandom.nextInt();
            boolean isAdded = queue.offer(new Integer(number));
            if (isAdded) {
                System.out.printf("%s added %d into queue %n", Thread .currentThread().getName(), number);
                // signal consumer thread that, buffer has element now
                System.out.println(Thread.currentThread().getName() + " : Signalling that buffer is no more empty now");
                bufferNotEmpty.signalAll();
            }
        } finally {
            aLock.unlock();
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
        for(int i=0; i<4; i++){

        }
        //pc.get();

    }
}
}

