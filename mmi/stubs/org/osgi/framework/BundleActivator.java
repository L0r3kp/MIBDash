package org.osgi.framework;
/* Compile-time stand-in. Never packaged. */
public interface BundleActivator {
    void start(BundleContext c) throws Exception;
    void stop(BundleContext c) throws Exception;
}
