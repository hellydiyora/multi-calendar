import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import calendar.view.EventViewData;
import calendar.view.textbased.CalView;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.Before;
import org.junit.Test;

/**
 * Test class for CalView.
 * Tests all display methods to ensure correct output formatting.
 */
public class CalViewTest {

  private ByteArrayOutputStream outputStream;
  private ByteArrayOutputStream errorStream;
  private CalView view;

  /**
   * Setup to use before every test.
   */
  @Before
  public void setUp() {
    outputStream = new ByteArrayOutputStream();
    errorStream = new ByteArrayOutputStream();
    PrintStream printStream = new PrintStream(outputStream);
    System.setErr(new PrintStream(errorStream));
    view = new CalView(printStream);
  }

  @Test
  public void testShowMessage() {
    view.showMessage("Test message");
    String output = outputStream.toString();
    assertTrue(output.contains("Test message"));
  }

  @Test
  public void testShowMessageEmpty() {
    view.showMessage("");
    String output = outputStream.toString();
    assertTrue(output.length() > 0);
  }

  @Test
  public void testShowError() {
    view.showError("Error occurred");
    String error = errorStream.toString();
    assertTrue(error.contains("Error occurred"));
    assertTrue(error.contains("Oh no! An error occurred"));
  }

  @Test
  public void testShowErrorEmpty() {
    view.showError("");
    String error = errorStream.toString();
    assertTrue(error.contains("Oh no! An error occurred"));
  }

  @Test
  public void testShowPrompt() {
    view.showPrompt();
    String output = outputStream.toString();
    assertTrue(output.contains(">"));
  }

  @Test
  public void testShowEventsEmpty() {
    List<EventViewData> events = new ArrayList<>();
    view.showEvents(events);
    String output = outputStream.toString();
    assertTrue(output.contains("Your schedule is clear"));
  }

  @Test
  public void testShowEventsSingle() {
    EventViewData event =
        new EventViewData("Meeting", java.time.Instant.parse("2025-01-15T10:00:00Z"),
            java.time.Instant.parse("2025-01-15T11:00:00Z"), "", "Room 101", false, null, false);

    List<EventViewData> events = List.of(event);
    view.showEvents(events);

    String output = outputStream.toString();
    assertTrue(output.contains("Here are the events for this day:"));
    assertTrue(output.contains("Meeting"));
    assertTrue(output.contains("at Room 101"));
    assertTrue(output.contains("2025-01-15T10:00"));
  }

  @Test
  public void testShowEventsNoLocation() {
    EventViewData event =
        new EventViewData("Meeting", java.time.Instant.parse("2025-01-15T10:00:00Z"),
            java.time.Instant.parse("2025-01-15T11:00:00Z"), "", "", false, null, false);

    List<EventViewData> events = List.of(event);
    view.showEvents(events);

    String output = outputStream.toString();
    assertTrue(output.contains("Meeting"));
    assertFalse(output.contains(" at "));
  }

  @Test
  public void testShowEventScheduleEmpty() {
    List<EventViewData> events = new ArrayList<>();
    view.showEventSchedule(events);
    String output = outputStream.toString();
    assertTrue(output.contains("No events found in that time range"));
  }

  @Test
  public void testShowEventScheduleSingle() {
    EventViewData event =
        new EventViewData("Conference", java.time.Instant.parse("2025-01-15T10:00:00Z"),
            java.time.Instant.parse("2025-01-15T11:00:00Z"), "", "Convention Center", false, null,
            false);

    List<EventViewData> events = List.of(event);
    view.showEventSchedule(events);

    String output = outputStream.toString();
    assertTrue(output.contains("Found the following events in that range:"));
    assertTrue(output.contains("Conference"));
    assertTrue(output.contains("Starts: 2025-01-15T10:00"));
    assertTrue(output.contains("Ends: 2025-01-15T11:00"));
  }

  @Test
  public void testShowEventScheduleMultiple() {
    EventViewData event1 = new EventViewData("Morning Standup",
        java.time.Instant.parse("2025-01-15T10:00:00Z"),
        java.time.Instant.parse("2025-01-15T11:00:00Z"), "", "", false,
        null, false);

    EventViewData event2 = new EventViewData("Client Call",
        java.time.Instant.parse("2025-01-16T14:00:00Z"),
        java.time.Instant.parse("2025-01-16T15:30:00Z"), "", "", false,
        null, false);

    EventViewData event3 = new EventViewData("Code Review",
        java.time.Instant.parse("2025-01-17T09:00:00Z"),
        java.time.Instant.parse("2025-01-17T10:00:00Z"), "", "", false,
        null, false);

    List<EventViewData> events = Arrays.asList(event1, event2, event3);
    view.showEventSchedule(events);

    String output = outputStream.toString();
    assertTrue(output.contains("Morning Standup"));
    assertTrue(output.contains("Client Call"));
    assertTrue(output.contains("Code Review"));
  }

  @Test
  public void testShowExportResult() {
    String testPath = "/home/user/calendar/export.csv";
    view.showExportResult(testPath);

    String output = outputStream.toString();
    assertTrue(output.contains("Success"));
    assertTrue(output.contains(testPath));
  }

  @Test
  public void testShowExportResultWindowsPath() {
    String testPath = "C:\\Users\\Documents\\calendar.csv";
    view.showExportResult(testPath);

    String output = outputStream.toString();
    assertTrue(output.contains(testPath));
  }

  @Test
  public void testShowStatusBusy() {
    view.showStatus(true);
    String output = outputStream.toString();
    assertTrue(output.contains("BUSY"));
  }

  @Test
  public void testShowStatusAvailable() {
    view.showStatus(false);
    String output = outputStream.toString();
    assertTrue(output.contains("AVAILABLE"));
  }

  @Test
  public void testShowEventsWithNullLocation() {
    LocalDateTime start = LocalDateTime.of(2025, 1, 15, 10, 0);
    LocalDateTime end = LocalDateTime.of(2025, 1, 15, 11, 0);
    EventViewData event =
        new EventViewData("Meeting", java.time.Instant.parse("2025-01-15T10:00:00Z"),
            java.time.Instant.parse("2025-01-15T11:00:00Z"), "", "", false, null, false);

    List<EventViewData> events = List.of(event);
    view.showEvents(events);

    String output = outputStream.toString();
    assertTrue(output.contains("Meeting"));
  }

  @Test
  public void testMultipleShowMessageCalls() {
    view.showMessage("First message");
    view.showMessage("Second message");
    view.showMessage("Third message");

    String output = outputStream.toString();
    assertTrue(output.contains("First message"));
    assertTrue(output.contains("Second message"));
    assertTrue(output.contains("Third message"));
  }

  @Test
  public void testMultipleShowErrorCalls() {
    view.showError("First error");
    view.showError("Second error");

    String error = errorStream.toString();
    assertTrue(error.contains("First error"));
    assertTrue(error.contains("Second error"));
  }

  @Test
  public void testShowEventsWithSpecialCharacters() {
    LocalDateTime start = LocalDateTime.of(2025, 1, 15, 10, 0);
    LocalDateTime end = LocalDateTime.of(2025, 1, 15, 11, 0);
    EventViewData event = new EventViewData("Team & Client Meeting!",
        java.time.Instant.parse("2025-01-15T10:00:00Z"),
        java.time.Instant.parse("2025-01-15T11:00:00Z"),
        "", "Room #42", false, null, false);

    List<EventViewData> events = List.of(event);
    view.showEvents(events);

    String output = outputStream.toString();
    System.out.println(output);
    assertTrue(output.contains("Team & Client Meeting!"));
    assertTrue(output.contains("Room #42"));
  }

  @Test
  public void testShowStatusMultipleCalls() {
    view.showStatus(true);
    view.showStatus(false);
    view.showStatus(true);

    String output = outputStream.toString();
    int busyCount = output.split("BUSY", -1).length - 1;
    int availableCount = output.split("AVAILABLE", -1).length - 1;

    assertEquals(2, busyCount);
    assertEquals(1, availableCount);
  }

  @Test
  public void testShowEventScheduleWithTimes() {
    LocalDateTime start = LocalDateTime.of(2025, 1, 15, 10,
        30);
    LocalDateTime end = LocalDateTime.of(2025, 1, 15, 11, 45);
    EventViewData event = new EventViewData("Project Meeting",
        java.time.Instant.parse("2025-01-15T10:30:00Z"),
        java.time.Instant.parse("2025-01-15T11:45:00Z"), "Q1 Review",
        "", false, null, false);

    List<EventViewData> events = List.of(event);
    view.showEventSchedule(events);

    String output = outputStream.toString();
    assertTrue(output.contains("Project Meeting"));
    assertTrue(output.contains("2025"));
  }

  @Test
  public void testShowEventsOutputFormat() {
    LocalDateTime start = LocalDateTime.of(2025, 3, 20, 9, 0);
    LocalDateTime end = LocalDateTime.of(2025, 3, 20, 10, 0);
    EventViewData event = new EventViewData("Daily Standup",
        java.time.Instant.parse("2025-03-20T09:00:00Z"),
        java.time.Instant.parse("2025-03-20T10:00:00Z"), "", "", false,
        null, false);
    List<EventViewData> events = List.of(event);
    view.showEvents(events);

    String output = outputStream.toString();
    assertTrue(output.contains("Daily Standup"));
    assertTrue(output.contains("from"));
    assertTrue(output.contains("to"));
  }

  @Test
  public void testShowPromptFormat() {
    view.showPrompt();
    String output = outputStream.toString();
    assertTrue(!output.endsWith("\n") || output.trim().length() > 0);
  }

  @Test
  public void testShowErrorGoesToStderr() {
    view.showError("Critical error");

    String stdOut = outputStream.toString();
    String stdErr = errorStream.toString();

    assertTrue(stdErr.contains("Critical error"));
    assertEquals("", stdOut);
  }

  @Test
  public void testShowHelpContainsAllProperties() {
    view.showHelp();
    String output = outputStream.toString();

    assertTrue(output.contains("subject"));
    assertTrue(output.contains("start"));
    assertTrue(output.contains("end"));
    assertTrue(output.contains("description"));
    assertTrue(output.contains("location"));
    assertTrue(output.contains("status"));

    assertTrue(output.contains("<property> can be one of:"));
    assertTrue(output.contains("- subject (string)"));
    assertTrue(output.contains("- start (dateStringTtimeString)"));
    assertTrue(output.contains("- end (dateStringTtimeString)"));
    assertTrue(output.contains("- description (string)"));
    assertTrue(output.contains("- location (string)"));
    assertTrue(output.contains("- status (string, e.g., \"private\")"));
  }

  @Test
  public void testShowHelpContainsDateFormats() {
    view.showHelp();
    String output = outputStream.toString();

    assertTrue(output.contains("YYYY-MM-DD"));
    assertTrue(output.contains("M, T, W, R, F, S, U"));
    assertTrue(output.contains("Format: <dateStringTtimeString> = \"YYYY-MM-DDThh:mm\""));
  }

  @Test
  public void testShowHelpContainsNoteAboutQuotes() {
    view.showHelp();
    String output = outputStream.toString();

    assertTrue(output.contains("Note: For all 'create' commands, subjects with multiple words"));
    assertTrue(output.contains("must be enclosed in \"double quotes\"."));
  }

  @Test
  public void testShowHelpContainsCommandExamples() {
    view.showHelp();
    String output = outputStream.toString();

    assertTrue(output.contains("<eventSubject>"));
    assertTrue(output.contains("<dateString>"));
    assertTrue(output.contains("<dateStringTtimeString>"));
    assertTrue(output.contains("<weekdays>"));
    assertTrue(output.contains("<N>"));
    assertTrue(output.contains("<property>"));
    assertTrue(output.contains("<subject>"));
    assertTrue(output.contains("<newValue>"));
    assertTrue(output.contains("fileName.csv"));
  }

  @Test
  public void testShowHelpFormattingAndStructure() {
    view.showHelp();
    String output = outputStream.toString();

    assertTrue(output.startsWith("📅"));

    assertTrue(output.endsWith("----------------------------------------\n"));

    String[] lines = output.split("\n");

    assertTrue("Help should have many lines", lines.length > 60);

    boolean hasCreatingEventsHeader = false;
    boolean hasEditingEventsHeader = false;
    boolean hasQueriesHeader = false;
    boolean hasMiscellaneousHeader = false;

    for (String line : lines) {
      if (line.contains("--- Creating Events ---")) {
        hasCreatingEventsHeader = true;
      }
      if (line.contains("--- Editing Events ---")) {
        hasEditingEventsHeader = true;
      }
      if (line.contains("--- Queries ---")) {
        hasQueriesHeader = true;
      }
      if (line.contains("--- Miscellaneous ---")) {
        hasMiscellaneousHeader = true;
      }
    }

    assertTrue("Should have Creating Events header", hasCreatingEventsHeader);
    assertTrue("Should have Editing Events header", hasEditingEventsHeader);
    assertTrue("Should have Queries header", hasQueriesHeader);
    assertTrue("Should have Miscellaneous header", hasMiscellaneousHeader);
  }

  @Test
  public void testShowHelpEndsWithBlankLine() {
    view.showHelp();
    String output = outputStream.toString();

    assertTrue(output.contains("----------------------------------------"));

    assertTrue("Help should end with newline", output.endsWith("\n"));

    String[] lines = output.split("\n", -1);

    int separatorIndex = -1;
    for (int i = 0; i < lines.length; i++) {
      if (lines[i].contains("----------------------------------------")) {
        separatorIndex = i;
        break;
      }
    }

    assertTrue("Separator line should be found", separatorIndex >= 0);

    assertTrue("Should have content after separator", separatorIndex < lines.length - 1);
  }

  @Test
  public void testShowHelpContainsNewCalendarCommands() {
    view.showHelp();
    String output = outputStream.toString();

    assertTrue(output.contains("--- Managing Calendars ---"));
    assertTrue(output.contains("create calendar <calendarName> --timezone <timezone>"));
    assertTrue(output.contains("use calendar <calendarName>"));
    assertTrue(output.contains("edit series <property> <subject> from <start> with <newValue>"));
    assertTrue(output.contains("list calendars"));
  }

  @Test
  public void testShowHelpContainsNewCopyCommands() {
    view.showHelp();
    String output = outputStream.toString();

    assertTrue(output.contains("--- Copying Events ---"));
    assertTrue(output.contains("copy event <name> on <datetime>"
        + " --target <calName> to <datetime>"));
    assertTrue(output.contains("copy events on <date> --target <calName> to <date>"));
    assertTrue(output.contains("copy events between"
        + " <date> and <date> --target <calName> to <date>"));
  }

  @Test
  public void testShowPromptWithContext() {
    String context = "WorkCalendar";
    view.setCurrentCalendarContext(context);
    view.showPrompt();
    String output = outputStream.toString();

    assertEquals("[" + context + "] > ", output);
  }

  @Test
  public void testShowHelpStaticLineCoverage() {
    view.showHelp();
    String output = outputStream.toString();

    assertTrue(output.contains("📅 --- Calendar Command Reference --- 📅"));
    assertTrue(output.contains("Note: All events are created in the currently active calendar."));
    assertTrue(output.contains("Note: Copies events from the ACTIVE calendar to "
        + "a target calendar."));
    assertTrue(output.contains("1. Creates a new calendar with a unique name and timezone."));
    assertTrue(output.contains("   Example: create calendar Work America/New_York"));
    assertTrue(output.contains("2. Switches to a different calendar for subsequent operations."));
    assertTrue(output.contains("   Example: use calendar Personal"));
    assertTrue(output.contains("3. Lists all available calendars (active calendar "
        + "marked with *)."));
    assertTrue(output.contains("4. Edits a calendar's name or timezone."));
    assertTrue(output.contains("   <prop> = name | timezone"));
    assertTrue(output.contains("   Example: edit calendar timezone Work with America/Los_Angeles"));
    assertTrue(output.contains("1. Creates a single event."));
    assertTrue(output.contains("2. Creates a series repeating N times on specific weekdays."));
    assertTrue(output.contains("   <weekdays> = sequence of M, T, W, R, F, S, U (e.g., MRU)"));
    assertTrue(output.contains("3. Creates a series repeating until a specific date "
        + "(inclusive)."));
    assertTrue(output.contains("4. Creates a single all-day event."));
    assertTrue(output.contains("1. Edits a single instance of an event."));
    assertTrue(output.contains("2. Edits the event at <start> and all future instances in "
        + "its series."));
    assertTrue(output.contains("3. Edits all instances in a series (past, present, future)."));
    assertTrue(output.contains("     - status (string, e.g., \"private\")"));
    assertTrue(output.contains("1. Prints a bulleted list of all events on that day."));
    assertTrue(output.contains("2. Prints events that (partly or fully) lie in the given "
        + "interval."));
    assertTrue(output.contains("1. Copies a single event to a new date/time in a target "
        + "calendar."));
    assertTrue(output.contains("   Example: copy event \"Meeting\" on 2025-11-20T10:00 "
        + "--target \"Home\" to 2025-12-01T14:00"));
    assertTrue(output.contains("2. Copies all events on one date to a new date "
        + "(with timezone conversion)."));
    assertTrue(output.contains("   Example: copy events on 2025-11-20 --target \"Home\" "
        + "to 2025-12-01"));
    assertTrue(output.contains("3. Copies all events in a date range to a new timeline "
        + "(preserves series & timezone)."));
    assertTrue(output.contains("   Example: copy events between 2025-11-20 and "
        + "2025-11-30 --target \"Home\" to 2025-12-01"));
    assertTrue(output.contains("1. Exports the current calendar to a file (CSV or iCal format)."));
    assertTrue(output.contains("   export cal fileName.ical "));
    assertTrue(output.contains("2. Prints if you are 'busy' or 'available' at the given time."));
    assertTrue(output.contains("   show status on <dateStringTtimeString>"));
    assertTrue(output.contains("3. Displays this help menu."));
    assertTrue(output.contains("   help"));
    assertTrue(output.contains("4. Exits the application."));
    assertTrue(output.contains("   exit"));
    assertTrue(output.contains("----------------------------------------"));

    assertTrue(output.contains("   edit calendar --name <name> --property <prop> <value>"));

    assertTrue(output.contains("   create event <eventSubject> from <dateStringTtimeString> to "
        + "<dateStringTtimeString>"));
    assertTrue(output.contains("   create event <eventSubject> from <start> to <end> repeats "
        + "<weekdays> for <N> times"));
    assertTrue(output.contains("   create event <eventSubject> from <start> to <end> repeats "
        + "<weekdays> until <dateString>"));
    assertTrue(output.contains("   create event <eventSubject> on <dateString>"));

    assertTrue(output.contains("   edit event <property> <subject> from <start> to <end> with "
        + "<newValue>"));
    assertTrue(output.contains("   edit events <property> <subject> from <start> with <newValue>"));
    assertTrue(output.contains("   edit series <property> <subject> from <start> with <newValue>"));

    assertTrue(output.contains("   print events on <dateString>"));
    assertTrue(output.contains("   print events from <dateStringTtimeString> to "
        + "<dateStringTtimeString>"));
  }

  @Test
  public void testShowHelpSpecificLineAssertions() {

    view.showHelp();
    String output = outputStream.toString();

    assertTrue(output.contains("📅 --- Calendar Command Reference --- 📅"));
    assertTrue(output.contains("   Example: create calendar Work America/New_York"));
    assertTrue(output.contains("   Example: use calendar Personal"));
    assertTrue(output.contains("   <prop> = name | timezone"));
    assertTrue(output.contains("   Example: edit calendar timezone Work with "
        + "America/Los_Angeles"));
    assertTrue(output.contains("   <weekdays> = sequence of M, T, W, R, F, S, U (e.g., MRU)"));
    assertTrue(output.contains("   Example: copy event \"Meeting\" on 2025-11-20T10:00 "
        + "--target \"Home\" to 2025-12-01T14:00"));
    assertTrue(output.contains("   Example: copy events on 2025-11-20 --target \"Home\" "
        + "to 2025-12-01"));
    assertTrue(output.contains("   Example: copy events between 2025-11-20 and 2025-11-30 "
        + "--target \"Home\" to 2025-12-01"));
    assertTrue(output.contains("   export cal fileName.ical "));
    assertTrue(output.contains("   help"));
    assertTrue(output.contains("   exit"));
    assertTrue(output.contains("----------------------------------------"));
  }
}