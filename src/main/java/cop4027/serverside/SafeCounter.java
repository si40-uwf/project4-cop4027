package cop4027.serverside;

/** Protects both counter operations with the same monitor. */
public class SafeCounter {
    private int value;
    
    public synchronized void setValue(int value) {
    	this.value = value;
    }

    public synchronized void decrement() {
        value--;
    }
    
    public synchronized void increment() {
    	value++;
    }

    public synchronized int value() {
        return value;
    }
}
