import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import calendar.model.Calendar;
import calendar.model.CalendarInterface;
import calendar.model.Event;
import calendar.model.exceptions.ConflictException;
import calendar.service.EventCreationRequest;
import calendar.service.EventLogicService;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import org.junit.Before;
import org.junit.Test;

/**
 * Unit tests for the EventLogicService.
 * This class tests all business logic for event manipulation.
 */
public class EventLogicServiceTest {

  private final ZoneId zone = ZoneId.of("America/New_York");
  private EventLogicService eventLogicService;
  private CalendarInterface testCalendar;

  /**
   * Helper to convert a local date-time string to an Instant in the test zone.
   */
  private Instant instant(String dateTimeStr) {
    return LocalDateTime.parse(dateTimeStr).atZone(zone).toInstant();
  }

  /**
   * Helper to parse a local date-time string.
   */
  private LocalDateTime ldt(String dateTimeStr) {
    return LocalDateTime.parse(dateTimeStr);
  }

  /**
   * Setup to use before every test.
   */
  @Before
  public void setUp() {
    eventLogicService = new EventLogicService();
    testCalendar = new Calendar("TestCal", zone);
  }

  @Test
  public void testCreateSingleTimedEvent() {
    createEvent(testCalendar, "Meeting", "2025-12-01T09:00",
        "2025-12-01T10:00", null, "Weekly sync", "Room 101", false, null, null, null);

    List<Event> events = testCalendar.getEventRepository().getAllEvents();
    assertEquals(1, events.size());
    Event e = events.get(0);
    assertEquals("Meeting", e.getSubject());
    assertEquals("Room 101", e.getLocation());
    assertEquals("Weekly sync", e.getDescription());
    assertFalse(e.isPrivate());
    assertEquals(instant("2025-12-01T09:00"), e.getStart());
    assertEquals(instant("2025-12-01T10:00"), e.getEnd());
  }

  @Test
  public void testCreateSingleAllDayEvent() {
    createEvent(testCalendar, "Holiday", null, null, "2025-12-25",
        "Desc", null, true, null, null, null);

    List<Event> events = testCalendar.getEventRepository().getAllEvents();
    assertEquals(1, events.size());
    Event e = events.get(0);
    assertEquals("Holiday", e.getSubject());
    assertTrue(e.isPrivate());
    assertEquals(instant("2025-12-25T08:00"), e.getStart());
    assertEquals(instant("2025-12-25T17:00"), e.getEnd());
  }

  @Test
  public void testCreateRepeatingEventForTimes() {
    createEvent(testCalendar, "Class", "2025-11-24T10:00",
        "2025-11-24T11:00", null, null, null, false, "MW", 3, null);

    List<Event> events = testCalendar.getEventRepository().getAllEvents();
    assertEquals(3, events.size());
    assertEquals(instant("2025-11-24T10:00"), events.get(0).getStart());
    assertEquals(instant("2025-11-26T10:00"), events.get(1).getStart());
    assertEquals(instant("2025-12-01T10:00"), events.get(2).getStart());
  }

  @Test
  public void testCreateRepeatingEventUntilDate() {
    createEvent(testCalendar, "Yoga", "2025-12-01T07:00",
        "2025-12-01T08:00", null, null, null, false, "M", null, "2025-12-15");

    List<Event> events = testCalendar.getEventRepository().getAllEvents();
    assertEquals(3, events.size());
    assertEquals(instant("2025-12-01T07:00"), events.get(0).getStart());
    assertEquals(instant("2025-12-08T07:00"), events.get(1).getStart());
    assertEquals(instant("2025-12-15T07:00"), events.get(2).getStart());
  }

  @Test
  public void testCreateEventConflict() {
    createEvent(testCalendar, "Meeting", "2025-12-01T09:00",
        "2025-12-01T10:00", null, null, null, false, null, null, null);

    assertThrows(ConflictException.class, () -> {
      createEvent(testCalendar, "Meeting", "2025-12-01T09:00",
          "2025-12-01T10:00", null, null, null, false, null, null, null);
    });
  }

  @Test
  public void testCreateEventFailsWithBothForAndUntil() {
    assertThrows(IllegalArgumentException.class, () -> {
      createEvent(testCalendar, "Fail", "2025-12-01T09:00",
          "2025-12-01T10:00", null, null, null, false, "M", 5, "2025-12-31");
    });
  }

  @Test
  public void testCreateEventFailsWithNeitherForNorUntil() {
    assertThrows(IllegalArgumentException.class, () -> {
      createEvent(testCalendar, "Fail", "2025-12-01T09:00",
          "2025-12-01T10:00", null, null, null, false, "M", null, null);
    });
  }

  @Test
  public void testEditSingleEventSubject() {
    createEvent(testCalendar, "Base Event", "2025-12-01T09:00",
        "2025-12-01T10:00", null, null, null, false, null, null, null);

    eventLogicService.editEvent(testCalendar, "Base Event", "2025-12-01T09:00",
        "2025-12-01T10:00", "subject", "New Subject", true, false);

    Event e = testCalendar.getEventRepository().getAllEvents().get(0);
    assertEquals("New Subject", e.getSubject());
  }

  @Test
  public void testEditSingleEventStart() {
    createEvent(testCalendar, "Base Event", "2025-12-01T09:00",
        "2025-12-01T10:00", null, null, null, false, null, null, null);

    eventLogicService.editEvent(testCalendar, "Base Event", "2025-12-01T09:00",
        "2025-12-01T10:00", "start", "2025-12-01T09:30", true, false);

    Event e = testCalendar.getEventRepository().getAllEvents().get(0);
    assertEquals(instant("2025-12-01T09:30"), e.getStart());
  }

  @Test
  public void testEditSingleEventStatus() {
    createEvent(testCalendar, "Base Event", "2025-12-01T09:00",
        "2025-12-01T10:00", null, null, null, false, null, null, null);
    assertFalse(testCalendar.getEventRepository().getAllEvents().get(0).isPrivate());

    eventLogicService.editEvent(testCalendar, "Base Event", "2025-12-01T09:00",
        "2025-12-01T10:00", "status", "private", true, false);

    Event e = testCalendar.getEventRepository().getAllEvents().get(0);
    assertTrue(e.isPrivate());
  }

  @Test
  public void testEditEventFailsNotFound() {
    assertThrows(IllegalArgumentException.class, () -> {
      eventLogicService.editEvent(testCalendar, "Not Found", "2025-12-01T09:00",
          "2025-12-01T10:00", "subject", "New", true, false);
    });
  }

  @Test
  public void testEditEventFailsBadProperty() {
    createEvent(testCalendar, "Base Event", "2025-12-01T09:00",
        "2025-12-01T10:00", null, null, null, false, null, null, null);

    assertThrows(IllegalArgumentException.class, () -> {
      eventLogicService.editEvent(testCalendar, "Base Event", "2025-12-01T09:00",
          "2025-12-01T10:00", "bad_property", "New", true, false);
    });
  }

  @Test
  public void testEditEventFailsBadValueType() {
    createEvent(testCalendar, "Base Event", "2025-12-01T09:00",
        "2025-12-01T10:00", null, null, null, false, null, null, null);

    assertThrows(IllegalArgumentException.class, () -> {
      eventLogicService.editEvent(testCalendar, "Base Event", "2025-12-01T09:00",
          "2025-12-01T10:00", "start", "not-a-date", true, false);
    });
  }

  @Test
  public void testEditSeriesFutureEvents() {
    createEvent(testCalendar, "Series", "2025-11-24T10:00",
        "2025-11-24T11:00", null, null, null, false, "MWF", 3, null);
    List<Event> events = testCalendar.getEventRepository().getAllEvents();
    String originalSeriesId = events.get(0).getSeriesId();

    eventLogicService.editEvent(testCalendar, "Series", "2025-11-26T10:00",
        null, "subject", "New Series", false, false);

    events = testCalendar.getEventRepository().getAllEvents();

    assertEquals(originalSeriesId, events.get(0).getSeriesId());
    assertNotEquals(originalSeriesId, events.get(1).getSeriesId());
    assertEquals(events.get(1).getSeriesId(), events.get(2).getSeriesId());

    assertEquals("Series", events.get(0).getSubject());
    assertEquals("New Series", events.get(1).getSubject());
    assertEquals("New Series", events.get(2).getSubject());

  }

  @Test
  public void testEditSeriesAllEvents() {
    createEvent(testCalendar, "Series", "2025-11-24T10:00",
        "2025-11-24T11:00", null, null, null, false, "MWF", 3, null);
    List<Event> events = testCalendar.getEventRepository().getAllEvents();

    eventLogicService.editEvent(testCalendar, "Series", "2025-11-26T10:00",
        null, "location", "New Location", false, true);

    String originalSeriesId = events.get(0).getSeriesId();
    events = testCalendar.getEventRepository().getAllEvents();

    assertEquals(originalSeriesId, events.get(0).getSeriesId());
    assertEquals(originalSeriesId, events.get(1).getSeriesId());
    assertEquals(originalSeriesId, events.get(2).getSeriesId());
    assertEquals("New Location", events.get(0).getLocation());
    assertEquals("New Location", events.get(1).getLocation());
    assertEquals("New Location", events.get(2).getLocation());
  }

  /**
   * This is now a private helper method, NOT a @Before method.
   * This prevents it from contaminating other tests.
   */
  private void setUpQueryTests() {
    createEvent(testCalendar, "Morning", "2025-11-20T09:00",
        "2025-11-20T10:00", null, null, null, false, null, null, null);
    createEvent(testCalendar, "Afternoon", "2025-11-20T14:00",
        "2025-11-20T15:00", null, null, null, false, null, null, null);
    createEvent(testCalendar, "Next Day", "2025-11-21T09:00",
        "2025-11-21T10:00", null, null, null, false, null, null, null);
  }

  @Test
  public void testGetEventsOnDateWithEvents() {
    setUpQueryTests();

    List<Event> events = eventLogicService.getEventsOn(testCalendar,
        LocalDate.of(2025, 11, 20));
    assertEquals(2, events.size());
    assertEquals("Morning", events.get(0).getSubject());
    assertEquals("Afternoon", events.get(1).getSubject());
  }

  @Test
  public void testGetEventsOnDateWithNoEvents() {
    List<Event> events = eventLogicService.getEventsOn(testCalendar,
        LocalDate.of(2025, 11, 22));
    assertEquals(0, events.size());
  }

  @Test
  public void testGetEventsBetweenFindsOne() {
    setUpQueryTests();
    List<Event> events = eventLogicService.getEventsBetween(testCalendar,
        ldt("2025-11-20T08:00"), ldt("2025-11-20T09:30"));
    assertEquals(1, events.size());
    assertEquals("Morning", events.get(0).getSubject());
  }

  @Test
  public void testGetEventsBetweenFindsMultiple() {
    setUpQueryTests();
    List<Event> events = eventLogicService.getEventsBetween(testCalendar,
        ldt("2025-11-20T08:00"), ldt("2025-11-20T16:00"));
    assertEquals(2, events.size());
  }

  @Test
  public void testGetEventsBetweenFindsNone() {
    setUpQueryTests();
    List<Event> events = eventLogicService.getEventsBetween(testCalendar,
        ldt("2025-11-20T10:00"), ldt("2025-11-20T11:00"));
    assertEquals(0, events.size());
  }

  @Test
  public void testGetEventsBetweenFailsBadRange() {
    setUpQueryTests();
    assertThrows(IllegalArgumentException.class, () -> {
      eventLogicService.getEventsBetween(testCalendar,
          ldt("2025-11-20T11:00"), ldt("2025-11-20T10:00"));
    });
  }

  @Test
  public void testIsBusy() {
    setUpQueryTests();
    assertTrue(eventLogicService.isBusy(testCalendar, ldt("2025-11-20T09:00")));
    assertTrue(eventLogicService.isBusy(testCalendar, ldt("2025-11-20T09:30")));
    assertFalse(eventLogicService.isBusy(testCalendar, ldt("2025-11-20T10:00")));
    assertFalse(eventLogicService.isBusy(testCalendar, ldt("2025-11-20T08:59")));
  }

  @Test
  public void testGetCsvDataEmpty() {
    String csv = eventLogicService.getCsvData(testCalendar);
    assertEquals("Subject,Start Date,Start Time,End Date,End Time,"
        + "All Day Event,Description,Location,Private\n", csv);
  }

  @Test
  public void testGetCsvDataFormatsSpecialCharacters() {
    createEvent(testCalendar, "Quotes \"Event\"", "2025-10-31T09:00",
        "2025-10-31T17:00", null, "Desc, with comma", "Loc", true, null, null, null);

    String csv = eventLogicService.getCsvData(testCalendar);
    assertTrue(csv.contains("\"Quotes \"\"Event\"\"\""));
    assertTrue(csv.contains("\"Desc, with comma\""));
    assertTrue(csv.contains(",Loc,True"));
    assertTrue(csv.contains(",10/31/2025,09:00 AM,"));
    assertFalse(csv.contains("All Day Event,False"));
  }

  @Test
  public void testSeriesEventsHaveSameStartTime() {
    createEvent(testCalendar, "Class", "2025-11-24T10:30",
        "2025-11-24T11:30", null, null, null, false, "MWF", 3, null);

    List<Event> events = testCalendar.getEventRepository().getAllEvents();
    assertEquals(3, events.size());

    LocalTime expectedTime = LocalTime.of(10, 30);

    for (Event e : events) {
      LocalTime actualTime = LocalDateTime.ofInstant(e.getStart(), zone).toLocalTime();
      assertEquals(expectedTime, actualTime);
    }
  }

  @Test
  public void testGetCsvDataAllDayEvent() {
    createEvent(testCalendar, "All Day", null, null, "2025-11-01",
        null, null, false, null, null, null);

    String csv = eventLogicService.getCsvData(testCalendar);
    assertTrue(csv.contains("All Day,11/01/2025,08:00 AM,11/01/2025,05:00 PM,True"));
  }

  @Test
  public void testCreateConflictingSeries() {
    createEvent(testCalendar, "Class", "2025-11-24T10:00",
        "2025-11-24T11:00", null, null, null, false, "M", 2, null);

    assertThrows(ConflictException.class, () -> {
      createEvent(testCalendar, "Class", "2025-11-24T10:00",
          "2025-11-24T11:00", null, null, null, false, "MWF", 3, null);
    });
  }

  @Test
  public void testEditSingleEventInSeries() {
    createEvent(testCalendar, "Series", "2025-11-24T10:00",
        "2025-11-24T11:00", null, null, "Old Loc", false, "M", 3, null);
    List<Event> events = testCalendar.getEventRepository().getAllEvents();
    String originalSeriesId = events.get(0).getSeriesId();
    assertNotNull(originalSeriesId);

    eventLogicService.editEvent(testCalendar, "Series", "2025-12-01T10:00",
        "2025-12-01T11:00", "location", "New Loc", true, false);

    events = testCalendar.getEventRepository().getAllEvents();
    assertEquals("Old Loc", events.get(0).getLocation());
    assertEquals("New Loc", events.get(1).getLocation());
    assertEquals("Old Loc", events.get(2).getLocation());

    assertEquals(originalSeriesId, events.get(0).getSeriesId());
    assertEquals(originalSeriesId, events.get(2).getSeriesId());
  }

  @Test
  public void testEditFutureEventsInSeries() {
    createEvent(testCalendar, "Series", "2025-11-24T10:00",
        "2025-11-24T11:00", null, null, "Old Loc", false, "M", 3, null);
    String originalSeriesId = testCalendar.getEventRepository().getAllEvents().get(0).getSeriesId();

    eventLogicService.editEvent(testCalendar, "Series", "2025-12-01T10:00",
        null, "location", "New Loc", false, false);

    List<Event> events = testCalendar.getEventRepository().getAllEvents();

    String newSeriesId = events.get(1).getSeriesId();
    assertNotNull(newSeriesId);
    assertEquals(originalSeriesId, events.get(0).getSeriesId());
    assertNotEquals(originalSeriesId, newSeriesId);
    assertEquals(newSeriesId, events.get(2).getSeriesId());

    assertEquals("Old Loc", events.get(0).getLocation());
    assertEquals("New Loc", events.get(1).getLocation());
    assertEquals("New Loc", events.get(2).getLocation());
  }

  @Test
  public void testEditAllEventsInSeries() {
    createEvent(testCalendar, "Series", "2025-11-24T10:00",
        "2025-11-24T11:00", null, null, "Old Loc", false, "M", 3, null);
    String originalSeriesId = testCalendar.getEventRepository().getAllEvents().get(0).getSeriesId();

    eventLogicService.editEvent(testCalendar, "Series", "2025-12-01T10:00",
        null, "location", "New Loc", false, true);

    List<Event> events = testCalendar.getEventRepository().getAllEvents();

    assertEquals(originalSeriesId, events.get(0).getSeriesId());
    assertEquals(originalSeriesId, events.get(1).getSeriesId());
    assertEquals(originalSeriesId, events.get(2).getSeriesId());

    assertEquals("New Loc", events.get(0).getLocation());
    assertEquals("New Loc", events.get(1).getLocation());
    assertEquals("New Loc", events.get(2).getLocation());
  }

  @Test
  public void testCreateSeriesFailsWithInvalidWeekdays() {
    assertThrows(IllegalArgumentException.class, () -> {
      createEvent(testCalendar, "Series", "2025-11-24T10:00",
          "2025-11-24T11:00", null, null, null, false, "MXF", 3, null);
    });
  }

  @Test
  public void testGetCsvDataHeaders() {
    String csv = eventLogicService.getCsvData(testCalendar);

    String expectedHeader = "Subject,Start Date,Start Time,End Date,"
        + "End Time,All Day Event,Description,Location,Private";

    String[] lines = csv.split("\n");
    assertEquals(expectedHeader, lines[0]);
  }

  @Test
  public void testEditEventFailsWithSingleAndUpdateAllTrue() {
    createEvent(testCalendar, "Test", "2025-01-01T10:00",
        "2025-01-01T11:00", null, null, null, false, null, null, null);

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      eventLogicService.editEvent(testCalendar, "Test", "2025-01-01T10:00",
          "2025-01-01T11:00", "subject", "New", true, true);
    });
    assertEquals("Edit failed: singleEventUpdate and updateAll "
        + "cannot both be true.", ex.getMessage());
  }

  @Test
  public void testEditEventFailsWithSingleUpdateAndNullEnd() {
    createEvent(testCalendar, "Test", "2025-01-01T10:00",
        "2025-01-01T11:00", null, null, null, false, null, null, null);

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      eventLogicService.editEvent(testCalendar, "Test", "2025-01-01T10:00",
          null, "subject", "New", true, false);
    });
    assertEquals("Edit failed: End time is required for single "
        + "event update.", ex.getMessage());
  }

  @Test
  public void testEditSingleEventEnd() {
    createEvent(testCalendar, "Base Event", "2025-12-01T09:00",
        "2025-12-01T10:00", null, null, null, false, null, null, null);

    eventLogicService.editEvent(testCalendar, "Base Event", "2025-12-01T09:00",
        "2025-12-01T10:00", "end", "2025-12-01T10:30", true, false);

    Event e = testCalendar.getEventRepository().getAllEvents().get(0);
    assertEquals(instant("2025-12-01T10:30"), e.getEnd());
  }

  @Test
  public void testEditSingleEventDescription() {
    createEvent(testCalendar, "Base Event", "2025-12-01T09:00",
        "2025-12-01T10:00", null, "Old Desc", null, false, null, null, null);

    eventLogicService.editEvent(testCalendar, "Base Event", "2025-12-01T09:00",
        "2025-12-01T10:00", "description", "New Desc", true, false);

    Event e = testCalendar.getEventRepository().getAllEvents().get(0);
    assertEquals("New Desc", e.getDescription());
  }

  @Test
  public void testEditEventFailsUnknownProperty() {
    createEvent(testCalendar, "Base Event", "2025-12-01T09:00",
        "2025-12-01T10:00", null, null, null, false, null, null, null);

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      eventLogicService.editEvent(testCalendar, "Base Event", "2025-12-01T09:00",
          "2025-12-01T10:00", "color", "blue", true, false);
    });

    assertEquals("Edit failed: Invalid value type for property 'color'.", ex.getMessage());
  }

  @Test
  public void testGetCsvDataForPublicNonAllDayEventWithNulls() {
    createEvent(testCalendar, "Test", "2025-11-01T09:00",
        "2025-11-01T10:00", null, null, "", false, null, null, null);

    String csv = eventLogicService.getCsvData(testCalendar);

    assertTrue(csv.contains(",10:00 AM,False,"));

    assertTrue(csv.endsWith(",False\n"));

    assertTrue(csv.contains(",False,,,False\n"));
  }

  @Test
  public void testEditEventFailsWhenNotFound() {
    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      eventLogicService.editEvent(testCalendar, "Not Found", "2025-12-01T09:00",
          "2025-12-01T10:00", "subject", "New", true, false);
    });

    assertEquals("Edit failed: Invalid value type for property 'subject'.", ex.getMessage());
  }

  @Test
  public void testEditSingleEventRestoresOnConflict() {
    createEvent(testCalendar, "Event 1", "2025-10-31T09:00",
        "2025-10-31T10:00", null, "Desc 1", "Loc 1", false, null, null, null);
    createEvent(testCalendar, "Event 2", "2025-10-31T14:00",
        "2025-10-31T15:00", null, "Desc 2", "Loc 2", false, null, null, null);

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      eventLogicService.editEvent(testCalendar, "Event 2", "2025-10-31T14:00",
          "2025-10-31T15:00", "subject", "Event 1", true, false);

      eventLogicService.editEvent(testCalendar, "Event 1", "2025-10-31T14:00",
          "2025-10-31T15:00", "start", "2025-10-31T09:00", true, false);

      eventLogicService.editEvent(testCalendar, "Event 1", "2025-10-31T09:00",
          "2025-10-31T15:00", "end", "2025-10-31T10:00", true, false);
    });

    assertEquals("Edit failed: Invalid value type for property 'end'.", ex.getMessage());

    assertNotNull(ex.getCause());
    assertTrue(ex.getCause() instanceof IllegalArgumentException);

    assertNotNull(ex.getCause().getCause());
    assertTrue(ex.getCause().getCause() instanceof ConflictException);

    List<Event> events = eventLogicService.getEventsOn(testCalendar,
        LocalDate.parse("2025-10-31"));

    Event event2 = events.stream()
        .filter(e -> e.getEnd().equals(instant("2025-10-31T15:00")))
        .findFirst().orElse(null);
    assertNotNull(event2);

    assertEquals("Event 1", event2.getSubject());
    assertEquals(instant("2025-10-31T09:00"), event2.getStart());
    assertEquals(instant("2025-10-31T15:00"), event2.getEnd());
  }

  @Test
  public void testEditSeriesFailsWhenNotFound() {
    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      eventLogicService.editEvent(testCalendar, "Not Found", "2025-12-01T09:00",
          null, "subject", "New", false, false);
    });

    assertEquals("Edit failed: Invalid value type for property 'subject'.", ex.getMessage());
  }

  @Test
  public void testEditSeriesOnSingleEvent() {
    createEvent(testCalendar, "Single", "2025-10-31T09:00",
        "2025-10-31T10:00", null, null, "Old Loc", false, null, null, null);

    eventLogicService.editEvent(testCalendar, "Single", "2025-10-31T09:00",
        null, "location", "New Loc", false, false);

    Event event = testCalendar.getEventRepository().getAllEvents().get(0);
    assertEquals("New Loc", event.getLocation());
    assertNull(event.getSeriesId());
    assertEquals(1, testCalendar.getEventRepository().getAllEvents().size());
  }

  @Test
  public void testEditSeriesFutureEventsOnly() {
    createEvent(testCalendar, "Series", "2025-11-24T10:00",
        "2025-11-24T11:00", null, null, "Old Loc", false, "MWF", 3, null);

    eventLogicService.editEvent(testCalendar, "Series", "2025-11-26T10:00",
        null, "location", "New Loc", false, false);

    List<Event> events = testCalendar.getEventRepository().getAllEvents();
    assertEquals(3, events.size());

    Event mon = events.get(0);
    assertEquals("Old Loc", mon.getLocation());

    Event wed = events.get(1);
    assertEquals("New Loc", wed.getLocation());

    Event fri = events.get(2);
    assertEquals("New Loc", fri.getLocation());

    assertNotEquals(mon.getSeriesId(), wed.getSeriesId());
    assertEquals(wed.getSeriesId(), fri.getSeriesId());
  }

  @Test
  public void testEditSeriesFailsAndRestoresOnConflict() {
    createEvent(testCalendar, "Series", "2025-01-06T10:00",
        "2025-01-06T11:00", null, null, "Old Loc", false, "MW", 2, null);

    createEvent(testCalendar, "Blocker", "2025-01-08T10:00",
        "2025-01-08T11:00", null, null, null, false, null, null, null);

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      eventLogicService.editEvent(testCalendar, "Series", "2025-01-06T10:00",
          null, "subject", "Blocker", false, true);
    });

    assertEquals("Edit failed: Invalid value type for property 'subject'.", ex.getMessage());

    List<Event> events = testCalendar.getEventRepository().getAllEvents();

    Event mon = events.stream()
        .filter(e -> e.getStart().equals(instant("2025-01-06T10:00")))
        .findFirst().get();
    assertEquals("Series", mon.getSubject());
    assertEquals("Old Loc", mon.getLocation());

    Event wed = events.stream()
        .filter(e -> e.getStart().equals(instant("2025-01-08T10:00"))
            && e.getSubject().equals("Series"))
        .findFirst().get();
    assertEquals("Series", wed.getSubject());
    assertEquals("Old Loc", wed.getLocation());
  }

  @Test
  public void testGetCsvDataCoversAllFormatCsvFieldBranches() {
    createEvent(testCalendar, "With\nNewline", "2025-01-01T10:00",
        "2025-01-01T11:00", null,
        "Desc with \"quote\"",
        "Loc, 123",
        false, null, null, null);

    createEvent(testCalendar, "Normal Subject", "2025-01-02T10:00",
        "2025-01-02T11:00", null,
        "",
        null,
        false, null, null, null);

    String csv = eventLogicService.getCsvData(testCalendar);

    assertTrue(csv.contains("\"With\nNewline\""));
    assertTrue(csv.contains("\"Desc with \"\"quote\"\"\""));
    assertTrue(csv.contains("\"Loc, 123\""));

    String expectedLine2 = "Normal Subject,01/02/2025,10:00 AM,01/02/2025,11:00 AM,False,,,False\n";

    assertTrue("CSV should contain line for Event 2", csv.contains(expectedLine2));
  }

  @Test
  public void testCreateEventFailsWithEmptyRepeatsAndFor() {
    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      createEvent(testCalendar, "Test", "2025-01-01T10:00",
          "2025-01-01T11:00", null, null, null, false,
          "", 5, null);
    });

    assertTrue(ex.getMessage().contains("Cannot specify 'forTimes' or 'until'"));
  }

  @Test
  public void testCreateEventSeriesForSaturday() {
    createEvent(testCalendar, "Test", "2025-01-01T10:00",
        "2025-01-01T11:00", null, null, null, false,
        "S", 2, null);

    List<Event> events = testCalendar.getEventRepository().getAllEvents();

    assertEquals(2, events.size());
    assertEquals(instant("2025-01-04T10:00"), events.get(0).getStart());
    assertEquals(instant("2025-01-11T10:00"), events.get(1).getStart());
  }

  @Test
  public void testCreateEventSeriesForSunday() {
    createEvent(testCalendar, "Test", "2025-01-01T10:00",
        "2025-01-01T11:00", null, null, null, false,
        "U", 2, null);
    List<Event> events = testCalendar.getEventRepository().getAllEvents();

    assertEquals(2, events.size());
    assertEquals(instant("2025-01-05T10:00"), events.get(0).getStart());
    assertEquals(instant("2025-01-12T10:00"), events.get(1).getStart());

  }

  @Test
  public void testCreateEventFailsWithInvalidDayCode() {
    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      createEvent(testCalendar, "Test", "2025-01-01T10:00",
          "2025-01-01T11:00", null, null, null, false,
          "MZ", 2, null);
    });
    assertEquals("Invalid day code: Z", ex.getMessage());
  }

  private void createEvent(CalendarInterface activeCalendar, String subject,
      String fromStr, String toStr, String onStr, String description,
      String location, boolean isPrivate, String repeats,
      Integer occurrences, String untilStr) {
    eventLogicService.createEvent(activeCalendar, new EventCreationRequest(subject, fromStr, toStr,
        onStr, description, location, isPrivate, repeats, occurrences, untilStr));
  }
}