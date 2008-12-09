/**
 * Copyright (c) 2008 Washington University
 */
package org.nrg.dcm;

import java.util.Collection;
import java.util.Iterator;

import org.dcm4che2.data.DicomObject;


/**
 * @author Kevin A. Archie <karchie@npg.wustl.edu>
 *
 */
public final class DicomUtils {
  private DicomUtils() {}   // prevent instantiation
  
  public static String getStringWithDefault(final DicomObject o, final int tag, final String d) {
    final String v = o.getString(tag);
    return (null == v || "".equals(v)) ? d : v;
  }
  
  public static String getStringRequired(final DicomObject o, final int tag)
  throws RequiredAttributeUnsetException {
    final String v = o.getString(tag);
    if (null == v || "".equals(v)) {
      throw new RequiredAttributeUnsetException(o, tag);
    } else {
      return v;
    }
  }
  
  public static StringBuilder join(final StringBuilder sb, final Collection<?> items, final String delim) {
    if (items.isEmpty()) return sb;
    final Iterator<?> i = items.iterator();
    assert i.hasNext();
    boolean empty = true;
    while (i.hasNext()) {
      final Object o = i.next();
      if (null != o) {
        if (!empty) sb.append(delim);
        empty = false;
        sb.append(o.toString());
      }
    }
    return sb;
  }
  
  public static StringBuilder stripTrailingChars(final StringBuilder sb, final char toStrip) {
    for (int i = sb.length() - 1; i >= 0 && toStrip == sb.charAt(i); i--) {
      sb.deleteCharAt(i);
    }
    return sb;
  }
  
  public static String stripTrailingChars(final String s, final char toStrip) {
    return stripTrailingChars(new StringBuilder(s), toStrip).toString();
  }
}
