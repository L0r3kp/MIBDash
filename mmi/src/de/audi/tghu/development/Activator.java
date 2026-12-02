package de.audi.tghu.development;

import java.lang.reflect.Field;

import de.audi.atip.base.IFrameworkAccess;
import de.audi.tghu.development.app.AppActivator;
import de.audi.tghu.development.hmi.HMIActivator;
import de.audi.tghu.development.sm.SMActivator;
import local.mibdash.Probe;
import org.osgi.framework.BundleActivator;
import org.osgi.framework.BundleContext;

/*
 * ClusterMap K3663 roller probe and menu test (P3).
 *
 * Same class as the stock one in DevelopmentStubHigh.jar (the bundle
 * "AppDevelopment", which starts the green engineering menu): the same three
 * fields, created in the constructor, started and stopped in the same order,
 * and exceptions from them pass through unchanged. The stock sub-activators
 * still come from DevelopmentStubHigh.jar.
 *
 * Added after the three have started: clear the boot guard and start the
 * probe thread. That part catches everything and never throws.
 *
 * Java 1.2 class library and language only (the unit's J9).
 */
public class Activator implements BundleActivator {
    private BundleActivator appActivator;
    private BundleActivator smActivator;
    private BundleActivator hmiActivator;

    public Activator() {
        appActivator = new AppActivator();
        smActivator = new SMActivator();
        hmiActivator = new HMIActivator();
    }

    public void start(BundleContext context) throws Exception {
        appActivator.start(context);
        smActivator.start(context);
        hmiActivator.start(context);
        startProbe(context);
    }

    public void stop(BundleContext context) throws Exception {
        try {
            Probe.shutdown();
        } catch (Throwable t) {
            // the probe never stands in the way of the stock stop
        }
        appActivator.stop(context);
        smActivator.stop(context);
        hmiActivator.stop(context);
    }

    private void startProbe(BundleContext context) {
        try {
            Probe.status("development activator started (green menu up)");
            Probe.bootReached();
            Probe.launch(frameworkOf(hmiActivator));
        } catch (Throwable t) {
            try {
                Probe.status("probe start failed", t);
            } catch (Throwable ignored) {
                // nothing more to do
            }
        }
    }

    /* The framework access the stock HMIActivator got from AbstractActivator. */
    private static IFrameworkAccess frameworkOf(Object activator) {
        Class c = activator.getClass();
        while (c != null) {
            try {
                Field f = c.getDeclaredField("framework");
                f.setAccessible(true);
                Object v = f.get(activator);
                if (v instanceof IFrameworkAccess) {
                    return (IFrameworkAccess) v;
                }
                Probe.status("framework field is not IFrameworkAccess");
                return null;
            } catch (NoSuchFieldException e) {
                c = c.getSuperclass();
            } catch (Throwable t) {
                Probe.status("framework field not readable", t);
                return null;
            }
        }
        Probe.status("framework field not found");
        return null;
    }
}
