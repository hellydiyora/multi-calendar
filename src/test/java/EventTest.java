import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import calendar.model.CalendarEvent;
import calendar.model.Event;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.Before;
import org.junit.Test;

/**
 * Unit tests for the Event model class.
 * This test suite covers all validation logic in the constructor,
 * as well as getters, setters, copy, equals, and hashCode methods.
 */
public class EventTest {

  private Instant start;
  private Instant end;

  /**
   * Set up to run before each test.
   */
  @Before
  public void setUp() {
    start = Instant.parse("2025-11-20T10:00:00Z");
    end = Instant.parse("2025-11-20T11:00:00Z");
  }

  @Test
  public void testConstructorHappyPath() {
    Event event = new CalendarEvent("Meeting", start, end,
        "Team sync", "Room 101", true, "series123");

    assertEquals("Meeting", event.getSubject());
    assertEquals(start, event.getStart());
    assertEquals(end, event.getEnd());
    assertEquals("Team sync", event.getDescription());
    assertEquals("Room 101", event.getLocation());
    assertTrue(event.isPrivate());
    assertEquals("series123", event.getSeriesId());
    assertTrue(event.isSeries());
  }

  @Test
  public void testConstructorFailsOnNullSubject() {
    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      new CalendarEvent(null, start, end, null, null, false, null);
    });
    assertEquals("Subject cannot be null or empty.", ex.getMessage());
  }

  @Test
  public void testConstructorFailsOnBlankSubject() {
    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      new CalendarEvent("  ", start, end, null, null, false, null);
    });
    assertEquals("Subject cannot be null or empty.", ex.getMessage());
  }

  @Test
  public void testConstructorFailsOnNullStart() {
    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      new CalendarEvent("Meeting", null, end, null, null, false, null);
    });
    assertEquals("Start date and time cannot be null.", ex.getMessage());
  }

  @Test
  public void testConstructorFailsOnEndBeforeStart() {
    Instant badEnd = start.minus(1, ChronoUnit.HOURS);
    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
      new CalendarEvent("Meeting", start, badEnd, null, null, false, null);
    });
    assertEquals("Event end time cannot be before start time.", ex.getMessage());
  }

  @Test
  public void testConstructorAllowsEndEqualsStart() {
    Event event = new CalendarEvent("Instant Event", start, start, null, null, false, null);
    assertNotNull(event);
    assertEquals(start, event.getStart());
    assertEquals(start, event.getEnd());
  }

  @Test
  public void testSetters() {
    Event event = new CalendarEvent("Original", start, end, null, null, false, null);

    event.setSubject("New Subject");
    assertEquals("New Subject", event.getSubject());

    Instant newStart = start.plus(1, ChronoUnit.DAYS);
    event.setStart(newStart);
    assertEquals(newStart, event.getStart());

    Instant newEnd = end.plus(1, ChronoUnit.DAYS);
    event.setEnd(newEnd);
    assertEquals(newEnd, event.getEnd());

    event.setDescription("New Desc");
    assertEquals("New Desc", event.getDescription());

    event.setLocation("New Loc");
    assertEquals("New Loc", event.getLocation());

    event.setPrivate(true);
    assertTrue(event.isPrivate());

    event.setSeriesId("newSeries");
    assertEquals("newSeries", event.getSeriesId());
    assertTrue(event.isSeries());
  }

  @Test
  public void testIsSeriesFalse() {
    Event event = new CalendarEvent("Single Event", start, end, null, null, false, null);
    assertNull(event.getSeriesId());
    assertFalse(event.isSeries());
  }

  @Test
  public void testCopy() {
    Event original = new CalendarEvent("Meeting", start, end, "Desc", "Loc", true, "s1");
    Event copy = original.copy();

    assertNotSame(original, copy);

    assertEquals(original.getSubject(), copy.getSubject());
    assertEquals(original.getStart(), copy.getStart());
    assertEquals(original.getEnd(), copy.getEnd());
    assertEquals(original.getDescription(), copy.getDescription());
    assertEquals(original.getLocation(), copy.getLocation());
    assertEquals(original.isPrivate(), copy.isPrivate());
    assertEquals(original.getSeriesId(), copy.getSeriesId());
  }

  @Test
  public void testEqualsAndHashCode() {
    Event event1 = new CalendarEvent("Meeting", start, end, "Desc1",
        "Loc1", false, null);

    assertTrue(event1.equals(event1));

    assertFalse(event1.equals(null));

    assertFalse(event1.equals("Meeting"));

    Event event2 = new CalendarEvent("Meeting", start, end, "Desc2",
        "Loc2", true, "s1");
    assertTrue(event1.equals(event2));
    assertEquals(event1.hashCode(), event2.hashCode());

    Event event3 = new CalendarEvent("Different Subject", start, end, null,
        null, false, null);
    assertFalse(event1.equals(event3));
    assertNotEquals(event1.hashCode(), event3.hashCode());

    Event event4 = new CalendarEvent("Meeting", start.plusSeconds(10), end,
        null, null, false, null);

    assertFalse(event1.equals(event4));
    assertNotEquals(event1.hashCode(), event4.hashCode());

    Event event5 = new CalendarEvent("Meeting", start, end.plusSeconds(10),
        null, null, false, null);
    assertFalse(event1.equals(event5));
    assertNotEquals(event1.hashCode(), event5.hashCode());
  }

  @Test
  public void testToString() {
    Event event = new CalendarEvent("Meeting", start, end, null, null, false, null);
    String expected = "Event{'Meeting' from 2025-11-20T10:00:00Z to 2025-11-20T11:00:00Z}";
    assertEquals(expected, event.toString());
  }
}