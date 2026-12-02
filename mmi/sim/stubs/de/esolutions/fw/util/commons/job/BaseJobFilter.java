package de.esolutions.fw.util.commons.job;
/* PC simulator stand-in: what MIBDash lets through goes to the stock HMI;
 * here it is only shown in the console. */
public class BaseJobFilter implements IJobFilter {
    public BaseJobFilter() {}
    public void enqueue(Job job, int prio) {
        Object p = job.getPayload();
        System.out.println("  (to the stock HMI: " + p + ")");
    }
}
