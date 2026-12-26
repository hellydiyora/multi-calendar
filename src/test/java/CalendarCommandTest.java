import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import calendar.command.CopyEventSingleCommand;
import calendar.command.CopyEventsBetweenCommand;
import calendar.command.CopyEventsOnCommand;
import calendar.command.CreateCalendarCommand;
import calendar.command.CreateEventCommand;
import calendar.command.EditCalendarCommand;
import calendar.command.EditEventCommand;
import calendar.command.ExportCalendarCommand;
import calendar.command.HelpCommand;
import calendar.command.ListCalendarsCommand;
import calendar.command.PrintEventsCommand;
import calendar.command.ShowStatusCommand;
import calendar.command.UseCalendarCommand;
import calendar.model.Calendar;
import calendar.model.CalendarEvent;
import calendar.model.CalendarInterface;
import calendar.model.Event;
import calendar.model.exceptions.ConflictException;
import calendar.service.CalendarService;
import calendar.view.EventViewData;
import calendar.view.textbased.CalendarView;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.Before;
import org.junit.Test;

/**
 * Test file for Calendar command file.
 */
public class CalendarCommandTest {

  private MockService mockService;
  private MockView mockView;

  private LocalDateTime ldt(String s) {
    return LocalDateTime.parse(s);
  }

  private LocalDate ld(String s) {
    return LocalDate.parse(s);
  }

  /**
   * Set up to run before each test.
   */
  @Before
  public void setUp() {
    mockService = new MockService();
    mockView = new MockView();
  }

  @Test
  public void testCreateCalendarCommandSuccess() {
    CreateCalendarCommand command = new CreateCalendarCommand("Work", "UTC");
    command.execute(mockService, mockView);

    assertEquals("Work", mockService.lastCalName);
    assertEquals("UTC", mockService.lastTimezone);
    assertTrue(mockView.getLog().contains("Calendar 'Work' created successfully"));
  }

  @Test
  public void testCreateCalendarCommandServiceFailure() {
    mockService.setExceptionToThrow(new IllegalArgumentException("Already exists"));

    CreateCalendarCommand command = new CreateCalendarCommand("Work", "UTC");
    command.execute(mockService, mockView);

    assertTrue(mockView.getLog().contains("Error: Already exists"));
  }

  @Test
  public void testUseCalendarCommandSuccess() {
    mockService.setTimezoneToReturn(ZoneId.of("UTC"));

    UseCalendarCommand command = new UseCalendarCommand("Home");
    command.execute(mockService, mockView);

    assertEquals("Home", mockService.lastCalName);
    assertTrue(mockView.getLog().contains("Now using calendar: Home (Timezone: UTC)"));
  }

  @Test
  public void testUseCalendarCommandServiceFailure() {
    mockService.setExceptionToThrow(new IllegalArgumentException("Not found"));

    UseCalendarCommand command = new UseCalendarCommand("Home");
    command.execute(mockService, mockView);

    assertTrue(mockView.getLog().contains("Error: Not found"));
  }

  @Test
  public void testEditCalendarCommandName() {
    EditCalendarCommand command = new EditCalendarCommand("name", "Old", "New");
    command.execute(mockService, mockView);

    assertEquals("Old", mockService.lastOldName);
    assertEquals("New", mockService.lastNewValueStr);
    assertTrue(mockView.getLog().contains("Calendar 'Old' renamed to 'New'."));
  }

  @Test
  public void testEditCalendarCommandTimezone() {
    EditCalendarCommand command = new EditCalendarCommand("timezone", "Home", "UTC");
    command.execute(mockService, mockView);

    assertEquals("Home", mockService.lastCalName);
    assertEquals("UTC", mockService.lastNewValueStr);
    assertTrue(mockView.getLog().contains("Calendar 'Home' timezone updated to UTC"));
  }

  @Test
  public void testEditCalendarCommandUnknownProperty() {
    EditCalendarCommand command = new EditCalendarCommand("color", "Home", "Blue");

    command.execute(mockService, mockView);

    assertNull(mockService.lastProperty);
    assertTrue(mockView.getLog().contains("Error: Unknown property: color"));
  }

  @Test
  public void testEditCalendarCommandServiceFailure() {
    mockService.setExceptionToThrow(new IllegalArgumentException("Invalid timezone"));

    EditCalendarCommand command = new EditCalendarCommand("timezone", "Home", "Bad/Zone");
    command.execute(mockService, mockView);

    assertTrue(mockView.getLog().contains("Error: Invalid timezone"));
  }

  @Test
  public void testListCalendarsCommand() {
    ListCalendarsCommand command = new ListCalendarsCommand();
    mockService.setCalendarsToReturn(new ArrayList<>());

    command.execute(mockService, mockView);

    assertTrue(mockService.listCalendarsCalled);
    assertTrue(mockView.getLog().contains("No calendars have been created yet."));
  }

  @Test
  public void testListCalendarsCommandWithActive() {
    ListCalendarsCommand command = new ListCalendarsCommand();
    CalendarInterface cal1 = new Calendar("Work", ZoneId.of("UTC"));
    CalendarInterface cal2 = new Calendar("Home", ZoneId.of("America/Los_Angeles"));
    mockService.setCalendarsToReturn(List.of(cal1, cal2));
    mockService.setCalendarNameToReturn("Home");

    command.execute(mockService, mockView);

    assertTrue(mockService.listCalendarsCalled);
    String log = mockView.getLog();
    assertTrue(log.contains("  Work (Timezone: UTC)"));
    assertTrue(log.contains("* Home (Timezone: America/Los_Angeles)"));
  }

  @Test
  public void testCreateEventCommandSuccessFromTo() {
    Map<String, String> params = Map.of(
        "from", "2025-11-20T10:00",
        "to", "2025-11-20T11:00");
    CreateEventCommand command = new CreateEventCommand("Meeting", params);
    command.execute(mockService, mockView);

    assertEquals("Meeting", mockService.lastSubject);
    assertEquals("2025-11-20T10:00", mockService.lastFromStr);
    assertEquals("2025-11-20T11:00", mockService.lastToStr);
    assertNull(mockService.lastOnStr);
    assertTrue(mockView.getLog().contains("Event created successfully."));
  }

  @Test
  public void testCreateEventCommandSuccessOn() {
    Map<String, String> params = Map.of("on", "2025-11-20");
    CreateEventCommand command = new CreateEventCommand("Holiday", params);
    command.execute(mockService, mockView);

    assertEquals("Holiday", mockService.lastSubject);
    assertEquals("2025-11-20", mockService.lastOnStr);
    assertNull(mockService.lastFromStr);
  }

  @Test
  public void testCreateEventCommandAllParams() {
    Map<String, String> params = new HashMap<>();
    params.put("from", "2025-11-20T10:00");
    params.put("to", "2025-11-20T11:00");
    params.put("description", "Team sync");
    params.put("at", "Room 404");
    params.put("status", "private");
    params.put("repeats", "MWF");
    params.put("for", "10");

    CreateEventCommand command = new CreateEventCommand("Full Event", params);
    command.execute(mockService, mockView);

    assertEquals("Full Event", mockService.lastSubject);
    assertEquals("Team sync", mockService.lastDescription);
    assertEquals("Room 404", mockService.lastLocation);
    assertTrue(mockService.lastIsPrivate);
    assertEquals("MWF", mockService.lastRepeats);
    assertEquals(Integer.valueOf(10), mockService.lastOccurrences);
  }

  @Test
  public void testCreateEventCommandFailsValidationFromOn() {
    Map<String, String> params = Map.of(
        "from", "2025-11-20T10:00",
        "on", "2025-11-20");
    CreateEventCommand command = new CreateEventCommand("Bad", params);

    assertThrows(IllegalArgumentException.class, () -> {
      command.execute(mockService, mockView);
    });
    assertNull(mockService.lastSubject);
  }

  @Test
  public void testCreateEventCommandFailsValidationFromNoTo() {
    Map<String, String> params = Map.of("from", "2025-11-20T10:00");
    CreateEventCommand command = new CreateEventCommand("Bad", params);

    assertThrows(IllegalArgumentException.class, () -> {
      command.execute(mockService, mockView);
    });
    assertNull(mockService.lastSubject);
  }

  @Test
  public void testCreateEventCommandFailsValidationNoDate() {
    Map<String, String> params = Map.of("at", "Room 1");
    CreateEventCommand command = new CreateEventCommand("Bad", params);

    assertThrows(IllegalArgumentException.class, () -> {
      command.execute(mockService, mockView);
    });
    assertNull(mockService.lastSubject);
  }

  @Test
  public void testCreateEventCommandFailsBadNumber() {
    Map<String, String> params = Map.of(
        "on", "2025-11-20",
        "repeats", "M",
        "for", "five");
    CreateEventCommand command = new CreateEventCommand("Bad", params);

    assertThrows(IllegalArgumentException.class, () -> {
      command.execute(mockService, mockView);
    });
  }

  @Test
  public void testEditEventCommandSuccess() {
    Map<String, String> params = Map.of(
        "from", "2025-11-20T10:00",
        "to", "2025-11-20T11:00",
        "with", "New Subject");
    EditEventCommand command = new EditEventCommand(
        "subject", "Old Subject", params, true, false);
    command.execute(mockService, mockView);

    assertEquals("Old Subject", mockService.lastSubject);
    assertEquals("2025-11-20T10:00", mockService.lastFromStr);
    assertEquals("2025-11-20T11:00", mockService.lastToStr);
    assertEquals("subject", mockService.lastProperty);
    assertEquals("New Subject", mockService.lastNewValueStr);
    assertTrue(mockService.lastSingleEventUpdate);
    assertFalse(mockService.lastUpdateAll);
    assertTrue(mockView.getLog().contains("Event(s) updated successfully."));
  }

  @Test
  public void testEditEventCommandFailsValidationNoFrom() {
    Map<String, String> params = Map.of(
        "to", "2025-11-20T11:00",
        "with", "New Subject");
    EditEventCommand command = new EditEventCommand(
        "subject", "Old Subject", params, true, false);

    assertThrows(IllegalArgumentException.class, () -> {
      command.execute(mockService, mockView);
    });
    assertNull(mockService.lastSubject);
  }

  @Test
  public void testEditEventCommandFailsValidationSingleNoTo() {
    Map<String, String> params = Map.of(
        "from", "2025-11-20T10:00",
        "with", "New Subject");
    EditEventCommand command = new EditEventCommand(
        "subject", "Old Subject", params, true, false);

    assertThrows(IllegalArgumentException.class, () -> {
      command.execute(mockService, mockView);
    });
    assertNull(mockService.lastSubject);
  }

  @Test
  public void testPrintEventsCommandOn() {
    Map<String, String> params = Map.of("on", "2025-11-20");
    PrintEventsCommand command = new PrintEventsCommand(params, true);
    mockService.setTimezoneToReturn(ZoneId.of("UTC"));
    mockService.setEventsToReturn(new ArrayList<>());

    command.execute(mockService, mockView);

    assertEquals(ld("2025-11-20"), mockService.lastDate);
    assertTrue(mockView.getLog().contains("showEvents"));
  }

  @Test
  public void testPrintEventsCommandFromTo() {
    Map<String, String> params = Map.of(
        "from", "2025-11-20T10:00",
        "to", "2025-11-20T11:00");
    PrintEventsCommand command = new PrintEventsCommand(params, false);
    mockService.setTimezoneToReturn(ZoneId.of("UTC"));
    mockService.setEventsToReturn(new ArrayList<>());

    command.execute(mockService, mockView);

    assertEquals(ldt("2025-11-20T10:00"), mockService.lastStartDateTime);
    assertEquals(ldt("2025-11-20T11:00"), mockService.lastEndDateTime);
    assertTrue(mockView.getLog().contains("showEventSchedule"));
  }

  @Test
  public void testPrintEventsCommandFailsBadDate() {
    Map<String, String> params = Map.of("on", "not-a-date");
    PrintEventsCommand command = new PrintEventsCommand(params, true);

    assertThrows(IllegalArgumentException.class, () -> {
      command.execute(mockService, mockView);
    });
    assertTrue(mockView.getLog().isEmpty());
  }

  @Test
  public void testPrintEventsCommandFailsNoActiveCalendar() {
    Map<String, String> params = Map.of("on", "2025-11-20");
    PrintEventsCommand command = new PrintEventsCommand(params, true);
    mockService.setTimezoneToReturn(null);

    assertThrows(IllegalStateException.class, () -> {
      command.execute(mockService, mockView);
    });
  }

  @Test
  public void testShowStatusCommandSuccess() {
    ShowStatusCommand command = new ShowStatusCommand("2025-11-20T10:00");
    mockService.setBusyToReturn(true);

    command.execute(mockService, mockView);

    assertEquals(ldt("2025-11-20T10:00"), mockService.lastDateTime);
    assertTrue(mockView.getLog().contains("status: true"));
  }

  @Test
  public void testShowStatusCommandFailsBadDate() {
    ShowStatusCommand command = new ShowStatusCommand("not-a-date");

    assertThrows(IllegalArgumentException.class, () -> {
      command.execute(mockService, mockView);
    });
    assertTrue(mockView.getLog().isEmpty());
  }

  @Test
  public void testCopyEventSingleCommandSuccess() {
    CopyEventSingleCommand command = new CopyEventSingleCommand(
        "Meeting", "2025-11-20T10:00", "Home", "2025-11-21T14:00");
    command.execute(mockService, mockView);

    assertEquals("Meeting", mockService.lastEventName);
    assertEquals(ldt("2025-11-20T10:00"), mockService.lastStartDateTime);
    assertEquals("Home", mockService.lastCalName);
    assertEquals(ldt("2025-11-21T14:00"), mockService.lastNewTargetStartLdt);
    assertTrue(mockView.getLog().contains("Event 'Meeting' copied successfully"));
  }

  @Test
  public void testCopyEventSingleCommandFailure() {
    mockService.setExceptionToThrow(new ConflictException("Conflict"));

    CopyEventSingleCommand command = new CopyEventSingleCommand(
        "Meeting", "2025-11-20T10:00", "Home", "2025-11-21T14:00");
    command.execute(mockService, mockView);

    assertTrue(mockView.getLog().contains("Error: Failed to copy event: Conflict"));
  }

  @Test
  public void testCopyEventsOnCommandSuccess() {
    CopyEventsOnCommand command = new CopyEventsOnCommand(
        "2025-11-20", "Home", "2025-11-21");
    command.execute(mockService, mockView);

    assertEquals(ld("2025-11-20"), mockService.lastDate);
    assertEquals("Home", mockService.lastCalName);
    assertEquals(ld("2025-11-21"), mockService.lastNewTargetDate);
    assertTrue(mockView.getLog().contains("Events from 2025-11-20 copied"));
  }

  @Test
  public void testCopyEventsOnCommandFailure() {
    CopyEventsOnCommand command = new CopyEventsOnCommand(
        "bad-date", "Home", "2025-11-21");
    command.execute(mockService, mockView);

    assertTrue(mockView.getLog().contains("Error: Failed to copy events"));
  }

  @Test
  public void testCopyEventsBetweenCommandSuccess() {
    CopyEventsBetweenCommand command = new CopyEventsBetweenCommand(
        "2025-11-20", "2025-11-25", "Home", "2025-12-01");
    command.execute(mockService, mockView);

    assertEquals(ld("2025-11-20"), mockService.lastDate);
    assertEquals(ld("2025-11-25"), mockService.lastEndDate);
    assertEquals("Home", mockService.lastCalName);
    assertEquals(ld("2025-12-01"), mockService.lastNewTargetDate);
    assertTrue(mockView.getLog().contains("Events between 2025-11-20 and 2025-11-25"));
  }

  @Test
  public void testExportCalendarCommandSuccess() throws IOException {
    ExportCalendarCommand command = new ExportCalendarCommand("myCal.csv");
    mockService.setExportPathToReturn("/path/to/myCal.csv");

    command.execute(mockService, mockView);

    assertEquals("myCal.csv", mockService.lastFileName);
    assertTrue(mockView.getLog().contains("exportResult: /path/to/myCal.csv"));
  }

  @Test
  public void testExportCalendarCommandFailure() throws IOException {
    mockService.setExceptionToThrow(new IOException("Disk full"));

    ExportCalendarCommand command = new ExportCalendarCommand("myCal.csv");

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      command.execute(mockService, mockView);
    });

    assertTrue(ex.getMessage().contains("Failed to export calendar: Disk full"));
  }

  @Test
  public void testHelpCommand() {
    HelpCommand command = new HelpCommand();
    command.execute(mockService, mockView);

    assertTrue(mockView.getLog().contains("showHelp: called"));
    assertFalse(mockService.listCalendarsCalled);
  }

  @Test
  public void testPrintEventsCommandDateQueryFailsNoDate() {
    Map<String, String> params = new HashMap<>();
    PrintEventsCommand command = new PrintEventsCommand(params, true);

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      command.execute(mockService, mockView);
    });

    assertTrue(ex.getMessage().contains("Invalid command. Format: print events on <date>"));
  }

  @Test
  public void testPrintEventsCommandDateQueryFailsNoActiveZone() {
    Map<String, String> params = Map.of("on", "2025-01-01");
    PrintEventsCommand command = new PrintEventsCommand(params, true);
    mockService.setTimezoneToReturn(null);

    IllegalStateException ex = assertThrows(IllegalStateException.class, () -> {
      command.execute(mockService, mockView);
    });

    assertEquals("No calendar is in use. Please 'use calendar' first.", ex.getMessage());
  }

  @Test
  public void testPrintEventsCommandRangeQueryFailsNoActiveZone() {
    Map<String, String> params = Map.of(
        "from", "2025-01-01T10:00",
        "to", "2025-01-01T12:00");
    PrintEventsCommand command = new PrintEventsCommand(params, false);
    mockService.setTimezoneToReturn(null);

    IllegalStateException ex = assertThrows(IllegalStateException.class, () -> {
      command.execute(mockService, mockView);
    });

    assertEquals("No calendar is in use. Please 'use calendar' first.", ex.getMessage());
  }

  @Test
  public void testPrintEventsCommandRangeQuerySuccessWithEvents() {
    Map<String, String> params = Map.of(
        "from", "2025-01-01T09:00",
        "to", "2025-01-01T12:00");
    PrintEventsCommand command = new PrintEventsCommand(params, false);

    ZoneId testZone = ZoneId.of("America/New_York");
    mockService.setTimezoneToReturn(testZone);

    Instant start = ldt("2025-01-01T10:00").atZone(testZone).toInstant();
    Instant end = ldt("2025-01-01T11:00").atZone(testZone).toInstant();
    Event testEvent = new CalendarEvent("Range Meeting", start, end, null, "Zoom", false, null);

    mockService.setEventsToReturn(List.of(testEvent));

    command.execute(mockService, mockView);

    assertEquals(ldt("2025-01-01T09:00"), mockService.lastStartDateTime);
    assertEquals(ldt("2025-01-01T12:00"), mockService.lastEndDateTime);

    String log = mockView.getLog();
    assertTrue(log.contains("showEventSchedule"));
    assertTrue(log.contains("Range Meeting"));
    assertTrue(log.contains("Zoom"));
  }

  @Test
  public void testPrintEventsCommandDateQuerySuccessWithEvents() {
    Map<String, String> params = Map.of("on", "2025-01-01");
    PrintEventsCommand command = new PrintEventsCommand(params, true);

    ZoneId testZone = ZoneId.of("America/New_York");
    mockService.setTimezoneToReturn(testZone);

    Instant start = ldt("2025-01-01T10:00").atZone(testZone).toInstant();
    Instant end = ldt("2025-01-01T11:00").atZone(testZone).toInstant();
    Event testEvent = new CalendarEvent("Test Meeting", start, end, null, "Room 101", false, null);

    mockService.setEventsToReturn(List.of(testEvent));

    command.execute(mockService, mockView);

    assertEquals(ld("2025-01-01"), mockService.lastDate);

    String log = mockView.getLog();
    assertTrue(log.contains("showEvents"));
    assertTrue(log.contains("Test Meeting"));
    assertTrue(log.contains("Room 101"));
  }

  @Test
  public void testPrintEventsCommandRangeQueryFailsNoFrom() {
    Map<String, String> params = Map.of("to", "2025-01-01T12:00");
    PrintEventsCommand command = new PrintEventsCommand(params, false);

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      command.execute(mockService, mockView);
    });

    assertTrue(ex.getMessage().contains("Invalid command. Format: print events from <start>"));

    assertNull(mockService.lastStartDateTime);
  }

  @Test
  public void testPrintEventsCommandRangeQueryFailsNoTo() {
    Map<String, String> params = Map.of("from", "2025-01-01T09:00");
    PrintEventsCommand command = new PrintEventsCommand(params, false);

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      command.execute(mockService, mockView);
    });

    assertTrue(ex.getMessage().contains("Invalid command. Format: print events from <start>"));

    assertNull(mockService.lastStartDateTime);
  }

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
    String lastFileName;
    boolean listCalendarsCalled = false;

    private Exception exceptionToThrow = null;
    private List<Event> eventsToReturn = new ArrayList<>();
    private List<CalendarInterface> calendarsToReturn = new ArrayList<>();
    private boolean busyToReturn = false;
    private String exportPathToReturn = "";
    private ZoneId timezoneToReturn = ZoneId.systemDefault();
    private String calendarNameToReturn = "mock-calendar";

    public void setExceptionToThrow(Exception e) {
      this.exceptionToThrow = e;
    }

    public void setEventsToReturn(List<Event> events) {
      this.eventsToReturn = events;
    }

    public void setCalendarsToReturn(List<CalendarInterface> calendars) {
      this.calendarsToReturn = calendars;
    }

    public void setBusyToReturn(boolean busy) {
      this.busyToReturn = busy;
    }

    public void setExportPathToReturn(String path) {
      this.exportPathToReturn = path;
    }

    public void setTimezoneToReturn(ZoneId zone) {
      this.timezoneToReturn = zone;
    }

    public void setCalendarNameToReturn(String name) {
      this.calendarNameToReturn = name;
    }

    private void checkThrow() {
      if (exceptionToThrow != null) {
        if (exceptionToThrow instanceof RuntimeException) {
          throw (RuntimeException) exceptionToThrow;
        }
      }
    }

    private void checkThrowIoException() throws IOException {
      if (exceptionToThrow != null) {
        if (exceptionToThrow instanceof IOException) {
          throw (IOException) exceptionToThrow;
        }
        checkThrow();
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
      checkThrow();
      this.lastDate = date;
      return eventsToReturn;
    }

    @Override
    public List<Event> getEventsBetween(LocalDateTime start, LocalDateTime end) {
      checkThrow();
      this.lastStartDateTime = start;
      this.lastEndDateTime = end;
      return eventsToReturn;
    }

    @Override
    public boolean isBusy(LocalDateTime dateTime) {
      checkThrow();
      this.lastDateTime = dateTime;
      return busyToReturn;
    }

    @Override
    public String getCsvData() {
      checkThrow();
      return "CSV_DATA";
    }

    @Override
    public String exportCalendar(String fileName) throws IOException {
      checkThrowIoException();
      this.lastFileName = fileName;
      return exportPathToReturn;
    }

    @Override
    public Event findUniqueEvent(String subject, LocalDateTime start) {
      checkThrow();
      this.lastSubject = subject;
      this.lastStartDateTime = start;
      return null;
    }

    @Override
    public void createCalendar(String name, String timezone) throws IllegalArgumentException {
      checkThrow();
      this.lastCalName = name;
      this.lastTimezone = timezone;
    }

    @Override
    public void useCalendar(String name) throws IllegalArgumentException {
      checkThrow();
      this.lastCalName = name;
    }

    @Override
    public String getCurrentCalendarName() {
      checkThrow();
      return calendarNameToReturn;
    }

    @Override
    public ZoneId getCurrentCalendarTimezone() {
      checkThrow();
      return timezoneToReturn;
    }

    @Override
    public void editCalendarName(String oldName, String newName) throws IllegalArgumentException {
      checkThrow();
      this.lastOldName = oldName;
      this.lastNewValueStr = newName;
      this.lastProperty = "name";
    }

    @Override
    public void editCalendarTimezone(String calendarName, String newTimezone)
        throws IllegalArgumentException {
      checkThrow();
      this.lastCalName = calendarName;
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
      this.lastSingleEventUpdate = singleEventUpdate;
      this.lastUpdateAll = updateAll;
    }

    @Override
    public List<CalendarInterface> getAllCalendars() {
      checkThrow();
      this.listCalendarsCalled = true;
      return calendarsToReturn;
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

  private static class MockView implements CalendarView {
    private final StringBuilder log = new StringBuilder();

    public String getLog() {
      return log.toString();
    }

    @Override
    public void showMessage(String message) {
      log.append("Message: ").append(message).append("\n");
    }

    @Override
    public void showError(String errorMessage) {
      log.append("Error: ").append(errorMessage).append("\n");
    }

    @Override
    public void showPrompt() {
      log.append("> ");
    }

    @Override
    public void showEvents(List<EventViewData> events) {
      log.append("showEvents:\n");

      for (EventViewData event : events) {
        log.append(String.format("- Subject: %s, Start: %s, Location: %s\n",
            event.getSubject(),
            event.getStart(),
            event.getLocation()));
      }
    }

    @Override
    public void showEventSchedule(List<EventViewData> events) {
      log.append("showEventSchedule:\n");

      for (EventViewData event : events) {
        log.append(String.format("- Subject: %s, Start: %s, Location: %s\n",
            event.getSubject(),
            event.getStart(),
            event.getLocation()));
      }
    }

    @Override
    public void showExportResult(String path) {
      log.append("exportResult: ").append(path).append("\n");
    }

    @Override
    public void showStatus(boolean isBusy) {
      log.append("status: ").append(isBusy).append("\n");
    }

    @Override
    public void showHelp() {
      log.append("showHelp: called\n");
    }
  }
}