package org.testng.osgi;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.Collections;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import org.testng.Assert;
import org.testng.annotations.Test;

/**
 * The 1.0.x line only adds OSGi metadata: its classes must stay those of the published 1.0.0, byte
 * for byte, so that TestNG 7.13.0 gets no behaviour change from it (testng#3643).
 *
 * <p>Specific to this maintenance branch. It holds when the build runs on JDK 11, the JDK that
 * built 1.0.0 and the one the build and release workflows use.
 */
public class ClassesUnchangedSince100IT {

  @Test
  public void classesAreThoseOf100() throws IOException {
    Map<String, byte[]> baseline = classes(jar("baseline.jar"));
    Map<String, byte[]> current = classes(jar("bundle.jar"));
    Assert.assertEquals(current.keySet(), baseline.keySet(), "class files added or removed");
    List<String> changed = new ArrayList<>();
    for (Map.Entry<String, byte[]> entry : baseline.entrySet()) {
      if (!Arrays.equals(entry.getValue(), current.get(entry.getKey()))) {
        changed.add(entry.getKey());
      }
    }
    Assert.assertTrue(changed.isEmpty(), "class files differ from 1.0.0: " + changed);
  }

  private static File jar(String property) {
    String path = System.getProperty(property);
    Assert.assertNotNull(path, property + " is not set; run through failsafe");
    File jar = new File(path);
    Assert.assertTrue(jar.isFile(), "missing " + jar);
    return jar;
  }

  private static Map<String, byte[]> classes(File jar) throws IOException {
    Map<String, byte[]> result = new TreeMap<>();
    try (JarFile file = new JarFile(jar)) {
      for (JarEntry entry : Collections.list(file.entries())) {
        if (entry.getName().endsWith(".class")) {
          try (InputStream in = file.getInputStream(entry)) {
            result.put(entry.getName(), in.readAllBytes());
          }
        }
      }
    }
    return result;
  }
}
