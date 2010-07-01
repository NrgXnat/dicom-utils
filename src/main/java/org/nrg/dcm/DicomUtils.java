/**
 * Copyright (c) 2008-2010 Washington University
 */
package org.nrg.dcm;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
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

	@Deprecated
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
		return o.getString(Tag.TransferSyntaxUID, UID.ImplicitVRLittleEndian);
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
