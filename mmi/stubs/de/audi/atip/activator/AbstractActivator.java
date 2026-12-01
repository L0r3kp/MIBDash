package de.audi.atip.activator;
import de.audi.atip.base.IFrameworkAccess;
import org.osgi.framework.BundleContext;
/* Compile-time stand-in with only what the probe uses. Never packaged. */
public abstract class AbstractActivator {
    protected BundleContext bundleContext;
    protected IFrameworkAccess framework;
    public void start(BundleContext c) throws Exception {}
    public void stop(BundleContext c) throws Exception {}
    protected void initSwDiagTracker() {}
}
