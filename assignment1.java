import java.util.concurrent.Semaphore;

public class assignment1 {

    private int readCount = 0;
    private final Semaphore mutex = new Semaphore(1);
    private final Semaphore wrt = new Semaphore(1);

    class Reader implements Runnable {
        public void run() {
            try {
                mutex.acquire();
                readCount++;
                if (readCount == 1) {
                    wrt.acquire();
                }
                mutex.release();

                System.out.println(Thread.currentThread().getName() + " is reading");

                Thread.sleep(1000);

                mutex.acquire();
                readCount--;
                if (readCount == 0) {
                    wrt.release();
                }
                mutex.release();

                System.out.println(Thread.currentThread().getName() + " finished reading");
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
    }

    class Writer implements Runnable {
        public void run() {
            try {
                wrt.acquire();

                System.out.println(Thread.currentThread().getName() + " is writing");

                Thread.sleep(1000);

                System.out.println(Thread.currentThread().getName() + " finished writing");

                wrt.release();
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
    }

    public static void main(String[] args) {
        assignment1 rw = new assignment1();

        Thread r1 = new Thread(rw.new Reader(), "Reader 1");
        Thread r2 = new Thread(rw.new Reader(), "Reader 2");
        Thread w1 = new Thread(rw.new Writer(), "Writer 1");
        Thread r3 = new Thread(rw.new Reader(), "Reader 3");
        Thread w2 = new Thread(rw.new Writer(), "Writer 2");

        r1.start();
        r2.start();
        w1.start();
        r3.start();
        w2.start();
    }
}
