/**
 * Copyright (c) 2008-2011 Washington University
 */
package org.nrg.dcm;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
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

    /**
     * Reads a new DicomObject from the given InputStream
     * @param in InputStream from which the object will be read
     * @param maxTag last DICOM attribute to be included in the object
     * @return new DicomObject
     * @throws IOException
     */
    public static DicomObject read(final InputStream in, final int maxTag)
    throws IOException {
        IOException ioexception = null;
        final BufferedInputStream bin = new BufferedInputStream(in);
        try {
            final DicomInputStream din = new DicomInputStream(bin);
            try {
                if (maxTag > 0) {
                    din.setHandler(new StopTagInputHandler(maxTag+1));
                }
                final DicomObject o = din.readDicomObject();
                if (o.contains(Tag.SOPClassUID)) {
                    return o;
                } else {
                    throw new IOException("no SOP class UID in prospective DICOM object");
                }
            } catch (IOException e) {
                throw ioexception = e;
            } catch (Throwable t) {
                throw new IOException("unable to read as DICOM", t);
            } finally {
                try {
                    din.close();
                } catch (IOException e) {
                    throw ioexception = (null == ioexception) ? e : ioexception;
                }
            }
        } finally {
            try {
                bin.close();
            } catch (IOException e) {
                throw ioexception = (null == ioexception) ? e : ioexception;
            }
        }
    }
    
    /**
     * Reads a complete new DicomObject from the given InputStream
     * @param in InputStream from which the object will be read
     * @return new DicomObject
     * @throws IOException
     */
    public static DicomObject read(final InputStream in)
    throws IOException {
        return read(in, -1);
    }


    /**
     * Reads the named file into a new DicomObject
     * @param file File to be read
     * @param maxTag last tag to be included in the object
     * @return new DicomObject 
     * @throws IOException
     */
    public static DicomObject read(final File file, final int maxTag)
    throws IOException {
        InputStream fin = new FileInputStream(file);
        IOException ioexception = null;
        try {
            if (file.getName().endsWith(GZIP_SUFFIX)) {
                fin = new GZIPInputStream(fin);
            }
            return read(fin, maxTag);
        } catch (IOException e) {
            throw ioexception = e;
        } finally {
            try {
                fin.close();
            } catch (IOException e) {
                throw null == ioexception ? e : ioexception;
            }
        }
    }
    
    /**
     * Reads the complete named file into a new DicomObject
     * @param file File to be read
     * @return new DicomObject
     * @throws IOException
     */
    public static DicomObject read(final File file) throws IOException {
        return read(file, -1);
    }

    /**
     * Reads a DicomObject from the named resource.
     * @param uri URI of the resource to be read
     * @param maxTag last tag to be included in the object
     * @return new DicomObject 
     * @throws IOException
     */
    public static DicomObject read(final URI uri, final int maxTag)
    throws IOException,MalformedURLException {
        if ("file".equals(uri.getScheme())) {
            return org.nrg.dcm.DicomUtils.read(new File(uri), maxTag);
        } else if (uri.isAbsolute()){
            final URL url = uri.toURL();
            final InputStream in = url.openStream();
            IOException ioexception = null;
            try {
                return org.nrg.dcm.DicomUtils.read(in, maxTag);
            } catch (IOException e) {
                throw ioexception = e;
            } finally {
                try {
                    in.close();
                } catch (IOException e) {
                    throw ioexception = (null == ioexception) ? e : ioexception;
                }
            }
        } else {
            throw new IllegalArgumentException("URIs must be absolute");
        }
    }

    /**
     * Reads a complete DicomObject from the named resource.
     * @param uri URI of the resource to be read
     * @return new DicomObject 
     * @throws IOException
     */
    public static DicomObject read(final URI uri)
    throws IOException,MalformedURLException {
        return read(uri, -1);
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
