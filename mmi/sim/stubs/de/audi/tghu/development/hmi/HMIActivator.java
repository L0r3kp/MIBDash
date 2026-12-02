package de.audi.tghu.development.hmi;
import de.audi.atip.activator.AbstractActivator;
import org.osgi.framework.BundleActivator;
import org.osgi.framework.BundleContext;
/* PC simulator stand-in: hands the simulator's HMI to the probe. */
public final class HMIActivator extends AbstractActivator implements BundleActivator {
    public static de.audi.atip.base.IFrameworkAccess FW;
    public void start(BundleContext c) throws Exception { framework = FW; }
    public void stop(BundleContext c) throws Exception {}
}
