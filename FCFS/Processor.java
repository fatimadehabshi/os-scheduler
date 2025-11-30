import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class Processor implements Runnable {
    public List<List<Task>> readyQueue = new ArrayList<>();
    public List<List<Task>> waitingQueue = new ArrayList<>();
    public List<Resource> resources = new ArrayList<>(3);
    public static int taskNum = 0;
    String name;
    String state;
    public Task currentTask;

    public Processor(List<List<Task>> readyQueue, List<List<Task>> waitingQueue, List<Resource> resources, String name) {
        this.readyQueue = readyQueue;
        this.waitingQueue = waitingQueue;
        this.resources = resources;
        this.name = name;
        this.currentTask = null;
    }

    @Override
    public void run() {
        synchronized (CommonUtil.mLock) {
            try {
                if(currentTask != null){
                    String s = this.currentTask.type;
                    if(s.equals("X"))
                        readyQueue.get(2).remove(this.currentTask);
                    else if(s.equals("Y"))
                        readyQueue.get(1).remove(this.currentTask);
                    else if(s.equals("Z"))
                        readyQueue.get(0).remove(this.currentTask);
                    currentTask.state = "Running";
                    getResource(this.currentTask.requirements);
                    currentTask.duration--;
                    System.out.println(this.currentTask.name + "duration: " + this.currentTask.duration);
                    this.state = "Running";
                    CommonUtil.mLock.notify();
                    return;
                }
                else {
                    for (int i = 0; i < 3; i++) {
                        readyQueue.get(i).sort(new Comparator<Task>() {
                            @Override
                            public int compare(Task t1, Task t2) {
                                return Integer.compare(t2.duration, t1.duration);
                            }
                        });
                    }
//                    System.out.println("From P " + this.name);
//                    for (int i = 0; i < 3; i++) {
//                        for (int j = 0; j < readyQueue.get(i).size(); j++) {
//                            System.out.print(readyQueue.get(i).get(j).name + " ");
//                        }
//                        System.out.println();
//                    }
                    for (int i = 0; i < 3; i++) {
                        for (int j = 0; j < readyQueue.get(i).size(); j++) {
                            Task t = readyQueue.get(i).get(j);
                            if (checkResources(t)) {
                                readyQueue.get(i).remove(t);
                                this.currentTask = t;
                                t.state = "Running";
                                getResource(this.currentTask.requirements);
                                currentTask.duration--;
                                this.state = "Running";
                                CommonUtil.mLock.notify();
                                return;
                            } else {
                                t.state = "Waiting";
                            }
                        }
                    }
                }
                this.state = "Idle";
                CommonUtil.mLock.notify();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    public synchronized boolean checkResources(Task t) {
        int[] req = t.requirements;
        return 0 < resources.get(req[0]).remainder && 0 < resources.get(req[1]).remainder;
    }

    public synchronized void getResource(int[] req) {
        resources.get(req[0]).remainder--;
        resources.get(req[1]).remainder--;
    }

    public synchronized void addResource(int[] req) {
        resources.get(req[0]).remainder++;
        resources.get(req[1]).remainder++;
    }

    static class CommonUtil {
        final static Object mLock = new Object();
    }

    public void addTask(Task task, List<List<Task>> queue) {
        switch (task.type) {
            case "X":
                queue.get(2).add(task);
                return;
            case "Y":
                queue.get(1).add(task);
                return;
            case "Z":
                queue.get(0).add(task);
                return;
        }
    }
    public void makeNull(){
        this.currentTask = null;
        this.state = null;
    }
}
