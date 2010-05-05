/**
 * Copyright (c) 2008,2009 Washington University
 */
package org.nrg.dcm;

import java.awt.image.BufferedImage;
import java.awt.image.ColorModel;
import java.awt.image.WritableRaster;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.FilterInputStream;

import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.ByteArrayInputStream;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.InputStream;
import java.io.BufferedInputStream;
import javax.imageio.ImageIO;
import javax.imageio.stream.FileImageInputStream;
import javax.imageio.stream.FileImageOutputStream;
import javax.imageio.stream.MemoryCacheImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import javax.imageio.stream.ImageOutputStreamImpl;;


import javax.imageio.IIOImage;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriter;
import javax.imageio.ImageIO;
import javax.imageio.stream.FileImageInputStream;
import javax.imageio.stream.FileImageOutputStream;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;
import javax.imageio.spi.ImageInputStreamSpi;



import org.dcm4che2.data.BasicDicomObject;
import org.dcm4che2.data.DicomObject;
import org.dcm4che2.data.Tag;
import org.dcm4che2.data.UID;
import org.dcm4che2.data.VR;
import org.dcm4che2.data.DicomElement;
import org.dcm4che2.util.ByteUtils;

import org.dcm4che2.io.DicomOutputStream;
import org.dcm4che2.io.DicomInputStream;
import org.dcm4che2.net.PDVInputStream;

import org.dcm4che2.data.TransferSyntax;
import org.dcm4che2.imageioimpl.plugins.dcm.DicomImageReaderSpi;
import org.dcm4che2.imageioimpl.plugins.dcm.DicomImageWriterSpi;
import org.dcm4che2.imageioimpl.plugins.dcm.DicomImageReader;
import org.dcm4che2.imageioimpl.plugins.dcm.DicomImageWriter;
import org.dcm4che2.imageio.plugins.dcm.DicomStreamMetaData;

import org.dcm4che2.image.ColorModelFactory;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


/**
 * Decompresses a dicom image. Accepts the dicom image from a file
 * or a dicom network stream.
 * Currently only the following transfer syntaxes are supported:
 *    1.2.840.10008.1.2.5	
 *    1.2.840.10008.1.2.4.50	
 *    1.2.840.10008.1.2.4.57	
 *    1.2.840.10008.1.2.4.70	
 *    1.2.840.10008.1.2.4.80	
 *    1.2.840.10008.1.2.4.81	
 *    1.2.840.10008.1.2.4.90	
 *    1.2.840.10008.1.2.4.91	
 *    1.2.840.10008.1.2.4.100	
 * @author Aditya Siram <aditya.siram@gmail.com>
 *
 */

public  class Decompress {
    public static TransferSyntax destinationSyntax = TransferSyntax.valueOf(UID.ImplicitVRLittleEndian);
    private static final Logger logger = LoggerFactory.getLogger(Decompress.class);

    //--------------------------
    // Utility Functions
    //--------------------------
    
    public static String getTsuid (DicomObject in) {
	return in.getString(Tag.TransferSyntaxUID);
    }

    public static boolean needsDecompress (String tsuid) {
	return (tsuid != destinationSyntax.uid());
    }

    //--------------------------
    // Conversion functions
    //--------------------------

    public static byte [] pdv2Bytes (PDVInputStream in, String tsuid) throws IOException {
	DicomObject ds = in.readDataset();
	return dicomObject2ByteStream(ds,tsuid).toByteArray();
    }

    public static byte [] file2Bytes (File in) throws IOException {
	FileInputStream fis = new FileInputStream(in);
	boolean successful = false;
	try {
	    DicomInputStream dis = new DicomInputStream(fis);
	    try {
		byte [] dicom_out_bytes = dicomObject2Bytes(dicomInputStream2DicomObject(dis));
		successful = true;
		return dicom_out_bytes;
	    }
	    finally {
		try {dis.close();} catch (IOException e) {
		    if (successful) throw e;
		    else logger.error("Unable to convert dicom file to bytes " + e);
		}
	    }
	}
	finally {
	    try {fis.close();} catch (IOException e) {
		logger.error("Unable to convert dicom file to bytes " + e);
	    }
	}
    }

    public static ByteArrayOutputStream dicomObject2ByteStream (DicomObject in, String tsuid) throws IOException {
	ByteArrayOutputStream bos = new ByteArrayOutputStream();
	DicomOutputStream dos = new DicomOutputStream(bos);
	boolean successful = false;
	try {
	    in.putString(Tag.TransferSyntaxUID, VR.UI, tsuid);
	    dos.writeDicomFile(in);
	    successful = true;
	    return bos;
	}
	finally {
	    try {dos.close();} catch (IOException e){
		if (successful) throw e;
		else logger.error("Unable to convert dicom object to byte stream : " + e);
	    }
	}
    }

    public static DicomObject dicomInputStream2DicomObject (DicomInputStream in) throws IOException {
	DicomObject tmp = (BasicDicomObject) in.readDicomObject();
	DicomObject d = new BasicDicomObject();
	tmp.copyTo(d);
	in.close();
	return d;
    }
    
    public static DicomObject bytes2DicomObject (byte [] in) throws IOException {
	ByteArrayInputStream bis = new ByteArrayInputStream(in);
	return dicomInputStream2DicomObject (new DicomInputStream(bis));
    }

    public static File dicomObject2File (DicomObject in , File dst) throws IOException {
	FileOutputStream fos = new FileOutputStream(dst);
	boolean successful = false;
	try {
	    DicomOutputStream dos = new DicomOutputStream(fos);
	    try {
		dos.writeDicomFile(in);
		successful = true;
		return dst;
	    }
	    finally {
		try {dos.close();} catch (IOException e){
		    if (successful) throw e;
		    else logger.error("Unable to convert dicom object to bytes : " + e);
		}
	    }
	}
	finally {
	    try {fos.close();} catch (IOException e){
		logger.error("Unable to convert dicom object to bytes : " + e);
	    }
	}
    }

    public static byte [] dicomObject2Bytes (DicomObject in) throws IOException {
	ByteArrayOutputStream bos = new ByteArrayOutputStream ();
	DicomOutputStream dos = new DicomOutputStream(bos);
	boolean successful = false;
	try {
	    dos.writeDicomFile(in);
	    successful = true;
	    return bos.toByteArray();
	}
	finally {
	    try {dos.close();} catch (IOException e){
		if (successful) throw e;
		else logger.error("Unable to convert dicom object to bytes : " + e);
	    }
	}
    }

    //---------------------------------------------------------
    // Decompress function stack.
    // All dicom input is converted to a byte stream which is then
    // decompressed and returned as a DicomObject
    //---------------------------------------------------------

    public static DicomObject decompress_image (File src) throws IOException {
	return decompress_image(file2Bytes(src));
    }

    public static DicomObject decompress_image (PDVInputStream in, String tsuid) throws IOException {
	return decompress_image(new ByteArrayInputStream(pdv2Bytes(in,tsuid)), tsuid);
    }

    public static DicomObject decompress_image (byte [] in) throws IOException {
	String tsuid = getTsuid(bytes2DicomObject(in));
	return decompress_image(in, tsuid);
    }

    public static DicomObject decompress_image (byte [] in, String tsuid) throws IOException {
	return decompress_image(new ByteArrayInputStream(in), tsuid);
    }

    public static DicomObject decompress_image (ByteArrayInputStream in, String tsuid) throws IOException {
	// create a reader and set the input to the input stream just created.
	DicomImageReader reader = (DicomImageReader) new DicomImageReaderSpi().createReaderInstance();
	boolean successful = false;
	try {
	    ImageInputStream reader_in = ImageIO.createImageInputStream(in);
	    try {
		reader.setInput(reader_in, true);
		// pipe the output into a byte array through a DicomOutputStream
		ByteArrayOutputStream baos = new ByteArrayOutputStream();
		DicomOutputStream dos = new DicomOutputStream(baos);
		try {
		    MemoryCacheImageOutputStream mos = new MemoryCacheImageOutputStream(dos);
		    try {
			// hook the output stream into the image writer
			DicomImageWriter writer = (DicomImageWriter) new DicomImageWriterSpi().createWriterInstance();
			writer.setOutput(mos);

			// copy the metadata from the incoming dicom object replacing the transfer
			// syntax with the desired outgoing transfer syntax
			DicomStreamMetaData in_meta = (DicomStreamMetaData) reader.getStreamMetadata();
			DicomObject ds = in_meta.getDicomObject();
			DicomStreamMetaData writeMeta = new DicomStreamMetaData();
			DicomObject newDs = new BasicDicomObject();
			ds.copyTo(newDs);
			newDs.putString(Tag.TransferSyntaxUID, VR.UI, destinationSyntax.uid());
			writeMeta.setDicomObject(newDs);
			writer.prepareWriteSequence(writeMeta);
	
			// read and interpret the incoming image
			int frames = ds.getInt(Tag.NumberOfFrames, 1);
			for (int i = 0; i < frames ; i++) {
			    WritableRaster r = (WritableRaster) reader.readRaster(i, null);
			    ColorModel cm = ColorModelFactory.createColorModel(ds);
			    BufferedImage bi = new BufferedImage(cm,r,false,null);
			    IIOImage iio = new IIOImage(bi,null,null);
			    writer.writeToSequence(iio,null);   
			}

			// close off the image with a Delimitation item.
			writer.endWriteSequence();

			//return a new dicom object created using the bytes in the output stream
			byte [] dicom_out_bytes = baos.toByteArray();
			DicomObject dicom_out = bytes2DicomObject(dicom_out_bytes);
		    
			successful = true;
			return dicom_out;
		    }
		    finally {
			try {mos.close();} catch (IOException e) {
			    if (successful) throw e;
			    else logger.error ("Unable to decompress this dicom file " + e);
			}
		    }
		}
		finally {
		    try {dos.close();} catch (IOException e) {
			logger.error ("Unable to decompress this dicom file " + e);
		    }
		}
	    }
	    finally {
		try {reader_in.close();} catch (IOException e) {
		    logger.error ("Unable to decompress this dicom file " + e);
		}
	    }
	}
	finally {
	    try {reader.dispose();} catch (Throwable e) {
		logger.error("Unable to decompress this dicom file " + e);
	    }
	}
    }
}