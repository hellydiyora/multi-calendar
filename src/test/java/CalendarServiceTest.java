import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import calendar.model.Event;
import calendar.model.exceptions.ConflictException;
import calendar.service.CalendarService;
import calendar.service.CalendarServiceImpl;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import org.junit.Before;
import org.junit.Test;

/**
 * A class to test {@link CalendarServiceImpl}.
 * This test now works with the service layer, not the repository.
 */
public class CalendarServiceTest {

  private final String start1String = "2024-01-15T10:00";
  private final String end1String = "2024-01-15T11:00";
  private final String date1 = "2024-01-15";
  private CalendarService service;

  /**
   * Setup to use before every test.
   */
  @Before
  public void setUp() {
    service = new CalendarServiceImpl();

    service.createCalendar("Test", "America/New_York");
    service.useCalendar("Test");
  }

  private LocalDateTime ldt(String s) {
    return LocalDateTime.parse(s);
  }

  private LocalDate date(String s) {
    return LocalDate.parse(s);
  }

  @Test
  public void testCreateEventSingle() {
    service.createEvent("Test Event", start1String, end1String, null,
        "Desc", "Loc", false, null, null, null);

    List<Event> events = service.getEventsOn(LocalDate.parse(date1));
    assertEquals(1, events.size());
    assertEquals("Test Event", events.get(0).getSubject());
  }

  @Test
  public void testCreateEventAllDaySimple() {
    service.createEvent("All Day", null, null, date1,
        "Desc", "Loc", false, null, null, null);

    List<Event> events = service.getEventsOn(LocalDate.parse(date1));
    assertEquals(1, events.size());
    assertEquals("All Day", events.get(0).getSubject());

    ZoneId zone = service.getCurrentCalendarTimezone();
    LocalDateTime startLdt = LocalDateTime.ofInstant(events.get(0).getStart(), zone);
    LocalDateTime endLdt = LocalDateTime.ofInstant(events.get(0).getEnd(), zone);

    assertEquals(LocalDateTime.parse("2024-01-15T08:00"), startLdt);
    assertEquals(LocalDateTime.parse("2024-01-15T17:00"), endLdt);
  }

  @Test
  public void testCreateEventSeriesOccurrences() {
    String days = "MWF";
    service.createEvent("Series", start1String, end1String, null,
        "Desc", "Loc", false, days, 3, null);

    List<Event> monEvents = service.getEventsOn(LocalDate.parse("2024-01-15"));
    assertEquals(1, monEvents.size());
    List<Event> wedEvents = service.getEventsOn(LocalDate.parse("2024-01-17"));
    assertEquals(1, wedEvents.size());
    List<Event> friEvents = service.getEventsOn(LocalDate.parse("2024-01-19"));
    assertEquals(1, friEvents.size());
  }

  @Test
  public void testCreateEventSeriesUntil() {
    String days = "TR";
    String untilDate = "2024-01-23";
    service.createEvent("Series", start1String, end1String, null,
        "Desc", "Loc", false, days, null, untilDate);

    List<Event> tueEvents = service.getEventsOn(LocalDate.parse("2024-01-16"));
    List<Event> thuEvents = service.getEventsOn(LocalDate.parse("2024-01-18"));
    List<Event> tue2Events = service.getEventsOn(LocalDate.parse("2024-01-23"));

    assertEquals(1, tueEvents.size());
    assertEquals(1, thuEvents.size());
    assertEquals(1, tue2Events.size());
  }

  @Test
  public void testEditEventSeriesFuture() {
    String days = "MWF";
    service.createEvent("Series", start1String, end1String, null, null,
        "Old Loc", false, days, 3, null);

    String wedStartString = "2024-01-17T10:00";
    service.editEvent("Series", wedStartString, null, "location",
        "New Loc", false, false);

    Event monEvent = service.getEventsOn(LocalDate.parse("2024-01-15")).get(0);
    assertEquals("Old Loc", monEvent.getLocation());
    String oldSeriesId = monEvent.getSeriesId();

    Event wedEvent = service.getEventsOn(LocalDate.parse("2024-01-17")).get(0);
    assertEquals("New Loc", wedEvent.getLocation());
    String newSeriesId = wedEvent.getSeriesId();

    Event friEvent = service.getEventsOn(LocalDate.parse("2024-01-19")).get(0);
    assertEquals("New Loc", friEvent.getLocation());

    assertNotEquals(oldSeriesId, newSeriesId);
    assertEquals(newSeriesId, friEvent.getSeriesId());
  }

  @Test
  public void testGetCsvData() {
    service.createEvent("Meeting, Important", start1String, end1String, null,
        "Desc \"quotes\"", "Room 1", false, null, null, null);

    String csv = service.getCsvData();
    assertTrue(csv.contains("\"Meeting, Important\""));
    assertTrue(csv.contains("\"Desc \"\"quotes\"\"\""));
  }

  @Test
  public void testCreateCalendarFailsDuplicateName() {
    Exception e = assertThrows(IllegalArgumentException.class, () -> {
      service.createCalendar("Test", "America/Los_Angeles");
    });
    assertEquals("A calendar with the name 'Test' already exists.", e.getMessage());
  }

  @Test
  public void testCreateCalendarFailsBadTimezone() {
    Exception e = assertThrows(IllegalArgumentException.class, () -> {
      service.createCalendar("BadZone", "Mars/Gale_Crater");
    });
    assertTrue(e.getMessage().contains("Invalid timezone ID"));
  }

  @Test
  public void testUseCalendarFailsNotFound() {
    Exception e = assertThrows(IllegalArgumentException.class, () -> {
      service.useCalendar("NotFound");
    });
    assertEquals("Calendar 'NotFound' not found.", e.getMessage());
  }

  @Test
  public void testEditCalendarNameFailsDuplicate() {
    service.createCalendar("Home", "America/Los_Angeles");
    Exception e = assertThrows(IllegalArgumentException.class, () -> {
      service.editCalendarName("Test", "Home");
    });
    assertEquals("A calendar with the name 'Home' already exists.", e.getMessage());
  }

  @Test
  public void testEditCalendarNameFailsNotFound() {
    Exception e = assertThrows(IllegalArgumentException.class, () -> {
      service.editCalendarName("NotFound", "NewName");
    });
    assertEquals("Calendar 'NotFound' not found.", e.getMessage());
  }

  @Test
  public void testEditCalendarTimezoneFailsBadZone() {
    Exception e = assertThrows(IllegalArgumentException.class, () -> {
      service.editCalendarTimezone("Test", "PST");
    });
    assertTrue(e.getMessage().contains("Invalid timezone ID"));
  }

  @Test
  public void testEditCalendarFailsBadProperty() {
    assertThrows(IllegalArgumentException.class, () -> {
      service.editCalendarTimezone("Test", "new-zone-name");
    });
  }

  @Test
  public void testEventCommandsFailWhenNoCalendarInUse() {
    CalendarService freshService = new CalendarServiceImpl();

    assertThrows(IllegalStateException.class, () -> {
      freshService.createEvent("Test", start1String, end1String, null,
          null, null, false, null, null, null);
    });
    assertThrows(IllegalStateException.class, () -> {
      freshService.editEvent("Test", start1String, end1String, "subject", "New",
          true, false);
    });
    assertThrows(IllegalStateException.class, () -> {
      freshService.getEventsOn(date(date1));
    });
    assertThrows(IllegalArgumentException.class, () -> {
      freshService.copyEvent("Test", ldt(start1String), "Home", ldt(start1String));
    });
    assertThrows(IllegalStateException.class, () -> {
      freshService.exportCalendar("file.csv");
    });
  }

  @Test
  public void testCopyEventSingleFailsSourceEventNotFound() {
    service.createCalendar("Home", "America/Los_Angeles");
    Exception e = assertThrows(IllegalArgumentException.class, () -> {
      service.copyEvent("NotFound", ldt("2025-11-20T10:00"), "Home", ldt("2025-12-01T14:00"));
    });
    assertTrue(e.getMessage().contains("not found"));
  }

  @Test
  public void testCopyEventSingleFailsTargetCalNotFound() {
    service.createEvent("Test Event", start1String, end1String, null,
        null, null, false, null, null, null);

    Exception e = assertThrows(IllegalArgumentException.class, () -> {
      service.copyEvent("Test Event", ldt(start1String), "NotFound", ldt("2025-12-01T14:00"));
    });
    assertEquals("Target calendar 'NotFound' not found.", e.getMessage());
  }

  @Test
  public void testCopyEventSingleFailsOnConflict() {
    service.createEvent("Test Event", start1String, end1String, null,
        null, null, false, null, null, null);

    service.createCalendar("Home", "America/Los_Angeles");
    service.useCalendar("Home");
    service.createEvent("Test Event", "2025-12-01T10:00", "2025-12-01T11:00",
        null, null, null, false, null, null, null);

    service.useCalendar("Test");

    Exception e = assertThrows(ConflictException.class, () -> {
      service.copyEvent("Test Event", ldt(start1String), "Home", ldt("2025-12-01T10:00"));
    });
    assertTrue(e.getMessage().contains("Event conflict"));
  }

  @Test
  public void testCopyEventsOnTimezoneConversionPstToEst() {
    service.createCalendar("LA", "America/Los_Angeles");
    service.useCalendar("LA");
    service.createEvent("LA-Lunch", "2025-11-20T14:00", "2025-11-20T15:00",
        null, null, null, false, null, null, null);

    service.copyEventsOn(date("2025-11-20"), "Test", date("2025-12-01"));

    service.useCalendar("Test");
    List<Event> events = service.getEventsOn(date("2025-12-01"));
    assertEquals(1, events.size());

    ZoneId est = ZoneId.of("America/New_York");
    LocalDateTime startLdt = LocalDateTime.ofInstant(events.get(0).getStart(), est);
    assertEquals(ldt("2025-12-01T17:00"), startLdt);
  }

  @Test
  public void testCopyEventsBetweenSeriesRetained() {
    service.createEvent("NY-Series", "2025-11-17T09:00", "2025-11-17T10:00",
        null, null, null, false, "M", 2, null);

    service.createCalendar("LA", "America/Los_Angeles");

    service.copyEventsBetween(date("2025-11-17"), date("2025-11-24"), "LA", date("2025-12-01"));

    service.useCalendar("LA");
    List<Event> ev1 = service.getEventsOn(date("2025-12-01"));
    List<Event> ev2 = service.getEventsOn(date("2025-12-08"));

    assertEquals(1, ev1.size());
    assertEquals(1, ev2.size());

    assertNotNull(ev1.get(0).getSeriesId());
    assertNotNull(ev2.get(0).getSeriesId());
    assertEquals(ev1.get(0).getSeriesId(), ev2.get(0).getSeriesId());

    ZoneId pst = ZoneId.of("America/Los_Angeles");
    LocalDateTime startLdt = LocalDateTime.ofInstant(ev1.get(0).getStart(), pst);
    assertEquals(ldt("2025-12-01T06:00"), startLdt);
  }

  @Test
  public void testCopyEventsBetweenCopiesOnlyPartialSeries() {
    service.createEvent("NY-Series", "2025-11-17T09:00", "2025-11-17T10:00",
        null, null, null, false, "M", 3, null);

    service.createCalendar("LA", "America/Los_Angeles");

    service.copyEventsBetween(date("2025-11-17"), date("2025-11-24"), "LA", date("2025-12-01"));

    service.useCalendar("LA");
    List<Event> ev1 = service.getEventsOn(date("2025-12-01"));
    List<Event> ev2 = service.getEventsOn(date("2025-12-08"));
    List<Event> ev3 = service.getEventsOn(date("2025-12-15"));

    assertEquals(1, ev1.size());
    assertEquals(1, ev2.size());
    assertEquals(0, ev3.size());

    assertEquals(ev1.get(0).getSeriesId(), ev2.get(0).getSeriesId());
  }

  @Test
  public void testExportCalendariCal() throws Exception {
    String path = service.exportCalendar("my_cal.ical");
    assertTrue(path.contains("my_cal.ical"));
  }

  @Test
  public void testExportCalendarFailsUnknownExtension() {
    Exception e = assertThrows(IllegalArgumentException.class, () -> {
      service.exportCalendar("my_cal.txt");
    });
    System.out.println(e.getMessage());
    assertEquals("Unsupported file format. Please use '.csv' or '.ical'.", e.getMessage());
  }
}