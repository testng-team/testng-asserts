package org.testng.osgi;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.spi.ToolProvider;
import java.util.stream.Stream;
import org.assertj.core.api.Assertions;
import org.opentest4j.MultipleFailuresError;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;
import org.testng.asserts.Assert;

/**
 * Links the packaged jar and its dependencies into a Java image, then uses the assertions there.
 * jlink refuses automatic modules, so this fails when this jar or a dependency becomes one.
 *
 * <p>The image has no Byte Buddy, because AssertJ declares it as optional: the assertions, {@code
 * SoftAssert} included, must work without it.
 */
public class JlinkIT {

  private Path work;

  @BeforeClass
  public void createWorkFolder() throws IOException {
    work = Files.createTempDirectory("testng-asserts-jlink");
  }

  @AfterClass(alwaysRun = true)
  public void deleteWorkFolder() throws IOException {
    try (Stream<Path> paths = Files.walk(work)) {
      for (Path path : (Iterable<Path>) paths.sorted(Comparator.reverseOrder())::iterator) {
        Files.delete(path);
      }
    }
  }

  @Test
  public void anImageRunsTheAssertions() throws Exception {
    Path sources = Files.createDirectories(work.resolve("src/app"));
    Path descriptor =
        Files.write(
            work.resolve("src/module-info.java"),
            List.of("module app { requires org.testng.asserts; }"));
    Path main =
        Files.write(
            sources.resolve("Main.java"),
            List.of(
                "package app;",
                "import org.testng.asserts.*;",
                "public class Main {",
                "  public static void main(String[] args) {",
                "    Assert.assertEquals(\"a\", \"a\");",
                "    Assert.assertNotNull(args);",
                "    SoftAssert soft = new SoftAssert();",
                "    soft.fail(\"first\");",
                "    AssertionError error =",
                "        Assert.expectThrows(AssertionError.class, soft::assertAll);",
                "    System.out.println(\"FAILURES \" + error.getSuppressed().length);",
                "  }",
                "}"));
    String modulePath =
        String.join(
            File.pathSeparator,
            System.getProperty("bundle.jar"),
            jarOf(Assertions.class),
            jarOf(MultipleFailuresError.class));
    String classes = work.resolve("classes").toString();
    run("javac", "-p", modulePath, "-d", classes, descriptor.toString(), main.toString());

    Path image = work.resolve("image");
    run(
        "jlink",
        "--module-path",
        modulePath + File.pathSeparator + classes,
        "--add-modules",
        "app",
        "--output",
        image.toString());

    Path log = work.resolve("main.log");
    Process process =
        new ProcessBuilder(image.resolve("bin/java").toString(), "-m", "app/app.Main")
            .redirectErrorStream(true)
            .redirectOutput(log.toFile())
            .start();
    boolean finished = process.waitFor(1, TimeUnit.MINUTES);
    if (!finished) {
      process.destroyForcibly().waitFor();
    }
    String output = new String(Files.readAllBytes(log), StandardCharsets.UTF_8);
    Assert.assertTrue(finished, "still running after one minute: " + output);
    Assert.assertEquals(process.exitValue(), 0, output);
    Assert.assertTrue(output.contains("FAILURES 1"), output);
  }

  private static void run(String tool, String... arguments) {
    StringWriter output = new StringWriter();
    PrintWriter writer = new PrintWriter(output);
    int exitCode = ToolProvider.findFirst(tool).orElseThrow().run(writer, writer, arguments);
    Assert.assertEquals(exitCode, 0, tool + ": " + output);
  }

  private static String jarOf(Class<?> type) throws URISyntaxException {
    return Path.of(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toString();
  }
}
