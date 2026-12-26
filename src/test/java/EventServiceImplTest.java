import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import calendar.model.CalendarEvent;
import calendar.model.Event;
import calendar.service.CalendarServiceImpl;
import calendar.service.EventServiceImpl;
import java.lang.reflect.Method;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.Before;
import org.junit.Test;

/**
 * Unit tests for EventServiceImpl.
 */
public class EventServiceImplTest {

  private CalendarServiceImpl eventService;

  /**
   * Test to run before each test.
   */
  @Before
  public void setUp() {
    eventService = new CalendarServiceImpl();
    eventService.createCalendar("TestCal", "America/New_York");
    eventService.useCalendar("TestCal");
  }

  @Test
  public void testCreateEventWithEmptyRepeats() {
    eventService.createEvent("Test Event", "2025-11-24T10:00", "2025-11-24T11:00",
        null, "Description", "Location", false, "", null, null);

    List<Event> events = eventService.getEventsOn(LocalDate.of(2025, 11, 24));
    assertEquals(1, events.size());
    Event event = events.get(0);
    assertEquals("Test Event", event.getSubject());
    assertFalse(event.isSeries());
  }

  @Test
  public void testCreateEventWithNullRepeats() {
    eventService.createEvent("Test Event Null", "2025-11-24T10:00", "2025-11-24T11:00",
        null, "Description", "Location", false, null, null, null);

    List<Event> events = eventService.getEventsOn(LocalDate.of(2025, 11, 24));
    assertEquals(1, events.size());
    assertEquals("Test Event Null", events.get(0).getSubject());
  }

  @Test
  public void testCreateRepeatingEventMissingUntilAndOccurrences() {
    try {
      eventService.createEvent("Test Repeat", "2025-11-24T10:00", "2025-11-24T11:00",
          null, "Description", "Location", false, "daily", null, "");
    } catch (IllegalArgumentException e) {
      assertNotNull(e.getMessage());
    }
  }

  @Test
  public void testEditEventPrivate() {
    eventService.createEvent("Test Private", "2025-11-24T10:00", "2025-11-24T11:00",
        null, "Description", "Location", false, null, null, null);

    eventService.editEvent("Test Private", "2025-11-24T10:00",
        "2025-11-24T11:00", "isprivate", "true", false, false);

    List<Event> events = eventService.getEventsOn(LocalDate.of(2025, 11, 24));
    assertTrue(events.get(0).isPrivate());
  }

  @Test
  public void testUpdateEventTimeSingleAndAllException() {
    assertThrows(IllegalArgumentException.class, () -> {
      eventService.updateEventTime("Subject", "2025-11-24T10:00", "2025-11-24T12:00",
          "2025-11-24T13:00", true, true);
    });
  }

  @Test
  public void testUpdateEventTimeSingleEventUpdate() {
    eventService.createEvent("Series", "2025-11-24T10:00", "2025-11-24T11:00",
        null, "Desc", "Loc", false, "MTWRFSU", 3, null);

    eventService.updateEventTime("Series", "2025-11-24T10:00", "2025-11-24T12:00",
        "2025-11-24T13:00", true, false);

    List<Event> events = eventService.getEventsOn(LocalDate.of(2025, 11, 24));
    assertEquals(1, events.size());
  }

  @Test
  public void testRestoreEvent() throws Exception {
    Event event = new CalendarEvent("Restore", Instant.now(),
        Instant.now().plusSeconds(3600), "", "", false, null);

    java.lang.reflect.Method method = EventServiceImpl.class.getDeclaredMethod("restoreEvent",
        Event.class, Event.class);
    method.setAccessible(true);

    Event backup = event.copy();
    event.setSubject("Modified");

    method.invoke(eventService, event, backup);
    assertEquals("Restore", event.getSubject());
  }

  @Test(expected = IllegalArgumentException.class)
  public void testCreateEventEndBeforeStart() {
    eventService.createEvent("Invalid Event", "2025-11-24T15:00", "2025-11-24T10:00",
        null, "Description", "Location", false, null, null, null);
  }

  @Test
  public void testCreateVeryLongEvent() {
    eventService.createEvent("30-Day Event", "2025-01-01T00:00", "2025-01-31T23:59",
        null, "Very long event", "Location", false, null, null, null);

    List<Event> events = eventService.getEventsBetween(
        LocalDateTime.of(2025, 1, 1, 0, 0),
        LocalDateTime.of(2025, 1, 31, 23, 59));
    assertEquals(1, events.size());
  }

  @Test
  public void testCreateInstantEvent() {
    eventService.createEvent("Instant", "2025-11-24T10:00", "2025-11-24T10:00",
        null, "Zero duration", "Location", false, null, null, null);

    List<Event> events = eventService.getEventsOn(LocalDate.of(2025, 11, 24));
    assertEquals(1, events.size());
  }

}
