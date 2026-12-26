import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import calendar.controller.CalController;
import calendar.controller.CalendarController;
import calendar.model.CalendarInterface;
import calendar.model.Event;
import calendar.model.exceptions.ConflictException;
import calendar.service.CalendarService;
import calendar.view.EventViewData;
import calendar.view.textbased.CalendarView;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

/**
 * Unit tests for the CalController.
 * This class uses mock implementations of CalendarView and CalendarModel
 * to verify that the controller correctly parses input and delegates tasks.
 * This suite is designed to achieve high branch and mutation coverage.
 */
public class CalControllerTest {

  private MockService mockService;
  private MockView mockView;

  /**
   * Helper method to create an InputStream from a series of command strings.
   * Each string is treated as a separate line of input.
   *
   * @param commands The commands to simulate.
   * @return An InputStream containing the commands.
   */
  private InputStream createInputStream(String... commands) {
    String input = String.join("\n", commands);
    return new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8));
  }

  /**
   * Helper method to initialize mocks and run the controller with given commands.
   *
   * @param commands The commands to run.
   */
  private void runCommands(String... commands) {
    InputStream in = createInputStream(commands);
    mockService = new MockService();
    mockView = new MockView();
    CalendarController controller = new CalController(mockService, mockView, in);
    controller.run();
  }

  private LocalDateTime ldt(String s) {
    return LocalDateTime.parse(s);
  }

  private LocalDate date(String s) {
    return LocalDate.parse(s);
  }

  @Test
  public void testExitCommand() {
    runCommands("exit");
    assertEquals("> ", mockView.getLog());
  }

  @Test
  public void testInvalidCommand() {

    runCommands("this is not a valid command", "exit");

    String log = mockView.getLog();
    assertTrue(log.startsWith("> "));
    assertTrue(log.contains("Invalid command."));
    assertTrue(log.endsWith("> "));
  }

  @Test
  public void testInvalidCommands() {
    runCommands("create calendar invalid\n"
        + "use calendar invalid\n"
        + "unknown command\n"
        + "exit\n");

    assertTrue(mockView.errorMessages.stream().anyMatch(msg ->
        msg.contains("Invalid create calendar format")));
  }

  @Test
  public void testEmptyInput() {
    runCommands("\nexit\n");
  }

  @Test
  public void testExceptionHandling() {
    runCommands("create calendar --name Test --timezone UTC\nexit\n");
  }

  @Test
  public void testHelpCommand() {
    runCommands("help", "exit");
    assertFalse(mockView.getLog().contains("ERROR:"));

  }

  @Test
  public void testCreateEventSimpleHappyPath() {

    runCommands("create event \"Team Meeting\" from 2025-11-20T10:00 to 2025-11-20T11:00", "exit");

    assertEquals("Team Meeting", mockService.lastSubject);
    assertEquals("2025-11-20T10:00", mockService.lastFromStr);
    assertEquals("2025-11-20T11:00", mockService.lastToStr);
    assertNull(mockService.lastRepeats);
    assertFalse(mockView.getLog().contains("ERROR:"));
  }

  @Test
  public void testCreateEventAllDayHappyPath() {
    runCommands("create event \"Conference\" on 2025-12-01", "exit");

    assertEquals("Conference", mockService.lastSubject);
    assertEquals("2025-12-01", mockService.lastOnStr);
    assertFalse(mockView.getLog().contains("ERROR:"));
  }

  @Test
  public void testCreateEventSeriesForTimes() {
    runCommands(
        "create event \"Weekly Sync\" from 2025-11-24T09:00 to 2025-11-24T09:30 repeats M for "
            + "4 times",
        "exit");

    assertEquals("Weekly Sync", mockService.lastSubject);
    assertEquals("2025-11-24T09:00", mockService.lastFromStr);
    assertEquals("M", mockService.lastRepeats);
    assertFalse(mockView.getLog().contains("ERROR:"));
  }

  @Test
  public void testCreateEventSeriesUntilDate() {

    runCommands(
        "create event \"Daily Standup\" from 2025-11-24T10:00 to 2025-11-24T10:15 repeats"
            + " MTWRF until 2025-11-28",
        "exit");

    assertEquals("Daily Standup", mockService.lastSubject);
    assertEquals("MTWRF", mockService.lastRepeats);
    assertEquals("2025-11-28", mockService.lastUntilStr);
    assertFalse(mockView.getLog().contains("ERROR:"));
  }

  @Test
  public void testCreateEventAllDayWithFrom() {
    runCommands("create event \"Bad Event\" on 2025-12-01 from 2025-12-01T10:00", "exit");

    assertNull(mockService.lastSubject);
    assertTrue(mockView.getLog().contains("ERROR:"));
  }

  @Test
  public void testCreateEventModelFailure() {

    mockService = new MockService();
    mockView = new MockView();

    mockService.setShouldThrow(new IllegalArgumentException("Event conflict detected"));
    String command = "create event \"Conflict Event\" from 2025-11-20T10:00 to 2025-11-20T11:00";
    InputStream in = createInputStream(command, "exit");
    CalendarController controller = new CalController(mockService, mockView, in);

    controller.run();

    assertTrue(
        mockView.getLog().contains("ERROR:"));
    assertTrue(mockView.getLog().contains("Event conflict detected"));
  }

  @Test
  public void testCreateEventModelThrowsRuntimeException() {
    mockService = new MockService();
    mockView = new MockView();

    mockService.setShouldThrow(new NullPointerException("Unexpected model crash"));
    String command = "create event \"Crash\" from 2025-11-20T10:00 to 2025-11-20T11:00";
    InputStream in = createInputStream(command, "exit");
    CalendarController controller = new CalController(mockService, mockView, in);

    controller.run();

    assertTrue(
        mockView.getLog().contains("Unexpected model crash"));
  }

  @Test
  public void testEditEventMissingFrom() {

    runCommands("edit event subject \"Test\" with \"New\"", "exit");
    assertNull(mockService.lastSubject);
    assertTrue(
        mockView.getLog().contains("Edit commands require 'from <start>' and 'with <newValue>'"));
  }

  @Test
  public void testEditEventMissingWith() {

    runCommands("edit event subject \"Test\" from 2025-11-20T10:00 to 2025-11-20T11:00", "exit");

    assertNull(mockService.lastSubject);
    assertTrue(
        mockView.getLog().contains("Edit commands require 'from <start>' and 'with <newValue>'"));
  }

  @Test
  public void testEditEventSingleMissingTo() {
    runCommands("edit event subject \"Test\" from 2025-11-20T10:00 with \"New\"", "exit");
    assertNull(mockService.lastSubject);
    assertTrue(mockView.getLog().contains("'edit event' command requires 'to <end>'"));
  }

  @Test
  public void testEditEventModelFailure() {

    mockService = new MockService();
    mockView = new MockView();

    mockService.setShouldThrow(new IllegalArgumentException("Edit failed: Event not found."));
    String command = "edit event subject \"Not Found\" from 2025-11-20T10:00"
        + " to 2025-11-20T11:00 with " + "\"New Name\"";
    InputStream in = createInputStream(command, "exit");
    CalendarController controller = new CalController(mockService, mockView, in);

    controller.run();
    assertTrue(
        mockView.getLog().contains("ERROR:"));
    assertTrue(mockView.getLog().contains("Edit failed: Event not found."));
  }

  @Test
  public void testParseCreateCalendarSuccess() {
    runCommands("create calendar --name \"Work\" --timezone \"America/New_York\"", "exit");

    assertEquals("Work", mockService.lastCalName);
    assertEquals("America/New_York", mockService.lastTimezone);
    assertTrue(mockView.getLog().contains("Calendar 'Work' created"));
  }

  @Test
  public void testCreateCalendarWithDifferentTimezone() {
    runCommands("create calendar --name \"Vacation\" --timezone \"Europe/Paris\"", "exit");

    assertEquals("Vacation", mockService.lastCalName);
    assertEquals("Europe/Paris", mockService.lastTimezone);
    assertTrue(mockView.getLog().contains("Calendar 'Vacation' created"));

    List<CalendarInterface> calendars = mockService.getAllCalendars();
    assertEquals(1, calendars.size());
    assertEquals("Vacation", calendars.get(0).getName());
    assertEquals(ZoneId.of("Europe/Paris"), calendars.get(0).getTimezone());
  }

  @Test
  public void testParseCreateCalendarFailsMissingArgs() {
    runCommands("create calendar \"Work\"", "exit");

    assertTrue(mockView.getLog().contains("Invalid create calendar format."));
    assertNull(mockService.lastCalName);
  }

  @Test
  public void testParseCreateCalendarFailsMissingNameFlag() {
    runCommands("create calendar --wrong \"Work\" --timezone \"America/New_York\"", "exit");

    assertTrue(mockView.getLog().contains("Missing or misplaced '--name' flag."));
    assertNull(mockService.lastCalName);
  }

  @Test
  public void testParseUseCalendarSuccess() {
    runCommands("use calendar --name \"Home\"", "exit");
    assertEquals("Home", mockService.lastCalName);
    assertTrue(mockView.getLog().contains("Now using calendar: Home"));
  }

  @Test
  public void testParseUseCalendarFailsMissingNameFlag() {
    runCommands("use calendar --wrong \"Home\"", "exit");
    assertTrue(mockView.getLog().contains("Missing or misplaced '--name' flag."));
    assertNull(mockService.lastCalName);
  }

  @Test
  public void testParseEditCalendarNameSuccess() {
    runCommands(
        "create calendar --name \"Work\" --timezone \"America/New_York\"",
        "edit calendar --name \"Work\" --property \"name\" \"Work-Office\"",
        "exit");

    assertEquals("Work", mockService.lastOldName);
    assertEquals("name", mockService.lastProperty);
    assertEquals("Work-Office", mockService.lastNewValueStr);

    List<CalendarInterface> calendars = mockService.getAllCalendars();
    assertEquals(1, calendars.size());
    assertEquals("Work-Office", calendars.get(0).getName());
  }

  @Test
  public void testParseEditCalendarTimezoneSuccess() {
    runCommands("edit calendar --name \"Home\" --property \"timezone\" \"Europe/London\"", "exit");
    assertEquals("Home", mockService.lastOldName);
    assertEquals("timezone", mockService.lastProperty);
    assertEquals("Europe/London", mockService.lastNewValueStr);
  }

  @Test
  public void testParseEditCalendarFailsBadFormat() {
    runCommands("edit calendar \"Work\" --property \"name\"", "exit");
    assertTrue(mockView.getLog().contains("Invalid edit calendar format."));
  }

  @Test
  public void testParseListCalendars() {
    runCommands("list calendars", "exit");
    assertTrue(mockService.listCalendarsCalled);
  }

  @Test
  public void testParseCopyEventSingleSuccess() {
    String cmd = "copy event \"Meeting\" on 2025-11-20T10:00 --target \"Home\" to 2025-12-01T14:00";
    runCommands(cmd, "exit");

    assertEquals("Meeting", mockService.lastEventName);
    assertEquals(ldt("2025-11-20T10:00"), mockService.lastStartDateTime);
    assertEquals("Home", mockService.lastCalName);
    assertTrue(mockView.getLog().contains("Event 'Meeting' copied"));
  }

  @Test
  public void testParseCopyEventSingleFailsBadFormat() {
    String cmd = "copy event \"Meeting\" on 2025-11-20T10:00";
    runCommands(cmd, "exit");

    String log = mockView.getLog();
    assertTrue(log.contains("Invalid format. Use: copy event <name> on"));
    assertNull(mockService.lastEventName);
  }

  @Test
  public void testParseCopyEventsOnSuccess() {
    String cmd = "copy events on 2025-11-20 --target \"Home\" to 2025-12-01";
    runCommands(cmd, "exit");

    assertEquals(date("2025-11-20"), mockService.lastDate);
    assertEquals("Home", mockService.lastCalName);
    assertTrue(mockView.getLog().contains("Events from 2025-11-20 copied"));
  }

  @Test
  public void testParseCopyEventsBetweenSuccess() {
    String cmd = "copy events between 2025-11-20 and 2025-11-30 --target \"Home\" to 2025-12-01";
    runCommands(cmd, "exit");

    assertEquals(date("2025-11-20"), mockService.lastDate);
    assertEquals(date("2025-11-30"), mockService.lastEndDate);
    assertEquals("Home", mockService.lastCalName);
    assertTrue(mockView.getLog().contains("Events between 2025-11-20 and 2025-11-30 copied"));
  }

  @Test
  public void testRunNoExitCommand() {
    runCommands("help", "list calendars");

    assertTrue(mockView.getLog().contains("Error: Command file finished without 'exit' command."));
  }

  @Test
  public void testRunEmptyInput() {
    runCommands("", "", "exit");
    assertEquals("> > > ", mockView.getLog());
  }

  @Test
  public void testPrintOnMissingDate() {

    runCommands("print events on", "exit");

    assertNull(mockService.lastOnStr);
    assertTrue(mockView.getLog().contains("Invalid print"));
  }

  @Test
  public void testShowStatusMissingDateTime() {
    runCommands("show status on", "exit");
    assertTrue(mockView.getLog().contains("ERROR:"));
  }

  @Test
  public void testExportCalMissingFilename() {
    runCommands("export cal", "exit");
    assertNull(mockService.lastFromStr);
    assertTrue(
        mockView.getLog().contains("ERROR:"));
  }

  @Test
  public void testParseCopyEventsOnFailsBadFormat() {
    String cmd = "copy events on 2025-11-20 --target \"Home\"";
    runCommands(cmd, "exit");

    String log = mockView.getLog();
    assertTrue(log.contains("Invalid format. Use: copy events on <date>"));
    assertNull(mockService.lastDate);
  }

  @Test
  public void testParseCopyEventsBetweenFailsBadFormat() {
    String cmd = "copy events between 2025-11-20 and 2025-11-30";
    runCommands(cmd, "exit");

    String log = mockView.getLog();
    assertTrue(log.contains("Invalid format. Use: copy events between <date> and <date>"));
    assertNull(mockService.lastDate);
  }

  @Test
  public void testParseEditEventFailsBadFormat() {
    String cmd = "edit event subject";
    runCommands(cmd, "exit");

    String log = mockView.getLog();
    assertTrue(log.contains("Invalid edit command format."));
    assertNull(mockService.lastSubject);
  }

  @Test
  public void testParsePrintOnFailsBadFormat() {
    String cmd = "print events on";
    runCommands(cmd, "exit");

    String log = mockView.getLog();
    assertTrue(log.contains("Invalid print on command format."));
    assertNull(mockService.lastDate);
  }

  @Test
  public void testParseExportFailsBadFormat() {
    String cmd = "export cal";
    runCommands(cmd, "exit");

    String log = mockView.getLog();
    assertTrue(log.contains("Invalid export command format."));
  }

  @Test
  public void testParseShowStatusFailsBadFormat() {
    String cmd = "show status on";
    runCommands(cmd, "exit");

    String log = mockView.getLog();
    assertTrue(log.contains("Invalid show status command format."));
    assertNull(mockService.lastDateTime);
  }

  @Test
  public void testParseEditCalendarFailsMissingPropertyFlag() {
    runCommands("edit calendar --name \"Work\" --badflag \"name\" \"New\"", "exit");

    String log = mockView.getLog();
    assertTrue(log.contains("Missing or misplaced '--property' flag."));
    assertNull(mockService.lastOldName);
  }

  @Test
  public void testParsePrintOnHappyPath() {
    runCommands("print events on 2025-11-20", "exit");

    String log = mockView.getLog();
    assertFalse(log.contains("ERROR:"));

    assertEquals(LocalDate.parse("2025-11-20"), mockService.lastDate);
  }

  @Test
  public void testParsePrintFromToHappyPath() {
    runCommands("print events from 2025-11-20T10:00 to 2025-11-20T11:00", "exit");

    String log = mockView.getLog();
    assertFalse(log.contains("ERROR:"));

    assertEquals(LocalDateTime.parse("2025-11-20T10:00"), mockService.lastStartDateTime);
    assertEquals(LocalDateTime.parse("2025-11-20T11:00"), mockService.lastEndDateTime);
  }

  @Test
  public void testParseExportHappyPath() {
    runCommands("export cal myFile.csv", "exit");

    String log = mockView.getLog();
    assertFalse(log.contains("ERROR:"));
  }

  @Test
  public void testParseShowStatusHappyPath() {
    runCommands("show status on 2025-11-20T10:00", "exit");

    String log = mockView.getLog();
    assertFalse(log.contains("ERROR:"));

    assertEquals(LocalDateTime.parse("2025-11-20T10:00"), mockService.lastDateTime);
  }

  /**
   * A mock CalendarView that logs all calls to its methods.
   */
  private static class MockView implements CalendarView {
    private final StringBuilder log = new StringBuilder();
    List<String> errorMessages = new ArrayList<>();

    public String getLog() {
      return log.toString();
    }

    @Override
    public void showMessage(String message) {
      log.append(message).append("\n");
    }

    @Override
    public void showError(String errorMessage) {
      log.append("ERROR: ").append(errorMessage).append("\n");
      errorMessages.add(errorMessage);
    }

    @Override
    public void showPrompt() {
      log.append("> ");
    }

    @Override
    public void showEvents(List<EventViewData> events) {
      log.append("showEvents: ").append(events.toString()).append("\n");
    }

    @Override
    public void showEventSchedule(List<EventViewData> events) {
      log.append("showEventSchedule: ").append(events.toString()).append("\n");
    }

    @Override
    public void showExportResult(String path) {
      log.append("exportResult: ").append(path).append("\n");
    }

    @Override
    public void showStatus(boolean isBusy) {
      log.append("status: ").append(isBusy ? "busy" : "available").append("\n");
    }

    @Override
    public void showHelp() {
      log.append("showHelp: called\n");
    }
  }

  /**
   * A mock for CalendarService. Implements the interface and saves
   * the arguments of the most recent call.
   */
  private static class MockService implements CalendarService {
    String lastSubject;
    String lastFromStr;
    String lastToStr;
    String lastOnStr;
    String lastDescription;
    String lastLocation;
    String lastRepeats;
    String lastUntilStr;
    String lastProperty;
    String lastNewValueStr;
    boolean lastIsPrivate;
    boolean lastSingleEventUpdate;
    boolean lastUpdateAll;
    Integer lastOccurrences;
    LocalDate lastDate;
    LocalDate lastEndDate;
    LocalDateTime lastDateTime;
    LocalDateTime lastStartDateTime;
    LocalDateTime lastEndDateTime;

    String lastCalName;
    String lastTimezone;
    String lastOldName;
    String lastEventName;
    LocalDate lastNewTargetDate;
    LocalDateTime lastNewTargetStartLdt;
    boolean listCalendarsCalled = false;

    private Exception exceptionToThrow = null;
    private List<Event> eventsToReturn = new ArrayList<>();
    private boolean busyToReturn = false;
    private String exportPathToReturn = "";
    private final List<CalendarInterface> calendars = new ArrayList<>();

    public void setShouldThrow(Exception e) {
      this.exceptionToThrow = e;
    }

    public void setReturnEvents(List<Event> events) {
      this.eventsToReturn = events;
    }

    public void setReturnBusy(boolean busy) {
      this.busyToReturn = busy;
    }

    public void setReturnExportPath(String path) {
      this.exportPathToReturn = path;
    }

    private void checkThrow() throws IllegalArgumentException, ConflictException {
      if (exceptionToThrow != null) {
        if (exceptionToThrow instanceof IllegalArgumentException) {
          throw (IllegalArgumentException) exceptionToThrow;
        }
        if (exceptionToThrow instanceof ConflictException) {
          throw (ConflictException) exceptionToThrow;
        }
        if (exceptionToThrow instanceof RuntimeException) {
          throw (RuntimeException) exceptionToThrow;
        }
      }
    }

    @Override
    public void createEvent(String subject, String fromStr, String toStr, String onStr,
                            String description, String location, boolean isPrivate,
                            String repeats, Integer occurrences, String untilStr)
        throws ConflictException, IllegalArgumentException {
      checkThrow();
      this.lastSubject = subject;
      this.lastFromStr = fromStr;
      this.lastToStr = toStr;
      this.lastOnStr = onStr;
      this.lastDescription = description;
      this.lastLocation = location;
      this.lastIsPrivate = isPrivate;
      this.lastRepeats = repeats;
      this.lastOccurrences = occurrences;
      this.lastUntilStr = untilStr;
    }

    @Override
    public void editEvent(String subject, String fromStr, String toStr,
                          String property, String newValueStr,
                          boolean singleEventUpdate, boolean updateAll) {
      checkThrow();
      this.lastSubject = subject;
      this.lastFromStr = fromStr;
      this.lastToStr = toStr;
      this.lastProperty = property;
      this.lastNewValueStr = newValueStr;
      this.lastSingleEventUpdate = singleEventUpdate;
      this.lastUpdateAll = updateAll;
    }

    @Override
    public List<Event> getEventsOn(LocalDate date) {
      this.lastDate = date;
      return eventsToReturn;
    }

    @Override
    public List<Event> getEventsBetween(LocalDateTime start, LocalDateTime end) {
      this.lastStartDateTime = start;
      this.lastEndDateTime = end;
      return eventsToReturn;
    }

    @Override
    public boolean isBusy(LocalDateTime dateTime) {
      this.lastDateTime = dateTime;
      return busyToReturn;
    }

    @Override
    public String getCsvData() {
      return "CSV_DATA";
    }

    @Override
    public String exportCalendar(String fileName) throws IOException {
      if (exceptionToThrow instanceof IOException) {
        throw (IOException) exceptionToThrow;
      }
      return exportPathToReturn;
    }

    @Override
    public Event findUniqueEvent(String subject, LocalDateTime start) {
      this.lastSubject = subject;
      this.lastStartDateTime = start;
      return null;
    }

    @Override
    public void createCalendar(String name, String timezone) throws IllegalArgumentException {
      checkThrow();
      this.lastCalName = name;
      this.lastTimezone = timezone;
      calendars.add(new MockCalendar(name, ZoneId.of(timezone)));
    }

    @Override
    public void useCalendar(String name) throws IllegalArgumentException {
      checkThrow();
      this.lastCalName = name;
    }

    @Override
    public String getCurrentCalendarName() {
      return "mock-calendar";
    }

    @Override
    public ZoneId getCurrentCalendarTimezone() {
      return ZoneId.systemDefault();
    }

    @Override
    public void editCalendarName(String oldName, String newName) throws IllegalArgumentException {
      checkThrow();
      this.lastOldName = oldName;
      this.lastNewValueStr = newName;
      this.lastProperty = "name";
      for (CalendarInterface cal : calendars) {
        if (cal.getName().equals(oldName)) {
          cal.setName(newName);
          return;
        }
      }
    }

    @Override
    public void editCalendarTimezone(String calendarName, String newTimezone)
        throws IllegalArgumentException {
      checkThrow();
      this.lastOldName = calendarName;
      this.lastNewValueStr = newTimezone;
      this.lastProperty = "timezone";
    }

    @Override
    public void updateEventTime(String subject, String currentStartStr, String newStartStr,
                                String newEndStr,
                                boolean singleEventUpdate, boolean updateAll) {
      checkThrow();
      this.lastSubject = subject;
      this.lastFromStr = currentStartStr;
      this.lastNewValueStr = newStartStr;
      this.lastSingleEventUpdate = singleEventUpdate;
      this.lastUpdateAll = updateAll;
    }

    @Override
    public List<CalendarInterface> getAllCalendars() {
      this.listCalendarsCalled = true;
      return calendars;
    }

    @Override
    public void copyEvent(String eventName, LocalDateTime eventStart, String targetCalName,
                          LocalDateTime newTargetStart) throws IllegalArgumentException {
      checkThrow();
      this.lastEventName = eventName;
      this.lastStartDateTime = eventStart;
      this.lastCalName = targetCalName;
      this.lastNewTargetStartLdt = newTargetStart;
    }

    @Override
    public void copyEventsOn(LocalDate date, String targetCalName, LocalDate newTargetDate)
        throws IllegalArgumentException {
      checkThrow();
      this.lastDate = date;
      this.lastCalName = targetCalName;
      this.lastNewTargetDate = newTargetDate;
    }

    @Override
    public void copyEventsBetween(LocalDate sourceStartDate, LocalDate sourceEndDate,
                                  String targetCalName, LocalDate newTimelineDate)
        throws IllegalArgumentException {
      checkThrow();
      this.lastDate = sourceStartDate;
      this.lastEndDate = sourceEndDate;
      this.lastCalName = targetCalName;
      this.lastNewTargetDate = newTimelineDate;
    }
  }

  private static class MockCalendar implements CalendarInterface {
    private String name;
    private ZoneId timezone;

    public MockCalendar(String name, ZoneId timezone) {
      this.name = name;
      this.timezone = timezone;
    }

    @Override
    public String getName() {
      return name;
    }

    @Override
    public void setName(String name) {
      this.name = name;
    }

    @Override
    public ZoneId getTimezone() {
      return timezone;
    }

    @Override
    public void setTimezone(ZoneId timezone) {
      this.timezone = timezone;
    }

    @Override
    public calendar.model.repository.EventRepository getEventRepository() {
      return null;
    }
  }
}
