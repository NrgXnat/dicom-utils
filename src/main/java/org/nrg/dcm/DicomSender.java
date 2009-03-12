/*
 * Adapted from DcmSnd
 * 
 * * ***** BEGIN LICENSE BLOCK *****
 * Version: MPL 1.1/GPL 2.0/LGPL 2.1
 *
 * The contents of this file are subject to the Mozilla Public License Version
 * 1.1 (the "License"); you may not use this file except in compliance with
 * the License. You may obtain a copy of the License at
 * http://www.mozilla.org/MPL/
 *
 * Software distributed under the License is distributed on an "AS IS" basis,
 * WITHOUT WARRANTY OF ANY KIND, either express or implied. See the License
 * for the specific language governing rights and limitations under the
 * License.
 *
 * The Original Code is part of dcm4che, an implementation of DICOM(TM) in
 * Java(TM), hosted at http://sourceforge.net/projects/dcm4che.
 *
 * The Initial Developer of the Original Code is
 * Gunter Zeilinger, Huetteldorferstr. 24/10, 1150 Vienna/Austria/Europe.
 * Portions created by the Initial Developer are Copyright (C) 2002-2005
 * the Initial Developer. All Rights Reserved.
 *
 * Modifications are Copyright (c) 2006-2009 Washington University
 * 
 * Contributor(s):
 * Gunter Zeilinger <gunterze@gmail.com>
 * Kevin Archie <karchie@npg.wustl.edu>
 *
 * Alternatively, the contents of this file may be used under the terms of
 * either the GNU General Public License Version 2 or later (the "GPL"), or
 * the GNU Lesser General Public License Version 2.1 or later (the "LGPL"),
 * in which case the provisions of the GPL or the LGPL are applicable instead
 * of those above. If you wish to allow use of your version of this file only
 * under the terms of either the GPL or the LGPL, and not to allow others to
 * use your version of this file under the terms of the MPL, indicate your
 * decision by deleting the provisions above and replace them with the notice
 * and other provisions required by the GPL or the LGPL. If you do not delete
 * the provisions above, a recipient may use your version of this file under
 * the terms of any one of the MPL, the GPL or the LGPL.
 *
 * ***** END LICENSE BLOCK ***** */
package org.nrg.dcm;

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;

import javax.net.ssl.SSLContext;

import org.dcm4che2.data.DicomObject;
import org.dcm4che2.data.Tag;
import org.dcm4che2.data.UID;

import org.dcm4che2.net.ConfigurationException;
import org.dcm4che2.net.Association;
import org.dcm4che2.net.Device;
import org.dcm4che2.net.DataWriterAdapter;
import org.dcm4che2.net.NewThreadExecutor;
import org.dcm4che2.net.NetworkApplicationEntity;
import org.dcm4che2.net.DimseRSPHandler;
import org.dcm4che2.net.TransferCapability;

import org.apache.log4j.Logger;

/**
 * @author Kevin A. Archie <karchie@npg.wustl.edu>
 * Minimal DICOM Storage Service SCU
 */
public class DicomSender {
  // these three arrays lifted from DcmSnd
  private static final String[] IVLE_TS = { 
    UID.ImplicitVRLittleEndian,
    UID.ExplicitVRLittleEndian, 
    UID.ExplicitVRBigEndian,
  };

  private static final String[] EVLE_TS = {
    UID.ExplicitVRLittleEndian,
    UID.ImplicitVRLittleEndian,
    UID.ExplicitVRBigEndian, 
  };

  private static final String[] EVBE_TS = { 
    UID.ExplicitVRBigEndian,
    UID.ExplicitVRLittleEndian, 
    UID.ImplicitVRLittleEndian, 
  };

  private static final String DEVICE_NAME = "DicomSender";
  private static final String THREAD_EXECUTOR_NAME = "DicomSender";


  private final Logger logger = Logger.getLogger(DicomSender.class);

  private Association assoc;
  private final String[] tsuids;

  private final int priority = 0;

  private final NetworkApplicationEntity localAE, remoteAE;
  private final Device device;

  public DicomSender(final NetworkApplicationEntity localAE, final NetworkApplicationEntity remoteAE) {
    this.localAE = localAE;
    this.remoteAE = remoteAE;

    device = new Device(DEVICE_NAME);
    device.setNetworkApplicationEntity(this.localAE);
    device.setNetworkConnection(localAE.getNetworkConnection());

    final Collection<String> tsuids = new HashSet<String>();
    for (final TransferCapability tc : localAE.getTransferCapability()) {
      if (tc.isSCU()) {
        tsuids.addAll(Arrays.asList(tc.getTransferSyntax()));
      }
    }
    this.tsuids = tsuids.toArray(new String[0]);

    assoc = null;
  }


  private static InputStream openURI(final URI uri) throws IOException {
    final String scheme = uri.getScheme();
    if (null == scheme || "file".equals(scheme)) {
      return new FileInputStream(uri.getPath());
    } else if ("resource".equalsIgnoreCase(scheme)) {
      return DicomSender.class.getClassLoader().getResourceAsStream(uri.getPath());
    }
    try {
      return uri.toURL().openStream();
    } catch (MalformedURLException e) {
      // last-ditch attempt
      return new FileInputStream(uri.getPath());
    }
  }


  private static String toKeyStoreType(final String fname) {
    return null == fname ? null : fname.matches(".*\\.[pP]12\\Z") ? "PKCS12" : "JKS";
  }


  private static KeyStore loadKeyStore(final String uri, final char[] password)
  throws IOException, GeneralSecurityException {
    if (null == uri) return null;

    final KeyStore key = KeyStore.getInstance(toKeyStoreType(uri));
    final InputStream is;
    try {
      is = openURI(new URI(uri));
    } catch (URISyntaxException e) {
      throw new FileNotFoundException("invalid keystore URI " + e.getMessage());
    }
    try {
      key.load(is, password);
      return key;
    } finally {
      is.close();
    }
  }


  /**
   * Initialize a TLS connection with the given security information
   * @param keyStoreURL Location of keystore
   * @param keyStorePass Password for keystore
   * @param keyPass Password for key
   * @param trustStoreURL Location of trust store
   * @param trustStorePass Password for trust store
   * @throws IOException
   * @throws GeneralSecurityException
   */
  public void initTLS(final String keyStoreURL, final String keyStorePass, final String keyPass,
      final String trustStoreURL, final String trustStorePass) throws IOException,GeneralSecurityException {
    final char[] ksp = null == keyStorePass ? null : keyStorePass.toCharArray();
    final KeyStore keyStore = loadKeyStore(keyStoreURL, ksp);
    final char[] tsp = null == trustStorePass ? null : trustStorePass.toCharArray();
    final KeyStore trustStore = loadKeyStore(trustStoreURL, tsp);
    device.initTLS(keyStore, null == keyPass ? ksp : keyPass.toCharArray(), trustStore);
  }


  public void setSSLContext(final SSLContext context) {
    device.setSSLContext(context);
  }


  /**
   * Lifted from DcmSnd
   * @param available
   * @param tsuid
   * @return
   */
  private String selectTransferSyntax(String[] available, String tsuid) {
    if (UID.ImplicitVRLittleEndian.equals(tsuid))
      return selectTransferSyntax(available, IVLE_TS);
    if (UID.ExplicitVRLittleEndian.equals(tsuid))
      return selectTransferSyntax(available, EVLE_TS);
    if (UID.ExplicitVRBigEndian.equals(tsuid))
      return selectTransferSyntax(available, EVBE_TS);
    return tsuid;
  }

  /**
   * Lifted from DcmSnd
   * @param available
   * @param tsuids
   * @return
   */
  private String selectTransferSyntax(final String[] available, final String[] tsuids) {
    for (int i = 0; i < tsuids.length; i++)
      for (int j = 0; j < available.length; j++)
        if (available[j].equals(tsuids[i]))
          return available[j];
    return null;
  }


  private Association connect() throws ConfigurationException,IOException,InterruptedException {
    return localAE.connect(remoteAE, new NewThreadExecutor(THREAD_EXECUTOR_NAME));
  }


  public void send(final DicomObject o, String tsuid) throws IOException {
    if (null == assoc || !assoc.isReadyForDataTransfer()) {
      try {
        assoc = connect();
      } catch (ConfigurationException e) {
        logger.error("association configuration failed", e);
        throw new IOException("unable to configure association: " + e.getMessage());
      } catch (InterruptedException e) {
        logger.error("unable to (re)open association", e);
        throw new IOException("thread interrupted opening association: " + e.getMessage());
      }
    }

    // TODO: error checking
    final String cuid = o.getString(Tag.SOPClassUID);
    final String iuid = o.getString(Tag.SOPInstanceUID);

    // TODO: select transfer syntax
    tsuid = selectTransferSyntax(tsuids, tsuid);

    final DimseRSPHandler rsph = new DimseRSPHandler() {
      @Override
      public void onDimseRSP(Association as, DicomObject cmd, DicomObject data) {
        DicomSender.this.onDimseRSP(as, cmd, data);
      }
    };

    try {
      assoc.cstore(cuid, iuid, priority, new DataWriterAdapter(o), tsuid, rsph);
      assoc.waitForDimseRSP();
    } catch (InterruptedException e) {
      logger.error("send interrupted", e);
    }
  }


  public void close() {
    try {
      if (null != assoc) {
        assoc.release(false);
      }
    } catch (InterruptedException e) {
      logger.warn("release interrupted", e);
    }
  }


  public void abort() {
    assoc.abort();
  }

  // TODO: better warning and error handling
  private void onDimseRSP(final Association as, final DicomObject cmd, final DicomObject data) {
    final int status = cmd.getInt(Tag.Status);
    if (0 == status) return;  // normal return

    switch (status) {
    case 0: return;   //normal outcome

    case 0xB000:
      logger.warn("Coercion of Data Elements: " + cmd.getString(Tag.ErrorComment));
      break;

    case 0xB007:
      logger.warn("Data Set does not match SOP Class: " + cmd.getString(Tag.ErrorComment));
      break;

    case 0xB006:
      logger.warn("Elements Discarded: " + cmd.getString(Tag.ErrorComment));
      break;

    default:
      if (0xA700 == (status & 0xff00)) {
        logger.error("Refused: Out of Resources");
      } else if (0xA900 == (status & 0xff00)) {
        logger.error("Data Set does not match SOP class: " + cmd.getString(Tag.ErrorComment));
      } else if (0xC000 == (status & 0xf000)) {
        logger.error("Cannot understand: " + cmd.getString(Tag.ErrorComment));
      } else {
        logger.error(String.format("Unexpected RSP status %1$04x: %2s", status, cmd.getString(Tag.ErrorComment)));
      }
      break;
    }
  }
}
