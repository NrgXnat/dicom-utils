/**
 * Copyright (c) 2008 Washington University
 */
package org.nrg.dcm;

import junit.framework.TestCase;

import java.util.Collection;
import java.util.Arrays;


/**
 * @author Kevin A. Archie <karchie@npg.wustl.edu>
 *
 */
public class DicomUtilsTest extends TestCase {

  /**
   * Test method for {@link org.nrg.dcm.DicomUtils#getStringWithDefault(org.dcm4che2.data.DicomObject, int, java.lang.String)}.
   */
  public void testGetStringWithDefault() {
    // fail("Not yet implemented");
  }

  /**
   * Test method for {@link org.nrg.dcm.DicomUtils#getStringRequired(org.dcm4che2.data.DicomObject, int)}.
   */
  public void testGetStringRequired() {
    // fail("Not yet implemented");
  }

  /**
   * Test method for {@link org.nrg.dcm.DicomUtils#join(java.lang.StringBuilder, java.util.Collection, java.lang.String)}.
   */
  public void testJoin() {
    final Collection<String> c = Arrays.asList(new String[]{"1", "2", "3"});
    final StringBuilder sb = new StringBuilder();
    DicomUtils.join(sb, c, ", ");
    assertEquals("1, 2, 3", sb.toString());
  }

  /**
   * Test method for {@link org.nrg.dcm.DicomUtils#stripTrailingChars(java.lang.StringBuilder, char)}.
   */
  public void testStripTrailingChars() {
    assertEquals("x", DicomUtils.stripTrailingChars(new StringBuilder("xyy"), 'y').toString());
    assertEquals("", DicomUtils.stripTrailingChars(new StringBuilder("yy"), 'y').toString());
    assertEquals("yx", DicomUtils.stripTrailingChars(new StringBuilder("yxyyy"), 'y').toString());
    assertEquals("yx", DicomUtils.stripTrailingChars(new StringBuilder("yx"), 'y').toString());
    
    assertEquals("x", DicomUtils.stripTrailingChars("xyy", 'y'));
  }
}
