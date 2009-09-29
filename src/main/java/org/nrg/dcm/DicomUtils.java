/**
 * Copyright (c) 2008 Washington University
 */
package org.nrg.dcm;

import java.util.Iterator;

import org.dcm4che2.data.DicomObject;
import org.dcm4che2.data.Tag;
import org.dcm4che2.data.UID;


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
  
  public static String getTransferSyntaxUID(final DicomObject o) {
      // Default TS UID is Implicit VR LE (PS 3.5, Section 10)
      return getStringWithDefault(o, Tag.TransferSyntaxUID, UID.ImplicitVRLittleEndian);
  }
  
  /**
   * Appends a list of items to the given StringBuilder, separated by the given separator
   * @param sb StringBuilder to which results will be appended
   * @param items Iterator over objects to be appended
   * @param separator separator between appended objects
   * @return the provided StringBuilder
   */
  public static StringBuilder join(final StringBuilder sb, final Iterator<?> items, final Object separator) {
    if (!items.hasNext()) {
	return sb;
    }
    boolean empty = true;
    while (items.hasNext()) {
      final Object o = items.next();
      if (null != o) {
        if (!empty) {
            sb.append(separator);
        }
        empty = false;
        sb.append(o.toString());
      }
    }
    return sb;
  }

  /**
   * Appends a list of items to the given StringBuilder, separated by the given separator
   * @param sb StringBuilder to which results will be appended
   * @param items Iterable containing objects to be appended
   * @param separator separator between appended objects
   * @return the provided StringBuilder
   */
  public static StringBuilder join(final StringBuilder sb, final Iterable<?> items, final Object separator) {
      return join(sb, items.iterator(), separator);
  }

  /**
   * Builds a String that is a list of items, separated by the given separator
   * @param items Iterator over objects to be appended
   * @param separator separator between appended objects
   * @return separator-delimited list of objects
   */
  public static String join(final Iterator<?> items, final Object separator) {
      return join(new StringBuilder(), items, separator).toString();
  }

  /**
   * Builds a String that is a list of items, separated by the given separator
   * @param items Iterable containing objects to be appended
   * @param separator separator between appended objects
   * @return separator-delimited list of objects
   */
  public static String join(final Iterable<?> items, final Object separator) {
      return join(new StringBuilder(), items.iterator(), separator).toString();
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
