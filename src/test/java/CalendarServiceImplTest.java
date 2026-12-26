import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import static org.testng.AssertJUnit.assertFalse;

import calendar.model.CalendarInterface;
import calendar.model.Event;
import calendar.model.exceptions.ConflictException;
import calendar.service.CalendarService;
import calendar.service.CalendarServiceImpl;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

/**
 * Comprehensive tests for CalendarServiceImpl and its parent EventServiceImpl.
 * Focuses on calendar management, copying logic, and uncovered branches
 * for JaCoCo and PIT mutation testing.
 */
public class CalendarServiceImplTest {

  private final String workZoneId = "America/New_York";
  private final String homeZoneId = "America/Los_Angeles";
  private final ZoneId workZone = ZoneId.of(workZoneId);
  private final ZoneId homeZone = ZoneId.of(homeZoneId);
  private CalendarService service;

  private LocalDateTime ldt(String s) {
    return LocalDateTime.parse(s);
  }

  private LocalDate ld(String s) {
    return LocalDate.parse(s);
  }

  /**
   * Setup to use before every test.
   */
  @Before
  public void setUp() {
    service = new CalendarServiceImpl();
    service.createCalendar("Work", workZoneId);
    service.useCalendar("Work");
  }

  @Test
  public void testMethodsFailWhenNoCalendarIsInUse() {
    CalendarService freshService = new CalendarServiceImpl();
    freshService.createCalendar("Test", "UTC");

    String errorMsg = "No calendar is in use. Please 'use calendar' first.";

    IllegalStateException ex;

    ex = assertThrows(IllegalStateException.class, () -> freshService.createEvent(
        "Subject", "2025-01-01T10:00", "2025-01-01T11:00", null,
        null, null, false, null, null, null));
    assertEquals(errorMsg, ex.getMessage());

    ex = assertThrows(IllegalStateException.class, () -> freshService.editEvent(
        "Subject", "2025-01-01T10:00", "2025-01-01T11:00",
        "subject", "New", true, false));
    assertEquals(errorMsg, ex.getMessage());

    ex = assertThrows(IllegalStateException.class,
        () -> freshService.getEventsOn(ld("2025-01-01")));
    assertEquals(errorMsg, ex.getMessage());

    ex = assertThrows(IllegalStateException.class, () -> freshService.getEventsBetween(
        ldt("2025-01-01T10:00"), ldt("2025-01-01T11:00")));
    assertEquals(errorMsg, ex.getMessage());

    ex = assertThrows(IllegalStateException.class,
        () -> freshService.isBusy(ldt("2025-01-01T10:00")));
    assertEquals(errorMsg, ex.getMessage());

    ex = assertThrows(IllegalStateException.class, () -> freshService.exportCalendar("test.csv"));
    assertEquals(errorMsg, ex.getMessage());

    ex = assertThrows(IllegalStateException.class,
        () -> freshService.findUniqueEvent("Subject", ldt("2025-01-01T10:00")));
    assertEquals(errorMsg, ex.getMessage());
  }

  @Test
  public void testCreateCalendarDuplicateName() {
    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      service.createCalendar("Work", "America/Chicago");
    });
    assertTrue(ex.getMessage().contains("A calendar with the name 'Work' already exists."));
  }

  @Test
  public void testCreateCalendarInvalidTimezone() {
    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      service.createCalendar("Invalid", "America/Fake_Zone");
    });
    assertTrue(ex.getMessage().contains("Invalid timezone ID: America/Fake_Zone"));
  }

  @Test
  public void testUseCalendarNotFound() {
    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      service.useCalendar("Personal");
    });
    assertTrue(ex.getMessage().contains("Calendar 'Personal' not found."));
  }

  @Test
  public void testGetCurrentCalendarNameAndTimezoneWhenNull() {
    CalendarService freshService = new CalendarServiceImpl();
    assertNull(freshService.getCurrentCalendarName());
    assertNull(freshService.getCurrentCalendarTimezone());
  }

  @Test
  public void testGetCurrentCalendarNameAndTimezoneWhenActive() {
    assertEquals("Work", service.getCurrentCalendarName());
    assertEquals(workZone, service.getCurrentCalendarTimezone());
  }

  @Test
  public void testGetAllCalendars() {
    assertEquals(1, service.getAllCalendars().size());
    service.createCalendar("Home", homeZoneId);
    List<CalendarInterface> calendars = service.getAllCalendars();
    assertEquals(2, calendars.size());
    assertTrue(calendars.stream().anyMatch(c -> c.getName().equals("Work")));
    assertTrue(calendars.stream().anyMatch(c -> c.getName().equals("Home")));
  }

  @Test
  public void testEditCalendarNameNotFound() {
    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      service.editCalendarName("Personal", "New Personal");
    });
    assertTrue(ex.getMessage().contains("Calendar 'Personal' not found."));
  }

  @Test
  public void testEditCalendarNameDuplicateNewName() {
    service.createCalendar("Home", homeZoneId);
    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      service.editCalendarName("Work", "Home");
    });
    assertTrue(ex.getMessage().contains("A calendar with the name 'Home' already exists."));
  }

  @Test
  public void testEditCalendarNameActiveCalendar() {
    service.editCalendarName("Work", "Work-Renamed");
    assertEquals("Work-Renamed", service.getCurrentCalendarName());
    assertEquals(1, service.getAllCalendars().size());
  }

  @Test
  public void testEditCalendarTimezoneNotFound() {
    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      service.editCalendarTimezone("Personal", homeZoneId);
    });
    assertTrue(ex.getMessage().contains("Calendar 'Personal' not found."));
  }

  @Test
  public void testEditCalendarTimezoneInvalidTimezone() {
    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      service.editCalendarTimezone("Work", "Invalid/Zone");
    });
    assertTrue(ex.getMessage().contains("Invalid timezone ID: Invalid/Zone"));
  }

  @Test
  public void testCopyEventHappyPath() {
    service.createEvent("Work Meeting", "2025-11-20T10:00", "2025-11-20T11:00",
        null, null, null, false, null, null, null);
    service.createCalendar("Home", homeZoneId);

    service.copyEvent("Work Meeting", ldt("2025-11-20T10:00"),
        "Home", ldt("2025-11-20T15:00"));

    service.useCalendar("Home");
    List<Event> homeEvents = service.getEventsOn(ld("2025-11-20"));
    assertEquals(1, homeEvents.size());
    Event copied = homeEvents.get(0);

    assertEquals("Work Meeting", copied.getSubject());
    LocalDateTime homeStart = LocalDateTime.ofInstant(copied.getStart(), homeZone);
    assertEquals(ldt("2025-11-20T15:00"), homeStart);
    LocalDateTime homeEnd = LocalDateTime.ofInstant(copied.getEnd(), homeZone);
    assertEquals(ldt("2025-11-20T16:00"), homeEnd);
  }

  @Test
  public void testCopyEventTargetCalendarNotFound() {
    service.createEvent("Work Meeting", "2025-11-20T10:00", "2025-11-20T11:00",
        null, null, null, false, null, null, null);
    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      service.copyEvent("Work Meeting", ldt("2025-11-20T10:00"),
          "Home", ldt("2025-11-20T15:00"));
    });
    assertEquals("Target calendar 'Home' not found.", ex.getMessage());
  }

  @Test
  public void testCopyEventSourceEventNotFound() {
    service.createCalendar("Home", homeZoneId);
    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      service.copyEvent("Nonexistent", ldt("2025-11-20T10:00"),
          "Home", ldt("2025-11-20T15:00"));
    });
    assertTrue(ex.getMessage().contains("Event 'Nonexistent' at 2025-11-20T10:00 not found."));
  }

  @Test
  public void testCopyEventCausesConflict() {
    service.createEvent("Work Meeting", "2025-11-20T10:00", "2025-11-20T11:00",
        null, null, null, false, null, null, null);
    service.createCalendar("Home", homeZoneId);

    service.useCalendar("Home");
    service.createEvent("Work Meeting", "2025-11-20T15:00", "2025-11-20T16:00",
        null, null, null, false, null, null, null);

    service.useCalendar("Work");

    assertThrows(ConflictException.class, () -> {
      service.copyEvent("Work Meeting", ldt("2025-11-20T10:00"),
          "Home", ldt("2025-11-20T15:00"));
    });
  }

  @Test
  public void testCopyEventsOnHappyPathAndTimezoneConversion() {
    service.createEvent("NY Event", "2025-11-20T10:00", "2025-11-20T11:00",
        null, null, null, false, null, null, null);
    service.createCalendar("Home", homeZoneId);

    service.copyEventsOn(ld("2025-11-20"), "Home", ld("2025-12-01"));

    service.useCalendar("Home");
    List<Event> homeEvents = service.getEventsOn(ld("2025-12-01"));
    assertEquals(1, homeEvents.size());
    Event copied = homeEvents.get(0);

    LocalDateTime homeStart = LocalDateTime.ofInstant(copied.getStart(), homeZone);
    assertEquals(ldt("2025-12-01T07:00"), homeStart);
  }

  @Test
  public void testCopyEventsOnSkipsConflicts() {
    service.createEvent("Event 1", "2025-11-20T10:00", "2025-11-20T11:00",
        null, null, null, false, null, null, null);
    service.createCalendar("Home", homeZoneId);

    service.useCalendar("Home");

    service.createEvent("Event 1", "2025-12-01T07:00", "2025-12-01T08:00",
        null, null, null, false, null, null, null);

    service.useCalendar("Work");

    service.copyEventsOn(ld("2025-11-20"), "Home", ld("2025-12-01"));

    service.useCalendar("Home");
    List<Event> homeEvents = service.getEventsOn(ld("2025-12-01"));
    assertEquals(1, homeEvents.size());
  }

  @Test
  public void testCopyEventsBetweenHappyPathWithSeries() {
    service.createEvent("Series", "2025-11-24T09:00", "2025-11-24T10:00",
        null, null, null, false, "M", 2, null);
    service.createCalendar("Home", homeZoneId);

    service.copyEventsBetween(ld("2025-11-24"), ld("2025-12-01"), "Home", ld("2025-12-01"));

    service.useCalendar("Home");
    List<Event> events = service.getEventsBetween(
        ldt("2025-12-01T00:00"), ldt("2025-12-10T00:00"));

    assertEquals(2, events.size());
    Event event1 = events.get(0);
    Event event2 = events.get(1);

    assertNotNull(event1.getSeriesId());
    assertNotEquals("series1", event1.getSeriesId());
    assertEquals(event1.getSeriesId(), event2.getSeriesId());

    LocalDateTime start1 = LocalDateTime.ofInstant(event1.getStart(), homeZone);
    assertEquals(ldt("2025-12-01T06:00"), start1);

    LocalDateTime start2 = LocalDateTime.ofInstant(event2.getStart(), homeZone);
    assertEquals(ldt("2025-12-08T06:00"), start2);
  }

  @Test
  public void testExportCalendarUnsupportedFormat() {
    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      service.exportCalendar("testCal.txt");
    });
    assertEquals("Unsupported file format. Please use '.csv' or '.ical'.", ex.getMessage());
  }

  @Test
  public void testFindUniqueEvent() {
    service.createEvent("FindMe", "2025-11-20T14:00", "2025-11-20T15:00",
        null, null, null, false, null, null, null);

    Event found = service.findUniqueEvent("FindMe", ldt("2025-11-20T14:00"));
    assertNotNull(found);
    assertEquals("FindMe", found.getSubject());

    Event notFound = service.findUniqueEvent("FindMe", ldt("2025-11-20T10:00"));
    assertNull(notFound);

    Event notFound2 = service.findUniqueEvent("WrongName", ldt("2025-11-20T14:00"));
    assertNull(notFound2);
  }

  @Test
  public void testGetEventsBetweenFailsBadRange() {
    assertThrows(IllegalArgumentException.class, () -> {
      service.getEventsBetween(ldt("2025-01-01T11:00"), ldt("2025-01-01T10:00"));
    });
  }

  @Test
  public void testEditEventFailsSingleAndUpdateAllTrue() {
    service.createEvent("Test", "2025-01-01T10:00", "2025-01-01T11:00",
        null, null, null, false, null, null, null);
    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      service.editEvent("Test", "2025-01-01T10:00", "2025-01-01T11:00",
          "subject", "New", true, true);
    });
    assertEquals("Edit failed: singleEventUpdate and updateAll cannot both be true.",
        ex.getMessage());
  }

  @Test
  public void testEditEventSingleEventAsSeries() {
    service.createEvent("Single Event", "2025-01-01T10:00", "2025-01-01T11:00",
        null, "Old Loc", null, false, null, null, null);

    service.editEvent("Single Event", "2025-01-01T10:00", null,
        "location", "New Loc", false, false);

    Event event = service.findUniqueEvent("Single Event", ldt("2025-01-01T10:00"));
    assertEquals("New Loc", event.getLocation());
  }

  @Test
  public void testEditEventRestoreOnConflict() {
    service.createEvent("Event 1", "2025-01-01T10:00", "2025-01-01T11:00",
        null, "Loc 1", null, false, null, null, null);
    service.createEvent("Event 2", "2025-01-01T12:00", "2025-01-01T13:00",
        null, "Loc 2", null, false, null, null, null);

    service.editEvent("Event 2", "2025-01-01T12:00", "2025-01-01T13:00",
        "subject", "Event 1", true, false);
    service.editEvent("Event 1", "2025-01-01T12:00", "2025-01-01T13:00",
        "start", "2025-01-01T10:00", true, false);

    Event mutatedEvent = service.findUniqueEvent("Event 1", ldt("2025-01-01T10:00"));
    assertNotNull(mutatedEvent);
    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      service.editEvent("Event 1", "2025-01-01T10:00", "2025-01-01T13:00",
          "end", "2025-01-01T11:00", true, false);
    });

    assertTrue(ex.getMessage().contains("Edit failed:"));
    assertNotNull(ex.getCause());
    assertTrue(ex.getCause() instanceof ConflictException);

    Event restoredEvent = service.getEventsOn(ld("2025-01-01")).get(1);
    assertEquals("Event 1", restoredEvent.getSubject());
    assertEquals(ldt("2025-01-01T10:00").atZone(workZone).toInstant(), restoredEvent.getStart());
    assertEquals(ldt("2025-01-01T13:00").atZone(workZone).toInstant(), restoredEvent.getEnd());
  }

  @Test
  public void testCreateEventFailsWithBothForAndUntil() {
    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      service.createEvent("Repeating Event", "2025-01-01T10:00", "2025-01-01T11:00",
          null, null, null, false, "M", 5, "2025-01-31");
    });
    assertEquals("Cannot specify both 'for' and 'until'...", ex.getMessage());
  }

  @Test
  public void testCreateEventFailsWithNeitherForNorUntil() {
    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      service.createEvent("Repeating Event", "2025-01-01T10:00", "2025-01-01T11:00",
          null, null, null, false, "M", null, null);
    });
    assertEquals("Repeating event must specify 'for' or 'until'...", ex.getMessage());
  }

  @Test
  public void testEditEventFailsWithSingleAndUpdateAllTrue() {
    service.createEvent("Test", "2025-01-01T10:00", "2025-01-01T11:00",
        null, null, null, false, null, null, null);

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      service.editEvent("Test", "2025-01-01T10:00", "2025-01-01T11:00",
          "subject", "New", true, true);
    });
    assertEquals("Edit failed: singleEventUpdate and updateAll "
        + "cannot both be true.", ex.getMessage());
  }

  @Test
  public void testEditEventFailsWithSingleUpdateAndNullEnd() {
    service.createEvent("Test", "2025-01-01T10:00", "2025-01-01T11:00",
        null, null, null, false, null, null, null);

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      service.editEvent("Test", "2025-01-01T10:00", null,
          "subject", "New", true, false);
    });
    assertEquals("Edit failed: End time is required for "
        + "single event update.", ex.getMessage());
  }

  @Test
  public void testEditEventEndProperty() {
    service.createEvent("Test", "2025-01-01T10:00", "2025-01-01T11:00",
        null, null, null, false, null,
        null, null);

    service.editEvent("Test", "2025-01-01T10:00", "2025-01-01T11:00",
        "end", "2025-01-01T11:30", true, false);

    Event event = service.findUniqueEvent("Test", ldt("2025-01-01T10:00"));
    LocalDateTime newEnd = LocalDateTime.ofInstant(event.getEnd(), workZone);
    assertEquals(ldt("2025-01-01T11:30"), newEnd);
  }

  @Test
  public void testEditEventDescriptionProperty() {
    service.createEvent("Test", "2025-01-01T10:00", "2025-01-01T11:00",
        null, "Old Desc", null, false, null,
        null, null);

    service.editEvent("Test", "2025-01-01T10:00", "2025-01-01T11:00",
        "description", "New Desc", true, false);

    Event event = service.findUniqueEvent("Test", ldt("2025-01-01T10:00"));
    assertEquals("New Desc", event.getDescription());
  }

  @Test
  public void testEditEventStatusProperty() {
    service.createEvent("Test", "2025-01-01T10:00", "2025-01-01T11:00",
        null, null, null, false, null, null,
        null);

    Event event = service.findUniqueEvent("Test", ldt("2025-01-01T10:00"));
    Assert.assertFalse(event.isPrivate());

    service.editEvent("Test", "2025-01-01T10:00", "2025-01-01T11:00",
        "status", "private", true, false);

    event = service.findUniqueEvent("Test", ldt("2025-01-01T10:00"));
    assertTrue(event.isPrivate());
  }

  @Test
  public void testEditEventFailsWithUnknownProperty() {
    service.createEvent("Test", "2025-01-01T10:00", "2025-01-01T11:00",
        null, null, null, false, null, null, null);

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      service.editEvent("Test", "2025-01-01T10:00", "2025-01-01T11:00",
          "color", "blue", true, false);
    });
    assertEquals("Unknown property: color", ex.getMessage());
  }

  @Test
  public void testEditEventFailsWithInvalidDateValue() {
    service.createEvent("Test", "2025-01-01T10:00", "2025-01-01T11:00",
        null, null, null, false, null, null, null);

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      service.editEvent("Test", "2025-01-01T10:00", "2025-01-01T11:00",
          "start", "not-a-real-date", true, false);
    });

    String expectedMessage = "Invalid datetime format for 'not-a-real-date'";
    assertTrue(ex.getMessage().contains(expectedMessage));
  }

  @Test
  public void testIsBusyReturnsTrue() {
    service.createEvent("Busy Event", "2025-01-01T10:00", "2025-01-01T11:00",
        null, null, null, false, null, null, null);

    assertTrue(service.isBusy(ldt("2025-01-01T10:00")));

    assertTrue(service.isBusy(ldt("2025-01-01T10:30")));
  }

  @Test
  public void testIsBusyReturnsFalse() {
    service.createEvent("Busy Event", "2025-01-01T10:00", "2025-01-01T11:00",
        null, null, null, false, null, null, null);

    assertFalse(service.isBusy(ldt("2025-01-01T09:59")));

    assertFalse(service.isBusy(ldt("2025-01-01T11:00")));
  }

  @Test
  public void testEditSeriesFailsAndRestoresOnConflict() {
    service.createEvent("Series", "2025-01-06T10:00", "2025-01-06T11:00",
        null, null, "Old Loc", false, "MW", 2, null);

    service.createEvent("Blocker", "2025-01-08T10:00", "2025-01-08T11:00",
        null, null, null, false, null, null, null);

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      service.editEvent("Series", "2025-01-06T10:00", null,
          "subject", "Blocker", false, true);
    });

    assertTrue(ex.getMessage().contains("Series edit failed:"));
    assertNotNull(ex.getCause());
    assertTrue(ex.getCause() instanceof ConflictException);

    List<Event> events = service.getEventsOn(ld("2025-01-06"));

    assertEquals(1, events.size());

    assertEquals("Old Loc", events.get(0).getLocation());

    List<Event> events2 = service.getEventsOn(ld("2025-01-08"));
    assertEquals(2, events2.size());
    assertTrue(events2.stream().anyMatch(e -> e.getSubject().equals("Series")));
    assertTrue(events2.stream().anyMatch(e -> e.getSubject().equals("Blocker")));
  }

  @Test
  public void testEditSeriesSkipsOtherEvents() {
    service.createEvent("Series", "2025-01-06T10:00", "2025-01-06T11:00",
        null, null, null, false, "M", 1, null);

    service.createEvent("Other", "2025-01-06T12:00", "2025-01-06T13:00",
        null, null, "Other Loc", false, null, null, null);

    service.editEvent("Series", "2025-01-06T10:00", null,
        "location", "New Series Loc", false, true);

    Event seriesEvent = service.findUniqueEvent("Series", ldt("2025-01-06T10:00"));
    assertEquals("New Series Loc", seriesEvent.getLocation());

    Event otherEvent = service.findUniqueEvent("Other", ldt("2025-01-06T12:00"));
    assertNotNull(otherEvent);
    assertEquals("Other Loc", otherEvent.getLocation());
  }

  @Test
  public void testCopyEventsBetweenTargetCalendarNotFound() {
    service.createEvent("Test", "2025-11-20T10:00", "2025-11-20T11:00",
        null, null, null, false, null, null, null);

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      service.copyEventsBetween(ld("2025-11-20"), ld("2025-11-20"),
          "NonExistentCalendar", ld("2025-12-01"));
    });

    assertEquals("Target calendar 'NonExistentCalendar' not found.", ex.getMessage());
  }

  @Test
  public void testCopyEventsBetweenWithSingleEvent() {
    service.createCalendar("Home", homeZoneId);
    service.createEvent("Single Event", "2025-11-20T09:00", "2025-11-20T10:00",
        null, null, null, false, null, null, null);

    service.copyEventsBetween(ld("2025-11-20"), ld("2025-11-20"),
        "Home", ld("2025-12-01"));

    service.useCalendar("Home");
    List<Event> homeEvents = service.getEventsOn(ld("2025-12-01"));

    assertEquals(1, homeEvents.size());
    Event copied = homeEvents.get(0);
    assertEquals("Single Event", copied.getSubject());
    assertNull("Copied event should not be part of a series", copied.getSeriesId());

    LocalDateTime homeStart = LocalDateTime.ofInstant(copied.getStart(), homeZone);
    assertEquals(ldt("2025-12-01T06:00"), homeStart);
  }

  @Test
  public void testEditCalendarNameUpdatesActiveCalendar() {
    assertEquals("Work", service.getCurrentCalendarName());
    service.editCalendarName("Work", "Work-Renamed");
    assertEquals("Work-Renamed", service.getCurrentCalendarName());
  }

  @Test
  public void testEditCalendarTimezoneSuccess() {
    String newZoneId = "America/Chicago";
    CalendarInterface workCal = service.getAllCalendars().get(0);
    assertNotEquals(ZoneId.of(newZoneId), workCal.getTimezone());
    service.editCalendarTimezone("Work", newZoneId);
    assertEquals(ZoneId.of(newZoneId), workCal.getTimezone());
  }

  @Test
  public void testCopyEventsOnTargetCalendarNotFound() {
    service.createEvent("Test", "2025-11-20T10:00", "2025-11-20T11:00",
        null, null, null, false, null, null, null);
    LocalDate date = ld("2025-11-20");

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      service.copyEventsOn(date, "NonExistentCalendar", ld("2025-12-01"));
    });

    assertEquals("Target calendar 'NonExistentCalendar' not found.", ex.getMessage());
  }

  @Test
  public void testCopyEventsBetweenSkipsConflicts() {

    service.createCalendar("Home", homeZoneId);
    service.createEvent("Event 1", "2025-11-20T09:00", "2025-11-20T10:00",
        null, null, null, false, null, null, null);
    service.useCalendar("Home");
    service.createEvent("Event 1", "2025-12-01T06:00", "2025-12-01T07:00",
        null, null, "Existing Event", false, null, null, null);
    service.useCalendar("Work");
    service.copyEventsBetween(ld("2025-11-20"), ld("2025-11-20"),
        "Home", ld("2025-12-01"));
    service.useCalendar("Home");

    List<Event> homeEvents = service.getEventsOn(ld("2025-12-01"));
    assertEquals(1, homeEvents.size());

    assertEquals("Existing Event", homeEvents.get(0).getLocation());
  }

  @Test
  public void testEditCalendarNameDoesNotAffectActiveCalendar() {
    service.createCalendar("Home", homeZoneId);
    assertEquals("Work", service.getCurrentCalendarName());

    service.editCalendarName("Home", "Home-Renamed");
    assertEquals("Work", service.getCurrentCalendarName());
  }

  @Test
  public void testEditEventFailsBadProperty() {
    service.createEvent("Test", "2025-01-01T10:00", "2025-01-01T11:00",
        null, null, null, false, null, null, null);

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      service.editEvent("Test", "2025-01-01T10:00", "2025-01-01T11:00",
          "invalidProperty", "New", true, false);
    });

    assertEquals("Unknown property: invalidProperty", ex.getMessage());
  }

  @Test
  public void testEditEventFailsBadValueType() {
    service.createEvent("Test", "2025-01-01T10:00", "2025-01-01T11:00",
        null, null, null, false, null, null, null);

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      service.editEvent("Test", "2025-01-01T10:00", "2025-01-01T11:00",
          "start", "This is not a date", true, false);
    });

    String expectedMessage = "Invalid datetime format for 'This is not a date'";
    assertTrue(ex.getMessage().contains(expectedMessage));
  }

  @Test
  public void testExportCalendarIcal() throws IOException {
    service.createEvent("iCal Event", "2025-11-20T14:00", "2025-11-20T15:00",
        null, "Desc", "Loc", true, null, null, null);

    String path = service.exportCalendar("testCal.ical");

    assertNotNull(path);
    assertTrue(path.endsWith("testCal.ical"));
  }

  @Test
  public void testFormatCsvFieldWithNull() {
    service.createEvent("Test", "2025-01-01T10:00", "2025-01-01T11:00",
        null, null, null, false, null, null, null);

    String csv = service.getCsvData();
    assertNotNull(csv);
    assertTrue(csv.contains("Test,"));
  }

  @Test
  public void testFormatCsvFieldWithComma() {
    service.createEvent("Test", "2025-01-01T10:00", "2025-01-01T11:00",
        null, "Description with, comma", null, false, null, null, null);

    String csv = service.getCsvData();
    assertTrue(csv.contains("\"Description with, comma\""));
  }

  @Test
  public void testFormatCsvFieldWithQuote() {
    service.createEvent("Test", "2025-01-01T10:00", "2025-01-01T11:00",
        null, "Description with \"quote\"", null, false, null, null, null);

    String csv = service.getCsvData();
    assertTrue(csv.contains("\"Description with \"\"quote\"\"\""));
  }

  @Test
  public void testFormatCsvFieldWithNewline() {
    service.createEvent("Test", "2025-01-01T10:00", "2025-01-01T11:00",
        null, "Description with\nnewline", null, false, null, null, null);

    String csv = service.getCsvData();
    assertTrue(csv.contains("\"Description with\nnewline\""));
  }

  @Test
  public void testCsvDataAllDayEventDetection() {
    service.createEvent("All Day", "2025-01-01T08:00", "2025-01-01T17:00",
        null, null, null, false, null, null, null);

    String csv = service.getCsvData();
    assertTrue(csv.contains(",True,"));
  }

  @Test
  public void testCsvDataNotAllDayEvent() {
    service.createEvent("Not All Day", "2025-01-01T08:00", "2025-01-01T16:00",
        null, null, null, false, null, null, null);

    String csv = service.getCsvData();
    assertTrue(csv.contains(",False,"));
  }

  @Test
  public void testCheckConflictWithOriginalStateNotNull() {
    service.createEvent("Event 1", "2025-01-01T10:00", "2025-01-01T11:00",
        null, null, null, false, null, null, null);

    service.editEvent("Event 1", "2025-01-01T10:00", "2025-01-01T11:00",
        "subject", "Event 1 Updated", true, false);

    Event updated = service.findUniqueEvent("Event 1 Updated", ldt("2025-01-01T10:00"));
    assertNotNull(updated);
    assertEquals("Event 1 Updated", updated.getSubject());
  }

  @Test
  public void testIsBusyReturnsNotEmpty() {
    service.createEvent("Busy", "2025-01-01T10:00", "2025-01-01T11:00",
        null, null, null, false, null, null, null);

    assertTrue(service.isBusy(ldt("2025-01-01T10:00")));
    assertFalse(service.isBusy(ldt("2025-01-01T09:00")));
  }

  @Test
  public void testEditEventLocationProperty() {
    service.createEvent("Test", "2025-01-01T10:00", "2025-01-01T11:00",
        null, null, "Old Location", false, null, null, null);

    service.editEvent("Test", "2025-01-01T10:00", "2025-01-01T11:00",
        "location", "New Location", true, false);

    Event event = service.findUniqueEvent("Test", ldt("2025-01-01T10:00"));
    assertEquals("New Location", event.getLocation());
  }

  @Test
  public void testEditEventStartProperty() {
    service.createEvent("Test", "2025-01-01T10:00", "2025-01-01T11:00",
        null, null, null, false, null, null, null);

    service.editEvent("Test", "2025-01-01T10:00", "2025-01-01T11:00",
        "start", "2025-01-01T09:00", true, false);

    Event event = service.findUniqueEvent("Test", ldt("2025-01-01T09:00"));
    assertNotNull(event);
    LocalDateTime newStart = LocalDateTime.ofInstant(event.getStart(), workZone);
    assertEquals(ldt("2025-01-01T09:00"), newStart);
  }

  @Test
  public void testExportCalendarCsvAndVerifyContent() throws IOException {
    String startStr = "2025-11-21T10:00";
    String endStr = "2025-11-21T11:00";
    String subject = "CSV Event";
    service.createEvent(subject, startStr, endStr,
        null, "CSV Desc", "CSV Loc", false, null, null, null);

    String fileName = "testCal.csv";
    String pathStr = null;

    try {
      pathStr = service.exportCalendar(fileName);
      Path path = Paths.get(pathStr);
      String content = Files.readString(path);

      assertNotNull(path);
      assertTrue(path.endsWith(fileName));
      assertTrue("File content should contain the event subject",
          content.contains(subject));
      assertTrue("File content should contain the CSV header", content.contains("Subject,"
          + "Start Date,Start Time"));
      assertTrue("File content should contain the location", content.contains("CSV Loc"));

    } finally {
      if (pathStr != null) {
        Files.deleteIfExists(Paths.get(pathStr));
      }
    }
  }

  @Test
  public void testExecuteSingleEditEventNotFound() {
    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      service.editEvent("NonExistent", "2025-01-01T10:00", "2025-01-01T11:00",
          "subject", "New", true, false);
    });
    assertEquals("Edit failed: Event not found.", ex.getMessage());
  }

  @Test
  public void testExecuteSeriesEditBaseEventNotFound() {
    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      service.editEvent("NonExistent", "2025-01-01T10:00", null,
          "location", "New Loc", false, false);
    });
    assertEquals("Edit failed: Event not found or criteria ambiguous.", ex.getMessage());
  }

  @Test
  public void testGetCsvDataWithPrivateEvent() {
    service.createEvent("Private Event", "2025-01-01T10:00", "2025-01-01T11:00",
        null, null, null, true, null, null, null);

    String csv = service.getCsvData();
    assertTrue(csv.contains(",True\n"));
  }

  @Test
  public void testGetCsvDataWithPublicEvent() {
    service.createEvent("Public Event", "2025-01-01T10:00", "2025-01-01T11:00",
        null, null, null, false, null, null, null);

    String csv = service.getCsvData();
    assertTrue(csv.contains(",False\n"));
  }

  @Test
  public void testGetCsvDataIsAllDayFalseBranchTime() {
    service.createEvent("Not All Day Time", "2025-01-01T08:00", "2025-01-01T16:00",
        null, null, null, false, null, null, null);

    String csv = service.getCsvData();
    String[] lines = csv.split("\n");
    assertTrue(lines[1].contains(",False,"));
  }

  @Test
  public void testGetCsvDataIsAllDayFalseBranchDate() {
    service.createEvent("Multi Day", "2025-01-01T08:00", "2025-01-02T17:00",
        null, null, null, false, null, null, null);

    String csv = service.getCsvData();
    String[] lines = csv.split("\n");
    assertTrue(lines[1].contains(",False,"));
  }

  @Test
  public void testGetCsvDataIsAllDayFalseBranchStartTime() {
    service.createEvent("Wrong Start", "2025-01-01T09:00", "2025-01-01T17:00",
        null, null, null, false, null, null, null);

    String csv = service.getCsvData();
    String[] lines = csv.split("\n");
    assertTrue(lines[1].contains(",False,"));
  }

  @Test
  public void testGetIcalDataWithPublicEvent() {
    service.createEvent("Public iCal", "2025-11-20T14:00", "2025-11-20T15:00",
        null, "Desc", "Loc", false, null, null, null);

    try {
      String path = service.exportCalendar("public.ical");
      assertNotNull(path);
    } catch (IOException e) {
      fail("Should not throw IOException");
    }
  }

  @Test
  public void testGetIcalDataWithPrivateEvent() {
    service.createEvent("Private iCal", "2025-11-20T14:00", "2025-11-20T15:00",
        null, "Desc", "Loc", true, null, null, null);

    try {
      String path = service.exportCalendar("private.ical");
      assertNotNull(path);
    } catch (IOException e) {
      fail("Should not throw IOException");
    }
  }

  @Test
  public void testGetCsvDataWithEmptyString() {
    service.createEvent("Test", "2025-01-01T10:00", "2025-01-01T11:00",
        null, "", "", false, null, null, null);

    String csv = service.getCsvData();
    assertNotNull(csv);
    assertTrue(csv.contains("Test,"));
  }

  @Test
  public void testGetCsvDataNormalField() {
    service.createEvent("Test", "2025-01-01T10:00", "2025-01-01T11:00",
        null, "Normal description", "Normal location", false, null, null, null);

    String csv = service.getCsvData();
    assertTrue(csv.contains("Normal description"));
    assertTrue(csv.contains("Normal location"));
  }
}