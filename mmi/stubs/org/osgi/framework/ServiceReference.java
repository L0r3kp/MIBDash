package org.osgi.framework;
/* Compile-time stand-in. Never packaged. */
public interface ServiceReference {
    Object getProperty(String key);
    String[] getPropertyKeys();
}
