import java.util.concurrent.Semaphore;

public class BinarySemaphore {

    Semaphore binary = new Semaphore(1);
  
    public static void main(String args[]) {
        final BinarySemaphore test = new BinarySemaphore();
        
        new Thread(){
            @Override
            public void run(){
              test.mutualExclusion(); 
            }
        }.start();
      
        new Thread(){
            @Override
            public void run(){
              test.mutualExclusion(); 
            }
        }.start();
      
    }
  
    private void mutualExclusion() {
        try {
            binary.acquire();

            //mutual exclusive region
            System.out.println(Thread.currentThread().getName() + " inside mutual exclusive region");
            Thread.sleep(5000);

        } catch (InterruptedException ie) {
            ie.printStackTrace();
        } finally {
            System.out.println(Thread.currentThread().getName() + " ABC");
            binary.release();
            System.out.println(Thread.currentThread().getName() + " outside of mutual exclusive region");
        }
    } 
  
}
