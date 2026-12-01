import java.util.ArrayList;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;
import java.util.concurrent.locks.Lock;

public class BoundedIntStack {
    private Lock lock = new ReentrantLock();
    private Condition notFull = lock.newCondition();
    private Condition notEmpty = lock.newCondition();

	private int MAXSIZE = 2;
	private ArrayList<Integer> list = new ArrayList<Integer>();

	public Object pop() {
        Object result = null;
        lock.lock();
		try {
            while (list.size() == 0) {
                notEmpty.await();
            }
            result = list.remove(0);
            notFull.signal();
        } catch (InterruptedException e) {
        } finally {
            lock.unlock();
        }
		return result;
	}

	public boolean push(int number) {
        lock.lock();
        try {
            while (list.size() == MAXSIZE) {
                notFull.await();
            }
            list.add(0, number);
            notEmpty.signal();
        } catch (InterruptedException e) {
        } finally {
            lock.unlock();
        }
        return true;
    }

    public int getSize() {
        int size = -1;
        lock.lock();
        try {
            size = list.size();
        } finally {
            lock.unlock();
        }
        return size;
    }
}


