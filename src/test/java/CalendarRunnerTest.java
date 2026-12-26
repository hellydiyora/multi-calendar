import static org.junit.Assert.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

/**
 * Test file for CalendarRunner class.
 */
public class CalendarRunnerTest {

  private final ByteArrayOutputStream outContent = new ByteArrayOutputStream();
  private final ByteArrayOutputStream errContent = new ByteArrayOutputStream();
  private final PrintStream originalOut = System.out;
  private final PrintStream originalErr = System.err;
  private final InputStream originalIn = System.in;

  /**
   * Set up to run before each test.
   */
  @Before
  public void setUpStreams() {
    System.setOut(new PrintStream(outContent));
    System.setErr(new PrintStream(errContent));
  }

  /**
   * Set up to run after each test.
   */
  @After
  public void restoreStreams() {
    System.setOut(originalOut);
    System.setErr(originalErr);
    System.setIn(originalIn);
  }

  @Test
  public void testMainInteractive() {
    String input = "exit\n";
    System.setIn(new ByteArrayInputStream(input.getBytes()));

    CalendarRunner.main(new String[] { "--mode", "interactive" });

    assertTrue(outContent.toString().contains(">"));
  }

  @Test
  public void testMainInvalidArgs() {
    CalendarRunner.main(new String[] { "invalid" });
    assertTrue(errContent.toString().contains("Usage: java CalendarRunner"));
  }

  @Test
  public void testMainHeadlessFileNotFound() {
    CalendarRunner.main(new String[] { "--mode", "headless", "nonexistent.txt" });
    assertTrue(errContent.toString().contains("Error: Command file not found"));
  }

  @Test
  public void testMainInvalidMode() {
    CalendarRunner.main(new String[] { "--mode", "invalidmode" });
    assertTrue(errContent.toString().contains("Usage: java CalendarRunner"));
  }

  @Test
  public void testMainMultipleInvalidArguments() {
    CalendarRunner.main(new String[] { "arg1", "arg2", "arg3" });
    assertTrue(errContent.toString().contains("Usage: java CalendarRunner"));
  }
}