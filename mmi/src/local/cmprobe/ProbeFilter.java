package local.cmprobe;

import de.esolutions.fw.util.commons.job.BaseJobFilter;
import de.esolutions.fw.util.commons.job.Job;

/*
 * Sees every HMI event job. The roller menu (Menu) may keep a roller event
 * from the HMI while its test page is wanted; everything else, and anything
 * when an error occurs, goes on unchanged. The recorder (Probe) only reads.
 */
final class ProbeFilter extends BaseJobFilter {

    ProbeFilter() {
        super();
    }

    public void enqueue(Job job, int priority) {
        boolean keep = false;
        Object payload = null;
        try {
            payload = job.getPayload();
            keep = Menu.filter(payload);
        } catch (Throwable t) {
            keep = false;
            Probe.filterError(t);
        }
        try {
            Bt.seen(payload);   // P6g: model updates, to tell BT from SD on the Media tab
        } catch (Throwable t) {
            Probe.filterError(t);
        }
        try {
            Probe.seen(payload);
        } catch (Throwable t) {
            Probe.filterError(t);
        }
        if (!keep) {
            super.enqueue(job, priority);
        }
    }
}
