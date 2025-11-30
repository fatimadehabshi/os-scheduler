import java.io.FileWriter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Scanner;

public class MainThread implements Runnable {
    public Scanner scanner;
    public FileWriter writer;
    public int taskNum = 0;
    int cycle = 0;
    public List<List<Task>> waitingQueue = new ArrayList<>();
    public List<List<Task>> readyQueue = new ArrayList<>();
    public List<Processor> processors = new ArrayList<>(4);
    public List<Resource> resources = new ArrayList<>(3);

    public MainThread(Scanner scanner, FileWriter writer) {
        this.scanner = scanner;
        this.writer = writer;
    }

    @Override
    public void run() {
        try {
            synchronized (MainThread.class) {
                for (int i = 0; i < 3; i++) {
                    List<Task> row = new ArrayList<>();
                    readyQueue.add(row);
                }
                for (int i = 0; i < 3; i++) {
                    List<Task> row = new ArrayList<>();
                    waitingQueue.add(row);
                }
                for (int i = 0; i < 3; i++) {
                    int temp = scanner.nextInt();
                    String n = "R";
                    n += String.valueOf(i + 1);
                    resources.add(new Resource(n, temp, temp));
                }
                taskNum = scanner.nextInt();
                for (int i = 0; i < taskNum; i++) {
                    addTask(new Task(scanner.next(), scanner.next(), scanner.nextInt()), readyQueue);
                }

                for (int i = 0; i < 4; i++) {
                    String s = "Core";
                    s += String.valueOf(i + 1);
                    processors.add(new Processor(readyQueue, waitingQueue, resources, s));
                }
                FCFS();
                writer.close();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void FCFS() {
        try {
            while (taskNum != 0) {
                int runPro = 0;
                List<Thread> TP = new ArrayList<>();
                //System.out.println("Cycle: " + ++cycle);
                writer.write("Cycle: " + ++cycle + "\n");
                for (int i = 0; i < 4; i++) {
                    Processor p = processors.get(i);
                    TP.add(new Thread(p, p.name));
                }
                for (int i = 0; i < Math.min(taskNum, 4); i++)
                    TP.get(i).start();
                for (int i = 0; i < Math.min(taskNum, 4); i++)
                    TP.get(i).join();
                if (runPro < 4) {
                    for (int i = 0; i < 3; i++) {
                        for (int j = 0; j < readyQueue.get(i).size(); j++) {
                            Task t = readyQueue.get(i).get(j);
                            if (t.state.equals("Waiting")) {
                                readyQueue.get(i).remove(t);
                                j--;
                                addTask(t, waitingQueue);
                                t.waitingStartTime = cycle;
                                sortWaiting();
                            }
                        }
                    }
                }
                for (int i = 0; i < 4; i++) {
                    Processor p = processors.get(i);
                    if (p.state.equals("Idle"))
                        //System.out.println(TP.get(i).getName() + " is Idle.");
                        writer.write(TP.get(i).getName() + " is Idle.\n");
                    if (p.state.equals("Running")) {
                        runPro++;
                        //System.out.println(p.name + " is running " + p.currentTask.name);
                        writer.write(p.name + " is running " + p.currentTask.name + ".\n");
                    }
                    if (p.currentTask != null) {
                        if (p.state.equals("Waiting")) {
                            addTask(p.currentTask, waitingQueue);
                            p.currentTask.waitingStartTime = cycle;
                            sortWaiting();
                            System.out.println(TP.get(i).getName() + " is Waiting.");
                        }
                        else if(p.state.equals("Continue")){
                            p.addResource(p.currentTask.requirements);
                        }
                        else if (p.currentTask.duration > 0 && p.state.equals("Running")) {
                            p.addResource(p.currentTask.requirements);
                            addTask(p.currentTask, readyQueue);
                        } else if (p.currentTask.duration == 0) {
                            p.addResource(p.currentTask.requirements);
                            sortWaiting();
                            Task t;
                            do {
                                t = getFromWaiting();
                            } while (t != null);
                        }
                    }
                    p.state = "Idle";
                    p.currentTask = null;
                }
                compareR_W();
                taskNum = readyQueue.get(0).size() + readyQueue.get(1).size() + readyQueue.get(2).size();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void sortWaiting() {
        for (int i = 0; i < 3; i++) {
            waitingQueue.get(i).sort(new Comparator<Task>() {
                @Override
                public int compare(Task t1, Task t2) {
                    int durationComparison = Integer.compare(t2.duration, t1.duration);
                    if (durationComparison == 0) {
                        return Integer.compare((cycle - t2.waitingStartTime), (cycle - t1.waitingStartTime));
                    } else {
                        return durationComparison;
                    }
                }
            });
        }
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

    public Task getFromWaiting() {
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < waitingQueue.get(i).size(); j++) {
                Task t = waitingQueue.get(i).get(j);
                if (t != null)
                    if (0 < resources.get(t.requirements[0]).remainder && 0 < resources.get(t.requirements[1]).remainder) {
                        addTask(t, readyQueue);
                        waitingQueue.get(i).remove(t);
                        return t;
                    }
            }
        }
        return null;
    }

    public void compareR_W() {
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < readyQueue.get(i).size(); j++) {
                for (int k = 0; k < waitingQueue.get(i).size(); k++) {
                    Task tR = readyQueue.get(i).get(j);
                    Task tW = waitingQueue.get(i).get(k);
                    if (checkResources(tW)) {
                        if (tR.duration < tW.duration) {
                            waitingQueue.get(i).remove(tW);
                            k--;
                            addTask(tW, readyQueue);
                        }
                    }
                }
            }
        }
    }

    public synchronized boolean checkResources(Task t) {
        int[] req = t.requirements;
        return 0 < resources.get(req[0]).remainder && 0 < resources.get(req[1]).remainder;
    }
}
