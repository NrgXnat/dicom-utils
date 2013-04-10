/**
 * Copyright (c) 2013 Washington University
 */
package org.nrg.dcm;

import static org.nrg.dcm.TestFiles.*;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.zip.GZIPInputStream;

import junit.framework.TestCase;

import com.google.common.io.Files;
import com.google.common.io.InputSupplier;

/**
 * @author Kevin A. Archie <karchie@wustl.edu>
 *
 */
public class DicomDirTest extends TestCase {
    private File sample;

    public void testAddFile() throws IOException {
        final File ddf = File.createTempFile("DICOM", "DIR");
        final DicomDir dd = new DicomDir(ddf);
        dd.addFile(sample);
        dd.close();
    }
    
    /* (non-Javadoc)
     * @see junit.framework.TestCase#setUp()
     */
    protected void setUp() throws IOException {
        sample = File.createTempFile("sample", ".dcm");
        sample.deleteOnExit();
        if (null == sampleDicomFile || !sampleDicomFile.isFile()) {
            final GZIPInputStream gzin = new GZIPInputStream(new FileInputStream(sampleDicomFileGzip));
            try {
                Files.copy(new InputSupplier<InputStream>() {
                    public InputStream getInput() {
                        return gzin;
                    }
                }, sample);
            } finally {
                gzin.close();
            }
        } else {
            Files.copy(sampleDicomFile, sample);
        }
    }

    /* (non-Javadoc)
     * @see junit.framework.TestCase#tearDown()
     */
    protected void tearDown() {
        sample.delete();
    }
}
