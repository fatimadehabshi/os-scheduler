import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class Processor implements Runnable {
    public List<Task> readyQueue = new ArrayList<>();
    public List<List<Task>> waitingQueue = new ArrayList<>();
    public List<Resource> resources = new ArrayList<>(3);
    String name;
    String state;
    public Task currentTask;

    public Processor(List<Task> readyQueue, List<List<Task>> waitingQueue, List<Resource> resources, String name) {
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
                if (currentTask != null) {
                    String s = this.currentTask.type;
                    readyQueue.remove(this.currentTask);
                    currentTask.state = "Running";
                    getResource(this.currentTask.requirements);
                    currentTask.duration--;
                    System.out.println(this.currentTask.name + "duration: " + this.currentTask.duration);
                    this.state = "Running";
                    CommonUtil.mLock.notify();
                    return;
                } else {
                    Collections.sort(readyQueue, new TaskComparator());
                    for (int j = 0; j < readyQueue.size(); j++) {
                        Task t = readyQueue.get(j);
                        if (checkResources(t)) {
                            readyQueue.remove(t);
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
    static class TaskComparator implements Comparator<Task> {
        @Override
        public int compare(Task task1, Task task2) {
            // Compare by duration first (ascending)
            int durationComparison = Integer.compare(task1.duration, task2.duration);
            if (durationComparison != 0) {
                return durationComparison;
            }

            // If durations are equal, compare by type (descending)
            return typeComparator.compare(task2.type, task1.type);
        }
        static Comparator<String> typeComparator = Comparator
                .<String, Integer>comparing(type -> getTypePriority(type))
                .reversed();
        static int getTypePriority(String type) {
            switch (type) {
                case "X":
                    return 3;
                case "Y":
                    return 2;
                case "Z":
                    return 1;
                default:
                    throw new IllegalArgumentException("Unknown task type: " + type);
            }
        }
    }
}
