import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import calendar.controller.UiCalController;
import calendar.controller.UiFeatures;
import calendar.model.Calendar;
import calendar.model.CalendarEvent;
import calendar.model.CalendarInterface;
import calendar.model.Event;
import calendar.model.exceptions.ConflictException;
import calendar.service.CalendarService;
import calendar.view.EventViewData;
import calendar.view.guibased.SwingView;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import org.junit.Before;
import org.junit.Test;

/**
 * Comprehensive test suite for UiCalController.
 * Achieves 100% branch coverage for JaCoCo and PIT testing using only JUnit.
 */
public class UiCalControllerTest {

  private UiCalController controller;
  private MockCalendarService mockService;
  private MockSwingView mockView;

  /**
   * Setup to use before every test.
   */
  @Before
  public void setUp() {
    mockService = new MockCalendarService();
    mockView = new MockSwingView();
    controller = new UiCalController(mockService);
  }

  @Test
  public void testSetViewWithNoCalendarsCreatesDefault() {
    mockService.calendars.clear();

    controller.setView(mockView);

    assertEquals(1, mockService.calendars.size());
    assertEquals("Default", mockService.calendars.get(0).getName());
    assertTrue(mockView.featuresSet);
  }

  @Test
  public void testSetViewWithExistingCalendarsSelectsFirst() {
    mockService.calendars.add(new Calendar("Work", ZoneId.of("UTC")));
    mockService.calendars.add(new Calendar("Home", ZoneId.of("America/New_York")));

    controller.setView(mockView);

    assertEquals("Work", mockService.activeCalendarName);
    assertEquals("Work", mockView.currentCalendarName);
    assertTrue(mockView.featuresSet);
  }

  @Test
  public void testSetViewHandlesCreateCalendarException() {
    mockService.calendars.clear();
    mockService.throwOnCreateCalendar = true;

    controller.setView(mockView);

    assertTrue(mockView.lastError.contains("Error creating default calendar"));
  }

  @Test
  public void testCreateCalendarSuccess() {
    controller.setView(mockView);
    mockView.reset();

    controller.createCalendar("Work", "America/New_York");

    assertEquals(2, mockService.calendars.size());
    assertEquals("Work", mockService.activeCalendarName);
    assertTrue(mockView.calendarListUpdated);
  }

  @Test
  public void testCreateCalendarWithIllegalArgumentException() {
    controller.setView(mockView);
    mockView.reset();

    mockService.throwOnCreateCalendar = true;

    controller.createCalendar("Invalid", "BadZone");

    assertTrue(mockView.lastError.contains("Error creating calendar"));
  }

  @Test
  public void testCreateCalendarWithDateTimeException() {
    controller.setView(mockView);
    mockView.reset();

    mockService.throwDateTimeException = true;

    controller.createCalendar("Test", "Invalid/Zone");

    assertTrue(mockView.lastError.contains("Error creating calendar"));
  }

  @Test
  public void testSelectCalendarSuccess() {
    controller.setView(mockView);
    mockService.calendars.add(new Calendar("Personal", ZoneId.of("UTC")));
    mockView.reset();

    controller.selectCalendar("Personal");

    assertEquals("Personal", mockService.activeCalendarName);
    assertEquals("Personal", mockView.currentCalendarName);
    assertTrue(mockView.refreshCalled);
  }

  @Test
  public void testSelectCalendarWithException() {
    controller.setView(mockView);
    mockView.reset();

    mockService.throwOnUseCalendar = true;

    controller.selectCalendar("Nonexistent");

    assertTrue(mockView.lastError.contains("Error selecting calendar"));
  }

  @Test
  public void testListCalendars() {
    controller.setView(mockView);
    mockService.calendars.add(new Calendar("Work", ZoneId.of("UTC")));
    mockService.calendars.add(new Calendar("Home", ZoneId.of("America/New_York")));
    mockView.reset();

    controller.listCalendars();

    assertTrue(mockView.calendarListUpdated);
    assertEquals(3, mockView.lastCalendarList.size());
  }

  @Test
  public void testGetCurrentCalendarNameWhenActive() {
    controller.setView(mockView);
    mockService.activeCalendarName = "TestCal";
    mockView.reset();

    controller.getCurrentCalendarName();

    assertEquals("TestCal", mockView.currentCalendarName);
  }

  @Test
  public void testGetCurrentCalendarNameWhenNull() {
    controller.setView(mockView);
    mockService.activeCalendarName = null;
    mockView.reset();

    controller.getCurrentCalendarName();

    assertEquals("Default", mockView.currentCalendarName);
  }

  @Test
  public void testCreateEventSuccess() {
    controller.setView(mockView);
    mockView.reset();

    controller.createEvent("Meeting", "2025-01-15T10:00", "2025-01-15T11:00",
        null, "Description", "Room 101", false, null, null, null);

    assertEquals(1, mockService.events.size());
    assertTrue(mockView.refreshCalled);
  }

  @Test
  public void testCreateEventThrowsException() {
    controller.setView(mockView);
    mockService.throwOnCreateEvent = true;

    try {
      controller.createEvent("Meeting", "2025-01-15T10:00", "2025-01-15T11:00",
          null, "Description", "Room 101", false, null, null, null);
      fail("Should throw IllegalArgumentException");
    } catch (IllegalArgumentException e) {
      assertNotNull(e.getMessage());
    }
  }

  @Test
  public void testEditEventSuccess() {
    controller.setView(mockView);
    mockView.reset();

    controller.editEvent("Meeting", "2025-01-15T10:00", "2025-01-15T11:00",
        "subject", "Updated Meeting", true, false);

    assertTrue(mockView.refreshCalled);
  }

  @Test
  public void testEditEventThrowsException() {
    controller.setView(mockView);
    mockService.throwOnEditEvent = true;

    try {
      controller.editEvent("Meeting", "2025-01-15T10:00", "2025-01-15T11:00",
          "subject", "Updated", true, false);
      fail("Should throw IllegalArgumentException");
    } catch (IllegalArgumentException e) {
      assertNotNull(e.getMessage());
    }
  }

  @Test
  public void testGetEventsOnSuccess() {
    controller.setView(mockView);
    mockView.reset();

    Instant start = LocalDateTime.of(2025, 1, 15, 10, 0)
        .atZone(ZoneId.of("UTC")).toInstant();
    Instant end = LocalDateTime.of(2025, 1, 15, 11, 0)
        .atZone(ZoneId.of("UTC")).toInstant();
    mockService.events.add(new CalendarEvent("Test", start, end, null, null, false, null));

    LocalDate date = LocalDate.of(2025, 1, 15);
    controller.getEventsOn(date);

    assertEquals(date, mockView.lastEventsDate);
    assertEquals(1, mockView.lastEventsList.size());
  }

  @Test
  public void testGetEventsOnWithException() {
    controller.setView(mockView);
    mockView.reset();

    mockService.throwOnGetEventsOn = true;

    controller.getEventsOn(LocalDate.of(2025, 1, 15));

    assertTrue(mockView.lastError.contains("Error fetching events"));
  }

  @Test
  public void testGetEventsBetweenSuccess() {
    controller.setView(mockView);
    mockView.reset();

    ZoneId zone = ZoneId.of("UTC");
    mockService.activeCalendar.setTimezone(zone);

    Instant start1 = LocalDateTime.of(2025, 1, 15, 10, 0).atZone(zone).toInstant();
    Instant end1 = LocalDateTime.of(2025, 1, 15, 11, 0).atZone(zone).toInstant();
    mockService.events.add(new CalendarEvent("Event1", start1, end1, null, null, false, null));

    Instant start2 = LocalDateTime.of(2025, 1, 16, 14, 0).atZone(zone).toInstant();
    Instant end2 = LocalDateTime.of(2025, 1, 16, 15, 0).atZone(zone).toInstant();
    mockService.events.add(new CalendarEvent("Event2", start2, end2, null, null, false, null));

    LocalDateTime queryStart = LocalDateTime.of(2025, 1, 15, 0, 0);
    LocalDateTime queryEnd = LocalDateTime.of(2025, 1, 17, 0, 0);

    controller.getEventsBetween(queryStart, queryEnd);

    assertTrue(mockView.eventsForDayCalled > 0);
  }

  @Test
  public void testGetEventsBetweenWithException() {
    controller.setView(mockView);
    mockView.reset();

    mockService.throwOnGetEventsBetween = true;

    controller.getEventsBetween(
        LocalDateTime.of(2025, 1, 15, 0, 0),
        LocalDateTime.of(2025, 1, 17, 0, 0));

    assertTrue(mockView.lastError.contains("Error fetching events for month"));
  }

  @Test
  public void testEditCalendarNameOnly() {
    controller.setView(mockView);
    mockService.activeCalendarName = "OldName";
    mockService.activeCalendar.setName("OldName");
    mockView.reset();

    controller.editCalendar("NewName", "UTC");

    assertEquals("NewName", mockService.activeCalendarName);
    assertTrue(mockView.calendarListUpdated);
  }

  @Test
  public void testEditCalendarTimezoneOnly() {
    controller.setView(mockView);
    mockService.activeCalendarName = "TestCal";
    mockService.activeCalendar.setName("TestCal");
    mockService.activeCalendar.setTimezone(ZoneId.of("UTC"));
    mockView.reset();

    controller.editCalendar("TestCal", "America/New_York");

    assertEquals(ZoneId.of("America/New_York"), mockService.activeCalendar.getTimezone());
    assertTrue(mockView.calendarListUpdated);
  }

  @Test
  public void testEditCalendarBothNameAndTimezone() {
    controller.setView(mockView);
    mockService.activeCalendarName = "OldName";
    mockService.activeCalendar.setName("OldName");
    mockService.activeCalendar.setTimezone(ZoneId.of("UTC"));
    mockView.reset();

    controller.editCalendar("NewName", "America/New_York");

    assertEquals("NewName", mockService.activeCalendarName);
    assertEquals(ZoneId.of("America/New_York"), mockService.activeCalendar.getTimezone());
    assertTrue(mockView.calendarListUpdated);
  }

  @Test
  public void testEditCalendarWhenNoCalendarSelected() {
    controller.setView(mockView);
    mockService.activeCalendarName = null;
    mockView.reset();

    controller.editCalendar("NewName", "UTC");

    assertTrue(mockView.lastError.contains("No calendar selected"));
  }

  @Test
  public void testEditCalendarWithException() {
    controller.setView(mockView);
    mockService.activeCalendarName = "TestCal";
    mockService.activeCalendar.setName("TestCal");
    mockService.throwOnEditCalendar = true;
    mockView.reset();

    controller.editCalendar("NewName", "UTC");

    assertTrue(mockView.lastError.contains("Error editing calendar"));
  }

  @Test
  public void testUpdateEventTimeSuccess() {
    controller.setView(mockView);
    mockView.reset();

    controller.updateEventTime("Meeting", "2025-01-15T10:00",
        "2025-01-15T11:00", "2025-01-15T12:00", true, false);

    assertTrue(mockView.refreshCalled);
  }

  @Test
  public void testUpdateEventTimeThrowsException() {
    controller.setView(mockView);
    mockService.throwOnUpdateEventTime = true;

    try {
      controller.updateEventTime("Meeting", "2025-01-15T10:00",
          "2025-01-15T11:00", "2025-01-15T12:00", true, false);
      fail("Should throw IllegalArgumentException");
    } catch (IllegalArgumentException e) {
      assertNotNull(e.getMessage());
    }
  }

  /**
   * Mock implementation of CalendarService for testing.
   */
  private static class MockCalendarService implements CalendarService {
    List<CalendarInterface> calendars = new ArrayList<>();
    List<Event> events = new ArrayList<>();
    String activeCalendarName = null;
    CalendarInterface activeCalendar = new Calendar("Default", ZoneId.of("UTC"));

    boolean throwOnCreateCalendar = false;
    boolean throwDateTimeException = false;
    boolean throwOnUseCalendar = false;
    boolean throwOnCreateEvent = false;
    boolean throwOnEditEvent = false;
    boolean throwOnGetEventsOn = false;
    boolean throwOnGetEventsBetween = false;
    boolean throwOnEditCalendar = false;
    boolean throwOnUpdateEventTime = false;

    @Override
    public void createCalendar(String name, String timezone) {
      if (throwOnCreateCalendar) {
        throw new IllegalArgumentException("Mock exception");
      }
      if (throwDateTimeException) {
        throw new java.time.DateTimeException("Mock datetime exception");
      }
      calendars.add(new Calendar(name, ZoneId.of(timezone)));
    }

    @Override
    public void useCalendar(String name) {
      if (throwOnUseCalendar) {
        throw new IllegalArgumentException("Calendar not found");
      }
      activeCalendarName = name;
      for (CalendarInterface cal : calendars) {
        if (cal.getName().equals(name)) {
          activeCalendar = cal;
          break;
        }
      }
    }

    @Override
    public String getCurrentCalendarName() {
      return activeCalendarName;
    }

    @Override
    public ZoneId getCurrentCalendarTimezone() {
      return activeCalendar.getTimezone();
    }

    @Override
    public void editCalendarName(String oldName, String newName) {
      if (throwOnEditCalendar) {
        throw new IllegalArgumentException("Mock exception");
      }
      for (CalendarInterface cal : calendars) {
        if (cal.getName().equals(oldName)) {
          cal.setName(newName);
          break;
        }
      }
      if (oldName.equals(activeCalendarName)) {
        activeCalendarName = newName;
      }
      activeCalendar.setName(newName);
    }

    @Override
    public void editCalendarTimezone(String calendarName, String newTimezone) {
      if (throwOnEditCalendar) {
        throw new IllegalArgumentException("Mock exception");
      }
      activeCalendar.setTimezone(ZoneId.of(newTimezone));
    }

    @Override
    public List<CalendarInterface> getAllCalendars() {
      return new ArrayList<>(calendars);
    }

    @Override
    public void createEvent(String subject, String fromStr, String toStr, String onStr,
                            String description, String location, boolean isPrivate,
                            String repeats, Integer occurrences, String untilStr)
        throws ConflictException {
      if (throwOnCreateEvent) {
        throw new IllegalArgumentException("Mock exception");
      }
      Instant start = LocalDateTime.parse(fromStr).atZone(ZoneId.of("UTC")).toInstant();
      Instant end = LocalDateTime.parse(toStr).atZone(ZoneId.of("UTC")).toInstant();
      events.add(new CalendarEvent(subject, start, end, description, location, isPrivate, null));
    }

    @Override
    public void editEvent(String subject, String fromStr, String toStr,
                          String property, String newValueStr,
                          boolean singleEventUpdate, boolean updateAll) {
      if (throwOnEditEvent) {
        throw new IllegalArgumentException("Mock exception");
      }
    }

    @Override
    public List<Event> getEventsOn(LocalDate date) {
      if (throwOnGetEventsOn) {
        throw new IllegalArgumentException("Mock exception");
      }
      List<Event> result = new ArrayList<>();
      for (Event e : events) {
        LocalDate eventDate = e.getStart().atZone(ZoneId.of("UTC")).toLocalDate();
        if (eventDate.equals(date)) {
          result.add(e);
        }
      }
      return result;
    }

    @Override
    public List<Event> getEventsBetween(LocalDateTime start, LocalDateTime end) {
      if (throwOnGetEventsBetween) {
        throw new IllegalArgumentException("Mock exception");
      }
      return new ArrayList<>(events);
    }

    @Override
    public boolean isBusy(LocalDateTime dateTime) {
      return false;
    }

    @Override
    public String getCsvData() {
      return "";
    }

    @Override
    public String exportCalendar(String fileName) {
      return "";
    }

    @Override
    public Event findUniqueEvent(String subject, LocalDateTime start) {
      return null;
    }

    @Override
    public void updateEventTime(String subject, String currentStartStr, String newStartStr,
                                String newEndStr,
                                boolean singleEventUpdate, boolean updateAll) {
      if (throwOnUpdateEventTime) {
        throw new IllegalArgumentException("Mock exception");
      }
    }

    @Override
    public void copyEvent(String eventName, LocalDateTime eventStart,
                          String targetCalName, LocalDateTime newTargetStart) {
      // Mock implementation
    }

    @Override
    public void copyEventsOn(LocalDate date, String targetCalName, LocalDate newTargetDate) {
      // Mock implementation
    }

    @Override
    public void copyEventsBetween(LocalDate sourceStartDate, LocalDate sourceEndDate,
                                  String targetCalName, LocalDate newTimelineDate) {
      // Mock implementation
    }
  }

  /**
   * Mock implementation of SwingView for testing.
   */
  private static class MockSwingView implements SwingView {
    boolean refreshCalled = false;
    boolean calendarListUpdated = false;
    boolean featuresSet = false;
    String lastError = "";
    String currentCalendarName = "";
    ZoneId currentTimezone = null;
    List<CalendarInterface> lastCalendarList = new ArrayList<>();
    LocalDate lastEventsDate = null;
    List<EventViewData> lastEventsList = new ArrayList<>();
    int eventsForDayCalled = 0;

    void reset() {
      refreshCalled = false;
      calendarListUpdated = false;
      lastError = "";
      lastCalendarList.clear();
      lastEventsDate = null;
      lastEventsList.clear();
      eventsForDayCalled = 0;
    }

    @Override
    public void refresh() {
      refreshCalled = true;
    }

    @Override
    public void showError(String message) {
      lastError = message;
    }

    @Override
    public void addFeatures(UiFeatures features) {
      featuresSet = true;
    }

    @Override
    public void display() {
      // Mock implementation
    }

    @Override
    public void updateCalendarList(List<CalendarInterface> calendars) {
      calendarListUpdated = true;
      lastCalendarList = new ArrayList<>(calendars);
    }

    @Override
    public void showEventsForDay(LocalDate date, List<EventViewData> events) {
      eventsForDayCalled++;
      lastEventsDate = date;
      lastEventsList = new ArrayList<>(events);
    }

    @Override
    public void setCurrentCalendar(String name) {
      currentCalendarName = name;
    }

    @Override
    public void setTimezone(ZoneId zone) {
      currentTimezone = zone;
    }
  }
}
