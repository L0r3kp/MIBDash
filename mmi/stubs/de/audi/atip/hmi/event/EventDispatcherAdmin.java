package de.audi.atip.hmi.event;
import de.esolutions.fw.util.commons.job.IJobFilter;
/* Compile-time stand-in. Never packaged. */
public interface EventDispatcherAdmin {
    void addEventFilter(IJobFilter f);
    void removeEventFilter(IJobFilter f);
}
