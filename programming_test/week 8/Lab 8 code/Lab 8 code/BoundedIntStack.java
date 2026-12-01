import java.util.concurrent.Semaphore;
import java.util.ArrayList;

public class BoundedIntStack {

	private int MAXSIZE = 2;
	private ArrayList<Integer> list = new ArrayList<Integer>();

	private final Semaphore empty = new Semaphore(MAXSIZE);
	private final Semaphore full = new Semaphore(0);
	private final Semaphore mutex = new Semaphore(1);

	public Object pop() {
		Object result = null;
		try {
			full.acquire();
			mutex.acquire();
			try {
				result = list.remove(0);
				System.out.println(result + " popped");
			} finally {
				mutex.release();
				empty.release();
			}
		} catch (InterruptedException e) {
		}
		return result;
	}

	public boolean push(int number) {
		try {
			empty.acquire();
			mutex.acquire();
			try {
				list.add(0, number);
				System.out.println(number + " pushed");
			} finally {
				mutex.release();
				full.release();
			}
		} catch (InterruptedException e) {
		}
		return true;
	}

	public int getSize() {
		int size = -1;
		try {
			mutex.acquire();
			try {
				size = list.size();
			} finally {
				mutex.release();
			}
		} catch (InterruptedException e) {
		}
		return size;
	}
}
