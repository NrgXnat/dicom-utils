/**
 * Copyright (c) 2008 Washington University
 */
package org.dcm4che2.net;

/**
 * @author Kevin A. Archie <karchie@npg.wustl.edu>
 *
 */
public final class NetworkConnectionBuilder {
  private final NetworkConnection c;
  
  public NetworkConnectionBuilder() {
    c = new NetworkConnection();
  }
  
  public NetworkConnection build() { return c; }
  
  
  public NetworkConnectionBuilder setHostname(final String hostname) {
    c.setHostname(hostname);
    return this;
  }
  
  public NetworkConnectionBuilder setPort(final int port) {
    c.setPort(port);
    return this;
  }
}
