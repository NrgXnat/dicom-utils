/**
 * Copyright (c) 2008-2010 Washington University
 */
package org.nrg.dcm;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Iterator;
import java.util.zip.GZIPInputStream;

import org.dcm4che2.data.DicomObject;
import org.dcm4che2.data.Tag;
import org.dcm4che2.data.UID;
import org.dcm4che2.io.DicomInputStream;
import org.dcm4che2.io.StopTagInputHandler;


/**
 * @author Kevin A. Archie <karchie@wustl.edu>
 *
 */
public final class DicomUtils {
	private final static String GZIP_SUFFIX = ".gz";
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
  
  
  public static DicomObject read(final File file, final int maxTag)
  throws IOException {
    InputStream fin = new FileInputStream(file);
    try {
      if (file.getName().endsWith(GZIP_SUFFIX)) {
        fin = new GZIPInputStream(fin);
      }
      final BufferedInputStream bin = new BufferedInputStream(fin);
      try {
        final DicomInputStream in = new DicomInputStream(bin);
        try {
          if (maxTag > 0) {
            // Always load the SOP Class UID, at least.
            in.setHandler(new StopTagInputHandler(1 + Math.max(maxTag, Tag.SOPClassUID)));
          }
          final DicomObject o = in.readDicomObject();
          if (o.contains(Tag.FileMetaInformationVersion)) {
            // looks part 10 compliant; assume it's valid
            return o;
          } else if (o.contains(Tag.SOPClassUID)) {
            // non-part-10 compliant file has SOP Class UID set; it's
            // probably okay.
            return o;
          } else {
            throw new IOException(file.getPath()
                + " is not a valid DICOM object: no SOP class UID");
          }
        } catch (IOException e) {
          throw e;
        } catch (Throwable e) {
          throw new IOException(file.getPath() + " could not be read: "
              + e.getMessage());
        } finally {
          try { in.close(); } catch (IOException ignore) {}
        }
      } finally {
        try { bin.close(); } catch (IOException ignore) {}
      }
    } finally {
      try { fin.close(); } catch (IOException ignore) {}
    }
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
