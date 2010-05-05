/**
 * Copyright (c) 2008,2010 Washington University
 */

package org.nrg.dcm;

import java.io.File;
import java.io.IOException;
import java.util.List;

import org.dcm4che2.data.BasicDicomObject;
import org.dcm4che2.data.DicomObject;
import org.dcm4che2.data.DicomObjectToStringParam;
import org.dcm4che2.data.Tag;
import org.dcm4che2.io.DicomInputStream;
import org.dcm4che2.io.StopTagInputHandler;
import org.dcm4che2.media.ApplicationProfile;
import org.dcm4che2.media.DicomDirReader;
import org.dcm4che2.media.DicomDirWriter;
import org.dcm4che2.media.StdGenJPEGApplicationProfile;
import org.dcm4che2.media.FilesetInformation;

/**
 * Creates a DICOMDIR, given a DICOM file on the filesystem.
 * Essentially a pared down version of dcm4che's DcmDir tool
 * found at ../dcm4che-tool/dcm4che-tool-dcmdir of the dcm4che 2.0.22
 * distribution
 * @author Aditya Siram <aditya.siram@gmail.com>
 *
 */

public class DicomDir {
    private final File file;
    private DicomDirReader dicomdir;
    private FilesetInformation fsinfo;
    private ApplicationProfile ap = new StdGenJPEGApplicationProfile();
    private boolean checkDuplicate = false;

    public DicomDir(File file) throws IOException {
        this.file = file.getCanonicalFile();
    }

    private DicomDirWriter writer() {
	return ((DicomDirWriter) dicomdir);
    }
    
    public final void fsinfo(FilesetInformation fsinfo) {
	BasicDicomObject dest = new BasicDicomObject();
	fsinfo.getDicomObject().copyTo(dest);
	this.fsinfo = new FilesetInformation(dest);
    }
    
    public FilesetInformation fsinfo() {
        if (fsinfo == null) {
            fsinfo = new FilesetInformation();
            fsinfo.init();
        }
        return fsinfo;
    }

    public void create() throws IOException {
        dicomdir = new DicomDirWriter(file, fsinfo());        
    }

    public int purge() throws IOException {
	return writer().purge();
    }

    // Adds a DICOM file to the DICOMDIR. Given a directory it searches
    // the tree for DICOM files and adds them to the DICOMDIR.
    // Returns the number of files added to the DICOMDIR
    public int addFile(File f) throws IOException {
        f = f.getCanonicalFile();
        // skip adding DICOMDIR
        if (f.equals(file)) return 0;
        int n = 0;

	// If the file is a directory recurse through it's contents
        if (f.isDirectory()) {
            File[] fs = f.listFiles();
            for (int i = 0; i < fs.length; i++) {
                n += addFile(fs[i]);
            }
            return n;
        }

	// read just the header information from the DICOM file
        DicomInputStream in = new DicomInputStream(f);
        in.setHandler(new StopTagInputHandler(Tag.PixelData));
        DicomObject dcmobj =  in.readDicomObject();

	// create the record hierarchy - each patient folder has a study folder, each
	// study has a series and each series has a set of instances (in this case images).
        DicomObject patrec = ap.makePatientDirectoryRecord(dcmobj);
        DicomObject styrec = ap.makeStudyDirectoryRecord(dcmobj);
        DicomObject serrec = ap.makeSeriesDirectoryRecord(dcmobj);
        DicomObject instrec = ap.makeInstanceDirectoryRecord(dcmobj, dicomdir.toFileID(f));

        DicomObject rec = writer().addPatientRecord(patrec);
        if (rec == patrec) {
            ++n;
        }
        rec = writer().addStudyRecord(rec, styrec);
        if (rec == styrec) {
            ++n;
        }
        rec = writer().addSeriesRecord(rec, serrec);
        if (rec == serrec) {
            ++n;
        }
        if (n == 0 && checkDuplicate) {
            String iuid = dcmobj.getString(Tag.MediaStorageSOPInstanceUID);
            if (dicomdir.findInstanceRecord(rec, iuid) != null) {
                System.out.print('D');
        	return 0;
            }
        }

	// Add the instance record
        writer().addChildRecord(rec, instrec);
	in.close();
        return n + 1;
    }
    
    public void close() throws IOException {
        dicomdir.close();
    }

}