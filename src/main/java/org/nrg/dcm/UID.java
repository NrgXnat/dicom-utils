/**
 * Copyright (c) 2009 Washington University
 */
package org.nrg.dcm;

import java.io.Serializable;
import java.util.regex.Pattern;

/**
 * @author Kevin A. Archie <karchie@npg.wustl.edu>
 *
 */
public final class UID implements Serializable, Comparable<UID> {
  private static final long serialVersionUID = 1L;
  private static final Pattern P = Pattern.compile("([1-9]*[0-9])(\\.[1-9]*[0-9])*");
  
  private final String uid;

  public static final class InvalidUIDException extends Exception {
    private static final long serialVersionUID = 1L;
    
    private InvalidUIDException(final String uid) {
      super(uid + " is not a valid UID");
    }
  }
  
  public UID(final String uid) throws InvalidUIDException {
    if (null == uid || !P.matcher(uid).matches()) {
      throw new InvalidUIDException(uid);
    }
    this.uid = uid;
  }
  
  /*
   * (non-Javadoc)
   * @see java.lang.Object#hashCode()
   */
  public int hashCode() { return uid.hashCode(); }
  
  /*
   * (non-Javadoc)
   * @see java.lang.Object#equals(java.lang.Object)
   */
  public boolean equals(final Object o) {
    return o instanceof UID && uid.equals(((UID)o).uid);
  }
  
  /*
   * (non-Javadoc)
   * @see java.lang.Comparable#compareTo(java.lang.Object)
   */
  public int compareTo(final UID o) { return uid.compareTo(o.uid); }
}
