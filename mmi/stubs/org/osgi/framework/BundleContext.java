package org.osgi.framework;
/* Compile-time stand-in. Never packaged: the unit uses the real class. */
public interface BundleContext {
    ServiceReference[] getServiceReferences(String clazz, String filter) throws InvalidSyntaxException;
    Object getService(ServiceReference reference);
    boolean ungetService(ServiceReference reference);
}
